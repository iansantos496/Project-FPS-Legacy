package dev.fpslegacy.render;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.monitor.Monitor;
import net.minecraft.client.Minecraft;

/** Liga o {@link AutoScale} ao jogo. Só a thread de renderização usa esta classe. */
public final class AutoResolution {
	private static final AutoScale SCALE = new AutoScale();
	private static long lastFrame;
	private static boolean changed;

	private AutoResolution() {
	}

	public static int percent() {
		return SCALE.percent();
	}

	public static void reset() {
		SCALE.reset();
		changed = false;
	}

	public static void onFrame() {
		long now = System.nanoTime();
		long previous = lastFrame;
		lastFrame = now;
		Minecraft client = Minecraft.getInstance();
		if (!FpsLegacy.config().autoResolution()) {
			return;
		}
		if (client.level == null) {
			reset();
			return;
		}
		int cap = client.getFramerateLimitTracker().getFramerateLimit();
		int target = FpsLegacy.config().autoTargetFps();
		// Com menu aberto, durante uma medição ou com o jogo limitado abaixo da meta, não mexe.
		if (previous == 0 || client.screen != null || Monitor.busy() || cap < target) {
			SCALE.discard();
			changed = false;
			return;
		}
		if (changed) {
			changed = false;
			FpsLegacy.LOGGER.info("Resolução automática: primeiro quadro depois da troca levou {} ms",
					(now - previous) / 1_000_000);
		}
		int before = SCALE.percent();
		if (SCALE.onFrame(now - previous, target, cap)) {
			changed = true;
			FpsLegacy.LOGGER.info("Resolução automática: degrau {}% -> {}% ({} FPS)",
					before, SCALE.percent(), Math.round(SCALE.lastFps()));
		}
	}
}
