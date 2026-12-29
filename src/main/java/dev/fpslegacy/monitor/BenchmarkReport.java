package dev.fpslegacy.monitor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/** Uma linha do CSV. Separador ";" e vírgula decimal, para abrir direto em planilha em português. */
public final class BenchmarkReport {
	public static final String HEADER = "data;perfil;lado;ajustes;segundos;quadros;fps_medio;fps_1pct_baixo;"
			+ "frame_medio_ms;p95_ms;p99_ms;max_ms;memoria_mb;gc_ms;tick_servidor_ms;chunk_ms;chunks;leitura_ms;"
			+ "leituras;gravacao_ms;gravacoes;gravacao_max_ms;entidades_ocultas_por_quadro;"
			+ "block_entities_ocultas_por_quadro;particulas_cortadas;entidades_ms_por_quadro;"
			+ "blocos_ms_por_quadro;particulas_ms_por_quadro;visibilidade_ms_por_quadro;cpu_total_pct;cpu_principal_pct;"
			+ "cpu_servidor_pct;cpu_tarefas_pct;cpu_outros_java_pct;cpu_fora_java_pct;alocacao_mb_s";

	public record Data(String date, String profile, String side, String tuning, int seconds,
			FrameStats.Summary frames, long memoryMb, long gcMillis, Timer.Snapshot serverTick,
			Timer.Snapshot chunkBuild, Timer.Snapshot chunkRead, Timer.Snapshot chunkWrite, long entitiesHidden,
			long blockEntitiesHidden, long particlesDropped, long entityNanos, long blockNanos, long particleNanos,
			long cullingNanos, CpuUsage.Usage cpu) {
		public String toCsv() {
			FrameStats.Summary f = frames;
			double perFrame = Math.max(1, f.frames());
			return String.join(";", date, profile, side, tuning, Integer.toString(seconds),
					Integer.toString(f.frames()), number(f.averageFps()), number(f.low1Fps()), number(f.averageMs()),
					number(f.p95Ms()), number(f.p99Ms()), number(f.maxMs()), Long.toString(memoryMb),
					Long.toString(gcMillis), number(serverTick.averageMs()), number(chunkBuild.averageMs()),
					Long.toString(chunkBuild.count()), number(chunkRead.averageMs()),
					Long.toString(chunkRead.count()), number(chunkWrite.averageMs()),
					Long.toString(chunkWrite.count()), number(chunkWrite.maxMs()),
					number(entitiesHidden / perFrame), number(blockEntitiesHidden / perFrame),
					Long.toString(particlesDropped), number(entityNanos / 1e6 / perFrame),
					number(blockNanos / 1e6 / perFrame), number(particleNanos / 1e6 / perFrame),
					number(cullingNanos / 1e6 / perFrame),
					cpu == null ? ";;;;;;" : String.join(";", number(cpu.total()), number(cpu.main()),
							number(cpu.server()), number(cpu.workers()), number(cpu.otherJava()),
							number(cpu.outsideJava()), number(cpu.allocatedMbPerSecond())));
		}
	}

	private BenchmarkReport() {
	}

	static String number(double value) {
		return String.format(Locale.forLanguageTag("pt-BR"), "%.2f", value);
	}

	public static void append(Path file, Data data) throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		String text = (Files.exists(file) ? "" : HEADER + System.lineSeparator())
				+ data.toCsv() + System.lineSeparator();
		Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
	}
}
