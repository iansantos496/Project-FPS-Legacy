package dev.fpslegacy.test;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Profile;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.monitor.Monitor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Cena pesada que mede cada ajuste sozinho. Só roda com FPSL_MEDIR definido. */
public class HeavyTest implements FabricClientGameTest {
	private record Config(String name, Tuning tuning, int scale) {
	}

	private static final List<Config> CONFIGS = List.of(
			new Config("nada", new Tuning(false, false, false, 0, 0, false, false), 100),
			new Config("entidades", new Tuning(true, false, false, 0, 0, false, false), 100),
			new Config("blocos", new Tuning(false, true, false, 0, 0, false, false), 100),
			new Config("particulas", new Tuning(false, false, false, 150, 0, false, false), 100),
			new Config("animacoes", new Tuning(false, false, false, 0, 0, false, true), 100),
			new Config("tudo", new Tuning(true, true, true, 150, 0, true, true), 100),
			new Config("res75", new Tuning(false, false, false, 0, 0, false, false), 75),
			new Config("res50", new Tuning(false, false, false, 0, 0, false, false), 50));

	@Override
	public void runTest(ClientGameTestContext context) {
		String measure = System.getenv("FPSL_MEDIR");
		if (measure == null || measure.isEmpty()) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("execute at @p run tp @p ~ ~ ~ 0 10");
			String[] mobs = {"cow", "pig", "sheep"};
			int n = 0;
			for (int z = 8; z <= 18; z += 2) {
				for (int x = -9; x <= 9; x += 2) {
					server.runCommand("execute at @p run summon minecraft:" + mobs[n++ % 3]
							+ " ~" + x + " ~ ~" + z + " {NoAI:1b,Silent:1b}");
					server.runCommand("execute at @p run setblock ~" + (x + 1) + " ~ ~" + (z + 1)
							+ " minecraft:chest");
				}
			}
			server.runCommand("execute at @p run fill ~-14 ~-1 ~3 ~14 ~-1 ~4 minecraft:water");
			context.runOnClient(client -> {
				client.options.enableVsync().set(false);
				client.options.framerateLimit().set(260);
				FpsLegacy.config().setShowHud(false);
			});

			server.runCommand("execute at @p run fill ~-14 ~ ~6 ~14 ~7 ~6 minecraft:stone");
			context.waitTicks(40);
			context.takeScreenshot("pesada_parede");
			measure(context, server, "parede");

			server.runCommand("execute at @p run fill ~-14 ~ ~6 ~14 ~7 ~6 minecraft:air");
			context.waitTicks(40);
			context.takeScreenshot("pesada_aberta");
			measure(context, server, "aberta");
		}
	}

	private static void measure(ClientGameTestContext context, TestServerContext server, String scene) {
		for (int round = 0; round < 3; round++) {
			for (int i = 0; i < CONFIGS.size(); i++) {
				// Ida e volta, para mudanças ao longo do tempo não favorecerem um ajuste.
				Config config = CONFIGS.get(round % 2 == 0 ? i : CONFIGS.size() - 1 - i);
				context.runOnClient(client -> {
					FpsLegacy.config().setProfile(Profile.CUSTOM);
					FpsLegacy.config().setCustom(config.tuning());
					FpsLegacy.config().setRenderScale(config.scale());
					FpsLegacy.apply();
					Monitor.startBenchmark(8);
				});
				while (context.computeOnClient(client -> Monitor.busy())) {
					server.runCommand("execute at @p run particle minecraft:flame ~ ~2 ~5 3 1 1 0.02 1500 force");
					context.waitTicks(5);
				}
				sleep(500);
				log("MEDIDA;" + scene + ";" + config.name() + ";" + lastRow());
			}
		}
	}

	private static String lastRow() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("fpslegacy-benchmark.csv");
		try {
			List<String> lines = Files.readAllLines(file);
			return lines.get(lines.size() - 1);
		} catch (IOException | UncheckedIOException e) {
			throw new AssertionError("sem resultado", e);
		}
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
