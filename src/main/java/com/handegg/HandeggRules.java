package com.handegg;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * The rules, kept apart from the client so they can be tested. From the wiki: a player catches a
 * thrown handegg only if their right hand is free, and it lands in their weapon slot.
 */
final class HandeggRules
{
	/** The three 2018 Easter handeggs: holy, peaceful and chaotic. */
	static final Set<Integer> HANDEGGS = ImmutableSet.of(
		ItemID.EASTER18_HANDEGG_LIGHT,
		ItemID.EASTER18_HANDEGG_BALANCE,
		ItemID.EASTER18_HANDEGG_CHAOS);

	/** Said above a target's head. Each player gets their own, and it moves on every few seconds. */
	static final String[] QUIPS = {
		"Hands free! Egg me!",
		"Catch, butterfingers!",
		"Open for eggs",
		"Ready to be egged",
		"Yolk's on you",
		"Shell yeah!",
		"Egg-cellent target",
		"Unarmed & egg-sposed",
		"Holding nothing but dreams",
		"Free hand, free egg",
		"Certified egg catcher",
		"Egg them. Egg them now.",
		"No weapon? No problem.",
		"Incoming omelette",
		"Hand vacancy: 1",
	};

	/** How long each quip stays up. */
	static final long QUIP_MS = 4000;

	private HandeggRules()
	{
	}

	/** The quip for this player at this moment: players differ, and each one cycles over time. */
	static String quipFor(String name, long nowMs)
	{
		long start = name == null ? 0 : name.hashCode();
		return QUIPS[(int) Math.floorMod(start + nowMs / QUIP_MS, (long) QUIPS.length)];
	}

	/** Pastel Easter colours: the hue drifts with time, offset per player so a crowd isn't one colour. */
	static float hueFor(String name, long nowMs)
	{
		long start = name == null ? 0 : name.hashCode();
		return Math.floorMod(start + nowMs / 12, 1000L) / 1000f;
	}

	/** True when nothing is in the weapon slot (the client reports -1 for an empty slot). */
	static boolean handFree(int weaponItemId)
	{
		return weaponItemId < 0;
	}

	static boolean isHandegg(int itemId)
	{
		return HANDEGGS.contains(itemId);
	}
}
