package dev.fpslegacy.optionalmixin;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.animation.AnimationClock;
import dev.fpslegacy.diagnostics.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Animação na metade da velocidade: um tick sim, outro não avança nem redesenha a textura. */
@Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$AnimationState")
public class AnimationStateMixin {
	@Unique
	private boolean fpslegacy$skipped;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void fpslegacy$halfSpeed(CallbackInfo ci) {
		Hooks.hit(Hooks.Hook.ANIMATIONS);
		fpslegacy$skipped = FpsLegacy.tuning().slowAnimations() && AnimationClock.oddTick();
		if (fpslegacy$skipped) {
			ci.cancel();
		}
	}

	@Inject(method = "needsToDraw", at = @At("HEAD"), cancellable = true)
	private void fpslegacy$noRedraw(CallbackInfoReturnable<Boolean> cir) {
		if (fpslegacy$skipped) {
			cir.setReturnValue(false);
		}
	}
}
