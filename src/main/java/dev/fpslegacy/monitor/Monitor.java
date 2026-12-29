package dev.fpslegacy.monitor;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.particle.ParticleLimiter;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Mede os quadros, desenha o painel e executa as medições. Tudo na thread de renderização. */
public final class Monitor {
	private static final long SECOND = 1_000_000_000L;
	/** Três execuções de cada lado, alternadas para compensar mudanças ao longo do tempo. */
	private static final boolean[] COMPARISON_ORDER = {false, true, true, false, false, true};

	private static final FrameStats RECENT = new FrameStats(600);
	private static final StutterAnalyzer STUTTERS = new StutterAnalyzer();
	private static long lastFrame;
	private static long ignoreStuttersUntil;
	// Valores vistos no quadro anterior, para saber o que aconteceu durante este.
	private static long seenGc;
	private static long seenSlowTicks;
	private static long seenIo;
	private static long seenChunks;

	private static long lastHudUpdate;
	private static int hudFrames;
	private static long hudEntities;
	private static long hudBlocks;
	private static long hudParticles;
	private static long hudCulling;
	private static String[] hudLines = new String[0];
	private static CpuUsage.Sample hudCpu;
	private static String cpuLine = "CPU: medindo...";
	private static CpuUsage.Sample runCpu;
	private static List<String> lastComparison = List.of();

	private static BenchmarkSession session;
	private static boolean comparing;
	private static int sessionSeconds;
	private static long gcAtRunStart;
	private static final List<FrameStats.Summary> WITHOUT = new ArrayList<>();
	private static final List<FrameStats.Summary> WITH = new ArrayList<>();

	private Monitor() {
	}

	public static void onFrame() {
		long now = System.nanoTime();
		long previous = lastFrame;
		lastFrame = now;

		long gc = GcClock.millis();
		long slowTicks = Metrics.SLOW_SERVER_TICKS.sum();
		long io = Metrics.CHUNK_READ.totalNanos() + Metrics.CHUNK_WRITE.totalNanos();
		long chunks = Metrics.CHUNK_BUILD.count();
		long newGc = Math.max(0, gc - seenGc);
		long newSlowTicks = Math.max(0, slowTicks - seenSlowTicks);
		long newIo = Math.max(0, io - seenIo);
		long newChunks = Math.max(0, chunks - seenChunks);
		seenGc = gc;
		seenSlowTicks = slowTicks;
		seenIo = io;
		seenChunks = chunks;

		// Intervalos enormes são pausas ou troca de mundo, não quadros.
		if (previous == 0 || now - previous > 5 * SECOND) {
			ignoreStuttersUntil = now + 10 * SECOND;
			if (session != null) {
				stop("Medição interrompida: o jogo ficou parado ou você saiu do mundo.");
			}
			return;
		}
		long frame = now - previous;
		RECENT.add(frame);
		hudFrames++;
		ParticleLimiter.onFrame(frame);
		if (now - ignoreStuttersUntil >= 0) {
			STUTTERS.add(frame, newGc, newSlowTicks, newIo, newChunks);
		}
		if (session != null) {
			// Sem isto o jogo limita a 30 FPS depois de 1 minuto parado e estraga a medição.
			Minecraft.getInstance().getFramerateLimitTracker().onInputReceived();
			advance(now, frame);
		}
	}

	public static String startBenchmark(int seconds) {
		if (session != null) {
			return "Já existe uma medição em andamento. Use /fpslegacy parar.";
		}
		comparing = false;
		sessionSeconds = seconds;
		session = new BenchmarkSession(new boolean[] {true}, seconds);
		return "Benchmark de " + seconds + " s começa em 5 s." + capWarning();
	}

	public static String startComparison(int seconds) {
		if (session != null) {
			return "Já existe uma medição em andamento. Use /fpslegacy parar.";
		}
		if (!FpsLegacy.config().tuning().changesAnythingLive() && FpsLegacy.config().renderScale() >= 100) {
			return "O perfil atual não liga nada que dê para comparar. Troque o perfil antes.";
		}
		comparing = true;
		sessionSeconds = seconds;
		WITHOUT.clear();
		WITH.clear();
		session = new BenchmarkSession(COMPARISON_ORDER, seconds);
		applySide();
		return "Comparação de 6 execuções, cerca de " + (6 * (seconds + 5) + 59) / 60
				+ " min. Fique parado, olhando para o mesmo lugar. O limite de construtores de chunk não entra nela." + capWarning();
	}

	private static String capWarning() {
		var options = Minecraft.getInstance().options;
		return options.enableVsync().get() || options.framerateLimit().get() < 260
				? " Atenção: desligue o VSync e ponha o FPS máximo em Ilimitado, senão o resultado fica preso no teto."
				: "";
	}

	/** Cancela a medição em andamento e volta aos ajustes do perfil. */
	public static void stop(String message) {
		if (session == null) {
			return;
		}
		session = null;
		FpsLegacy.override(null);
		say(message);
	}

	public static boolean busy() {
		return session != null;
	}

	public static List<String> stutterReport() {
		return STUTTERS.report();
	}

	public static void resetStutters() {
		STUTTERS.reset();
	}

	private static void applySide() {
		if (comparing) {
			FpsLegacy.override(session.currentArm() ? null : Tuning.OFF);
		}
	}

	private static void advance(long now, long frame) {
		switch (session.onFrame(now, frame)) {
			case MEASURE_STARTED -> {
				Metrics.reset();
				gcAtRunStart = GcClock.millis();
				runCpu = CpuUsage.sample();
			}
			case RUN_FINISHED -> finishRun();
			case NONE -> {
			}
		}
	}

	private static void finishRun() {
		boolean withMod = session.lastArm();
		FrameStats.Summary f = session.lastResult();
		String side = !comparing ? "atual" : withMod ? "com" : "sem";
		CpuUsage.Usage cpu = CpuUsage.between(runCpu, CpuUsage.sample(), cores());
		save(new BenchmarkReport.Data(
				LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
				FpsLegacy.config().profile().name(),
				side,
				FpsLegacy.tuning() + " resolucao=" + FpsLegacy.renderScale(),
				sessionSeconds,
				f,
				usedMemoryMb(),
				GcClock.millis() - gcAtRunStart,
				Metrics.SERVER_TICK.snapshot(),
				Metrics.CHUNK_BUILD.snapshot(),
				Metrics.CHUNK_READ.snapshot(),
				Metrics.CHUNK_WRITE.snapshot(),
				Metrics.entitiesHidden,
				Metrics.blockEntitiesHidden,
				Metrics.particlesDropped,
				Metrics.ENTITY_EXTRACT.totalNanos(),
				Metrics.BLOCK_ENTITY_EXTRACT.totalNanos(),
				Metrics.PARTICLE_EXTRACT.totalNanos(),
				Metrics.CULLING.totalNanos(),
				cpu));
		if (comparing) {
			(withMod ? WITH : WITHOUT).add(f);
		}
		say(String.format("%s: %.1f FPS médio, 1%% baixo %.1f, p95 %.1f ms",
				comparing ? "Execução " + session.completed() + "/" + session.runs() + " (" + side + " otimizações)"
						: "Benchmark",
				f.averageFps(), f.low1Fps(), f.p95Ms()));
		if (cpu != null) {
			say(cpu.line());
		}
		if (session.finished()) {
			if (comparing) {
				lastComparison = Comparison.report(WITHOUT, WITH);
				lastComparison.forEach(Monitor::say);
			}
			session = null;
			FpsLegacy.override(null);
		} else {
			applySide();
		}
	}

	private static void save(BenchmarkReport.Data data) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("fpslegacy-benchmark.csv");
		CompletableFuture.runAsync(() -> {
			try {
				BenchmarkReport.append(file, data);
			} catch (IOException e) {
				FpsLegacy.LOGGER.warn("Não foi possível gravar {}", file, e);
			}
		});
	}

	private static void say(String text) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			client.player.displayClientMessage(Component.literal(text), false);
		}
		FpsLegacy.LOGGER.info(text);
	}

	public static void render(GuiGraphics graphics) {
		if (!FpsLegacy.config().showHud()) {
			return;
		}
		long now = System.nanoTime();
		if (hudLines.length == 0 || now - lastHudUpdate > SECOND / 2) {
			lastHudUpdate = now;
			hudLines = buildHud();
		}
		int y = 4;
		for (String line : hudLines) {
			graphics.drawString(Minecraft.getInstance().font, line, 4, y, 0xFFFFFFFF);
			y += 10;
		}
	}

	private static String[] buildHud() {
		FrameStats.Summary f = RECENT.summarize();
		long entities = Metrics.ENTITY_EXTRACT.totalNanos();
		long blocks = Metrics.BLOCK_ENTITY_EXTRACT.totalNanos();
		long particles = Metrics.PARTICLE_EXTRACT.totalNanos();
		long culling = Metrics.CULLING.totalNanos();
		double frames = Math.max(1, hudFrames);
		String parts = String.format("Entidades %.1f | blocos %.1f | partículas %.1f | visibilidade %.2f ms",
				perFrame(entities, hudEntities, frames), perFrame(blocks, hudBlocks, frames),
				perFrame(particles, hudParticles, frames), perFrame(culling, hudCulling, frames));
		hudEntities = entities;
		hudBlocks = blocks;
		hudParticles = particles;
		hudCulling = culling;
		hudFrames = 0;

		CpuUsage.Sample sample = CpuUsage.sample();
		CpuUsage.Usage usage = CpuUsage.between(hudCpu, sample, cores());
		// Atualiza a cada 2 s: em intervalos curtos a medição do Windows oscila muito.
		if (hudCpu == null || sample == null || sample.nanos() - hudCpu.nanos() >= 2 * SECOND) {
			if (usage != null) {
				cpuLine = usage.line();
			} else if (sample == null) {
				cpuLine = "CPU: medição indisponível";
			}
			hudCpu = sample;
		}

		String state = session == null ? "" : (session.measuring() ? " | medindo " : " | aquecendo ")
				+ (session.completed() + 1) + "/" + session.runs();
		return new String[] {
				String.format("FPS %.0f | 1%% baixo %.0f", f.averageFps(), f.low1Fps()),
				String.format("Quadro %.1f ms | p95 %.1f | máx %.0f", f.averageMs(), f.p95Ms(), f.maxMs()),
				String.format("Memória %d MB | chunk %.1f ms | tick %.1f ms | travadas %d", usedMemoryMb(),
						Metrics.CHUNK_BUILD.snapshot().averageMs(), Metrics.SERVER_TICK.snapshot().averageMs(),
						STUTTERS.stutters()),
				parts,
				cpuLine.split(" \\| outros ", 2)[0],
				cpuLine.contains(" | outros ") ? "outros " + cpuLine.split(" \\| outros ", 2)[1] : "",
				"Perfil " + FpsLegacy.config().profile() + " | resolução " + FpsLegacy.renderScale() + "%" + state
		};
	}

	private static double perFrame(long total, long before, double frames) {
		return Math.max(0, total - before) / 1e6 / frames;
	}

	/** Linhas para o relatório: quadros recentes, processador e última comparação. */
	public static List<String> summary(CpuUsage.Usage cpu) {
		List<String> lines = new ArrayList<>();
		FrameStats.Summary f = RECENT.summarize();
		lines.add(String.format("Quadros recentes: %.1f FPS | 1%% baixo %.1f | p95 %.1f ms | máx %.0f ms",
				f.averageFps(), f.low1Fps(), f.p95Ms(), f.maxMs()));
		lines.add("Memória usada: " + usedMemoryMb() + " MB");
		lines.add(cpu == null ? "CPU: medição indisponível" : cpu.line());
		lines.addAll(STUTTERS.report());
		lines.addAll(lastComparison.isEmpty() ? List.of("Nenhuma comparação nesta sessão.") : lastComparison);
		return lines;
	}

	public static int cores() {
		return Runtime.getRuntime().availableProcessors();
	}

	private static long usedMemoryMb() {
		Runtime runtime = Runtime.getRuntime();
		return (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
	}
}
