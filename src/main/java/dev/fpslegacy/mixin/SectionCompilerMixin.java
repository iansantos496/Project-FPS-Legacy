package dev.fpslegacy.mixin;

import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Só mede. Roda nas threads de construção. */
@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
	@Inject(method = "compile", at = @At("HEAD"))
	private void fpslegacy$start(CallbackInfoReturnable<?> cir) {
		Hooks.hit(Hooks.Hook.CHUNK_BUILD);
		Metrics.CHUNK_BUILD.start();
	}

	@Inject(method = "compile", at = @At("RETURN"))
	private void fpslegacy$stop(CallbackInfoReturnable<?> cir) {
		Metrics.CHUNK_BUILD.stop();
	}
}
