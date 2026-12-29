package dev.fpslegacy.mixin;

import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Só mede o tempo de disco; a leitura e a gravação do jogo não são alteradas. */
@Mixin(RegionFileStorage.class)
public class RegionFileStorageMixin {
	@Inject(method = "read", at = @At("HEAD"))
	private void fpslegacy$readStart(CallbackInfoReturnable<?> cir) {
		Hooks.hit(Hooks.Hook.CHUNK_READ);
		Metrics.CHUNK_READ.start();
	}

	@Inject(method = "read", at = @At("RETURN"))
	private void fpslegacy$readStop(CallbackInfoReturnable<?> cir) {
		Metrics.CHUNK_READ.stop();
	}

	@Inject(method = "write", at = @At("HEAD"))
	private void fpslegacy$writeStart(CallbackInfo ci) {
		Hooks.hit(Hooks.Hook.CHUNK_WRITE);
		Metrics.CHUNK_WRITE.start();
	}

	@Inject(method = "write", at = @At("RETURN"))
	private void fpslegacy$writeStop(CallbackInfo ci) {
		Metrics.CHUNK_WRITE.stop();
	}
}
