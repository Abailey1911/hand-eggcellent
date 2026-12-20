package com.handegg;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.IconID;

/**
 * Players known to be ironmen, who can't be egged. The game doesn't show it on a player, so they're
 * learned from the helmet by their name when they talk, or from "Bob is an Ironman. He stands alone."
 * when an egg is refused.
 */
final class Ironmen
{
	/** Enough for a long time at the Grand Exchange without the saved list growing forever. */
	static final int MAX = 1000;

	private static final Pattern REFUSAL = Pattern.compile("^(.+?) is an? (?:\\w+ )*Iron ?(?:man|woman)\\.", Pattern.CASE_INSENSITIVE);

	private static final IconID[] HELMETS = {
		IconID.IRONMAN, IconID.ULTIMATE_IRONMAN, IconID.HARDCORE_IRONMAN,
		IconID.GROUP_IRONMAN, IconID.HARDCORE_GROUP_IRONMAN, IconID.UNRANKED_GROUP_IRONMAN,
	};

	private final Set<String> names = new LinkedHashSet<>();

	/** The player a game message says is an ironman, or null. */
	static String refusedBy(String message)
	{
		Matcher m = REFUSAL.matcher(message);
		return m.find() ? m.group(1) : null;
	}

	/** Whether a chat name, icon tags and all, has an ironman's helmet. */
	static boolean hasHelmet(String taggedName)
	{
		for (IconID icon : HELMETS)
		{
			if (taggedName.contains(icon.toString()))
			{
				return true;
			}
		}
		return false;
	}

	boolean contains(String name)
	{
		return name != null && names.contains(key(name));
	}

	/** Records what was just learned about a player. True if that's news. */
	boolean learn(String name, boolean ironman)
	{
		String k = key(name);
		if (k.isEmpty())
		{
			return false;
		}
		if (!ironman)
		{
			return names.remove(k);   // ironmen can give it up
		}
		if (!names.add(k))
		{
			return false;
		}
		if (names.size() > MAX)
		{
			Iterator<String> oldest = names.iterator();
			oldest.next();
			oldest.remove();
		}
		return true;
	}

	String save()
	{
		return String.join("|", names);
	}

	void load(String saved)
	{
		names.clear();
		if (saved != null)
		{
			for (String name : saved.split("\\|"))
			{
				learn(name, true);
			}
		}
	}

	private static String key(String name)
	{
		return name.replace('\u00A0', ' ').trim().toLowerCase();
	}
}
