package dev.fpslegacy.culling;

import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.monitor.Metrics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Liga o teste de visibilidade ao jogo. Só a thread de renderização usa esta classe. */
public final class Culler {
	private static final double MAX_DISTANCE_SQR = 96 * 96;

	private static final VisibilityCache ENTITIES = new VisibilityCache(1_000_000L);
	private static final VisibilityCache BLOCK_ENTITIES = new VisibilityCache(500_000L);
	private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();

	private static ClientLevel level;

	private static final Occlusion.Grid GRID =
			(x, y, z) -> level.getBlockState(CURSOR.set(x, y, z)).isSolidRender();

	private Culler() {
	}

	public static void newFrame() {
		long now = System.nanoTime();
		ENTITIES.newFrame(now);
		BLOCK_ENTITIES.newFrame(now);
	}

	public static boolean hideEntity(Entity entity) {
		Minecraft client = Minecraft.getInstance();
		Tuning tuning = FpsLegacy.tuning();
		if (!(tuning.entityCulling() || tuning.hideFarDrops()) || !sync(client) || entity.level() != level) {
			return false;
		}
		// Jogadores, nomes e contornos brilhantes aparecem através das paredes no jogo original.
		if (entity == client.getCameraEntity() || entity instanceof Player || entity.hasCustomName()
				|| entity.isPassenger() || entity.isVehicle() || client.shouldEntityAppearGlowing(entity)) {
			return false;
		}
		AABB box = entity.getBoundingBox();
		// Caixa sem tamanho (displays, marcadores, raios) não representa o que é desenhado.
		// Caixas enormes (dragão) custam caro para testar. A boia leva a linha de pesca junto.
		// As asas do phantom passam muito da caixa.
		if (box.getXsize() < 0.05 || box.getXsize() > 4 || box.getYsize() > 4 || box.getZsize() > 4
				|| entity.getType() == EntityType.FISHING_BOBBER || entity.getType() == EntityType.PHANTOM) {
			return false;
		}
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		double distance = distanceSqr(camera, (box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2,
				(box.minZ + box.maxZ) / 2);
		if (tuning.hideFarDrops() && (entity instanceof ItemEntity && distance > 48 * 48
				|| entity instanceof ExperienceOrb && distance > 32 * 32)) {
			return true;
		}
		if (!tuning.entityCulling() || distance > MAX_DISTANCE_SQR || isSpectator(client)) {
			return false;
		}
		return check(ENTITIES, entity.getId(), camera,
				box.minX - 0.2, box.minY - 0.2, box.minZ - 0.2,
				box.maxX + 0.2, box.maxY + 0.2, box.maxZ + 0.2);
	}

	public static boolean hideBlockEntity(BlockEntity block) {
		Minecraft client = Minecraft.getInstance();
		if (!FpsLegacy.tuning().blockEntityCulling() || !sync(client) || block.getLevel() != level
				|| !isCullable(block) || isSpectator(client)) {
			return false;
		}
		BlockPos pos = block.getBlockPos();
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		if (distanceSqr(camera, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > MAX_DISTANCE_SQR) {
			return false;
		}
		// Estandartes ocupam o bloco de cima (no chão) ou o de baixo (na parede).
		double extra = block instanceof BannerBlockEntity ? 1 : 0;
		double margin = block instanceof ShulkerBoxBlockEntity ? 0.5 : 0.1;
		return check(BLOCK_ENTITIES, pos.asLong(), camera,
				pos.getX() - margin, pos.getY() - margin - extra, pos.getZ() - margin,
				pos.getX() + 1 + margin, pos.getY() + 1 + margin + extra, pos.getZ() + 1 + margin);
	}

	/** Lista fechada: sinalizadores, portais e similares são vistos de longe e ficam de fora. */
	private static boolean isCullable(BlockEntity block) {
		return block instanceof ChestBlockEntity || block instanceof EnderChestBlockEntity
				|| block instanceof SignBlockEntity || block instanceof SkullBlockEntity
				|| block instanceof ShulkerBoxBlockEntity || block instanceof DecoratedPotBlockEntity
				|| block instanceof CampfireBlockEntity || block instanceof BannerBlockEntity;
	}

	private static boolean sync(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			ENTITIES.clear();
			BLOCK_ENTITIES.clear();
		}
		return level != null;
	}

	private static boolean isSpectator(Minecraft client) {
		return client.player != null && client.player.isSpectator();
	}

	private static double distanceSqr(Vec3 from, double x, double y, double z) {
		double dx = x - from.x;
		double dy = y - from.y;
		double dz = z - from.z;
		return dx * dx + dy * dy + dz * dz;
	}

	private static boolean check(VisibilityCache cache, long key, Vec3 camera,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		long now = System.nanoTime();
		VisibilityCache.State state = cache.query(key, now);
		if (state != VisibilityCache.State.COMPUTE) {
			return state == VisibilityCache.State.HIDDEN;
		}
		boolean hidden = Occlusion.isHidden(GRID, camera.x, camera.y, camera.z, minX, minY, minZ, maxX, maxY, maxZ);
		long cost = System.nanoTime() - now;
		Metrics.CULLING.add(cost);
		cache.store(key, hidden, now, cost);
		return hidden;
	}
}
