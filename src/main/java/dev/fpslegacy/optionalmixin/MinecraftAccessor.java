package dev.fpslegacy.optionalmixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Permite trocar a tela principal enquanto o mundo é desenhado. */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Mutable
	@Accessor("mainRenderTarget")
	void fpslegacy$setMainRenderTarget(RenderTarget target);
}
