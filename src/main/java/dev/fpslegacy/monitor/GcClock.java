package dev.fpslegacy.monitor;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;

/** Tempo acumulado das pausas do coletor de lixo. */
final class GcClock {
	// Os ciclos concorrentes do G1 e do ZGC rodam junto com o jogo e não são pausas.
	private static final List<GarbageCollectorMXBean> PAUSING = ManagementFactory.getGarbageCollectorMXBeans()
			.stream()
			.filter(bean -> !bean.getName().contains("Concurrent") && !bean.getName().contains("Cycles"))
			.toList();

	private GcClock() {
	}

	static long millis() {
		long total = 0;
		for (int i = 0; i < PAUSING.size(); i++) {
			total += Math.max(0, PAUSING.get(i).getCollectionTime());
		}
		return total;
	}
}
