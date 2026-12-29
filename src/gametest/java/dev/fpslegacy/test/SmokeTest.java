package dev.fpslegacy.test;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Profile;
import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.monitor.Metrics;
import dev.fpslegacy.monitor.Monitor;
import dev.fpslegacy.render.AutoResolution;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Abre um mundo, monta uma cena e confere se cada parte do mod foi alcançada. */
public class SmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> problems = new ArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			var server = world.getServer();
			for (String command : new String[] {
					"execute at @p run tp @p ~ ~ ~ 0 10",
					// Parede entre o jogador e um porco e um baú escondidos.
					"execute at @p run fill ~-3 ~ ~5 ~3 ~4 ~5 minecraft:stone",
					"execute at @p run summon minecraft:pig ~ ~ ~8 {NoAI:1b}",
					"execute at @p run setblock ~1 ~ ~8 minecraft:chest",
					// À vista.
					"execute at @p run summon minecraft:cow ~2 ~ ~3 {NoAI:1b}",
					"execute at @p run setblock ~-2 ~ ~3 minecraft:chest",
					"execute at @p run setblock ~ ~-1 ~3 minecraft:water" }) {
				server.runCommand(command);
			}
			context.runOnClient(client -> {
				FpsLegacy.config().setProfile(Profile.PERFORMANCE);
				FpsLegacy.config().setShowHud(true);
				FpsLegacy.apply();
			});
			context.waitTicks(40);
			server.runCommand("execute at @p run particle minecraft:flame ~ ~1 ~3 1 1 1 0.05 2000 force");
			context.waitTicks(40);
			context.takeScreenshot("normal");

			long[] hidden = context.computeOnClient(client -> new long[] {
					Metrics.entitiesHidden, Metrics.blockEntitiesHidden, Metrics.particlesDropped });
			log("ocultas entidades=" + hidden[0] + " blocos=" + hidden[1] + " particulas cortadas=" + hidden[2]);
			if (hidden[0] == 0) {
				problems.add("nenhuma entidade ocultada");
			}
			if (hidden[1] == 0) {
				problems.add("nenhum bau ocultado");
			}

			context.runOnClient(client -> client.player.connection.sendCommand("fpslegacy resolucao 50"));
			context.waitTicks(40);
			context.takeScreenshot("resolucao50");

			checkVideoSettings(context, problems);
			context.runOnClient(client -> client.player.connection.sendCommand("fpslegacy resolucao 50"));
			context.runOnClient(client -> client.player.connection.sendCommand("fpslegacy comparar 10"));
			context.waitTicks(5);
			context.waitFor(client -> !Monitor.busy(), ClientGameTestContext.NO_TIMEOUT);

			context.runOnClient(client -> client.player.connection.sendCommand("fpslegacy relatorio"));
			context.waitTicks(20);
			sleep(7000);
			context.waitTicks(40);
			context.takeScreenshot("fim");
			context.runOnClient(client -> client.player.connection.sendCommand("fpslegacy resolucao 100"));
			checkAutoResolution(context);
		}
		for (Hooks.Hook hook : Hooks.Hook.values()) {
			log("gancho " + hook + " " + (Hooks.seen(hook) ? "ok" : "NAO CHAMADO"));
			if (!Hooks.seen(hook)) {
				problems.add("gancho nao chamado: " + hook);
			}
		}
		Path config = FabricLoader.getInstance().getConfigDir();
		for (String name : new String[] { "fpslegacy-relatorio.txt", "fpslegacy-benchmark.csv" }) {
			try {
				Files.readAllLines(config.resolve(name)).forEach(line -> log(name + ": " + line));
			} catch (IOException | UncheckedIOException e) {
				problems.add("arquivo ausente: " + name);
			}
		}
		if (!problems.isEmpty()) {
			throw new AssertionError(String.join("; ", problems));
		}
		log("TUDO CERTO");
	}

	/** Abre Opções > Vídeo e clica nas duas pontas do controle, como um jogador. */
	private static void checkVideoSettings(ClientGameTestContext context, List<String> problems) {
		context.setScreen(() -> {
			Minecraft client = Minecraft.getInstance();
			return new VideoSettingsScreen(null, client, client.options);
		});
		context.waitTicks(5);
		context.takeScreenshot("opcoes");
		for (double side : new double[] {0.01, 0.99}) {
			double[] point = context.computeOnClient(client -> {
				AbstractWidget slider = find(client.screen);
				if (slider == null) {
					return null;
				}
				double scale = client.getWindow().getGuiScale();
				return new double[] {(slider.getX() + slider.getWidth() * side) * scale,
						(slider.getY() + slider.getHeight() / 2.0) * scale};
			});
			if (point == null) {
				problems.add("controle de resolucao nao apareceu nas opcoes");
				break;
			}
			context.getInput().setCursorPos(point[0], point[1]);
			context.waitTick();
			context.getInput().pressMouse(0);
			context.waitTicks(20);
			int value = FpsLegacy.config().renderScale();
			log("opcoes: clique em " + side + " deixou a resolucao em " + value);
			if (value != (side < 0.5 ? 25 : 100)) {
				problems.add("clique no controle deixou " + value);
			}
			if (side < 0.5) {
				context.takeScreenshot("opcoes25");
			}
		}
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	/** Meta impossível: desce até 50% ou desfaz por não ganhar FPS. Meta fácil: tem que voltar a 100%. */
	private static void checkAutoResolution(ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.enableVsync().set(false);
			client.options.framerateLimit().set(260);
			FpsLegacy.setAutoTargetFps(240);
			FpsLegacy.setAutoResolution(true);
		});
		context.waitFor(client -> FpsLegacy.renderScale() == 50 || AutoResolution.reverts() > 0, 1200);
		context.takeScreenshot("automatica50");
		log("automatica: meta 240 deu " + FpsLegacy.renderScale() + "%, desfeitas=" + AutoResolution.reverts());
		context.runOnClient(client -> FpsLegacy.setAutoTargetFps(10));
		context.waitFor(client -> FpsLegacy.renderScale() == 100, 2400);
		log("automatica: meta 10 voltou a 100%");
		context.runOnClient(client -> {
			FpsLegacy.setAutoResolution(false);
			FpsLegacy.setAutoTargetFps(30);
		});
	}

	private static AbstractWidget find(GuiEventListener node) {
		if (node instanceof AbstractWidget widget && widget.getMessage().getString().startsWith("Resolução do mundo")) {
			return widget;
		}
		if (node instanceof ContainerEventHandler container) {
			for (GuiEventListener child : container.children()) {
				AbstractWidget found = find(child);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static void log(String text) {
		FpsLegacy.LOGGER.info("[teste] {}", text);
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
