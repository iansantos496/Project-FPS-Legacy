package dev.fpslegacy.monitor;

/** Acumula durações; pode ser usado por várias threads. */
public final class Timer {
	public record Snapshot(long count, long totalNanos, long maxNanos) {
		public double averageMs() {
			return count == 0 ? 0 : totalNanos / 1_000_000.0 / count;
		}

		public double maxMs() {
			return maxNanos / 1_000_000.0;
		}
	}

	private final ThreadLocal<long[]> started = ThreadLocal.withInitial(() -> new long[] {Long.MIN_VALUE});
	private long count;
	private long total;
	private long max;

	public void start() {
		started.get()[0] = System.nanoTime();
	}

	/** @return a duração medida, ou 0 se não houve start() nesta thread */
	public long stop() {
		long[] slot = started.get();
		if (slot[0] == Long.MIN_VALUE) {
			return 0;
		}
		long elapsed = System.nanoTime() - slot[0];
		slot[0] = Long.MIN_VALUE;
		add(elapsed);
		return elapsed;
	}

	public synchronized long count() {
		return count;
	}

	public synchronized long totalNanos() {
		return total;
	}

	public synchronized void add(long nanos) {
		count++;
		total += nanos;
		max = Math.max(max, nanos);
	}

	public synchronized void reset() {
		count = 0;
		total = 0;
		max = 0;
	}

	public synchronized Snapshot snapshot() {
		return new Snapshot(count, total, max);
	}
}
