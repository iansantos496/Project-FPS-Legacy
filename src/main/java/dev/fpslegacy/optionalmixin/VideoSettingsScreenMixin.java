package dev.fpslegacy.optionalmixin;

import dev.fpslegacy.render.ResolutionOption;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Põe a resolução no topo de Opções &gt; Vídeo. */
@Mixin(VideoSettingsScreen.class)
public class VideoSettingsScreenMixin {
	@Inject(method = "addOptions", at = @At("HEAD"))
	private void fpslegacy$addResolution(CallbackInfo ci) {
		if ((Object) this instanceof OptionsSubScreenAccessor screen) {
			OptionsList list = screen.fpslegacy$list();
			if (list != null) {
				list.addBig(ResolutionOption.create());
				list.addSmall(ResolutionOption.createAuto(), ResolutionOption.createTarget());
			}
		}
	}
}
