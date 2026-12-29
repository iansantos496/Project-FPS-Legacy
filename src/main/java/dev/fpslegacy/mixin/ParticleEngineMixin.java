package dev.fpslegacy.mixin;

import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.particle.ParticleLimiter;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {
	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void fpslegacy$limit(CallbackInfo ci) {
		Hooks.hit(Hooks.Hook.PARTICLE);
		if (!ParticleLimiter.allow()) {
			ci.cancel();
		}
	}
}
