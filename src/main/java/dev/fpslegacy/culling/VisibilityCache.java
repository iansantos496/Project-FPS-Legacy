package dev.fpslegacy.culling;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/**
 * Lembra o resultado de cada objeto por alguns milissegundos e limita o tempo gasto por quadro.
 * Na dúvida, o objeto é considerado visível.
 */
public final class VisibilityCache {
	public enum State { VISIBLE, HIDDEN, COMPUTE }

	private static final long MS = 1_000_000L;
	private static final long HIDDEN_TTL = 100 * MS;
	private static final long VISIBLE_TTL = 200 * MS;
	private static final long STALE_LIMIT = 400 * MS;
	private static final long FORGET_AFTER = 2000 * MS;

	private static final class Entry {
		boolean hidden;
		long computedAt;
	}

	private final Long2ObjectOpenHashMap<Entry> entries = new Long2ObjectOpenHashMap<>();
	private final long budgetNanos;
	private long spentNanos;
	private long lastPrune;

	public VisibilityCache(long budgetNanos) {
		this.budgetNanos = budgetNanos;
	}

	public void newFrame(long now) {
		spentNanos = 0;
		if (now - lastPrune > 5000 * MS) {
			lastPrune = now;
			entries.values().removeIf(entry -> now - entry.computedAt > FORGET_AFTER);
		}
	}

	public State query(long key, long now) {
		Entry entry = entries.get(key);
		if (entry != null) {
			long age = now - entry.computedAt;
			// A variação por chave evita que todos vençam no mesmo quadro.
			long ttl = (entry.hidden ? HIDDEN_TTL : VISIBLE_TTL) + (key & 3) * 10 * MS;
			if (age < ttl || spentNanos >= budgetNanos && age < STALE_LIMIT) {
				return entry.hidden ? State.HIDDEN : State.VISIBLE;
			}
		}
		return spentNanos >= budgetNanos ? State.VISIBLE : State.COMPUTE;
	}

	public void store(long key, boolean hidden, long now, long costNanos) {
		Entry entry = entries.get(key);
		if (entry == null) {
			entry = new Entry();
			entries.put(key, entry);
		}
		entry.hidden = hidden;
		entry.computedAt = now;
		spentNanos += costNanos;
	}

	public void clear() {
		entries.clear();
	}
}
