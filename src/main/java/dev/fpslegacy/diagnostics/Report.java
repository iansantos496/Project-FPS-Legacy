package dev.fpslegacy.diagnostics;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.monitor.CpuUsage;
import dev.fpslegacy.monitor.Monitor;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Junta num arquivo de texto tudo o que ajuda a entender um teste. */
public final class Report {
	private Report() {
	}

	/** Mede o processador por 5 s e grava o relatório. A resposta chega por {@code done}. */
	public static void write(Consumer<String> done, Consumer<Runnable> gameThread) {
		CpuUsage.Sample start = CpuUsage.sample();
		CompletableFuture.runAsync(() -> {
		}, CompletableFuture.delayedExecutor(5, java.util.concurrent.TimeUnit.SECONDS))
				.thenRun(() -> gameThread.accept(() -> done.accept(save(start))));
	}

	private static String save(CpuUsage.Sample start) {
		List<String> lines = new ArrayList<>();
		lines.add("Project FPS Legacy - relatório de " + LocalDateTime.now().withNano(0));
		lines.add("Java " + System.getProperty("java.version") + " | " + System.getProperty("os.name")
				+ " | threads " + Monitor.cores() + " | memória máxima "
				+ Runtime.getRuntime().maxMemory() / 1048576 + " MB");
		lines.add("Placa: " + GraphicsInfo.renderer());
		lines.add("Perfil " + FpsLegacy.config().profile() + ": " + FpsLegacy.tuning()
				+ " | resolução " + FpsLegacy.renderScale() + "%");
		for (Hooks.Hook hook : Hooks.Hook.values()) {
			lines.add((Hooks.seen(hook) ? "  [ok] " : "  [não chamado] ") + hook.label());
		}
		lines.addAll(Monitor.summary(CpuUsage.between(start, CpuUsage.sample(), Monitor.cores())));
		lines.add("Mods: " + String.join(", ", FabricLoader.getInstance().getAllMods().stream()
				.map(mod -> mod.getMetadata().getId() + " " + mod.getMetadata().getVersion().getFriendlyString())
				.filter(text -> !text.startsWith("fabric-"))
				.sorted()
				.toList()));
		Path file = FabricLoader.getInstance().getConfigDir().resolve("fpslegacy-relatorio.txt");
		try {
			Files.write(file, lines, StandardCharsets.UTF_8);
			return "Relatório salvo em config/fpslegacy-relatorio.txt";
		} catch (IOException e) {
			FpsLegacy.LOGGER.warn("Não foi possível gravar {}", file, e);
			return "Não consegui gravar o relatório; veja o latest.log.";
		}
	}
}
