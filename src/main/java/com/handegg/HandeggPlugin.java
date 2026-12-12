package com.handegg;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.WorldType;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Hand Eggcellent",
	description = "Highlights players with a free weapon hand, so they can catch a thrown handegg",
	tags = {"handegg", "easter", "egg", "throw", "highlight", "fun"}
)
public class HandeggPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private HandeggConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private HandeggOverlay overlay;

	/** Every other player in view, kept from spawn and despawn events. */
	private final Set<Player> players = new HashSet<>();

	/** Players whose weapon hand is free, rebuilt each tick. Empty when the plugin is idle. */
	@Getter
	private List<Player> targets = Collections.emptyList();

	private boolean haveEgg;

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		clientThread.invoke(() ->
		{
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
				haveEgg = inventoryHasEgg(client.getItemContainer(InventoryID.INV));
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		players.clear();
		targets = Collections.emptyList();
		haveEgg = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		if (e.getGameState() == GameState.LOGIN_SCREEN || e.getGameState() == GameState.HOPPING)
		{
			players.clear();
			targets = Collections.emptyList();
		}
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
			haveEgg = inventoryHasEgg(e.getItemContainer());
		}
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		if ((config.onlyWithEgg() && !haveEgg) || inPvp())
		{
			targets = Collections.emptyList();
			return;
		}
		List<Player> free = new ArrayList<>();
		for (Player p : players)
		{
			PlayerComposition c = p.getPlayerComposition();
			if (c != null && HandeggRules.handFree(c.getEquipmentId(KitType.WEAPON)))
			{
				free.add(p);
			}
		}
		targets = free;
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

	private static boolean inventoryHasEgg(ItemContainer inv)
	{
		if (inv == null)
		{
			return false;
		}
		for (Item item : inv.getItems())
		{
			if (HandeggRules.isHandegg(item.getId()))
			{
				return true;
			}
		}
		return false;
	}

	@Provides
	HandeggConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(HandeggConfig.class);
	}
}
