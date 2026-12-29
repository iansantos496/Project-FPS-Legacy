package dev.fpslegacy.config;

/**
 * O que está ligado.
 *
 * @param entityCulling      não desenhar entidades escondidas atrás de blocos sólidos
 * @param blockEntityCulling o mesmo para baús, placas, cabeças, estandartes etc.
 * @param hideFarDrops       não desenhar itens caídos além de 48 blocos nem orbes além de 32
 * @param particlesPerTick   máximo de partículas novas por tick; 0 = sem limite
 * @param chunkBuilders      máximo de chunks construídos ao mesmo tempo; 0 = padrão do jogo
 * @param stabilizer         reduzir o limite de partículas enquanto os quadros pioram
 * @param slowAnimations     animar todas as texturas animadas na metade da velocidade
 */
public record Tuning(boolean entityCulling, boolean blockEntityCulling, boolean hideFarDrops,
		int particlesPerTick, int chunkBuilders, boolean stabilizer, boolean slowAnimations) {
	public static final Tuning OFF = new Tuning(false, false, false, 0, 0, false, false);

	public static Tuning forProfile(Profile profile) {
		return switch (profile) {
			case VANILLA_PRESERVED -> new Tuning(true, true, false, 0, 0, false, false);
			case BALANCED -> new Tuning(true, true, false, 500, 2, true, false);
			case PERFORMANCE -> new Tuning(true, true, true, 150, 1, true, true);
			case CUSTOM -> OFF;
		};
	}

	public Tuning sanitized() {
		return new Tuning(entityCulling, blockEntityCulling, hideFarDrops,
				Math.max(0, particlesPerTick), Math.max(0, chunkBuilders), stabilizer, slowAnimations);
	}

	/** Se há algo que possa ser ligado e desligado com o jogo aberto (os construtores não podem). */
	public boolean changesAnythingLive() {
		return entityCulling || blockEntityCulling || hideFarDrops || particlesPerTick > 0 || slowAnimations;
	}

	/** Cópia com um ajuste trocado. Para os ligados/desligados, qualquer valor diferente de 0 liga. */
	public Tuning with(Setting setting, int value) {
		boolean on = value != 0;
		return new Tuning(
				setting == Setting.ENTITIES ? on : entityCulling,
				setting == Setting.BLOCKS ? on : blockEntityCulling,
				setting == Setting.FAR_DROPS ? on : hideFarDrops,
				setting == Setting.PARTICLES ? value : particlesPerTick,
				setting == Setting.BUILDERS ? value : chunkBuilders,
				setting == Setting.STABILIZER ? on : stabilizer,
				setting == Setting.ANIMATIONS ? on : slowAnimations).sanitized();
	}

	public enum Setting {
		ENTITIES("entidades", true),
		BLOCKS("blocos", true),
		FAR_DROPS("itens_longe", true),
		PARTICLES("particulas", false),
		BUILDERS("construtores", false),
		STABILIZER("estabilizador", true),
		ANIMATIONS("animacoes_lentas", true);

		private final String command;
		private final boolean onOff;

		Setting(String command, boolean onOff) {
			this.command = command;
			this.onOff = onOff;
		}

		public String command() {
			return command;
		}

		public boolean onOff() {
			return onOff;
		}
	}
}
