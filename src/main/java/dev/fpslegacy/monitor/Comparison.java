package dev.fpslegacy.monitor;

import java.util.List;
import java.util.function.ToDoubleFunction;

/** Compara as execuções sem e com as otimizações. Só conta diferença maior que a variação entre repetições. */
public final class Comparison {
	public enum Verdict { BETTER, WORSE, NOISE }

	public record Result(double without, double with, double noise, Verdict verdict) {
	}

	private Comparison() {
	}

	public static Result compare(List<FrameStats.Summary> without, List<FrameStats.Summary> with,
			ToDoubleFunction<FrameStats.Summary> metric, boolean higherIsBetter) {
		double[] a = without.stream().mapToDouble(metric).sorted().toArray();
		double[] b = with.stream().mapToDouble(metric).sorted().toArray();
		double medianA = median(a);
		double medianB = median(b);
		double noise = Math.max(a[a.length - 1] - a[0], b[b.length - 1] - b[0]);
		Verdict verdict = Math.abs(medianB - medianA) <= noise ? Verdict.NOISE
				: (medianB > medianA) == higherIsBetter ? Verdict.BETTER : Verdict.WORSE;
		return new Result(medianA, medianB, noise, verdict);
	}

	private static double median(double[] sorted) {
		int middle = sorted.length / 2;
		return sorted.length % 2 == 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
	}

	public static List<String> report(List<FrameStats.Summary> without, List<FrameStats.Summary> with) {
		return List.of(
				"Sem → com as otimizações (mediana):",
				line("FPS médio", compare(without, with, FrameStats.Summary::averageFps, true)),
				line("1% baixo", compare(without, with, FrameStats.Summary::low1Fps, true)),
				line("p95 (ms, menor é melhor)", compare(without, with, FrameStats.Summary::p95Ms, false)));
	}

	private static String line(String name, Result r) {
		String verdict = switch (r.verdict()) {
			case BETTER -> "melhorou";
			case WORSE -> "PIOROU";
			case NOISE -> "dentro da variação, não conta";
		};
		return String.format("%s: %.1f → %.1f (%s)", name, r.without(), r.with(), verdict);
	}
}
