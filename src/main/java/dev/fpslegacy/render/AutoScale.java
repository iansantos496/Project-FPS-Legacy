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
	/** Uma baixa precisa render ao menos isto, senão é desfeita. */
	private static final double MIN_GAIN = 1.08;
	private static final int HOLD = 30;
	private static final int MAX_HOLD = 150;

	/** A próxima janela válida confere se a última baixa deu FPS. */
	private boolean checking;
	private double fpsBeforeDrop;
	/** Janelas em que não baixa, depois de uma baixa que não adiantou. */
	private int hold;
	private int nextHold = HOLD;
	private int reverts;

	/** Em % do máximo escolhido pelo jogador. */
	public int percent() {
		return STEPS[step];
	}

	public double lastFps() {
		return lastFps;
	}

	/** Quantas baixas foram desfeitas por não darem FPS. */
	public int reverts() {
		return reverts;
	}

	/** Volta ao máximo e esquece o histórico. */
	public void reset() {
		step = 0;
		upWindows = UP_WINDOWS;
		sinceUp = Integer.MAX_VALUE / 2;
		settling = false;
		hold = 0;
		nextHold = HOLD;
		discard();
	}

	/** Descarta a janela atual, mantendo o degrau (menu aberto, carregamento). */
	public void discard() {
		time = 0;
		frames = 0;
		good = 0;
		// O FPS de antes da pausa não serve mais para comparar.
		checking = false;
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
		if (hold > 0) {
			hold--;
		}
		boolean slow = fps < Math.min(target, cap) * 0.9;
		if (checking) {
			checking = false;
			if (slow && fps < fpsBeforeDrop * MIN_GAIN) {
				// Borrou e não ganhou: o gargalo não é o desenho.
				step--;
				reverts++;
				hold = nextHold;
				nextHold = Math.min(MAX_HOLD, nextHold * 2);
				settling = true;
				return true;
			}
			nextHold = HOLD;
		}
		if (slow) {
			good = 0;
			if (step == STEPS.length - 1 || hold > 0) {
				return false;
			}
			// Subiu e logo caiu de novo: da próxima vez espera o dobro.
			upWindows = sinceUp <= 10 ? Math.min(MAX_UP_WINDOWS, upWindows * 2) : UP_WINDOWS;
			step++;
			settling = true;
			checking = true;
			fpsBeforeDrop = fps;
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
