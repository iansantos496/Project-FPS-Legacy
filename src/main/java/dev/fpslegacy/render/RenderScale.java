package dev.fpslegacy.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.optionalmixin.MinecraftAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;

import java.util.OptionalInt;

/**
 * Desenha o mundo numa tela menor e amplia o resultado. O HUD e os menus vêm depois,
 * já na tela normal, e continuam nítidos. Só a thread de renderização usa esta classe.
 */
public final class RenderScale {
	private static RenderTarget small;
	private static boolean failed;

	private RenderScale() {
	}

	public static void renderWorld(Runnable world) {
		int percent = FpsLegacy.renderScale();
		Minecraft client = Minecraft.getInstance();
		// Com shaders (Iris) as telas são dele; não mexer.
		if (percent >= 100 || failed || FabricLoader.getInstance().isModLoaded("iris")
				|| !((Object) client instanceof MinecraftAccessor access)) {
			world.run();
			return;
		}
		RenderTarget full = client.getMainRenderTarget();
		try {
			prepare(scaled(full.width, percent), scaled(full.height, percent));
		} catch (RuntimeException e) {
			fail(e);
			world.run();
			return;
		}
		Hooks.hit(Hooks.Hook.RESOLUTION);
		access.fpslegacy$setMainRenderTarget(small);
		try {
			world.run();
		} finally {
			access.fpslegacy$setMainRenderTarget(full);
		}
		try {
			enlarge(small, full);
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	public static int scaled(int size, int percent) {
		return Math.max(1, size * percent / 100);
	}

	private static void prepare(int width, int height) {
		if (small == null) {
			small = new TextureTarget("FPS Legacy", width, height, true);
		} else if (small.width != width || small.height != height) {
			small.resize(width, height);
		}
	}

	private static void enlarge(RenderTarget from, RenderTarget to) {
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
				.createRenderPass(() -> "FPS Legacy: ampliar", to.getColorTextureView(), OptionalInt.empty())) {
			pass.setPipeline(RenderPipelines.TRACY_BLIT);
			RenderSystem.bindDefaultUniforms(pass);
			pass.bindTexture("InSampler", from.getColorTextureView(),
					RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			pass.draw(0, 3);
		}
	}

	/** Um erro desliga a resolução menor até reiniciar, para o jogo continuar jogável. */
	private static void fail(RuntimeException e) {
		failed = true;
		FpsLegacy.LOGGER.error("Resolução menor desligada por causa de um erro", e);
	}
}
