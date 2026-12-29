package dev.fpslegacy.monitor;

/** Sequência de execuções: cada uma aquece e depois mede. Não conhece o jogo. */
public final class BenchmarkSession {
	public enum Event { NONE, MEASURE_STARTED, RUN_FINISHED }

	static final long WARMUP_NANOS = 5_000_000_000L;

	private final boolean[] arms;
	private final long measureNanos;
	private final FrameStats stats;
	private int index;
	private boolean waitingFirstFrame = true;
	private boolean measuring;
	private long phaseStart;
	private FrameStats.Summary lastResult;

	/** @param arms uma entrada por execução: true = com as otimizações */
	public BenchmarkSession(boolean[] arms, int seconds) {
		this.arms = arms.clone();
		this.measureNanos = seconds * 1_000_000_000L;
		this.stats = new FrameStats(Math.max(1000, seconds * 250));
	}

	public Event onFrame(long now, long frameNanos) {
		if (finished()) {
			return Event.NONE;
		}
		if (waitingFirstFrame) {
			waitingFirstFrame = false;
			phaseStart = now;
		} else if (!measuring) {
			if (now - phaseStart >= WARMUP_NANOS) {
				measuring = true;
				phaseStart = now;
				stats.clear();
				return Event.MEASURE_STARTED;
			}
		} else {
			stats.add(frameNanos);
			if (now - phaseStart >= measureNanos) {
				lastResult = stats.summarize();
				measuring = false;
				phaseStart = now;
				index++;
				return Event.RUN_FINISHED;
			}
		}
		return Event.NONE;
	}

	public boolean finished() {
		return index >= arms.length;
	}

	public boolean measuring() {
		return measuring;
	}

	public int runs() {
		return arms.length;
	}

	/** Execuções já concluídas. */
	public int completed() {
		return index;
	}

	public boolean currentArm() {
		return arms[Math.min(index, arms.length - 1)];
	}

	public boolean lastArm() {
		return arms[index - 1];
	}

	public FrameStats.Summary lastResult() {
		return lastResult;
	}
}
