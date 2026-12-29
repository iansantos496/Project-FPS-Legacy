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
}
