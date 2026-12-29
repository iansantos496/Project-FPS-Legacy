package dev.fpslegacy.mixin;

import dev.fpslegacy.culling.Culler;
import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
	@Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
	private void fpslegacy$cull(BlockEntity block, float partialTick, ModelFeatureRenderer.CrumblingOverlay crumbling,
			CallbackInfoReturnable<BlockEntityRenderState> cir) {
		Hooks.hit(Hooks.Hook.BLOCK_ENTITY);
		// Um bloco sendo quebrado continua sendo desenhado.
		if (crumbling == null && Culler.hideBlockEntity(block)) {
			Metrics.blockEntitiesHidden++;
			cir.setReturnValue(null);
		}
	}
}
