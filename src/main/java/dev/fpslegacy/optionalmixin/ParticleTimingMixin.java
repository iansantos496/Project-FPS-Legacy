package dev.fpslegacy.optionalmixin;

import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só mede. */
@Mixin(ParticleEngine.class)
public class ParticleTimingMixin {
	@Inject(method = "extract", at = @At("HEAD"))
	private void fpslegacy$start(CallbackInfo ci) {
		Metrics.PARTICLE_EXTRACT.start();
	}

	@Inject(method = "extract", at = @At("RETURN"))
	private void fpslegacy$stop(CallbackInfo ci) {
		Metrics.PARTICLE_EXTRACT.stop();
	}
}
