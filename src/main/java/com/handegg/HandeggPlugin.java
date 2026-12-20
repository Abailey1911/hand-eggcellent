package com.handegg;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import lombok.Getter;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.WorldType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.kit.KitType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.InfoBoxMenuClicked;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Hand Eggcellent",
	description = "Highlights players with a free weapon hand, so they can catch a thrown handegg, and keeps score",
	tags = {"handegg", "easter", "egg", "throw", "highlight", "fun"}
)
public class HandeggPlugin extends Plugin
{
	/** How long the "EGGED!" pop-up stays over someone who just caught your egg. */
	static final long SPLAT_MS = 3000;

	private static final String KEY_EGGED = "eggedPlayers";
	private static final String KEY_TIMES_EGGED = "timesEgged";
	private static final String KEY_IRONMEN = "ironmen";
	private static final String RESET = "Reset";
	private static final String SCORE = "Egg score";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private HandeggConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private HandeggOverlay overlay;

	@Inject
	private InfoBoxManager infoBoxManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ChatMessageManager chatMessageManager;

	/** Every other player in view, kept from spawn and despawn events. */
	private final Set<Player> players = new HashSet<>();

	/** Players whose weapon hand is free, rebuilt each tick. Empty when the plugin is idle. */
	@Getter
	private List<Player> targets = Collections.emptyList();

	/** Players who just caught your egg -> when their "EGGED!" pop-up ends. */
	@Getter
	private final Map<Player, Long> splats = new HashMap<>();

	@Getter
	private final EggTracker tracker = new EggTracker();

	private final Ironmen ironmen = new Ironmen();

	private int invEggs;

	/** A handegg is in your weapon slot. */
	@Getter
	private boolean holdingEgg;

	private EggScoreBox scoreBox;

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		BufferedImage egg = itemManager.getImage(ItemID.EASTER18_HANDEGG_LIGHT);
		scoreBox = new EggScoreBox(egg, this, config);
		scoreBox.getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_INFOBOX, RESET, SCORE));
		infoBoxManager.addInfoBox(scoreBox);
		clientThread.invoke(() ->
		{
			ironmen.load(configManager.getConfiguration(HandeggConfig.GROUP, KEY_IRONMEN));
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				players.clear();
				for (Player p : client.getTopLevelWorldView().players())
				{
					if (p != null && p != client.getLocalPlayer())
					{
						players.add(p);
					}
				}
				invEggs = countEggs(client.getItemContainer(InventoryID.INV));
				loadScore();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		infoBoxManager.removeInfoBox(scoreBox);
		scoreBox = null;
		players.clear();
		splats.clear();
		targets = Collections.emptyList();
		invEggs = 0;
		holdingEgg = false;
		tracker.load("", 0);
		tracker.resetSelf();
	}

	boolean haveEgg()
	{
		return invEggs > 0;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		GameState s = e.getGameState();
		if (s == GameState.LOGIN_SCREEN || s == GameState.HOPPING || s == GameState.LOADING)
		{
			tracker.resetSelf();
		}
		if (s == GameState.LOGIN_SCREEN || s == GameState.HOPPING)
		{
			players.clear();
			splats.clear();
			targets = Collections.emptyList();
		}
	}

	/** Scores are kept per RuneScape account. */
	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged e)
	{
		loadScore();
	}

	@Subscribe
	public void onPlayerSpawned(PlayerSpawned e)
	{
		if (e.getPlayer() != client.getLocalPlayer())
		{
			players.add(e.getPlayer());
		}
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned e)
	{
		players.remove(e.getPlayer());
		splats.remove(e.getPlayer());
		if (targets.contains(e.getPlayer()))
		{
			List<Player> left = new ArrayList<>(targets);
			left.remove(e.getPlayer());
			targets = left;
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged e)
	{
		if (e.getContainerId() == InventoryID.INV)
		{
			invEggs = countEggs(e.getItemContainer());
		}
	}

	/**
	 * While a handegg is selected, colour the names of free-hand players in the right-click menu and tag
	 * them, so the right one can be picked out of a stack. Nothing is moved or removed: the Plugin Hub
	 * does not allow reordering or hiding menu options by who a player is.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded e)
	{
		MenuEntry entry = e.getMenuEntry();
		MenuAction a = entry.getType();
		if (!config.markMenu() || targets.isEmpty()
			|| (a != MenuAction.WIDGET_TARGET_ON_PLAYER && a != MenuAction.ITEM_USE_ON_PLAYER))
		{
			return;
		}
		Player p = entry.getPlayer();
		Widget selected = client.getSelectedWidget();
		if (p == null || !targets.contains(p) || selected == null || !HandeggRules.isHandegg(selected.getItemId()))
		{
			return;
		}
		String target = entry.getTarget();
		int arrow = target.lastIndexOf("-> ");
		if (arrow < 0 || p.getName() == null)
		{
			return;
		}
		Color c = config.easterColours()
			? Color.getHSBColor(HandeggRules.hueFor(p.getName(), System.currentTimeMillis()), 0.45f, 1f)
			: config.color();
		entry.setTarget(target.substring(0, arrow + 3)
			+ ColorUtil.wrapWithColorTag(p.getName() + " (free hand)", c));
	}

	/** Learns who is an ironman: from the helmet by their name when they talk, or when they refuse an egg. */
	@Subscribe
	public void onChatMessage(ChatMessage e)
	{
		String name = null;
		boolean ironman = true;
		if (e.getType() == ChatMessageType.GAMEMESSAGE)
		{
			name = Ironmen.refusedBy(Text.removeTags(e.getMessage()));
		}
		else if (e.getType() == ChatMessageType.PUBLICCHAT || e.getType() == ChatMessageType.MODCHAT)
		{
			name = Text.removeTags(e.getName());
			ironman = Ironmen.hasHelmet(e.getName());
		}
		if (name != null && ironmen.learn(name, ironman))
		{
			configManager.setConfiguration(HandeggConfig.GROUP, KEY_IRONMEN, ironmen.save());
		}
	}

	/** "Use handegg -> player": remember who it was aimed at, to see if they catch it. */
	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked e)
	{
		MenuAction a = e.getMenuAction();
		if (a != MenuAction.WIDGET_TARGET_ON_PLAYER && a != MenuAction.ITEM_USE_ON_PLAYER)
		{
			return;
		}
		Player target = e.getMenuEntry().getPlayer();
		Widget selected = client.getSelectedWidget();
		int item = selected != null ? selected.getItemId() : e.getMenuEntry().getItemId();
		if (target != null && HandeggRules.isHandegg(item))
		{
			PlayerComposition c = target.getPlayerComposition();
			int weaponNow = c == null ? Integer.MAX_VALUE : c.getEquipmentId(KitType.WEAPON);   // unknown: not free
			tracker.throwAt(target.getName(), weaponNow, client.getTickCount());
		}
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		int tick = client.getTickCount();
		scoreEggs(tick);
		long now = System.currentTimeMillis();
		splats.values().removeIf(until -> until < now);

		if ((config.onlyWithEgg() && !haveEgg()) || inPvp())
		{
			targets = Collections.emptyList();
			return;
		}
		List<Player> free = new ArrayList<>();
		for (Player p : players)
		{
			if (config.hideIronmen() && ironmen.contains(p.getName()))
			{
				continue;
			}
			PlayerComposition c = p.getPlayerComposition();
			if (c != null && HandeggRules.handFree(c.getEquipmentId(KitType.WEAPON)))
			{
				free.add(p);
			}
		}
		targets = free;
	}

	private void scoreEggs(int tick)
	{
		boolean changed = false;
		for (Player p : players)
		{
			if (!tracker.isPending(p.getName()))
			{
				continue;
			}
			PlayerComposition c = p.getPlayerComposition();
			int n = c == null ? 0 : tracker.seen(p.getName(), c.getEquipmentId(KitType.WEAPON), tick);
			if (n > 0)
			{
				changed = true;
				if (config.splat())
				{
					splats.put(p, System.currentTimeMillis() + SPLAT_MS);
				}
				say(HandeggRules.landedMessage(p.getName(), n, tracker.playersEgged(), tracker.eggsLanded()));
			}
		}
		tracker.expire(tick);

		Player me = client.getLocalPlayer();
		PlayerComposition mine = me == null ? null : me.getPlayerComposition();
		holdingEgg = mine != null && HandeggRules.isHandegg(mine.getEquipmentId(KitType.WEAPON));
		if (mine != null && tracker.selfTick(mine.getEquipmentId(KitType.WEAPON), invEggs))
		{
			changed = true;
			say(HandeggRules.caughtMessage(tracker.getTimesEgged()));
		}
		if (changed)
		{
			saveScore();
		}
	}

	/** Right-click the egg box, "Reset Egg score": asks first, then wipes this account's score. */
	@Subscribe
	public void onInfoBoxMenuClicked(InfoBoxMenuClicked e)
	{
		if (e.getInfoBox() != scoreBox || !RESET.equals(e.getEntry().getOption()))
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			int answer = JOptionPane.showConfirmDialog(client.getCanvas(),
				"Reset your egg score? Players egged, eggs landed and times you've been egged all go back to 0.",
				"Hand Eggcellent", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (answer == JOptionPane.YES_OPTION)
			{
				clientThread.invoke(() ->
				{
					tracker.load("", 0);
					tracker.resetSelf();
					saveScore();
					say("Egg score reset. Fresh basket!");
				});
			}
		});
	}

	private void say(String text)
	{
		if (!config.announce())
		{
			return;
		}
		String msg = new ChatMessageBuilder().append(ChatColorType.HIGHLIGHT).append(text).build();
		chatMessageManager.queue(QueuedMessage.builder().type(ChatMessageType.CONSOLE).runeLiteFormattedMessage(msg).build());
	}

	private void loadScore()
	{
		String egged = configManager.getRSProfileConfiguration(HandeggConfig.GROUP, KEY_EGGED);
		String times = configManager.getRSProfileConfiguration(HandeggConfig.GROUP, KEY_TIMES_EGGED);
		int t = 0;
		try
		{
			t = times == null ? 0 : Integer.parseInt(times);
		}
		catch (NumberFormatException ignored)
		{
			// leave it at zero
		}
		tracker.load(egged, t);
		tracker.resetSelf();
	}

	private void saveScore()
	{
		configManager.setRSProfileConfiguration(HandeggConfig.GROUP, KEY_EGGED, tracker.saveEgged());
		configManager.setRSProfileConfiguration(HandeggConfig.GROUP, KEY_TIMES_EGGED, tracker.getTimesEgged());
	}

	/**
	 * Off in the Wilderness and on PvP worlds: showing who is unarmed there would be PvP scouting,
	 * which the Plugin Hub does not allow.
	 */
	private boolean inPvp()
	{
		return WorldType.isPvpWorld(client.getWorldType())
			|| client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1
			|| client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
	}

	private static int countEggs(ItemContainer inv)
	{
		int n = 0;
		if (inv != null)
		{
			for (Item item : inv.getItems())
			{
				if (HandeggRules.isHandegg(item.getId()))
				{
					n += Math.max(1, item.getQuantity());
				}
			}
		}
		return n;
	}

	@Provides
	HandeggConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(HandeggConfig.class);
	}
}
