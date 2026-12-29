package dev.fpslegacy;

import dev.fpslegacy.render.AutoResolution;
import dev.fpslegacy.animation.AnimationClock;
import dev.fpslegacy.command.Commands;
import dev.fpslegacy.culling.Culler;
import dev.fpslegacy.diagnostics.GraphicsInfo;
import dev.fpslegacy.monitor.Metrics;
import dev.fpslegacy.monitor.Monitor;
import dev.fpslegacy.particle.ParticleLimiter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

public final class FpsLegacyClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FpsLegacy.LOGGER.info("Perfil {}: {}", FpsLegacy.config().profile(), FpsLegacy.tuning());

		ClientLifecycleEvents.CLIENT_STARTED.register(client -> logEnvironment());

		WorldRenderEvents.END_MAIN.register(context -> {
			Monitor.onFrame();
			AutoResolution.onFrame();
			Culler.newFrame();
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ParticleLimiter.newTick();
			AnimationClock.tick();
		});

		ServerTickEvents.START_SERVER_TICK.register(server -> Metrics.SERVER_TICK.start());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (Metrics.SERVER_TICK.stop() > 50_000_000L) {
				Metrics.SLOW_SERVER_TICKS.increment();
			}
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("fpslegacy", "monitor"),
				(graphics, delta) -> Monitor.render(graphics));

		ClientCommandRegistrationCallback.EVENT.register(
				(dispatcher, registryAccess) -> Commands.register(dispatcher));
	}

	private static void logEnvironment() {
		Runtime runtime = Runtime.getRuntime();
		FpsLegacy.LOGGER.info("Java {} | {} threads | memória máxima {} MB",
				System.getProperty("java.version"),
				runtime.availableProcessors(),
				runtime.maxMemory() / (1024 * 1024));

		String renderer = GL11.glGetString(GL11.GL_RENDERER);
		FpsLegacy.LOGGER.info("OpenGL: fabricante={} | placa={} | versão={} | GLSL={}",
				GL11.glGetString(GL11.GL_VENDOR),
				renderer,
				GL11.glGetString(GL11.GL_VERSION),
				GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION));

		GraphicsInfo.setRenderer(renderer + " | OpenGL " + GL11.glGetString(GL11.GL_VERSION));
		if (GraphicsInfo.isSoftwareRenderer(renderer)) {
			FpsLegacy.LOGGER.warn("Renderização por software detectada: a CPU está desenhando os gráficos.");
		}
	}
}
