/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivepets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests that game events reach the right look.
 * FUNCTION: A real plugin gets a FakeGame, a pet and the events the game would send. The tests look at what
 * the overlay is showing.
 * WHY: The HD look and the original one must never play together, and the original one must still work.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PluginShowTest
{
	private static final int YOUR_SPOT = 6464;

	private final FakeGame game = new FakeGame();
	private final ImmersivePetsPlugin plugin = new ImmersivePetsPlugin();
	private boolean hd = true;
	private int animation = -1;
	private int tick = 100;
	private ItemContainer pack;
	private PetOverlay overlay;
	private Client client;
	private Player you;

	/** Logs you in with your pet out and no skills at 99. */
	@Before
	public void logIn() throws ReflectiveOperationException
	{
		game.knowEverything();
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		game.petAt(YOUR_SPOT, YOUR_SPOT);
		Player standing = game.getClient().getLocalPlayer();
		you = FakeGame.fake(Player.class, (proxy, method, args) ->
			"getAnimation".equals(method.getName()) ? (Object) animation : pass(standing, method, args));
		client = FakeGame.fake(Client.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getTickCount":
					return tick;
				case "getGameState":
					return GameState.LOGGED_IN;
				case "getLocalPlayer":
					return you;
				case "getItemContainer":
					return pack;
				default:
					return pass(game.getClient(), method, args);
			}
		});
		overlay = new PetOverlay(client, null, null);
		set("client", client);
		set("overlay", overlay);
		set("config", new ImmersivePetsConfig()
		{
			@Override
			public boolean hdLook()
			{
				return hd;
			}
		});
		sendState(GameState.LOGGED_IN);
		tick += ImmersivePetsPlugin.SETTLE_TICKS;
	}

	/** Tells the plugin that you logged in, hopped or the like. */
	private void sendState(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);
	}

	/** Passes a call on to another stand-in, with the error it throws. */
	private static Object pass(Object to, Method method, Object[] args) throws Throwable
	{
		try
		{
			return method.invoke(to, args);
		}
		catch (InvocationTargetException e)
		{
			throw e.getCause();
		}
	}

	/** Gives the plugin one of the things RuneLite would. */
	private void set(String name, Object value) throws ReflectiveOperationException
	{
		Field field = ImmersivePetsPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}

	/** Sends a game message. */
	private void sendLine(String line)
	{
		ChatMessage event = new ChatMessage();
		event.setType(ChatMessageType.GAMEMESSAGE);
		event.setMessage(line);
		plugin.onChatMessage(event);
	}

	/** Sends a skill's level, as the game does at login and at each XP drop. */
	private void sendLevel(int level)
	{
		plugin.onStatChanged(new StatChanged(Skill.MINING, 1, level, level));
	}

	/** What the HD look says now, or nothing. */
	private String words()
	{
		return overlay.getShow().getWords().getLines().isEmpty() ? ""
			: overlay.getShow().getWords().getLines().get(0).now();
	}

	/** With the HD look on, a level up plays there and nowhere else. */
	@Test
	public void theHdLookPlaysAlone()
	{
		sendLevel(71);
		assertTrue("the first level is only remembered", overlay.getShow().isQuiet());
		sendLevel(72);
		assertEquals("Mining 72!", words());
		assertTrue("no original particles", overlay.getParticles().getLive().isEmpty());
	}

	/** With it off, only the original look plays. */
	@Test
	public void theOriginalLookPlaysAlone()
	{
		hd = false;
		sendLevel(71);
		sendLevel(72);
		assertFalse("the original particles", overlay.getParticles().getLive().isEmpty());
		assertTrue("and nothing of the HD look", overlay.getShow().isQuiet());
	}

	/** Chat lines and a 99 reach the HD look with their own words. */
	@Test
	public void eachMomentHasItsWords()
	{
		sendLine("You have completed <col=ff0000>12</col> hard Treasure Trails.");
		assertEquals("Clue #12!", words());
		overlay.clear();
		sendLine("Your Zulrah kill count is: <col=ff0000>120</col>.");
		assertEquals("it ticks up to the count", "KC 117!", words());
		overlay.clear();
		sendLevel(98);
		sendLevel(99);
		assertEquals("99 Mining!", words());
	}

	/** Eating plays the snack once, at the end of the tick. */
	@Test
	public void aSnackWaitsForTheEndOfTheTick()
	{
		animation = Pets.EATING_ANIMATION;
		AnimationChanged event = new AnimationChanged();
		event.setActor(you);
		plugin.onAnimationChanged(event);
		assertTrue("not yet", overlay.getShow().isQuiet());
		plugin.onGameTick(new GameTick());
		assertEquals("Nom!", words());
		overlay.clear();
		plugin.onGameTick(new GameTick());
		assertTrue("only once", overlay.getShow().isQuiet());
	}

	/** Your pet eats the food that left your inventory. */
	@Test
	public void theSnackIsWhatYouAte() throws ReflectiveOperationException
	{
		set("food", new FoodWatch(id -> true));
		carry(385, 361);
		animation = Pets.EATING_ANIMATION;
		AnimationChanged event = new AnimationChanged();
		event.setActor(you);
		plugin.onAnimationChanged(event);
		carry(361);
		plugin.onGameTick(new GameTick());
		assertTrue("a picture of it", overlay.getShow().getLights().getLive().stream()
			.anyMatch(light -> light instanceof SnackPicture && ((SnackPicture) light).getItemId() == 385));
	}

	/** Puts these items in your inventory. */
	private void carry(int... ids)
	{
		Item[] items = Arrays.stream(ids).mapToObj(id -> new Item(id, 1)).toArray(Item[]::new);
		pack = FakeGame.fake(ItemContainer.class, (proxy, method, args) -> items);
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.INV, pack));
	}

	/** The cape is trimmed if you had another 99 before the plugin was turned on. */
	@Test
	public void anOldNinetyNineCountsToo()
	{
		sendLevel(98);
		assertEquals(0, plugin.maxedSkills());
		game.skillAt(Skill.COOKING, 99);
		sendLevel(99);
		assertEquals("Cooking and Mining", 2, plugin.maxedSkills());
	}

	/** Loading, hopping and the login screen each stop the show and put its models away. */
	@Test
	public void leavingStopsTheShow()
	{
		for (GameState state : new GameState[]
		{
			GameState.LOADING, GameState.HOPPING, GameState.LOGIN_SCREEN
		})
		{
			tick += ImmersivePetsPlugin.SETTLE_TICKS;
			startShow();
			sendState(state);
			assertStopped(state.toString());
			sendState(GameState.LOGGED_IN);
		}
	}

	/** Changing the look and turning the plugin off stop the show too. */
	@Test
	public void switchingOffStopsTheShow() throws ReflectiveOperationException
	{
		set("clientThread", new ClientThread()
		{
			@Override
			public void invokeLater(Runnable job)
			{
				job.run();
			}
		});
		Constructor<?> maker = OverlayManager.class.getDeclaredConstructors()[0];
		maker.setAccessible(true);
		set("overlayManager", maker.newInstance(new Object[maker.getParameterCount()]));
		startShow();
		ConfigChanged event = new ConfigChanged();
		event.setGroup(ImmersivePetsConfig.CONFIG_GROUP);
		event.setKey("hdLook");
		plugin.onConfigChanged(event);
		assertStopped("the look button");
		startShow();
		plugin.shutDown();
		assertStopped("turning it off");
	}

	/** Starts a level up and lets it run for a moment. */
	private void startShow()
	{
		sendLevel(71);
		sendLevel(72);
		for (int i = 0; i < 30; i++)
		{
			overlay.getShow().update(0.05);
		}
		assertTrue("models are out", game.shownCount() > 0);
	}

	private void assertStopped(String why)
	{
		assertTrue(why, overlay.getShow().isQuiet());
		assertEquals(why, 0, game.shownCount());
	}

	/** Without a pet out, nothing plays. */
	@Test
	public void noPetNoShow()
	{
		game.pickUpPet();
		sendLevel(71);
		sendLevel(72);
		assertTrue(overlay.getShow().isQuiet());
	}
}
