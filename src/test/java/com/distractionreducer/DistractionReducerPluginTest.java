package com.distractionreducer;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import java.awt.Container;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Plays short scenes through the real plugin and checks whether the player would see a dark screen. */
public class DistractionReducerPluginTest
{
	private static final int MINING = AnimationID.HUMAN_MINING_RUNE_PICKAXE;

	private final Client client = mock(Client.class);
	private final ClientThread clientThread = mock(ClientThread.class);
	private final KeyManager keyManager = mock(KeyManager.class);
	private final ConfigManager configManager = mock(ConfigManager.class);
	/** Every setting returns its real default unless a test changes it */
	private final DistractionReducerConfig config = mock(DistractionReducerConfig.class, CALLS_REAL_METHODS);
	private final Player player = mock(Player.class);
	private final WorldView worldView = mock(WorldView.class);

	private DistractionReducerPlugin plugin;
	private DistractionReducerOverlay overlay;

	@Before
	public void setUp()
	{
		doAnswer(call ->
		{
			((Runnable) call.getArgument(0)).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));

		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getWorldView(anyInt())).thenReturn(worldView);
		when(client.getTopLevelWorldView()).thenReturn(worldView);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(99);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(99);
		when(player.getWorldView()).thenReturn(worldView);
		when(player.getLocalLocation()).thenReturn(new LocalPoint(6464, 6464, 0));
		when(worldView.getSizeX()).thenReturn(104);
		when(worldView.getSizeY()).thenReturn(104);
		standAt(3200, 3200);
		animate(-1);

		plugin = new DistractionReducerPlugin();
		overlay = new DistractionReducerOverlay(config, client);
		Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(Client.class).toInstance(client);
				bind(ClientThread.class).toInstance(clientThread);
				bind(KeyManager.class).toInstance(keyManager);
				bind(ConfigManager.class).toInstance(configManager);
				bind(OverlayManager.class).toInstance(mock(OverlayManager.class));
				bind(DistractionReducerConfig.class).toInstance(config);
				bind(DistractionReducerOverlay.class).toInstance(overlay);
			}
		}).injectMembers(plugin);
		plugin.startUp();
	}

	private void standAt(int x, int y)
	{
		when(player.getWorldLocation()).thenReturn(new WorldPoint(x, y, 0));
		when(worldView.getBaseX()).thenReturn(x - 50);
		when(worldView.getBaseY()).thenReturn(y - 50);
	}

	private void animate(int animation)
	{
		when(player.getAnimation()).thenReturn(animation);
	}

	private boolean tick()
	{
		plugin.onGameTick(new GameTick());
		return overlay.isVisible();
	}

	private boolean darkWhile(int animation)
	{
		plugin.onConfigChanged(configEvent());
		animate(animation);
		return tick();
	}

	private static ConfigChanged configEvent()
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(DistractionReducerConfig.GROUP);
		return event;
	}

	private void varbit(int id, int value)
	{
		when(client.getVarbitValue(id)).thenReturn(value);
	}

	private void hit(int type, int amount)
	{
		Hitsplat hitsplat = mock(Hitsplat.class);
		when(hitsplat.getAmount()).thenReturn(amount);
		when(hitsplat.getHitsplatType()).thenReturn(type);
		HitsplatApplied event = new HitsplatApplied();
		event.setActor(player);
		event.setHitsplat(hitsplat);
		plugin.onHitsplatApplied(event);
	}

	private void message(ChatMessageType type, String text)
	{
		ChatMessage event = new ChatMessage();
		event.setType(type);
		event.setMessage(text);
		plugin.onChatMessage(event);
	}

	private void click(String option)
	{
		MenuOptionClicked event = mock(MenuOptionClicked.class);
		when(event.getMenuOption()).thenReturn(option);
		plugin.onMenuOptionClicked(event);
	}

	private void state(GameState gameState)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(gameState);
		plugin.onGameStateChanged(event);
	}

	private NPC fight(String name)
	{
		NPC npc = mock(NPC.class);
		when(npc.getName()).thenReturn(name);
		when(player.getInteracting()).thenReturn(npc);
		return npc;
	}

	private void press(Consumer<Keybind> setting, int keyCode)
	{
		Keybind key = new Keybind(keyCode, 0);
		setting.accept(key);
		ArgumentCaptor<KeyListener> listeners = ArgumentCaptor.forClass(KeyListener.class);
		verify(keyManager, times(2)).registerKeyListener(listeners.capture());
		for (KeyListener listener : listeners.getAllValues())
		{
			listener.keyPressed(keyEvent(KeyEvent.KEY_PRESSED, keyCode));
			listener.keyReleased(keyEvent(KeyEvent.KEY_RELEASED, keyCode));
		}
	}

	private static KeyEvent keyEvent(int type, int keyCode)
	{
		return new KeyEvent(new Container(), type, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED)
		{
			@Override
			public int getExtendedKeyCode()
			{
				return keyCode;
			}
		};
	}

	private void pressPause()
	{
		press(key -> when(config.toggleHotkey()).thenReturn(key), KeyEvent.VK_F7);
	}

	private void pressBlackout()
	{
		press(key -> when(config.blackoutHotkey()).thenReturn(key), KeyEvent.VK_F8);
	}

	@Test
	public void everydaySkillingWithDefaultSettings()
	{
		for (int animation : new int[]{
			MINING,
			AnimationID.HUMAN_WOODCUTTING_GILDED_AXE,
			AnimationID.HUMAN_SPINNINGWHEEL_60,
			AnimationID.FORESTRY_CAMPFIRE_BURNING_YEW_LOGS_NOLOOP,
			AnimationID.HUMAN_FLETCHING_ADD_ARROW_TIPS,
			AnimationID.HUMAN_HERBING_VIAL_RESTART,
			AnimationID.HUMAN_XBOW_ENCHANT_ARROWTIP,
			AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL,
			AnimationID.HUMAN_GOLEM_CHISEL,
			AnimationID.HUMAN_PRAY_BLESSED_BONE_SHARDS_01,
			AnimationID.HUMAN_PICKPOCKET})
		{
			assertTrue("Animation " + animation, darkWhile(animation));
		}
		assertFalse(darkWhile(-1));
	}

	@Test
	public void combatSpellsNeverDarken()
	{
		for (int animation : new int[]{
			AnimationID.HUMAN_CASTWAVE,
			AnimationID.HUMAN_CASTSTUN,
			AnimationID.HUMAN_CASTENFEEBLE,
			AnimationID.HUMAN_CASTCRUMBLEUNDEAD,
			AnimationID.HUMAN_CASTTELEGRAB})
		{
			assertFalse("Animation " + animation, darkWhile(animation));
		}
	}

	@Test
	public void switchedOffSkillsStayClear()
	{
		when(config.mining()).thenReturn(false);
		assertFalse(darkWhile(MINING));

		when(config.crafting()).thenReturn(false);
		assertFalse("Magic must not catch battlestaves", darkWhile(AnimationID.HUMAN_BATTLESTAFF_CRAFTING));

		when(config.plankMakeSpell()).thenReturn(false);
		assertFalse(darkWhile(AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL));
	}

	@Test
	public void switchingASkillOffClearsOnTheNextTick()
	{
		assertTrue(darkWhile(MINING));
		when(config.mining()).thenReturn(false);
		plugin.onConfigChanged(configEvent());
		assertFalse(tick());
	}

	@Test
	public void activationDelayWorks()
	{
		when(config.activationDelay()).thenReturn(3);
		animate(MINING);
		assertFalse(tick());
		assertFalse(tick());
		assertTrue(tick());
	}

	@Test
	public void walkingClears()
	{
		assertTrue(darkWhile(MINING));
		standAt(3201, 3200);
		assertFalse(tick());
	}

	@Test
	public void wildernessIsClearUnlessChosen()
	{
		varbit(VarbitID.INSIDE_WILDERNESS, 1);
		assertFalse(darkWhile(MINING));
		fight("Gemstone Crab");
		animate(-1);
		assertFalse(tick());

		when(config.skillingInWilderness()).thenReturn(true);
		when(player.getInteracting()).thenReturn(null);
		assertTrue(darkWhile(MINING));
		assertFalse("Bones never darken in the Wilderness", darkWhile(AnimationID.HUMAN_BONE_SACRIFICE));

		when(config.enableWildernessOverride()).thenReturn(true);
		fight("Gemstone Crab");
		animate(-1);
		assertTrue(tick());
	}

	@Test
	public void damageClearsSkillingAtOnce()
	{
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.HEAL, 5);
		hit(HitsplatID.BLOCK_ME, 0);
		assertTrue(overlay.isVisible());

		hit(HitsplatID.DAMAGE_ME, 5);
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void damageFromAChosenMonsterDoesNotClear()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		hit(HitsplatID.DAMAGE_ME, 1);
		assertTrue(overlay.isVisible());
		assertTrue(tick());
	}

	@Test
	public void raidsAndSkillingBossesStayClear()
	{
		varbit(VarbitID.TOB_CLIENT_PARTYSTATUS, 2);
		assertFalse(darkWhile(MINING));
		varbit(VarbitID.TOB_CLIENT_PARTYSTATUS, 1);
		assertTrue(darkWhile(MINING));

		varbit(VarbitID.PLAYER_IN_GAUNTLET, 1);
		assertFalse(darkWhile(MINING));
		varbit(VarbitID.PLAYER_IN_GAUNTLET, 0);

		standAt((12126 >> 8) * 64 + 20, (12126 & 0xff) * 64 + 20);
		tick();
		assertFalse("Zalcano", darkWhile(MINING));
	}

	@Test
	public void combatMatchesNamesAndIds()
	{
		when(config.monsterNames()).thenReturn("Vyrewatch*, , sand crab");
		when(config.monsterIds()).thenReturn("42, oops, 43");
		plugin.onConfigChanged(configEvent());

		fight("Vyrewatch Sentinel");
		assertTrue(tick());

		plugin.onConfigChanged(configEvent());
		fight("<col=ff9040>Sand\u00A0Crab</col>");
		assertTrue(tick());

		plugin.onConfigChanged(configEvent());
		fight("Goblin");
		assertFalse(tick());
		fight("");
		assertFalse(tick());

		NPC byId = fight("Goblin");
		when(byId.getId()).thenReturn(43);
		assertTrue(tick());
	}

	@Test
	public void combatClearsAtLowHealth()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(30);
		assertFalse(tick());
	}

	@Test
	public void lowLevelAccountsStillGetCombatBlackout()
	{
		fight("Gemstone Crab");
		when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(20);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(20);
		assertTrue(tick());
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(10);
		assertFalse(tick());
	}

	@Test
	public void lowPrayerOnlyMattersToPlayersWhoPray()
	{
		fight("Gemstone Crab");
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(5);
		assertTrue(tick());

		when(client.getVarpValue(VarPlayerID.PRAYER0)).thenReturn(1);
		assertFalse(tick());
		when(client.getVarpValue(VarPlayerID.PRAYER0)).thenReturn(0);
		assertFalse("Still low after the prayer ran out", tick());
	}

	@Test
	public void relogDoesNotStartDark()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		state(GameState.HOPPING);
		assertFalse(overlay.isVisible());
		when(player.getInteracting()).thenReturn(null);
		state(GameState.LOGGED_IN);
		assertFalse(tick());
	}

	@Test
	public void restartingThePluginForgetsTheOldActivity()
	{
		assertTrue(darkWhile(MINING));
		plugin.shutDown();
		assertFalse(overlay.isVisible());
		animate(-1);
		plugin.startUp();
		assertFalse(tick());
	}

	@Test
	public void bankingClears()
	{
		assertTrue(darkWhile(MINING));
		when(client.getWidget(InterfaceID.BANKMAIN, 0)).thenReturn(mock(Widget.class));
		assertFalse(tick());
	}

	@Test
	public void screenshotsAreClean()
	{
		assertTrue(darkWhile(MINING));
		message(ChatMessageType.GAMEMESSAGE, "Congratulations, you've just advanced your Mining level. You are now level 50.");
		assertFalse(overlay.isVisible());

		tick();
		tick();
		assertTrue(tick());
		when(client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE)).thenReturn("Combat Task Completed!");
		plugin.onScriptPreFired(new ScriptPreFired(ScriptID.NOTIFICATION_START));
		plugin.onScriptPreFired(new ScriptPreFired(ScriptID.NOTIFICATION_DELAY));
		assertFalse(overlay.isVisible());
	}

	@Test
	public void dropsOnlyClearWhenThePlayerScreenshotsThem()
	{
		String drop = "<col=ef1020>Valuable drop: Uncut onyx (2,000,000 coins)</col>";
		assertTrue(darkWhile(MINING));
		message(ChatMessageType.GAMEMESSAGE, drop);
		assertTrue(overlay.isVisible());
		when(configManager.getConfiguration("screenshot", "valuableDrop")).thenReturn("true");
		message(ChatMessageType.GAMEMESSAGE, drop);
		assertFalse(overlay.isVisible());
	}

	@Test
	public void pauseHotkeyStopsAndResumes()
	{
		assertTrue(darkWhile(MINING));
		pressPause();
		assertFalse(overlay.isVisible());
		assertFalse(tick());
		verify(client).addChatMessage(any(), any(), any(), any());
		pressPause();
		assertTrue(tick());
	}

	@Test
	public void blackoutHotkeyWaitsForATrade()
	{
		pressBlackout();
		assertTrue(overlay.isVisible());
		for (int i = 0; i < 50; i++)
		{
			assertTrue(tick());
		}
		message(ChatMessageType.TRADEREQ, "Zezima wishes to trade with you.");
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void blackoutHotkeyRefusesInTheWilderness()
	{
		varbit(VarbitID.INSIDE_WILDERNESS, 1);
		pressBlackout();
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void sharedPickupAnimationNeedsTheRightClick()
	{
		click("Steal-from");
		click("Examine");
		assertTrue(darkWhile(AnimationID.HUMAN_PICKUPTABLE));
		click("Search");
		assertFalse(darkWhile(AnimationID.HUMAN_PICKUPTABLE));

		ItemContainer inventory = mock(ItemContainer.class);
		when(inventory.contains(ItemID.AMMO_MOULD)).thenReturn(true);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		click("Bury");
		assertFalse("Burying bones with a mould", darkWhile(AnimationID.HUMAN_PICKUPFLOOR));
		click("Make");
		assertTrue("Casting cannonballs", darkWhile(AnimationID.HUMAN_PICKUPFLOOR));
	}

	@Test
	public void bakePieIsNotConfusedWithNpcContact()
	{
		when(config.bakePie()).thenReturn(true);
		assertFalse(darkWhile(AnimationID.LUNAR_HUMAN_MAGIC_SUMMON2));
		when(player.hasSpotAnim(SpotanimID.QUEST_LUNAR_BAKEPIE_SPOTANIM)).thenReturn(true);
		assertTrue(darkWhile(AnimationID.LUNAR_HUMAN_MAGIC_SUMMON2));
	}

	@Test
	public void houseIsRecognisedFromAnotherFloorAndScannedOnce()
	{
		GameObject portal = mock(GameObject.class);
		when(portal.getId()).thenReturn(ObjectID.POH_EXIT_PORTAL);
		Tile tile = mock(Tile.class);
		when(tile.getGameObjects()).thenReturn(new GameObject[]{null, portal});
		Tile[][][] tiles = new Tile[4][104][104];
		tiles[1][60][60] = tile;
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(tiles);
		when(worldView.isInstance()).thenReturn(true);
		when(worldView.getScene()).thenReturn(scene);
		when(worldView.getInstanceTemplateChunks()).thenReturn(new int[4][13][13]);

		assertFalse(darkWhile(MINING));
		assertFalse(tick());
		verify(worldView, times(1)).getScene();
		assertTrue("Altars count inside a house", darkWhile(AnimationID.HUMAN_BONE_SACRIFICE));
		assertTrue("So do tablets", darkWhile(AnimationID.POH_CREATE_MAGIC_TABLET));

		when(config.enableInPOH()).thenReturn(true);
		assertTrue(darkWhile(MINING));
	}

	@Test
	public void playersCanAddAndIgnoreAnimations()
	{
		assertFalse(darkWhile(777));
		when(config.extraAnimationIds()).thenReturn("777, abc");
		assertTrue(darkWhile(777));
		when(config.ignoredAnimationIds()).thenReturn("777 " + MINING);
		assertFalse(darkWhile(777));
		assertFalse(darkWhile(MINING));
	}

	@Test
	public void levelUpTextIsRecognised()
	{
		assertTrue(ScreenshotTriggers.isLevelUpText("Your Hunter level is now 50."));
		assertTrue(ScreenshotTriggers.isLevelUpText("Your Hitpoints are now 99."));
		assertFalse(ScreenshotTriggers.isLevelUpText("You can't carry any more logs."));
		assertFalse(ScreenshotTriggers.isLevelUpText(null));
		assertFalse(ScreenshotTriggers.isDefaultMessage("You catch a shark."));
		assertEquals(5, CombatDetector.effectiveThreshold(30, 10));
		assertEquals(30, CombatDetector.effectiveThreshold(30, 31));
	}
}
