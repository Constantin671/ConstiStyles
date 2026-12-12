package dev.consti.styles.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.IntFunction;

/** Merkt sich, welche Ziele der Spieler zuletzt getroffen hat, und meldet deren Tod genau einmal. */
public final class KillTracker<T> {
	public static final int WINDOW_TICKS = 200;

	public enum State {
		ALIVE, DEAD, GONE
	}

	public record Status<T>(State state, T target) {
	}

	private final Map<Integer, Long> hits = new HashMap<>();

	public void hit(int entityId, long tick) {
		hits.put(entityId, tick);
	}

	/** Jemand anderes hat zuletzt Schaden verursacht. */
	public void claimedByOther(int entityId) {
		hits.remove(entityId);
	}

	public void clear() {
		hits.clear();
	}

	public void tick(long now, IntFunction<Status<T>> lookup, java.util.function.Consumer<T> onKill) {
		Iterator<Map.Entry<Integer, Long>> it = hits.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, Long> entry = it.next();
			if (now - entry.getValue() > WINDOW_TICKS) {
				it.remove();
				continue;
			}
			Status<T> status = lookup.apply(entry.getKey());
			if (status.state() == State.ALIVE) continue;
			it.remove();
			if (status.state() == State.DEAD) onKill.accept(status.target());
		}
	}
}
