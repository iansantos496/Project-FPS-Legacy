package dev.fpslegacy.particle;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.monitor.Metrics;

public final class ParticleLimiter {
	private static final ParticleBudget BUDGET = new ParticleBudget();
	private static final AdaptiveLimit ADAPTIVE = new AdaptiveLimit();

	private ParticleLimiter() {
	}

	public static void newTick() {
		BUDGET.newTick();
	}

	public static void onFrame(long frameNanos) {
		ADAPTIVE.onFrame(frameNanos);
	}

	public static boolean allow() {
		Tuning tuning = FpsLegacy.tuning();
		int limit = tuning.particlesPerTick();
		if (tuning.stabilizer()) {
			limit = ADAPTIVE.apply(limit);
		}
		if (BUDGET.allow(limit)) {
			return true;
		}
		Metrics.particlesDropped++;
		return false;
	}
}
