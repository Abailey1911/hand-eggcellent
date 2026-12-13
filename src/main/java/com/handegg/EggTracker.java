package com.handegg;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;

/**
 * Keeps the egging score, with no client code so it can be tested.
 *
 * <p>The game prints nothing when a handegg is caught, so a throw counts once the target's weapon slot
 * turns into a handegg within {@link #WINDOW_TICKS} of you using one on them. Being egged yourself is
 * a handegg appearing in your weapon slot while none left your inventory (so wielding your own doesn't
 * count).
 */
final class EggTracker
{
	/** How long after "Use handegg on player" the catch may land: time to walk over and throw. */
	static final int WINDOW_TICKS = 20;

	/** Lower-case name -> times you've egged them, in the order they were first egged. */
	private final Map<String, Integer> egged = new LinkedHashMap<>();
	/** Lower-case name -> the throw waiting to land on them. */
	private final Map<String, Throw> pending = new HashMap<>();

	@Getter
	private int timesEgged;

	private int lastWeapon = Integer.MIN_VALUE;
	private int lastInvEggs;

	/** A throw in flight: when it expires, and whether their hand has been seen empty since. */
	private static final class Throw
	{
		final int until;
		boolean handWasFree;

		Throw(int until, boolean handWasFree)
		{
			this.until = until;
			this.handWasFree = handWasFree;
		}
	}

	/**
	 * You used a handegg on this player, who is holding {@code weaponNow}. Only a hand that goes from
	 * empty to holding a handegg is a catch, so someone already holding an egg (or anything) can't count
	 * until their hand has been seen empty.
	 */
	void throwAt(String name, int weaponNow, int tick)
	{
		if (name != null)
		{
			pending.put(key(name), new Throw(tick + WINDOW_TICKS, HandeggRules.handFree(weaponNow)));
		}
	}

	boolean isPending(String name)
	{
		return name != null && pending.containsKey(key(name));
	}

	/**
	 * Called each tick for a player you threw at. Returns how many times you've now egged them when this
	 * tick shows the catch, or 0 if it hasn't landed (yet).
	 */
	int seen(String name, int weaponId, int tick)
	{
		String k = key(name);
		Throw t = pending.get(k);
		if (t == null)
		{
			return 0;
		}
		if (tick > t.until)
		{
			pending.remove(k);
			return 0;
		}
		if (!HandeggRules.isHandegg(weaponId))
		{
			// Empty now means a later egg can be a catch; anything else in hand means it can't.
			t.handWasFree = HandeggRules.handFree(weaponId);
			return 0;
		}
		if (!t.handWasFree)
		{
			return 0;   // they were already holding an egg: yours bounced off
		}
		pending.remove(k);
		int n = egged.getOrDefault(k, 0) + 1;
		egged.put(k, n);
		return n;
	}

	/** Drops throws that never landed (missed, full hand, ironman, they walked off). */
	void expire(int tick)
	{
		pending.values().removeIf(t -> tick > t.until);
	}

	/**
	 * Called each tick with your own weapon and how many handeggs your inventory holds. Returns true the
	 * tick someone else's egg lands in your hand.
	 */
	boolean selfTick(int weaponId, int invEggs)
	{
		boolean caught = lastWeapon != Integer.MIN_VALUE
			&& !HandeggRules.isHandegg(lastWeapon)
			&& HandeggRules.isHandegg(weaponId)
			&& invEggs >= lastInvEggs;
		lastWeapon = weaponId;
		lastInvEggs = invEggs;
		if (caught)
		{
			timesEgged++;
		}
		return caught;
	}

	/** Forget the last-seen weapon (after login or a world hop) so the first tick back isn't a catch. */
	void resetSelf()
	{
		lastWeapon = Integer.MIN_VALUE;
	}

	int playersEgged()
	{
		return egged.size();
	}

	int eggsLanded()
	{
		int sum = 0;
		for (int n : egged.values())
		{
			sum += n;
		}
		return sum;
	}

	int timesEggedBy(String name)
	{
		return name == null ? 0 : egged.getOrDefault(key(name), 0);
	}

	/** Saved form: "name:count|name:count". RuneScape names can't hold ':' or '|'. */
	String saveEgged()
	{
		StringBuilder b = new StringBuilder();
		for (Map.Entry<String, Integer> e : egged.entrySet())
		{
			if (b.length() > 0)
			{
				b.append('|');
			}
			b.append(e.getKey()).append(':').append(e.getValue());
		}
		return b.toString();
	}

	void load(String savedEgged, int savedTimesEgged)
	{
		egged.clear();
		pending.clear();
		timesEgged = Math.max(0, savedTimesEgged);
		if (savedEgged == null || savedEgged.isEmpty())
		{
			return;
		}
		for (String part : savedEgged.split("\\|"))
		{
			int c = part.lastIndexOf(':');
			if (c <= 0)
			{
				continue;
			}
			try
			{
				int n = Integer.parseInt(part.substring(c + 1));
				if (n > 0)
				{
					egged.put(part.substring(0, c), n);
				}
			}
			catch (NumberFormatException ignored)
			{
				// a hand-edited or damaged entry: skip it
			}
		}
	}

	private static String key(String name)
	{
		return name.replace('\u00A0', ' ').trim().toLowerCase();
	}
}
