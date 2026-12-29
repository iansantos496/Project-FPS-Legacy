package dev.fpslegacy.monitor;

import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.Map;

/**
 * Para onde vai o processador. Usa só o Java padrão. O que o processo gasta fora das threads
 * Java é o desenho do driver (llvmpipe) somado à coleta de lixo e à compilação do Java.
 */
public final class CpuUsage {
	public enum Group {
		MAIN, SERVER, WORKERS, OTHER_JAVA
	}

	/** Tempos acumulados em um instante. */
	public record Sample(long nanos, long processCpu, Map<Long, Long> threadCpu, Map<Long, Group> groups,
			Map<Long, Long> allocated) {
	}

	/** Porcentagens do processador inteiro (todos os núcleos) entre duas amostras. */
	public record Usage(double total, double main, double server, double workers, double otherJava,
			double outsideJava, double allocatedMbPerSecond) {
		public String line() {
			return String.format("CPU %.0f%% | principal %.0f | servidor %.0f | chunks e tarefas %.0f"
					+ " | outros Java %.0f | fora do Java %.0f | aloca %.0f MB/s",
					total, main, server, workers, otherJava, outsideJava, allocatedMbPerSecond);
		}
	}

	private CpuUsage() {
	}

	public static Group group(String threadName) {
		if (threadName.equals("Render thread")) {
			return Group.MAIN;
		}
		if (threadName.equals("Server thread")) {
			return Group.SERVER;
		}
		return threadName.startsWith("Worker-") ? Group.WORKERS : Group.OTHER_JAVA;
	}

	/** Devolve null se o Java do jogo não oferecer essas medições. */
	public static Sample sample() {
		try {
			var system = ManagementFactory.getPlatformMXBean(com.sun.management.OperatingSystemMXBean.class);
			var threads = ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);
			long[] ids = threads.getAllThreadIds();
			var infos = threads.getThreadInfo(ids);
			long[] cpu = threads.getThreadCpuTime(ids);
			long[] bytes = threads.getThreadAllocatedBytes(ids);
			Map<Long, Long> threadCpu = new HashMap<>();
			Map<Long, Group> groups = new HashMap<>();
			Map<Long, Long> allocated = new HashMap<>();
			for (int i = 0; i < ids.length; i++) {
				if (infos[i] == null || cpu[i] < 0) {
					continue;
				}
				threadCpu.put(ids[i], cpu[i]);
				groups.put(ids[i], group(infos[i].getThreadName()));
				allocated.put(ids[i], Math.max(0, bytes[i]));
			}
			return new Sample(System.nanoTime(), system.getProcessCpuTime(), threadCpu, groups, allocated);
		} catch (RuntimeException | LinkageError e) {
			return null;
		}
	}

	/** Threads criadas no intervalo contam desde o zero; as que morreram ficam em "fora do Java". */
	public static Usage between(Sample from, Sample to, int cores) {
		if (from == null || to == null || to.nanos() <= from.nanos()) {
			return null;
		}
		long elapsed = to.nanos() - from.nanos();
		double capacity = (double) elapsed * Math.max(1, cores);
		long[] byGroup = new long[Group.values().length];
		long java = 0;
		long bytes = 0;
		for (Map.Entry<Long, Long> entry : to.threadCpu().entrySet()) {
			Long id = entry.getKey();
			long used = Math.max(0, entry.getValue() - from.threadCpu().getOrDefault(id, 0L));
			byGroup[to.groups().get(id).ordinal()] += used;
			java += used;
			bytes += Math.max(0, to.allocated().get(id) - from.allocated().getOrDefault(id, 0L));
		}
		long process = Math.max(0, to.processCpu() - from.processCpu());
		return new Usage(100 * process / capacity,
				100 * byGroup[Group.MAIN.ordinal()] / capacity,
				100 * byGroup[Group.SERVER.ordinal()] / capacity,
				100 * byGroup[Group.WORKERS.ordinal()] / capacity,
				100 * byGroup[Group.OTHER_JAVA.ordinal()] / capacity,
				100 * Math.max(0, process - java) / capacity,
				bytes / 1048576.0 / (elapsed / 1e9));
	}
}
