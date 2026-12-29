package dev.fpslegacy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.fpslegacy.culling.Culler;
import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	@ModifyReturnValue(method = "shouldRender", at = @At("RETURN"))
	private boolean fpslegacy$cull(boolean visible, @Local(argsOnly = true) Entity entity) {
		Hooks.hit(Hooks.Hook.ENTITY);
		if (visible && Culler.hideEntity(entity)) {
			Metrics.entitiesHidden++;
			return false;
		}
		return visible;
	}
}
