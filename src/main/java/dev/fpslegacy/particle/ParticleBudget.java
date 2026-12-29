package dev.fpslegacy.particle;

/** Conta as partículas criadas no tick atual. */
public final class ParticleBudget {
	private int used;

	public void newTick() {
		used = 0;
	}

	public boolean allow(int limit) {
		if (limit <= 0) {
			return true;
		}
		if (used >= limit) {
			return false;
		}
		used++;
		return true;
	}
}
