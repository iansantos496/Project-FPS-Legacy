package dev.fpslegacy.diagnostics;

/**
 * Registra quais pontos do jogo o mod realmente alcançou. Os Mixins usam require = 0, então um
 * ponto que mudou de nome não derruba o jogo; ele só aparece aqui como "não chamado".
 */
public final class Hooks {
	public enum Hook {
		ENTITY("entidades"),
		BLOCK_ENTITY("block entities"),
		PARTICLE("partículas"),
		CHUNK_BUILDERS("limite de construtores de chunk"),
		CHUNK_BUILD("tempo de chunk"),
		CHUNK_READ("leitura de disco"),
		CHUNK_WRITE("gravação em disco"),
		TIMINGS("custo por parte"),
		ANIMATIONS("animações de textura"),
		RESOLUTION("resolução menor");

		private final String label;

		Hook(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	private static final boolean[] SEEN = new boolean[Hook.values().length];

	private Hooks() {
	}

	public static void hit(Hook hook) {
		SEEN[hook.ordinal()] = true;
	}

	public static boolean seen(Hook hook) {
		return SEEN[hook.ordinal()];
	}
}
