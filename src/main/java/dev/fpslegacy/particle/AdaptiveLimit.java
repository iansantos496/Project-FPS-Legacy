package dev.fpslegacy.particle;

/**
 * Estabilizador: quando o último segundo fica bem pior que o ritmo recente, reduz o limite de
 * partículas; quando normaliza, devolve aos poucos. Reage a picos, não a um PC que é sempre lento.
 */
public final class AdaptiveLimit {
	private static final double MIN_FACTOR = 0.2;

	private long windowNanos;
	private int windowFrames;
	private double baselineNanos;
	private double factor = 1;

	public void onFrame(long frameNanos) {
		windowNanos += frameNanos;
		windowFrames++;
		if (windowNanos < 1_000_000_000L) {
			return;
		}
		double average = (double) windowNanos / windowFrames;
		windowNanos = 0;
		windowFrames = 0;
		if (baselineNanos == 0) {
			baselineNanos = average;
		}
		if (average > baselineNanos * 1.3) {
			factor = Math.max(MIN_FACTOR, factor * 0.7);
		} else {
			factor = Math.min(1, factor + 0.1);
		}
		baselineNanos += (Math.min(average, baselineNanos * 1.3) - baselineNanos) * 0.05;
	}

	/** @param max limite do perfil; 0 = sem limite */
	public int apply(int max) {
		return max <= 0 ? 0 : Math.max(1, (int) Math.round(max * factor));
	}
}
