package dev.fpslegacy.test;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Profile;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.monitor.Monitor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Mede cada opção gráfica do próprio Minecraft, num mundo normal. Só roda com FPSL_VANILLA definido. */
public class VanillaTest implements FabricClientGameTest {
	private record Config(String name, Consumer<Options> change) {
	}

	private static final List<Config> CONFIGS = List.of(
			new Config("padrao", o -> { }),
			new Config("distancia8", o -> o.renderDistance().set(8)),
			new Config("distancia6", o -> o.renderDistance().set(6)),
			new Config("simulacao5", o -> o.simulationDistance().set(5)),
			new Config("sem_nuvens", o -> o.cloudStatus().set(CloudStatus.OFF)),
			new Config("folhas_solidas", o -> o.cutoutLeaves().set(false)),
			new Config("sem_luz_suave", o -> o.ambientOcclusion().set(false)),
			new Config("sem_mistura_bioma", o -> o.biomeBlendRadius().set(0)),
			new Config("sem_sombras", o -> o.entityShadows().set(false)),
			new Config("entidades50", o -> o.entityDistanceScaling().set(0.5)));

	@Override
	public void runTest(ClientGameTestContext context) {
		String measure = System.getenv("FPSL_VANILLA");
		if (measure == null || measure.isEmpty()) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder()
				.setUseConsistentSettings(false)
				.adjustSettings(creator -> creator.setSeed("12345"))
				.create()) {
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamemode spectator @p");
			world.getServer().runCommand("execute at @p run tp @p ~ ~25 ~ 0 20");
			context.runOnClient(client -> {
				client.options.enableVsync().set(false);
				client.options.framerateLimit().set(260);
				FpsLegacy.config().setShowHud(false);
				FpsLegacy.config().setProfile(Profile.CUSTOM);
				FpsLegacy.config().setCustom(new Tuning(false, false, false, 0, 0, false, false));
				FpsLegacy.config().setRenderScale(100);
				FpsLegacy.apply();
			});
			for (int round = 0; round < 3; round++) {
				for (int i = 0; i < CONFIGS.size(); i++) {
					Config config = CONFIGS.get(round % 2 == 0 ? i : CONFIGS.size() - 1 - i);
					context.runOnClient(client -> {
						reset(client.options);
						config.change().accept(client.options);
						client.levelRenderer.allChanged();
					});
					context.waitTicks(40);
					world.getClientWorld().waitForChunksRender(true, 3600);
					context.waitTicks(100);
					if (round == 0) {
						context.takeScreenshot("vanilla_" + config.name());
					}
					context.runOnClient(client -> Monitor.startBenchmark(8));
					while (context.computeOnClient(client -> Monitor.busy())) {
						context.waitTicks(5);
					}
					sleep(500);
					FpsLegacy.LOGGER.info("[teste] VANILLA;{};{}", config.name(), lastRow());
				}
			}
		}
	}

	private static void reset(Options o) {
		o.renderDistance().set(12);
		o.simulationDistance().set(12);
		o.cloudStatus().set(CloudStatus.FANCY);
		o.cutoutLeaves().set(true);
		o.ambientOcclusion().set(true);
		o.biomeBlendRadius().set(2);
		o.entityShadows().set(true);
		o.entityDistanceScaling().set(1.0);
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

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
