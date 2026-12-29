package dev.fpslegacy.monitor;

import java.util.concurrent.atomic.LongAdder;

public final class Metrics {
	public static final Timer CHUNK_BUILD = new Timer();
	public static final Timer CHUNK_READ = new Timer();
	public static final Timer CHUNK_WRITE = new Timer();
	public static final Timer SERVER_TICK = new Timer();
	public static final Timer ENTITY_EXTRACT = new Timer();
	public static final Timer BLOCK_ENTITY_EXTRACT = new Timer();
	public static final Timer PARTICLE_EXTRACT = new Timer();
	/** Custo do próprio teste de visibilidade. */
	public static final Timer CULLING = new Timer();
	/** Ticks do servidor acima de 50 ms. Só cresce. */
	public static final LongAdder SLOW_SERVER_TICKS = new LongAdder();

	/** Contadores usados só pela thread de renderização. */
	public static long entitiesHidden;
	public static long blockEntitiesHidden;
	public static long particlesDropped;

	private Metrics() {
	}

	public static void reset() {
		CHUNK_BUILD.reset();
		CHUNK_READ.reset();
		CHUNK_WRITE.reset();
		SERVER_TICK.reset();
		ENTITY_EXTRACT.reset();
		BLOCK_ENTITY_EXTRACT.reset();
		PARTICLE_EXTRACT.reset();
		CULLING.reset();
		entitiesHidden = 0;
		blockEntitiesHidden = 0;
		particlesDropped = 0;
	}
}
