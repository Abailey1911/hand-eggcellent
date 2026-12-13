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

	/** Opens the chat line when your egg lands; picked by how many you've landed so they take turns. */
	static final String[] CHEERS = {
		"Egg-cellent!",
		"Bullseye!",
		"Yolk's on them!",
		"Shell shocked!",
		"Sunny side up!",
		"Direct hit!",
		"Eggs-quisite throw!",
	};

	/** Opens the chat line when someone's egg lands in your hand. */
	static final String[] GOT_EGGED = {
		"Splat! You got egged.",
		"Incoming! You got egged.",
		"You've been egged!",
		"Someone egged you. Rude.",
		"Caught one. With your face, mostly.",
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

	/** "Egg-cellent! You egged Zezima (2nd time). Players egged: 12, eggs landed: 17" */
	static String landedMessage(String name, int timesThem, int players, int eggs)
	{
		String who = name == null ? "someone" : name.replace('\u00A0', ' ');
		String again = timesThem > 1 ? " (" + ordinal(timesThem) + " time)" : "";
		return CHEERS[Math.floorMod(eggs - 1, CHEERS.length)] + " You egged " + who + again
			+ ". Players egged: " + players + ", eggs landed: " + eggs;
	}

	/** "Splat! You got egged. That's 3 times now." */
	static String caughtMessage(int times)
	{
		return GOT_EGGED[Math.floorMod(times - 1, GOT_EGGED.length)]
			+ (times == 1 ? " That's your first!" : " That's " + times + " times now.");
	}

	/** 1st, 2nd, 3rd, 4th ... 11th, 12th, 13th ... 21st. */
	static String ordinal(int n)
	{
		int mod100 = n % 100;
		if (mod100 >= 11 && mod100 <= 13)
		{
			return n + "th";
		}
		switch (n % 10)
		{
			case 1:
				return n + "st";
			case 2:
				return n + "nd";
			case 3:
				return n + "rd";
			default:
				return n + "th";
		}
	}

	static boolean isHandegg(int itemId)
	{
		return HANDEGGS.contains(itemId);
	}
}
