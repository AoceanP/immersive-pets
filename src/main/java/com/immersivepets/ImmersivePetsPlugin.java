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

import com.google.inject.Provides;
import com.immersivepets.kit.core.Checks;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Objects;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Immersive Pets: your real pet (the follower you got as a drop) reacts to what you do.
 * FUNCTION: Each game event becomes a Pets.Reaction, which react() plays around your pet:
 * - onStatChanged(): a real level up celebrates, and a 99 throws a party;
 * - onChatMessage(): quests, new collection log slots, clues, kill counts, personal bests and new pets;
 * - onNpcLootReceived(): a valuable drop makes your pet gasp, more for bigger drops;
 * - onActorDeath(): your death makes it sad, and onGameTick() makes it glad once you're back;
 * - onAnimationChanged(): eating or drinking gives it a snack;
 * - onGameTick(): worry at low HP, cheers in boss fights, and falling asleep or waking up.
 * Your pet is found every time with client.getFollower(). With no pet out, nothing plays.
 * WHY: Pets just follow you around. This makes yours feel like it's sharing the adventure. It only reacts to
 * things the game already shows you, changes nothing in the game, and only you can see it.
 * PRE: RuneLite starts and stops it; every game event arrives on the client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
@PluginDescriptor(
	name = "Immersive Pets",
	description = "Visual only: your pet celebrates level ups, gasps at drops, cheers at bosses and naps when AFK",
	tags = {"immersive", "pet", "pets", "follower", "celebrate", "level", "drop", "boss", "afk", "visual"}
)
public class ImmersivePetsPlugin extends Plugin
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersivePetsPlugin.class);

	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String PLUGIN_VERSION = "1.1.0";
	/** The size of the blank sidebar icon used if the real one can't be loaded. */
	static final int FALLBACK_ICON_PIXELS = 16;
	/** Where the sidebar button sits among the others; higher goes lower down. */
	static final int PANEL_PRIORITY = 9;
	/** Percent to a multiplier: the Effect size slider is in percent. A double, unlike Pets.PERCENT, so dividing by it
	 * keeps the fraction. */
	static final double PERCENT = 100.0;
	/** Milliseconds in one second, for turning the idle timers into seconds. */
	static final double MILLIS_PER_SECOND = 1000.0;
	/** The animation id the game uses for "doing nothing". */
	static final int IDLE_ANIMATION = -1;

	/** Effects burst from this part of your pet's height: about the middle of it. */
	static final double BODY_HEIGHT = 0.5;
	/** Where effects burst from when your pet's height isn't known: the middle of a small pet, in local units. */
	static final int FALLBACK_BODY_HEIGHT = 50;
	/** Pops start this far above your pet's head, in local units. */
	static final int POP_GAP = 20;
	/** Your pet's head height when its real height isn't known, in local units; pops start POP_GAP above it. */
	static final int FALLBACK_HEIGHT = 100;

	/** After logging in or hopping, stats settle for this many ticks before reactions count. */
	static final int SETTLE_TICKS = 3;
	/** While you fight a boss, your pet cheers every this many ticks (about 5 seconds). */
	static final int CHEER_TICKS = 8;
	/** While asleep, a new "Zz" drifts up every this many ticks. */
	static final int SNORE_TICKS = 4;
	/** A new snack can't start until this many ticks after the last, so one meal is one snack. */
	static final int SNACK_TICKS = 3;
	/** After dying, your pet waits at least this many ticks, and for your HP to be back, before it's glad. */
	static final int RESPAWN_TICKS = 2;
	/** No tick yet: a "last time" that's long ago, but far enough from the edge that subtracting can't overflow. */
	static final int NEVER = Integer.MIN_VALUE / 2;
	/** The previews' kill count, and how many skills are 99 in the preview of a 99. */
	static final int PREVIEW_KILLS = 250;
	static final int PREVIEW_MAXED_SKILLS = 2;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ImmersivePetsConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private PetOverlay overlay;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ItemManager itemManager;

	private NavigationButton navButton;
	private PetPanel panel;
	// Each skill's real level as last seen, or 0 before it's been read since logging in.
	private final int[] levels = new int[Skill.values().length];
	// Follows your HP to decide when your pet starts and stops worrying.
	private final Pets.Worry worry = new Pets.Worry();
	// Reactions count from this tick on; set a few ticks after logging in so loading stats don't celebrate.
	private int settledFrom = Integer.MAX_VALUE;
	// True from the moment you die until your pet is glad you're back, and the tick you died on.
	private boolean dead;
	private int diedOn = NEVER;
	// Whether your pet is asleep, where you stood last tick, and the last tick it snored, cheered or snacked.
	private boolean asleep;
	private WorldPoint lastSpot;
	private int lastSnore = NEVER;
	private int lastCheer = NEVER;
	private int lastSnack = NEVER;
	/** Knows what you just ate, and whether the HD look still has to show it this tick. */
	private final FoodWatch food = new FoodWatch(this::isFood);
	private boolean snackDue;
	// The pet and mood the panel shows, so it's only updated when one changes.
	private String shownPet;
	private String shownMood;
	// This session's counts for the panel.
	private int celebrated;
	private int gasped;
	private int cheered;
	private int napped;

	/**
	 * WHAT: Runs a piece of the plugin and catches anything unexpected, so one surprise can't break the game client.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException (a bug, or game data that wasn't what we
	 * expected) is caught and logged at debug level with what, the name of the step, so it can be traced without
	 * filling anyone's log. Errors like running out of memory are not caught; those should never be hidden.
	 * How to read one of its log lines:
	 * - "Skipped onGameTick after an error" names the step that was skipped;
	 * - the exception message under it says what went wrong, often naming a bad value (from Checks);
	 * - the stack trace under that shows which method it happened in.
	 * WHY: Every event and panel button goes through here. It's a visual-only plugin, so the right response to a
	 * surprise is to skip that one reaction and carry on.
	 * PRE: what names the step, for the log.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	static void safely(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped {} after an error", what, e);
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin on the client thread, inside safely().
	 * FUNCTION: clientThread.invokeLater() moves the job to the client thread, where game data may be read, and
	 * safely() catches anything unexpected there.
	 * WHY: The panel's buttons run on Swing's thread, and game data may only be read on the client thread.
	 * PRE: Any thread.
	 * POST: The job is queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void onClientThread(String what, Runnable job)
	{
		clientThread.invokeLater(() -> safely(what, job));
	}

	/**
	 * WHAT: Gives RuneLite the plugin's settings.
	 * FUNCTION: configManager.getConfig(ImmersivePetsConfig.class) makes the settings object, and @Provides lets
	 * RuneLite hand it to anything that asks.
	 * WHY: That's how the plugin reads your choices.
	 * PRE: Called by RuneLite's injector.
	 * POST: Nothing changes.
	 * RETURN: the settings
	 * THROWS: Nothing.
	 */
	@Provides
	ImmersivePetsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersivePetsConfig.class);
	}

	/**
	 * WHAT: The sidebar button's picture, or a blank one if it can't be loaded.
	 * FUNCTION: ImageUtil.loadImageResource(getClass(), "panel_icon.png") reads the picture from the plugin's jar. If
	 * that throws, the error is logged at debug level; if it throws or gives null, a blank FALLBACK_ICON_PIXELS square
	 * is returned instead.
	 * WHY: A missing or broken picture should cost you the icon, not the whole plugin failing to start.
	 * PRE: Called from startUp().
	 * POST: Nothing changes.
	 * RETURN: the icon, never null
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private BufferedImage panelIcon()
	{
		try
		{
			BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
			if (icon != null)
			{
				return icon;
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not load the sidebar icon", e);
		}
		return new BufferedImage(FALLBACK_ICON_PIXELS, FALLBACK_ICON_PIXELS, BufferedImage.TYPE_INT_ARGB);
	}

	/**
	 * WHAT: Starts the plugin.
	 * FUNCTION: In order:
	 * 1. adds the overlay;
	 * 2. builds the sidebar panel and its NavigationButton, shown if config.showPanel() is on;
	 * 3. starts fresh with resetState(), then lets the first readings settle like a fresh login and looks at the food
	 *    you already have.
	 * WHY: RuneLite calls this when the plugin is turned on.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		panel = new PetPanel(this, config, configManager);
		navButton = NavigationButton.builder()
			.tooltip("Immersive Pets")
			.icon(panelIcon())
			.priority(PANEL_PRIORITY)
			.panel(panel)
			.build();
		if (config.showPanel())
		{
			clientToolbar.addNavigation(navButton);
		}
		resetState();
		// Turned on while already logged in: let the first readings settle like a fresh login.
		onClientThread("startUp", () ->
		{
			settledFrom = client.getTickCount() + SETTLE_TICKS;
			ItemContainer pack = client.getItemContainer(InventoryID.INV);
			if (pack != null)
			{
				food.look(pack.getItems());
			}
		});
	}

	/**
	 * WHAT: Stops the plugin and removes everything it made.
	 * FUNCTION: It removes the overlay and the sidebar button, then clears the overlay and the HD
	 * look's models on the client thread with onClientThread().
	 * WHY: Turning the plugin off must leave nothing behind.
	 * PRE: Called by RuneLite.
	 * POST: Nothing the plugin made is left showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		onClientThread("shutDown", () ->
		{
			overlay.clear();
			overlay.getShow().shutDown();
		});
	}

	/**
	 * WHAT: Starts fresh: no levels read yet, no worry, not dead, not asleep, and reactions wait for stats to settle.
	 * FUNCTION: It zeroes every remembered level, resets the worry, and clears the death, sleep and timing state.
	 * WHY: Old readings from before a logout or hop would make the first new ones look like level ups.
	 * PRE: None.
	 * POST: The next ticks take fresh readings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void resetState()
	{
		Arrays.fill(levels, 0);
		worry.reset();
		settledFrom = Integer.MAX_VALUE;
		dead = false;
		diedOn = NEVER;
		asleep = false;
		lastSpot = null;
		lastSnore = NEVER;
		lastCheer = NEVER;
		lastSnack = NEVER;
		food.clear();
		snackDue = false;
	}

	/**
	 * WHAT: Clears effects when you log out, hop or load a new area, and lets stats settle after a login.
	 * FUNCTION: It handles three cases:
	 * - LOGGED_IN starts the settle countdown, SETTLE_TICKS long;
	 * - LOADING (a new area) only clears the overlay, since everything drawn belongs to the old area;
	 * - anything else (the login screen, hopping) clears the overlay and calls resetState().
	 * WHY: Your levels arrive all at once after a login, which would otherwise look like a pile of level ups.
	 * PRE: Client thread.
	 * POST: Effects are cleared, or the settle countdown has started.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		safely("onGameStateChanged", () ->
		{
			GameState state = event.getGameState();
			if (state == GameState.LOGGED_IN)
			{
				settledFrom = client.getTickCount() + SETTLE_TICKS;
				return;
			}
			overlay.clear();
			if (state != GameState.LOADING)
			{
				resetState();
			}
		});
	}

	/**
	 * WHAT: Whether reactions count yet.
	 * FUNCTION: True once the tick count has reached settledFrom.
	 * WHY: Right after logging in, stats and chat lines arrive that aren't new moments.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when reactions count
	 * THROWS: Nothing.
	 */
	private boolean settled()
	{
		return client.getTickCount() >= settledFrom;
	}

	/**
	 * WHAT: Celebrates a real level up.
	 * FUNCTION: In order:
	 * 1. Pets.levelUp() compares the new real level with the one remembered for that skill.
	 * 2. The new level is always remembered.
	 * 3. A level up (or a 99) plays its reaction, if stats have settled and Celebrate is on. The words name the skill
	 *    and level, like "Mining 72!" or "99 Mining!".
	 * WHY: StatChanged fires for every XP drop, but only a real level going up is worth a party. Boosts don't count,
	 * since getLevel() is the real level.
	 * PRE: Client thread.
	 * POST: The skill's level is remembered; a reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		safely("onStatChanged", () ->
		{
			Skill skill = event.getSkill();
			int index = skill.ordinal();
			int level = event.getLevel();
			Pets.LevelUp kind = Pets.levelUp(levels[index], level);
			levels[index] = level;
			if (kind == Pets.LevelUp.NONE || !settled() || !config.celebrate())
			{
				return;
			}
			if (kind == Pets.LevelUp.MAX)
			{
				react(new Moment(Pets.Reaction.MAX_LEVEL, Pets.MAX_LEVEL + " " + skill.getName() + "!")
					.cape(SkillCape.of(skill), maxedSkills()), 1, false);
			}
			else
			{
				react(Pets.Reaction.LEVEL_UP, skill.getName() + " " + level + "!", 1);
			}
		});
	}

	/**
	 * WHAT: How many of your skills are 99.
	 * FUNCTION: Counts the skills whose real level is Pets.MAX_LEVEL, as remembered or as the game has it now.
	 * WHY: With more than one, a skill cape is trimmed. The remembered levels alone aren't enough: they only hold the
	 * skills you trained since the plugin was turned on.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the number of skills
	 * THROWS: Nothing.
	 */
	int maxedSkills()
	{
		return (int) Arrays.stream(Skill.values())
			.filter(skill -> Math.max(levels[skill.ordinal()], client.getRealSkillLevel(skill)) >= Pets.MAX_LEVEL)
			.count();
	}

	/**
	 * WHAT: Reacts to the game's chat lines for big moments.
	 * FUNCTION: Only game messages count, and only once stats have settled. Colour tags are removed with
	 * Text.removeTags(), then the line is checked in this order, and the first match plays:
	 * 1. celebrateLine(): a new pet, a quest, a new collection log slot or a finished clue, under Celebrate;
	 * 2. a new personal best, then a kill count, under Boss cheer.
	 * WHY: These moments only show up as chat lines; there's no other event for them.
	 * PRE: Client thread.
	 * POST: A reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		safely("onChatMessage", () ->
		{
			if (event.getType() != ChatMessageType.GAMEMESSAGE || !settled())
			{
				return;
			}
			String line = Text.removeTags(event.getMessage());
			if ((config.celebrate() && celebrateLine(line)) || !config.bossCheer())
			{
				return;
			}
			if (Pets.isPersonalBest(line))
			{
				react(Pets.Reaction.PERSONAL_BEST, "New PB!", 1);
				return;
			}
			int kills = Pets.killCount(line);
			if (kills > 0)
			{
				react(new Moment(Pets.Reaction.KILL_COUNT, "KC " + kills + "!").count(kills), 1, false);
			}
		});
	}

	/**
	 * WHAT: Plays a celebration if a chat line is one: a new pet, a quest, a collection log slot or a clue.
	 * FUNCTION: It tries each of Pets' readers in turn and plays the first that matches, with its own words.
	 * WHY: Kept apart from onChatMessage() so the order of the checks reads as a short list.
	 * PRE: Client thread. line has its colour tags removed.
	 * POST: A celebration may play.
	 * RETURN: true when the line was a celebration
	 * THROWS: NullPointerException if line is null.
	 */
	private boolean celebrateLine(String line)
	{
		if (Pets.isNewPet(line))
		{
			react(Pets.Reaction.NEW_PET, "New friend!", 1);
			return true;
		}
		if (Pets.questName(line) != null)
		{
			react(Pets.Reaction.QUEST, "Quest complete!", 1);
			return true;
		}
		if (Pets.collectionLogItem(line) != null)
		{
			react(Pets.Reaction.COLLECTION_LOG, "New log slot!", 1);
			return true;
		}
		int clues = Pets.clueCount(line);
		if (clues > 0)
		{
			react(new Moment(Pets.Reaction.CLUE, "Clue #" + clues + "!").item(Pets.clueCasket(line)), 1, false);
			return true;
		}
		return false;
	}

	/**
	 * WHAT: Makes your pet gasp at a valuable drop.
	 * FUNCTION: In order:
	 * 1. Each stack is priced with itemManager.getItemPrice() times its quantity, and the stacks are added up. The
	 *    stack worth the most is the one your pet thinks of in the HD look.
	 * 2. Pets.lootTier() finds the tier from your three drop values. A negative value (only possible by editing the
	 *    settings file) counts as 0, which turns that size off, like the other settings that are made safe first.
	 * 3. Anything above NONE is counted for the session and plays a gasp with that tier's strength and words.
	 * WHY: Big drops are the moments you'd most want someone to share.
	 * PRE: Client thread.
	 * POST: A gasp may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onNpcLootReceived(NpcLootReceived event)
	{
		safely("onNpcLootReceived", () ->
		{
			if (!config.gasp() || !settled())
			{
				return;
			}
			long value = 0;
			long most = -1;
			int best = 0;
			for (ItemStack stack : event.getItems())
			{
				long worth = (long) itemManager.getItemPrice(stack.getId()) * stack.getQuantity();
				value += worth;
				if (worth > most)
				{
					most = worth;
					best = stack.getId();
				}
			}
			Pets.Tier tier = Pets.lootTier(value, Math.max(0, config.goodValue()), Math.max(0, config.greatValue()),
				Math.max(0, config.hugeValue()));
			if (tier == Pets.Tier.NONE)
			{
				return;
			}
			gasped++;
			pushSession();
			react(new Moment(Pets.Reaction.GASP, tier.text).tier(tier).item(best), tier.strength, false);
		});
	}

	/**
	 * WHAT: Makes your pet sad when you die.
	 * FUNCTION: Only your own death counts. It remembers that you died and when, so gladCheck() can be glad once
	 * you're back, then plays the sad reaction if Sad and glad is on.
	 * WHY: It misses you.
	 * PRE: Client thread.
	 * POST: dead is set; a reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		safely("onActorDeath", () ->
		{
			if (event.getActor() != client.getLocalPlayer())
			{
				return;
			}
			dead = true;
			diedOn = client.getTickCount();
			if (config.sadGlad())
			{
				react(Pets.Reaction.SAD, "...", 1);
			}
		});
	}

	/**
	 * WHAT: Gives your pet a snack when you eat or drink.
	 * FUNCTION: Only your own animation counts, and only the eating animation (Pets.EATING_ANIMATION). A snack can't
	 * start again within SNACK_TICKS of the last, so a quick combo meal is one snack, not three. The HD look waits
	 * for the end of the tick, when it's known what you ate; snackCheck() plays it then.
	 * WHY: It wants some too.
	 * PRE: Client thread.
	 * POST: A reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		safely("onAnimationChanged", () ->
		{
			Actor actor = event.getActor();
			if (actor != client.getLocalPlayer() || actor.getAnimation() != Pets.EATING_ANIMATION
				|| !config.snack() || !settled())
			{
				return;
			}
			int now = client.getTickCount();
			if (now - lastSnack >= SNACK_TICKS)
			{
				lastSnack = now;
				if (config.hdLook())
				{
					snackDue = true;
					return;
				}
				react(Pets.Reaction.SNACK, "Nom!", 1);
			}
		});
	}

	/**
	 * WHAT: Keeps an eye on your inventory.
	 * FUNCTION: Each change to it goes to FoodWatch, which notices the food or drink that went.
	 * WHY: In the HD look your pet eats what you ate. The game says that you ate, but not what.
	 * PRE: Client thread.
	 * POST: The food you just had is known until the end of the tick.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		safely("onItemContainerChanged", () ->
		{
			if (event.getContainerId() == InventoryID.INV)
			{
				food.look(event.getItemContainer().getItems());
			}
		});
	}

	/**
	 * WHAT: Whether an item can be eaten or drunk.
	 * FUNCTION: Looks for "Eat" or "Drink" in the options it has in your inventory.
	 * WHY: Anything else that leaves your inventory isn't a meal.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true for food and drink
	 * THROWS: Nothing.
	 */
	private boolean isFood(int itemId)
	{
		ItemComposition item = itemManager.getItemComposition(itemId);
		String[] options = item.getInventoryActions();
		return options != null && (Arrays.asList(options).contains("Eat") || Arrays.asList(options).contains("Drink"));
	}

	/**
	 * WHAT: Plays the HD look's snack at the end of the tick you ate in.
	 * FUNCTION: FoodWatch says what you ate; without an answer your pet still gets its crumbs.
	 * WHY: The eating animation can arrive before the inventory change, so it has to wait for both.
	 * PRE: Client thread, once a tick.
	 * POST: The snack played if one was due, and FoodWatch starts the next tick fresh.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void snackCheck()
	{
		int eaten = food.take();
		if (snackDue)
		{
			snackDue = false;
			react(new Moment(Pets.Reaction.SNACK, "Nom!").item(eaten), 1, false);
		}
	}

	/**
	 * WHAT: The once-a-tick checks: your pet's status, being glad you're back, worry, boss cheers and sleep.
	 * FUNCTION: In order:
	 * 1. showStatus() tells the panel which pet is out and how it feels.
	 * 2. snackCheck() shares what you just ate, if you did.
	 * 3. Nothing else happens until stats have settled, or while you're not in the world.
	 * 4. gladCheck(), worryCheck(), cheerCheck() and sleepCheck() each look at one thing.
	 * WHY: Some moments have no event of their own; they can only be noticed by looking each tick.
	 * PRE: Client thread.
	 * POST: Reactions may play; the panel shows the current pet and mood.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		safely("onGameTick", () ->
		{
			showStatus();
			snackCheck();
			Player me = client.getLocalPlayer();
			if (!settled() || me == null)
			{
				return;
			}
			int hp = client.getBoostedSkillLevel(Skill.HITPOINTS);
			gladCheck(hp);
			worryCheck(hp, client.getRealSkillLevel(Skill.HITPOINTS));
			cheerCheck(me);
			sleepCheck(me);
		});
	}

	/**
	 * WHAT: Makes your pet glad once you're back on your feet after dying.
	 * FUNCTION: After a death, once your HP is above 0 and at least RESPAWN_TICKS have passed since you died, it
	 * clears dead and plays the glad reaction with "Welcome back!" (if Sad and glad is on).
	 * WHY: The reunion is the sweet half of the sad moment.
	 * PRE: Client thread. hp is your current HP.
	 * POST: dead may be cleared; a reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void gladCheck(int hp)
	{
		if (!dead || hp <= 0 || client.getTickCount() - diedOn < RESPAWN_TICKS)
		{
			return;
		}
		dead = false;
		if (config.sadGlad())
		{
			react(Pets.Reaction.GLAD, "Welcome back!", 1);
		}
	}

	/**
	 * WHAT: Makes your pet worry once when your HP gets low.
	 * FUNCTION: worry.update() decides; it says yes only on the tick your HP first drops to the Worried at value,
	 * and not again until you've healed back up. The setting and your HP are clamped first, since a hand-edited
	 * settings file or a loading screen could give odd values. No worry plays while you're dead.
	 * WHY: A pet that notices you're in trouble feels alive, but one that panicked every tick would be annoying.
	 * PRE: Client thread. hp and max are your current and full HP.
	 * POST: The worry state is updated; a reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void worryCheck(int hp, int max)
	{
		int percent = Math.max(0, Math.min(Pets.PERCENT, config.worriedPercent()));
		if (worry.update(Math.max(0, hp), Math.max(1, max), percent) && !dead && config.worry())
		{
			react(Pets.Reaction.WORRIED, "!?", 1);
		}
	}

	/**
	 * WHAT: Cheers every few seconds while you fight a boss.
	 * FUNCTION: If what you're interacting with is a living NPC that Pets.isBoss() counts as a boss, and CHEER_TICKS
	 * have passed since the last cheer, it counts the cheer for the session and plays a small one with no words.
	 * WHY: A little encouragement during a long fight.
	 * PRE: Client thread.
	 * POST: A cheer may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void cheerCheck(Player me)
	{
		Actor target = me.getInteracting();
		if (!config.bossCheer() || !(target instanceof NPC) || ((NPC) target).isDead())
		{
			return;
		}
		int bossLevel = Math.max(0, config.bossLevel());
		int now = client.getTickCount();
		if (Pets.isBoss(((NPC) target).getCombatLevel(), bossLevel) && now - lastCheer >= CHEER_TICKS)
		{
			lastCheer = now;
			cheered++;
			pushSession();
			react(Pets.Reaction.CHEER, null, 1);
		}
	}

	/**
	 * WHAT: Puts your pet to sleep when you're AFK, and wakes it when you're back.
	 * FUNCTION: You count as idle when all three hold:
	 * - no mouse and no keyboard for the Fall asleep after time (the client's idle timers count in steps
	 *   of Constants.CLIENT_TICK_LENGTH milliseconds);
	 * - you're standing where you were last tick;
	 * - you're not doing anything (no animation).
	 * Idle and awake: it falls asleep and the nap is counted. Asleep: a "Zz" drifts up every SNORE_TICKS. Asleep but
	 * not idle any more: it wakes with a "!".
	 * WHY: A pet napping while you're away, and perking up when you return, is the cosiest moment in the plugin.
	 * PRE: Client thread.
	 * POST: The sleep state may change; a reaction may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void sleepCheck(Player me)
	{
		WorldPoint spot = me.getWorldLocation();
		boolean stayed = spot != null && spot.equals(lastSpot);
		lastSpot = spot;
		if (!config.sleep())
		{
			asleep = false;
			return;
		}
		int idleTicks = Math.min(client.getMouseIdleTicks(), client.getKeyboardIdleTicks());
		double idleSeconds = idleTicks * Constants.CLIENT_TICK_LENGTH / MILLIS_PER_SECOND;
		boolean idle = stayed && me.getAnimation() == IDLE_ANIMATION && idleSeconds >= config.sleepSeconds();
		int now = client.getTickCount();
		if (idle)
		{
			if (!asleep)
			{
				asleep = true;
				napped++;
				pushSession();
			}
			if (now - lastSnore >= SNORE_TICKS)
			{
				lastSnore = now;
				react(Pets.Reaction.SLEEP, "Zz", 1);
			}
		}
		else if (asleep)
		{
			asleep = false;
			react(Pets.Reaction.WAKE, "!", 1);
		}
	}

	/**
	 * WHAT: Tells the panel which pet is out and how it feels, when either changes.
	 * FUNCTION: The pet's name comes from client.getFollower(); its mood is the first that fits of Sad, Asleep, Worried
	 * and Happy. The panel is only updated, on the Swing thread, when the name or mood differs from last time.
	 * WHY: So you can see the plugin has found your pet, without updating the panel every tick for nothing.
	 * PRE: Client thread.
	 * POST: The panel shows the current pet and mood.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void showStatus()
	{
		NPC pet = client.getFollower();
		String name = pet == null ? null : pet.getName();
		String mood = pet == null ? null : moodNow();
		if (Objects.equals(name, shownPet) && Objects.equals(mood, shownMood))
		{
			return;
		}
		shownPet = name;
		shownMood = mood;
		PetPanel shown = panel;
		if (shown != null)
		{
			SwingUtilities.invokeLater(() -> safely("panel status", () -> shown.showPet(name, mood)));
		}
	}

	/**
	 * WHAT: Your pet's mood, in a word, for the panel.
	 * FUNCTION: The first that fits of Sad (you're dead), Asleep, Worried and Happy.
	 * WHY: Kept apart from showStatus() so the order reads plainly.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the mood
	 * THROWS: Nothing.
	 */
	private String moodNow()
	{
		if (dead)
		{
			return "Sad";
		}
		if (asleep)
		{
			return "Asleep";
		}
		return worry.isWorried() ? "Worried" : "Happy";
	}

	/**
	 * WHAT: Sends the session counts to the panel.
	 * FUNCTION: Copies the four counts, then hands them to the panel on the Swing thread.
	 * WHY: The panel belongs to Swing's thread; the counts change on the client thread.
	 * PRE: Client thread.
	 * POST: The panel will show the counts.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pushSession()
	{
		int celebratedNow = celebrated;
		int gaspedNow = gasped;
		int cheeredNow = cheered;
		int nappedNow = napped;
		PetPanel shown = panel;
		if (shown != null)
		{
			SwingUtilities.invokeLater(() -> safely("panel session",
				() -> shown.showSession(celebratedNow, gaspedNow, cheeredNow, nappedNow)));
		}
	}

	/**
	 * WHAT: Starts the session counts again from zero, for the panel's Reset button.
	 * FUNCTION: onClientThread() zeroes the four counts and sends them to the panel.
	 * WHY: Some players like to count one trip or one boss session at a time.
	 * PRE: Any thread.
	 * POST: The counts are zero.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void resetSession()
	{
		onClientThread("resetSession", () ->
		{
			celebrated = 0;
			gasped = 0;
			cheered = 0;
			napped = 0;
			pushSession();
		});
	}

	/**
	 * WHAT: Keeps the panel and sidebar button in step with the settings.
	 * FUNCTION: Only this plugin's settings count. The panel's switches and slider are refreshed on the Swing thread.
	 * If Show panel changed, the sidebar button is added or removed. If HD look changed, whatever is showing is
	 * cleared, so the two looks never mix.
	 * WHY: Settings can be changed in RuneLite's own settings panel too, and both should agree straight away.
	 * PRE: Any thread.
	 * POST: The panel and sidebar match the settings.
	 * RETURN: Nothing.
	 * THROWS: Nothing; anything unexpected is caught and logged by safely().
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		safely("onConfigChanged", () ->
		{
			if (!ImmersivePetsConfig.CONFIG_GROUP.equals(event.getGroup()))
			{
				return;
			}
			PetPanel shown = panel;
			if (shown != null)
			{
				SwingUtilities.invokeLater(() -> safely("panel refresh", shown::refresh));
			}
			if ("hdLook".equals(event.getKey()))
			{
				onClientThread("hdLook", () -> overlay.clear());
			}
			if (!"showPanel".equals(event.getKey()) || navButton == null)
			{
				return;
			}
			if (config.showPanel())
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		});
	}

	/**
	 * WHAT: Plays a reaction, for the panel's preview buttons.
	 * FUNCTION: onClientThread() hops to the client thread. If you're logged in, the reaction plays with the sample
	 * from previewMoment() (a drop plays as a Great one). It plays even if that reaction is switched off, so you can
	 * see it first. With no pet out, it plays over your own head instead, so the button never seems broken.
	 * WHY: So you can see every reaction without waiting for a 99 or a death.
	 * PRE: Any thread.
	 * POST: The reaction plays when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if reaction is null.
	 */
	void preview(Pets.Reaction reaction)
	{
		Checks.notNull(reaction, "reaction");
		onClientThread("preview", () ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				react(previewMoment(reaction), Pets.Tier.GREAT.strength, true);
			}
		});
	}

	/**
	 * WHAT: A sample of a reaction, for its preview.
	 * FUNCTION: previewWords(), with a sample cape, casket, drop, food or kill count where the HD look shows one.
	 * WHY: A preview should look like the real thing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the sample
	 * THROWS: NullPointerException if reaction is null.
	 */
	static Moment previewMoment(Pets.Reaction reaction)
	{
		Moment moment = new Moment(reaction, previewWords(reaction));
		switch (reaction)
		{
			case MAX_LEVEL:
				return moment.cape(SkillCape.MINING, PREVIEW_MAXED_SKILLS);
			case CLUE:
				return moment.item(ItemID.TRAIL_REWARD_CASKET_MASTER);
			case GASP:
				return moment.item(ItemID.ABYSSAL_WHIP);
			case KILL_COUNT:
				return moment.count(PREVIEW_KILLS);
			case SNACK:
				return moment.item(ItemID.SHARK);
			default:
				return moment;
		}
	}

	/**
	 * WHAT: The sample words a preview shows for a reaction.
	 * FUNCTION: A fixed example for each, like "Mining 72!" for a level up or "KC 250!" for a kill count. A boss
	 * cheer has no words, just like the real thing.
	 * WHY: A preview should look exactly like the real moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the words, or null for none
	 * THROWS: NullPointerException if reaction is null.
	 */
	static String previewWords(Pets.Reaction reaction)
	{
		switch (Checks.notNull(reaction, "reaction"))
		{
			case LEVEL_UP:
				return "Mining 72!";
			case MAX_LEVEL:
				return Pets.MAX_LEVEL + " Mining!";
			case QUEST:
				return "Quest complete!";
			case COLLECTION_LOG:
				return "New log slot!";
			case CLUE:
				return "Clue #12!";
			case NEW_PET:
				return "New friend!";
			case GASP:
				return Pets.Tier.GREAT.text;
			case WORRIED:
				return "!?";
			case SAD:
				return "...";
			case GLAD:
				return "Welcome back!";
			case KILL_COUNT:
				return "KC " + PREVIEW_KILLS + "!";
			case PERSONAL_BEST:
				return "New PB!";
			case SLEEP:
				return "Zz";
			case WAKE:
				return "!";
			case SNACK:
				return "Nom!";
			case CHEER:
			default:
				return null;
		}
	}

	/**
	 * WHAT: A reaction's colour, for the panel's preview buttons.
	 * FUNCTION: Hands over to Effects.colourOf(), the one colour table.
	 * WHY: The panel talks to the plugin; the colours live with the effect recipes.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour as 0xRRGGBB
	 * THROWS: NullPointerException if reaction is null.
	 */
	static int colourOf(Pets.Reaction reaction)
	{
		return Effects.colourOf(reaction);
	}

	/**
	 * WHAT: Plays a live reaction around your pet.
	 * FUNCTION: A shorter way to react to a moment that is only words: it never falls back to your own head.
	 * WHY: Live reactions only make sense with a pet out.
	 * PRE: Client thread. strength is how strong (1 is normal; drops pass their tier's strength).
	 * POST: The reaction plays if a pet is out.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if reaction is null; IllegalArgumentException if strength isn't above 0.
	 */
	private void react(Pets.Reaction reaction, String words, double strength)
	{
		react(new Moment(reaction, words), strength, false);
	}

	/**
	 * WHAT: Plays one reaction: its particles around your pet and, with Words on, its words over it.
	 * FUNCTION: In order:
	 * 1. It finds your pet (or, for a preview with no pet out, you), and stops if there's no one or no spot.
	 * 2. A live celebration is counted for the session.
	 * 3. In the HD look, PetOverlay.play() does the rest. The next steps are the original look.
	 * 4. The overlay is pointed at the pet's worldview and floor.
	 * 5. Effects.play() throws the particles, scaled by the Effect size and strength, from the middle of the pet.
	 * 6. With Words on and some words to show, a pop rises over its head in the reaction's colour. A Huge drop's
	 *    gasp pops BIG, the rest use Effects.popStyle().
	 * WHY: Live reactions and previews both come through here, so they always look the same.
	 * PRE: Client thread. strength is how strong (1 is normal).
	 * POST: The reaction plays, unless there's no one to play it on.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if moment is null; IllegalArgumentException if strength isn't above 0.
	 */
	private void react(Moment moment, double strength, boolean preview)
	{
		Checks.notNull(moment, "moment");
		Checks.above(strength, 0, "strength");
		Pets.Reaction reaction = moment.reaction;
		Actor anchor = client.getFollower();
		if (anchor == null && preview)
		{
			anchor = client.getLocalPlayer();
		}
		LocalPoint at = anchor == null ? null : anchor.getLocalLocation();
		if (at == null)
		{
			return;
		}
		if (!preview && Effects.isCelebration(reaction))
		{
			celebrated++;
			pushSession();
		}
		if (config.hdLook())
		{
			overlay.play(anchor, moment, effectSize(), config.words(), preview);
			return;
		}
		WorldView wv = viewOf(anchor);
		overlay.setView(wv.getId(), wv.getPlane());
		Effects.play(overlay.getParticles(), reaction, at.getX(), at.getY(), bodyHeight(anchor),
			effectSize() * strength);
		if (moment.words == null || !config.words())
		{
			return;
		}
		boolean hugeGasp = reaction == Pets.Reaction.GASP && strength >= Pets.Tier.HUGE.strength;
		PetOverlay.PopStyle style = hugeGasp ? PetOverlay.PopStyle.BIG : Effects.popStyle(reaction);
		overlay.addPop(new PetOverlay.Pop(moment.words, colourOf(reaction), at.getX(), at.getY(), popHeight(anchor),
			seconds(), style));
	}

	/**
	 * WHAT: The middle of an actor's height, in local units.
	 * FUNCTION: BODY_HEIGHT of its logical height, or FALLBACK_BODY_HEIGHT if that isn't known.
	 * WHY: Effects look right coming off the pet's body, and a Vorki is far taller than a Baby mole.
	 * PRE: actor isn't null.
	 * POST: Nothing changes.
	 * RETURN: the height
	 * THROWS: Nothing.
	 */
	static int bodyHeight(Actor actor)
	{
		int tall = actor.getLogicalHeight();
		return tall > 0 ? (int) Math.round(tall * BODY_HEIGHT) : FALLBACK_BODY_HEIGHT;
	}

	/**
	 * WHAT: Where a pop over an actor starts, in local units: just above its head.
	 * FUNCTION: Its logical height (or FALLBACK_HEIGHT if unknown) plus POP_GAP.
	 * WHY: A fixed height would put pops inside big pets and float them far over small ones.
	 * PRE: actor isn't null.
	 * POST: Nothing changes.
	 * RETURN: the height
	 * THROWS: Nothing.
	 */
	static int popHeight(Actor actor)
	{
		int tall = actor.getLogicalHeight();
		return (tall > 0 ? tall : FALLBACK_HEIGHT) + POP_GAP;
	}

	/**
	 * WHAT: The Effect size as a multiplier.
	 * FUNCTION: config.effectSize() clamped to MIN_EFFECT_SIZE..MAX_EFFECT_SIZE, divided by PERCENT.
	 * WHY: A hand-edited settings file could hold anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the multiplier, 0.25 to 3
	 * THROWS: Nothing.
	 */
	private double effectSize()
	{
		int clamped = Math.max(ImmersivePetsConfig.MIN_EFFECT_SIZE,
			Math.min(ImmersivePetsConfig.MAX_EFFECT_SIZE, config.effectSize()));
		return clamped / PERCENT;
	}

	/**
	 * WHAT: The worldview an actor is in.
	 * FUNCTION: actor.getWorldView(), or the top-level one if that's null.
	 * WHY: On a boat your pet belongs to the boat's worldview, and effects must be placed in it.
	 * PRE: Client thread. actor isn't null.
	 * POST: Nothing changes.
	 * RETURN: the worldview
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Actor actor)
	{
		WorldView wv = actor.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}

	/**
	 * WHAT: Now, in seconds.
	 * FUNCTION: System.nanoTime() divided by PetOverlay.NANOS_PER_SECOND.
	 * WHY: Pops are timed in seconds on the same clock the overlay draws with.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds since some fixed point
	 * THROWS: Nothing.
	 */
	private static double seconds()
	{
		return System.nanoTime() / PetOverlay.NANOS_PER_SECOND;
	}
}
