package dev.fpslegacy.monitor;

import java.util.Arrays;

/** Guarda os tempos dos últimos quadros e calcula as estatísticas. */
public final class FrameStats {
	/**
	 * @param low1Fps FPS correspondente à média do 1% de quadros mais lentos
	 */
	public record Summary(int frames, double averageFps, double low1Fps, double averageMs,
			double p95Ms, double p99Ms, double maxMs) {
		static final Summary EMPTY = new Summary(0, 0, 0, 0, 0, 0, 0);
	}

	private final long[] ring;
	private int size;
	private int next;

	public FrameStats(int capacity) {
		ring = new long[capacity];
	}

	public void add(long nanos) {
		ring[next] = nanos;
		next = (next + 1) % ring.length;
		if (size < ring.length) {
			size++;
		}
	}

	public void clear() {
		size = 0;
		next = 0;
	}

	public Summary summarize() {
		if (size == 0) {
			return Summary.EMPTY;
		}
		long[] sorted = Arrays.copyOf(ring, size);
		Arrays.sort(sorted);
		long total = 0;
		for (long value : sorted) {
			total += value;
		}
		int slowest = Math.max(1, size / 100);
		long slowTotal = 0;
		for (int i = size - slowest; i < size; i++) {
			slowTotal += sorted[i];
		}
		double averageNanos = (double) total / size;
		double slowNanos = (double) slowTotal / slowest;
		return new Summary(size,
				1e9 / averageNanos,
				1e9 / slowNanos,
				averageNanos / 1e6,
				percentile(sorted, 95) / 1e6,
				percentile(sorted, 99) / 1e6,
				sorted[size - 1] / 1e6);
	}

	private static long percentile(long[] sorted, int percent) {
		int index = (int) Math.ceil(sorted.length * percent / 100.0) - 1;
		return sorted[Math.max(0, index)];
	}
}
