package com.handegg;

import java.awt.Color;
import java.awt.image.BufferedImage;
import net.runelite.client.ui.overlay.infobox.InfoBox;

/** The egg score: players egged on the box, the rest in its tooltip. */
class EggScoreBox extends InfoBox
{
	private final HandeggPlugin plugin;
	private final HandeggConfig config;

	EggScoreBox(BufferedImage image, HandeggPlugin plugin, HandeggConfig config)
	{
		super(image, plugin);
		this.plugin = plugin;
		this.config = config;
	}

	/** Shown while you carry a handegg, or once there's a score to show. */
	@Override
	public boolean render()
	{
		EggTracker t = plugin.getTracker();
		return config.scoreBox() && (plugin.haveEgg() || t.playersEgged() > 0 || t.getTimesEgged() > 0);
	}

	@Override
	public String getText()
	{
		return String.valueOf(plugin.getTracker().playersEgged());
	}

	@Override
	public Color getTextColor()
	{
		return new Color(255, 215, 0);
	}

	@Override
	public String getTooltip()
	{
		EggTracker t = plugin.getTracker();
		return "Hand Eggcellent</br>Players egged: " + t.playersEgged()
			+ "</br>Eggs landed: " + t.eggsLanded()
			+ "</br>Times you've been egged: " + t.getTimesEgged();
	}
}
