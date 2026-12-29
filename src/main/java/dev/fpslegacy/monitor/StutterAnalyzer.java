package dev.fpslegacy.monitor;

import java.util.ArrayList;
import java.util.List;

/**
 * Detecta travadas e anota o que aconteceu durante cada uma. É coincidência no tempo, não prova de
 * causa: serve para saber onde investigar.
 */
public final class StutterAnalyzer {
	public enum Cause {
		GC("coleta de lixo (memória)"),
		SERVER("tick lento do servidor local"),
		DISK("leitura ou gravação em disco"),
		CHUNKS("construção de chunks"),
		UNKNOWN("sem causa identificada");

		private final String label;

		Cause(String label) {
			this.label = label;
		}
	}

	private final long[] counts = new long[Cause.values().length];
	private double averageMs;
	private long frames;
	private long totalNanos;
	private long stutters;
	private double worstMs;

	public void add(long frameNanos, long gcMillis, long slowTicks, long ioNanos, long chunksBuilt) {
		double ms = frameNanos / 1e6;
		if (frames == 0) {
			averageMs = ms;
		}
		frames++;
		totalNanos += frameNanos;
		boolean stutter = frames > 30 && ms > Math.max(50, averageMs * 2.5);
		// A média acompanha o ritmo normal sem ser puxada pelas próprias travadas.
		averageMs += (Math.min(ms, averageMs * 2.5) - averageMs) * 0.05;
		if (!stutter) {
			return;
		}
		stutters++;
		worstMs = Math.max(worstMs, ms);
		boolean found = false;
		if (gcMillis >= Math.max(10, (ms - averageMs) * 0.25)) {
			found = count(Cause.GC);
		}
		if (slowTicks > 0) {
			found = count(Cause.SERVER);
		}
		if (ioNanos >= 10_000_000L) {
			found = count(Cause.DISK);
		}
		if (chunksBuilt >= 3) {
			found = count(Cause.CHUNKS);
		}
		if (!found) {
			count(Cause.UNKNOWN);
		}
	}

	private boolean count(Cause cause) {
		counts[cause.ordinal()]++;
		return true;
	}

	public long stutters() {
		return stutters;
	}

	public long count(int ordinal) {
		return counts[ordinal];
	}

	public void reset() {
		java.util.Arrays.fill(counts, 0);
		averageMs = 0;
		frames = 0;
		totalNanos = 0;
		stutters = 0;
		worstMs = 0;
	}

	public List<String> report() {
		List<String> lines = new ArrayList<>();
		lines.add(String.format("%d travadas em %.0f s de jogo (pior: %.0f ms)",
				stutters, totalNanos / 1e9, worstMs));
		if (stutters > 0) {
			lines.add("Aconteceram junto com (uma travada pode ter mais de um item):");
			for (Cause cause : Cause.values()) {
				if (counts[cause.ordinal()] > 0) {
					lines.add("  " + cause.label + ": " + counts[cause.ordinal()]);
				}
			}
		}
		return lines;
	}
}
