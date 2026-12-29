package dev.fpslegacy.render;

/**
 * Decide o degrau da resolução automática a partir do tempo dos quadros. Não depende do Minecraft.
 * Baixa rápido (uma janela lenta) e sobe devagar (várias janelas com folga), para não ficar piscando.
 */
public final class AutoScale {
	private static final int[] STEPS = {100, 75, 50};
	private static final long WINDOW = 2_000_000_000L;
	/** Um quadro maior que isto é carregamento ou pausa, não lentidão da cena. */
	private static final long PAUSE = 500_000_000L;
	private static final int UP_WINDOWS = 5;
	private static final int MAX_UP_WINDOWS = 40;

	private int step;
	private long time;
	private int frames;
	/** A janela logo depois de uma troca não conta. */
	private boolean settling;
	private int good;
	private int upWindows = UP_WINDOWS;
	/** Janelas desde a última subida. */
	private int sinceUp = Integer.MAX_VALUE / 2;
	private double lastFps;

	/** Em % do máximo escolhido pelo jogador. */
	public int percent() {
		return STEPS[step];
	}

	public double lastFps() {
		return lastFps;
	}

	/** Volta ao máximo e esquece o histórico. */
	public void reset() {
		step = 0;
		upWindows = UP_WINDOWS;
		sinceUp = Integer.MAX_VALUE / 2;
		settling = false;
		discard();
	}

	/** Descarta a janela atual, mantendo o degrau (menu aberto, carregamento). */
	public void discard() {
		time = 0;
		frames = 0;
		good = 0;
	}

	/** @param cap limite de FPS do jogo. Retorna true se o degrau mudou. */
	public boolean onFrame(long nanos, int target, int cap) {
		if (nanos > PAUSE) {
			discard();
			return false;
		}
		time += nanos;
		frames++;
		if (time < WINDOW) {
			return false;
		}
		double fps = frames * 1e9 / time;
		lastFps = fps;
		time = 0;
		frames = 0;
		if (settling) {
			settling = false;
			return false;
		}
		sinceUp++;
		if (fps < Math.min(target, cap) * 0.9) {
			good = 0;
			if (step == STEPS.length - 1) {
				return false;
			}
			// Subiu e logo caiu de novo: da próxima vez espera o dobro.
			upWindows = sinceUp <= 10 ? Math.min(MAX_UP_WINDOWS, upWindows * 2) : UP_WINDOWS;
			step++;
			settling = true;
			return true;
		}
		if (step > 0 && fps >= Math.min(target * 1.3, cap * 0.95)) {
			if (++good >= upWindows) {
				good = 0;
				sinceUp = 0;
				step--;
				settling = true;
				return true;
			}
		} else {
			good = 0;
		}
		return false;
	}
}
