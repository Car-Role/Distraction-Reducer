package com.distractionreducer;

import com.google.inject.Provides;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

/**
 * Feeds what happens in the game into {@link BlackoutState} and shows its answer.
 *
 * <p>All state is touched on the client thread only. Hotkeys, config changes and startup hand over to it.
 */
@PluginDescriptor(
	name = "Distraction Reducer",
	description = "Blacks out the screen while skilling to reduce distractions",
	tags = {"woodcutting", "fishing", "mining", "cooking", "herblore", "crafting", "fletching", "smithing",
		"firemaking", "magic", "sailing", "salvaging", "thieving", "hunter", "prayer", "combat", "afk",
		"skilling", "overlay"}
)
public class DistractionReducerPlugin extends Plugin
{
	/** While one of these is open the player is clicking around, so the screen stays clear */
	private static final int[] CLEARING_INTERFACES = {
		InterfaceID.Bankmain.INFINITE,
		InterfaceID.BankDepositbox.UNIVERSE,
		InterfaceID.BankDepositImp.UNIVERSE,
		InterfaceID.BankpinKeypad.UNIVERSE,
		InterfaceID.SharedBank.INFINITE,
		InterfaceID.SeedVault.INFINITY,
		InterfaceID.GeOffers.UNIVERSE,
		InterfaceID.GeCollect.UNIVERSE,
		InterfaceID.Shopmain.UNIVERSE,
		InterfaceID.Trademain.WHOLESCREEN,
		InterfaceID.Tradeconfirm.ROOT_RECT0,
		InterfaceID.SailingBoatCargohold.UNIVERSE,
	};

	/** Changing one of these does not affect what counts as an activity */
	private static final Set<String> COSMETIC_SETTINGS = Set.of(
		"overlayColor", "showChat", "showInventory", "showOrbs", "toggleHotkey", "blackoutHotkey",
		"hideOverlayForScreenshots", "clearOnDamage"
	);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private KeyManager keyManager;

	@Inject
	private DistractionReducerConfig config;

	@Inject
	private DistractionReducerOverlay overlay;

	@Inject
	private SkillingDetector skillingDetector;

	@Inject
	private AgilityDetector agilityDetector;

	@Inject
	private CombatDetector combatDetector;

	@Inject
	private ScreenshotTriggers screenshotTriggers;

	private final BlackoutState state = new BlackoutState();

	private WorldPoint lastPosition;
	private int lastBoatHealth;
	private boolean wasCrossing;
	private boolean notificationStarted;
	private boolean objectboxLoaded;

	private final HotkeyListener pauseHotkey = new HotkeyListener(() -> config.toggleHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			clientThread.invoke(DistractionReducerPlugin.this::togglePause);
		}
	};

	private final HotkeyListener blackoutHotkey = new HotkeyListener(() -> config.blackoutHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			clientThread.invoke(DistractionReducerPlugin.this::toggleManualBlackout);
		}
	};

	@Provides
	DistractionReducerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(DistractionReducerConfig.class);
	}

	@Override
	protected void startUp()
	{
		clientThread.invoke(() ->
		{
			reset();
			state.setPaused(false);
			skillingDetector.reloadConfig();
			combatDetector.reloadConfig();
		});
		overlayManager.add(overlay);
		keyManager.registerKeyListener(pauseHotkey);
		keyManager.registerKeyListener(blackoutHotkey);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		keyManager.unregisterKeyListener(pauseHotkey);
		keyManager.unregisterKeyListener(blackoutHotkey);
		clientThread.invoke(this::reset);
	}

	private void reset()
	{
		state.reset();
		skillingDetector.reset();
		agilityDetector.reset();
		wasCrossing = false;
		lastPosition = null;
		lastBoatHealth = 0;
		notificationStarted = false;
		objectboxLoaded = false;
		overlay.setVisible(false);
	}

	private void togglePause()
	{
		state.setPaused(!state.isPaused());
		if (state.isPaused())
		{
			overlay.setVisible(false);
			say("Blackout paused. Press the hotkey again to resume.");
		}
		else
		{
			say("Blackout resumed.");
		}
	}

	private void toggleManualBlackout()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (state.isManual())
		{
			endManualBlackout();
			return;
		}
		if (!isSkillingAllowedHere())
		{
			say("Blackout is not available here because other players can attack you.");
			return;
		}
		state.setManual(true);
		overlay.setVisible(true);
	}

	private void endManualBlackout()
	{
		if (state.isManual())
		{
			state.setManual(false);
			overlay.setVisible(false);
		}
	}

	private void say(String message)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		client.addChatMessage(ChatMessageType.CONSOLE, "", "Distraction Reducer: " + message, null);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!DistractionReducerConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		clientThread.invoke(() ->
		{
			skillingDetector.reloadConfig();
			combatDetector.reloadConfig();
			if (!COSMETIC_SETTINGS.contains(event.getKey()))
			{
				// Drop what the old settings were holding dark. Anything still enabled starts again.
				state.stopActivity();
			}
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOADING:
				skillingDetector.onSceneLoading();
				break;
			case LOGIN_SCREEN:
			case HOPPING:
			case CONNECTION_LOST:
				reset();
				break;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		skillingDetector.onOptionClicked(event.getMenuOption());
		agilityDetector.onClick(event.getMenuAction(), event.getId());
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (event.getActor() == client.getLocalPlayer()
			&& isAttack(event.getHitsplat())
			&& !skillingDetector.isDamagePartOfActivity(client.getLocalPlayer()))
		{
			onAttacked();
		}
	}

	private void onAttacked()
	{
		endManualBlackout();
		if (config.clearOnDamage())
		{
			state.clearForDamage();
			// Being hit is expected during a fight the player chose to look away from
			if (!state.isCombatHeld())
			{
				overlay.setVisible(false);
			}
		}
	}

	private static boolean isAttack(Hitsplat hitsplat)
	{
		// A blocked hit does no damage, but something is still attacking the player
		return hitsplat.getHitsplatType() == HitsplatID.BLOCK_ME
			|| hitsplat.getAmount() > 0 && isDamage(hitsplat.getHitsplatType());
	}

	static boolean isDamage(int hitsplatType)
	{
		switch (hitsplatType)
		{
			// Poison and disease keep ticking long after the attack that caused them
			case HitsplatID.POISON:
			case HitsplatID.DISEASE:
			case HitsplatID.HEAL:
			case HitsplatID.PRAYER_DRAIN:
			case HitsplatID.SANITY_DRAIN:
			case HitsplatID.SANITY_RESTORE:
			case HitsplatID.CYAN_UP:
			case HitsplatID.CYAN_DOWN:
				return false;
			default:
				return true;
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer())
		{
			state.stopActivity();
			state.setManual(false);
			overlay.setVisible(false);
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		switch (event.getType())
		{
			case TRADEREQ:
				endManualBlackout();
				break;
			case GAMEMESSAGE:
			case SPAM:
				if (screenshotTriggers.matchesMessage(event.getMessage()))
				{
					clearForScreenshot();
				}
				break;
		}
	}

	@Subscribe
	public void onScriptPreFired(ScriptPreFired event)
	{
		if (event.getScriptId() == ScriptID.NOTIFICATION_START)
		{
			notificationStarted = true;
		}
		else if (event.getScriptId() == ScriptID.NOTIFICATION_DELAY && notificationStarted)
		{
			// The delay script runs repeatedly while the pop-up is open, only react to the first one
			notificationStarted = false;
			if (ScreenshotTriggers.isPopupTitle(client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE)))
			{
				clearForScreenshot();
			}
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		switch (event.getGroupId())
		{
			case InterfaceID.LEVELUP_DISPLAY:
			case InterfaceID.QUESTSCROLL:
			case InterfaceID.TRAIL_REWARDSCREEN:
			case InterfaceID.BARROWS_REWARD:
			case InterfaceID.PMOON_REWARD:
			case InterfaceID.COLOSSEUM_REWARD_CHEST_2:
			case InterfaceID.RAIDS_REWARDS:
			case InterfaceID.TOB_CHESTS:
			case InterfaceID.TOA_CHESTS:
			case InterfaceID.TFA_CHESTS:
			case InterfaceID.MISC_COLLECTION:
			case InterfaceID.WILDY_LOOT_CHEST:
				clearForScreenshot();
				break;
			case InterfaceID.OBJECTBOX:
				// Some level ups use this general message box. Its text is set after it loads, so read it next tick.
				objectboxLoaded = true;
				break;
		}
	}

	private void clearForScreenshot()
	{
		if (config.hideOverlayForScreenshots())
		{
			state.clearForScreenshot();
			// RuneLite captures the next frame, which can be drawn before the next game tick
			overlay.setVisible(false);
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			overlay.setVisible(false);
			return;
		}

		if (objectboxLoaded)
		{
			objectboxLoaded = false;
			Widget text = client.getWidget(InterfaceID.Objectbox.TEXT);
			if (text != null && ScreenshotTriggers.isLevelUpText(text.getText()))
			{
				clearForScreenshot();
			}
		}

		if (hasBoatLostHealth())
		{
			onAttacked();
		}

		// If anything below fails, the screen must be left clear rather than stuck dark
		overlay.setVisible(false);
		overlay.setVisible(state.tick(observe(player)));
	}

	private BlackoutState.Sample observe(Player player)
	{
		BlackoutState.Sample sample = new BlackoutState.Sample();
		boolean moved = hasMoved(player);
		boolean crossing = agilityDetector.isCrossing(player.getWorldLocation(), player.getAnimation() != -1);
		// Dying ends every activity, like moving does. So does the end of an agility stretch, which needs a click.
		sample.moving = moved && !crossing || wasCrossing && !crossing || player.isDead();
		wasCrossing = crossing;
		sample.interfaceOpen = isClearingInterfaceOpen();
		sample.skillingAllowed = isSkillingAllowedHere();
		sample.fighting = combatDetector.isFightingTarget(player);
		sample.fightingOther = combatDetector.isFightingOther(player);
		// Darts and bolts can be fletched in the middle of a fight
		sample.skilling = crossing || skillingDetector.isSkilling(player)
			&& !(sample.fightingOther && SkillingAnimations.FLETCHING.contains(player.getAnimation()));
		sample.combatAllowed = combatDetector.isSafeToLookAway()
			&& (config.enableWildernessOverride() || !skillingDetector.isInPvpArea());
		sample.activationDelay = config.activationDelay();
		sample.restoreDelay = config.restoreDelay();
		sample.combatRestoreDelay = config.combatRestoreDelay();
		return sample;
	}

	private boolean isSkillingAllowedHere()
	{
		return config.skillingInWilderness() || !skillingDetector.isInPvpArea();
	}

	private boolean hasMoved(Player player)
	{
		WorldPoint position = player.getWorldLocation();
		boolean moved = lastPosition != null && !lastPosition.equals(position);
		lastPosition = position;
		return moved;
	}

	/** Sea creatures attack the boat instead of the player, so there is no hitsplat to react to. */
	private boolean hasBoatLostHealth()
	{
		int health = client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_HP);
		boolean lost = health < lastBoatHealth;
		lastBoatHealth = health;
		return lost;
	}

	private boolean isClearingInterfaceOpen()
	{
		for (int componentId : CLEARING_INTERFACES)
		{
			Widget root = client.getWidget(componentId);
			if (root != null && !root.isHidden())
			{
				return true;
			}
		}
		return false;
	}
}
