package com.handegg;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

/** Outline, tile, a bobbing egg and a joke above everyone with a free weapon hand. */
class HandeggOverlay extends Overlay
{
	private static final String SPLAT = "EGGED!";

	private final HandeggPlugin plugin;
	private final HandeggConfig config;
	private final ModelOutlineRenderer outliner;
	private final ItemManager itemManager;
	private BufferedImage egg;

	@Inject
	HandeggOverlay(HandeggPlugin plugin, HandeggConfig config, ModelOutlineRenderer outliner, ItemManager itemManager)
	{
		this.plugin = plugin;
		this.config = config;
		this.outliner = outliner;
		this.itemManager = itemManager;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		long now = System.currentTimeMillis();
		drawSplats(g, now);
		if (plugin.getTargets().isEmpty())
		{
			return null;
		}
		if (config.eggIcon() && egg == null)
		{
			egg = itemManager.getImage(ItemID.EASTER18_HANDEGG_LIGHT);   // loads in the background; null-safe below
		}
		for (Player p : plugin.getTargets())
		{
			String name = p.getName();
			Color color = config.easterColours()
				? Color.getHSBColor(HandeggRules.hueFor(name, now), 0.45f, 1f)
				: config.color();
			// Each player bobs on their own beat.
			int bob = (int) Math.round(Math.sin(now / 220.0 + (name == null ? 0 : name.hashCode())) * 6);

			if (config.outline())
			{
				outliner.drawOutline(p, config.outlineWidth(), color, 4);
			}
			if (config.tile())
			{
				Polygon tile = p.getCanvasTilePoly();
				if (tile != null)
				{
					OverlayUtil.renderPolygon(g, tile, color);
				}
			}
			int height = p.getLogicalHeight() + 40;
			if (config.label())
			{
				String text = config.quips() ? HandeggRules.quipFor(name, now) : config.labelText();
				if (!text.isEmpty())
				{
					Point at = p.getCanvasTextLocation(g, text, height);
					if (at != null)
					{
						OverlayUtil.renderTextLocation(g, new Point(at.getX(), at.getY() + bob), text, color);
					}
				}
				height += 40;
			}
			// Their name in white just under the joke, so players stood on one tile can be told apart.
			if (config.showName() && name != null)
			{
				String shown = name.replace(' ', ' ');
				Point at = p.getCanvasTextLocation(g, shown, p.getLogicalHeight() + 40);
				if (at != null)
				{
					int below = config.label() ? 14 : 0;
					OverlayUtil.renderTextLocation(g, new Point(at.getX(), at.getY() + bob + below), shown, Color.WHITE);
				}
			}
			if (config.eggIcon() && egg != null)
			{
				Point at = p.getCanvasImageLocation(egg, height);
				if (at != null)
				{
					OverlayUtil.renderImageLocation(g, new Point(at.getX(), at.getY() - bob), egg);
				}
			}
		}
		return null;
	}

	/** "EGGED!" in big yellow over whoever just caught your egg, rising and growing as it fades out. */
	private void drawSplats(Graphics2D g, long now)
	{
		if (plugin.getSplats().isEmpty())
		{
			return;
		}
		Font before = g.getFont();
		for (Map.Entry<Player, Long> e : plugin.getSplats().entrySet())
		{
			long left = e.getValue() - now;
			if (left <= 0)
			{
				continue;
			}
			float done = 1f - left / (float) HandeggPlugin.SPLAT_MS;   // 0 -> 1 over the pop-up's life
			g.setFont(FontManager.getRunescapeBoldFont().deriveFont(16f + 10f * done));
			Player p = e.getKey();
			Point at = p.getCanvasTextLocation(g, SPLAT, p.getLogicalHeight() + 40);
			if (at != null)
			{
				int alpha = Math.max(0, Math.min(255, (int) (255 * (1.4f - done))));
				Color yolk = new Color(255, 214, 10, alpha);
				OverlayUtil.renderTextLocation(g, new Point(at.getX(), at.getY() - (int) (30 * done)), SPLAT, yolk);
			}
		}
		g.setFont(before);
	}
}
