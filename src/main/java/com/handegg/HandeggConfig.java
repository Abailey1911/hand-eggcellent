package com.handegg;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(HandeggConfig.GROUP)
public interface HandeggConfig extends Config
{
	String GROUP = "hand-eggcellent";

	@ConfigItem(
		keyName = "onlyWithEgg",
		name = "Only with a handegg",
		description = "Only highlight while a Holy, Peaceful or Chaotic handegg is in your inventory",
		position = 1
	)
	default boolean onlyWithEgg()
	{
		return true;
	}

	@ConfigItem(
		keyName = "outline",
		name = "Outline",
		description = "Draw an outline around players with a free weapon hand",
		position = 2
	)
	default boolean outline()
	{
		return true;
	}

	@Range(min = 1, max = 6)
	@ConfigItem(
		keyName = "outlineWidth",
		name = "Outline width",
		description = "How thick the outline is",
		position = 3
	)
	default int outlineWidth()
	{
		return 2;
	}

	@ConfigItem(
		keyName = "tile",
		name = "Tile",
		description = "Also mark the tile they stand on",
		position = 4
	)
	default boolean tile()
	{
		return false;
	}

	@ConfigItem(
		keyName = "label",
		name = "Label",
		description = "Show a label above their head",
		position = 5
	)
	default boolean label()
	{
		return true;
	}

	@ConfigItem(
		keyName = "quips",
		name = "Silly quips",
		description = "Each target gets their own joke label, changing every few seconds. Off: use the label text below",
		position = 6
	)
	default boolean quips()
	{
		return true;
	}

	@ConfigItem(
		keyName = "labelText",
		name = "Label text",
		description = "What the label says when silly quips are off",
		position = 7
	)
	default String labelText()
	{
		return "Free hand!";
	}

	@ConfigItem(
		keyName = "eggIcon",
		name = "Bobbing egg",
		description = "A handegg bobs above their head",
		position = 8
	)
	default boolean eggIcon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "easterColours",
		name = "Easter colours",
		description = "Cycle through pastel colours. Off: use the colour below",
		position = 9
	)
	default boolean easterColours()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "color",
		name = "Colour",
		description = "Colour of the outline, tile and label when Easter colours are off",
		position = 10
	)
	default Color color()
	{
		return new Color(255, 215, 0);
	}

	@ConfigItem(
		keyName = "announce",
		name = "Chat messages",
		description = "Say in chat when your egg lands, or when someone eggs you",
		position = 11
	)
	default boolean announce()
	{
		return true;
	}

	@ConfigItem(
		keyName = "scoreBox",
		name = "Score box",
		description = "An egg box, shown while you have a handegg, with how many players you've egged; hover it for eggs landed and times you've been egged",
		position = 12
	)
	default boolean scoreBox()
	{
		return true;
	}

	@ConfigItem(
		keyName = "splat",
		name = "EGGED! pop-up",
		description = "Pop up EGGED! over someone who catches your egg",
		position = 13
	)
	default boolean splat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showName",
		name = "Show names",
		description = "Show each target's name under their label, to tell apart players stood on one tile",
		position = 14
	)
	default boolean showName()
	{
		return true;
	}

	@ConfigItem(
		keyName = "markMenu",
		name = "Mark in menu",
		description = "While using a handegg, colour free-hand players' names in the right-click menu and add (free hand)",
		position = 15
	)
	default boolean markMenu()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideIronmen",
		name = "Skip ironmen",
		description = "Don't highlight known ironmen. They're learned when they talk in public chat or refuse an egg",
		position = 16
	)
	default boolean hideIronmen()
	{
		return true;
	}
}
