package dev.fpslegacy.culling;

/** Testa se uma caixa está totalmente escondida da câmera por blocos sólidos. */
public final class Occlusion {
	@FunctionalInterface
	public interface Grid {
		boolean isOpaque(int x, int y, int z);
	}

	/** Pontos testados, em frações da caixa: centro, 8 cantos e 6 centros de face. */
	private static final double[] SAMPLES = {
			0.5, 0.5, 0.5,
			0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 1, 0, 0, 0, 1, 1, 0, 1, 0, 1, 1, 1, 1, 1,
			0, 0.5, 0.5, 1, 0.5, 0.5, 0.5, 0, 0.5, 0.5, 1, 0.5, 0.5, 0.5, 0, 0.5, 0.5, 1
	};

	private Occlusion() {
	}

	public static boolean isHidden(Grid grid, double camX, double camY, double camZ,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		// Câmera dentro de um bloco sólido: não dá para concluir nada.
		if (grid.isOpaque(floor(camX), floor(camY), floor(camZ))) {
			return false;
		}
		if (camX >= minX && camX <= maxX && camY >= minY && camY <= maxY && camZ >= minZ && camZ <= maxZ) {
			return false;
		}
		for (int i = 0; i < SAMPLES.length; i += 3) {
			double x = minX + (maxX - minX) * SAMPLES[i];
			double y = minY + (maxY - minY) * SAMPLES[i + 1];
			double z = minZ + (maxZ - minZ) * SAMPLES[i + 2];
			// Um ponto dentro de um bloco sólido não é visível.
			if (grid.isOpaque(floor(x), floor(y), floor(z))) {
				continue;
			}
			if (isClear(grid, camX, camY, camZ, x, y, z)) {
				return false;
			}
		}
		return true;
	}

	/** Percorre os blocos atravessados pela linha, sem contar o inicial nem o final. */
	static boolean isClear(Grid grid, double x0, double y0, double z0, double x1, double y1, double z1) {
		int x = floor(x0);
		int y = floor(y0);
		int z = floor(z0);
		int endX = floor(x1);
		int endY = floor(y1);
		int endZ = floor(z1);
		double dx = x1 - x0;
		double dy = y1 - y0;
		double dz = z1 - z0;
		int stepX = endX > x ? 1 : -1;
		int stepY = endY > y ? 1 : -1;
		int stepZ = endZ > z ? 1 : -1;
		// Distância (em fração da linha) entre bordas de bloco e até a primeira borda.
		double deltaX = x == endX ? 0 : Math.abs(1 / dx);
		double deltaY = y == endY ? 0 : Math.abs(1 / dy);
		double deltaZ = z == endZ ? 0 : Math.abs(1 / dz);
		double nextX = x == endX ? Double.POSITIVE_INFINITY : (stepX > 0 ? x + 1 - x0 : x0 - x) * deltaX;
		double nextY = y == endY ? Double.POSITIVE_INFINITY : (stepY > 0 ? y + 1 - y0 : y0 - y) * deltaY;
		double nextZ = z == endZ ? Double.POSITIVE_INFINITY : (stepZ > 0 ? z + 1 - z0 : z0 - z) * deltaZ;
		int steps = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z);

		for (int i = 1; i < steps; i++) {
			if (nextX <= nextY && nextX <= nextZ) {
				x += stepX;
				nextX = x == endX ? Double.POSITIVE_INFINITY : nextX + deltaX;
			} else if (nextY <= nextZ) {
				y += stepY;
				nextY = y == endY ? Double.POSITIVE_INFINITY : nextY + deltaY;
			} else {
				z += stepZ;
				nextZ = z == endZ ? Double.POSITIVE_INFINITY : nextZ + deltaZ;
			}
			if (grid.isOpaque(x, y, z)) {
				return false;
			}
		}
		return true;
	}

	private static int floor(double value) {
		int truncated = (int) value;
		return value < truncated ? truncated - 1 : truncated;
	}
}
