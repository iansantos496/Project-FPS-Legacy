package dev.fpslegacy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Configuração lida de config/fpslegacy.json. */
public final class FpsLegacyConfig {
	public static final int MIN_RENDER_SCALE = 25;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private Profile profile = Profile.BALANCED;
	private boolean showHud = false;
	/** Só vale no perfil CUSTOM. Tudo desligado serve de comparação "sem otimizações". */
	private Tuning custom = Tuning.OFF;

	/** Resolução do mundo em % (100 = normal). Vale em qualquer perfil. */
	private int renderScale = 100;

	/** Baixa a resolução sozinho quando o FPS cai abaixo da meta. */
	private boolean autoResolution = false;
	private int autoTargetFps = 30;

	private transient Path file;
	private transient boolean unreadable;

	public Profile profile() {
		return profile;
	}

	public boolean showHud() {
		return showHud;
	}

	public int renderScale() {
		return renderScale <= 0 ? 100 : Math.max(MIN_RENDER_SCALE, Math.min(100, renderScale));
	}

	public void setRenderScale(int percent) {
		renderScale = percent;
	}

	public boolean autoResolution() {
		return autoResolution;
	}

	public void setAutoResolution(boolean value) {
		autoResolution = value;
	}

	public int autoTargetFps() {
		return autoTargetFps <= 0 ? 30 : Math.max(10, Math.min(240, autoTargetFps));
	}

	public void setAutoTargetFps(int value) {
		autoTargetFps = value;
	}

	public Tuning tuning() {
		return profile == Profile.CUSTOM ? custom.sanitized() : Tuning.forProfile(profile);
	}

	public Tuning custom() {
		return custom;
	}

	public void setCustom(Tuning value) {
		custom = value;
	}

	public void setProfile(Profile value) {
		profile = value;
	}

	public void setShowHud(boolean value) {
		showHud = value;
	}

	/** Cria o arquivo se não existir. Um arquivo inválido é mantido como está. */
	public static FpsLegacyConfig load(Path file, Logger logger) {
		if (Files.notExists(file)) {
			FpsLegacyConfig config = new FpsLegacyConfig();
			config.file = file;
			config.save(logger);
			return config;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			FpsLegacyConfig config = GSON.fromJson(reader, FpsLegacyConfig.class);
			if (config == null) {
				logger.warn("{} está vazio; usando os padrões.", file);
				return fallback(file);
			}
			if (config.profile == null) {
				logger.warn("Perfil desconhecido em {}; usando BALANCED.", file);
				config.profile = Profile.BALANCED;
				config.unreadable = true;
			}
			if (config.custom == null) {
				config.custom = Tuning.OFF;
			}
			config.file = file;
			return config;
		} catch (IOException | RuntimeException e) {
			logger.warn("Não foi possível ler {}; usando os padrões sem sobrescrever o arquivo.", file, e);
			return fallback(file);
		}
	}

	private static FpsLegacyConfig fallback(Path file) {
		FpsLegacyConfig config = new FpsLegacyConfig();
		config.file = file;
		config.unreadable = true;
		return config;
	}

	/** Se o arquivo original não pôde ser lido, guarda uma cópia antes de escrever por cima. */
	public void save(Logger logger) {
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			if (unreadable && Files.exists(file)) {
				Files.copy(file, file.resolveSibling(file.getFileName() + ".invalido"),
						StandardCopyOption.REPLACE_EXISTING);
				unreadable = false;
			}
			Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			logger.warn("Não foi possível salvar {}", file, e);
		}
	}
}
