package dev.fpslegacy.optionalmixin;

import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só mede quanto o jogo gasta preparando entidades e block entities em cada quadro. */
@Mixin(LevelRenderer.class)
public class LevelRendererTimingMixin {
	@Inject(method = "extractVisibleEntities", at = @At("HEAD"))
	private void fpslegacy$entitiesStart(CallbackInfo ci) {
		Hooks.hit(Hooks.Hook.TIMINGS);
		Metrics.ENTITY_EXTRACT.start();
	}

	@Inject(method = "extractVisibleEntities", at = @At("RETURN"))
	private void fpslegacy$entitiesStop(CallbackInfo ci) {
		Metrics.ENTITY_EXTRACT.stop();
	}

	@Inject(method = "extractVisibleBlockEntities", at = @At("HEAD"))
	private void fpslegacy$blocksStart(CallbackInfo ci) {
		Metrics.BLOCK_ENTITY_EXTRACT.start();
	}

	@Inject(method = "extractVisibleBlockEntities", at = @At("RETURN"))
	private void fpslegacy$blocksStop(CallbackInfo ci) {
		Metrics.BLOCK_ENTITY_EXTRACT.stop();
	}
}
