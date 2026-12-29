package dev.fpslegacy.render;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.FpsLegacyConfig;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;

/** O controle deslizante de resolução mostrado em Opções &gt; Vídeo. */
public final class ResolutionOption {
	private ResolutionOption() {
	}

	public static OptionInstance<Integer> create() {
		return new OptionInstance<>("Resolução do mundo",
				OptionInstance.cachedConstantTooltip(Component.literal(
						"FPS Legacy: desenha o mundo em resolução menor e amplia. Fica borrado, mas o HUD e os"
								+ " menus continuam nítidos. 100% é o normal.")),
				(caption, value) -> Component.literal("Resolução do mundo: " + value + "%"
						+ (value == 100 ? " (normal)" : "")),
				new OptionInstance.IntRange(FpsLegacyConfig.MIN_RENDER_SCALE, 100),
				FpsLegacy.config().renderScale(),
				FpsLegacy::setRenderScale);
	}

	public static OptionInstance<Boolean> createAuto() {
		return OptionInstance.createBoolean("Resolução automática",
				OptionInstance.cachedConstantTooltip(Component.literal(
						"FPS Legacy: baixa a resolução do mundo quando o FPS fica abaixo da meta e volta quando"
								+ " sobra. Leva alguns segundos para reagir. O controle de cima vira o máximo.")),
				FpsLegacy.config().autoResolution(),
				FpsLegacy::setAutoResolution);
	}

	public static OptionInstance<Integer> createTarget() {
		return new OptionInstance<>("Meta de FPS",
				OptionInstance.cachedConstantTooltip(Component.literal(
						"FPS Legacy: FPS que a resolução automática tenta manter.")),
				(caption, value) -> Component.literal("Meta de FPS: " + value),
				new OptionInstance.IntRange(20, 60),
				Math.max(20, Math.min(60, FpsLegacy.config().autoTargetFps())),
				FpsLegacy::setAutoTargetFps);
	}
}
