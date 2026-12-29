package dev.fpslegacy.optionalmixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.fpslegacy.render.RenderScale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@WrapMethod(method = "renderLevel")
	private void fpslegacy$renderScale(DeltaTracker delta, Operation<Void> original) {
		RenderScale.renderWorld(() -> original.call(delta));
	}
}
