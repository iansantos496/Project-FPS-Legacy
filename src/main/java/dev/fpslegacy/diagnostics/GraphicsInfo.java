package dev.fpslegacy.diagnostics;

import java.util.List;
import java.util.Locale;

public final class GraphicsInfo {
	private static final List<String> SOFTWARE_MARKERS = List.of(
			"llvmpipe", "softpipe", "swrast", "software rasterizer", "swiftshader", "gdi generic");

	private static String renderer = "desconhecida";

	public static void setRenderer(String value) {
		renderer = String.valueOf(value);
	}

	public static String renderer() {
		return renderer;
	}

	private GraphicsInfo() {
	}

	/** Indica se o nome do renderizador OpenGL é de um renderizador por software conhecido. */
	public static boolean isSoftwareRenderer(String renderer) {
		if (renderer == null) {
			return false;
		}
		String name = renderer.toLowerCase(Locale.ROOT);
		return SOFTWARE_MARKERS.stream().anyMatch(name::contains);
	}
}
