package dev.fpslegacy.mixin;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.diagnostics.Hooks;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Cada construtor de chunk ativo usa um buffer deste conjunto, então menos buffers = menos disputa de CPU. */
@Mixin(RenderBuffers.class)
public class RenderBuffersMixin {
	@ModifyArg(method = "<init>", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/SectionBufferBuilderPool;allocate(I)Lnet/minecraft/client/renderer/SectionBufferBuilderPool;"))
	private int fpslegacy$limitBuilders(int requested) {
		int limit = FpsLegacy.tuning().chunkBuilders();
		if (limit <= 0 || FabricLoader.getInstance().isModLoaded("sodium")) {
			return requested;
		}
		Hooks.hit(Hooks.Hook.CHUNK_BUILDERS);
		int used = Math.min(requested, limit);
		FpsLegacy.LOGGER.info("Construtores de chunk simultâneos: {} (o jogo pediu {})", used, requested);
		return used;
	}
}
