package dev.fpslegacy;

import dev.fpslegacy.monitor.Monitor;
import dev.fpslegacy.config.FpsLegacyConfig;
import dev.fpslegacy.config.Tuning;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Estado compartilhado. A configuração é lida no primeiro uso, porque um Mixin pode pedir antes do entrypoint. */
public final class FpsLegacy {
	public static final Logger LOGGER = LoggerFactory.getLogger("FPS Legacy");

	private static FpsLegacyConfig config;
	private static volatile Tuning tuning;
	/** Usado pela comparação para desligar tudo sem mexer no arquivo. */
	private static volatile Tuning override;

	private FpsLegacy() {
	}

	public static synchronized FpsLegacyConfig config() {
		if (config == null) {
			config = FpsLegacyConfig.load(
					FabricLoader.getInstance().getConfigDir().resolve("fpslegacy.json"), LOGGER);
			tuning = config.tuning();
		}
		return config;
	}

	public static void override(Tuning value) {
		override = value;
	}

	public static Tuning tuning() {
		Tuning forced = override;
		if (forced != null) {
			return forced;
		}
		Tuning current = tuning;
		if (current == null) {
			config();
			current = tuning;
		}
		return current;
	}

	/** 100 durante o lado "sem" da comparação. */
	public static int renderScale() {
		return override != null ? 100 : config().renderScale();
	}

	/** Muda e salva a resolução; usado pelo comando e pelo controle das opções. */
	public static void setRenderScale(int percent) {
		Monitor.stop("Medição cancelada: a resolução mudou.");
		config().setRenderScale(percent);
		config().save(LOGGER);
	}

	/** Reaplica a configuração depois de uma mudança por comando. */
	public static synchronized void apply() {
		tuning = config().tuning();
	}
}
