package dev.fpslegacy.animation;

/** Conta os ticks do cliente para animar as texturas em um tick sim, outro não. */
public final class AnimationClock {
	private static long ticks;

	private AnimationClock() {
	}

	public static void tick() {
		ticks++;
	}

	public static boolean oddTick() {
		return (ticks & 1) != 0;
	}
}
