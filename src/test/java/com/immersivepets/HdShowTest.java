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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests for the HD look, played frame by frame.
 * FUNCTION: Each test plays reactions on a FakeGame, moves the show on in small steps while the camera turns, draws it
 * on a small picture and checks what's there.
 * WHY: A show that never ends, piles up or fails halfway would only be seen in the game.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdShowTest
{
	private static final int YOUR_SPOT = 6464;
	private static final double FRAME_STEP = 0.05;
	private static final double LONG_ENOUGH = 14;
	private static final int DRAW_EVERY = 4;
	private static final int PICTURE_SIZE = 200;
	private static final int MOST_PIECES = 380;
	private static final double[] EFFECT_SIZES =
	{
		0.25, 1, 3
	};
	private static final Rectangle GAME_WINDOW = new Rectangle(0, 0, PICTURE_SIZE, PICTURE_SIZE);
	private static final Font BOLD_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);

	private FakeGame game;
	private HdShow show;
	private Graphics2D brush;
	private double clock;
	private int frames;
	private int mostShown;

	/** Starts a show in a game where every model exists. */
	@Before
	public void setUp()
	{
		FakeGame full = new FakeGame();
		full.knowEverything();
		start(full);
		brush = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB).createGraphics();
	}

	/** Starts a show round a pet in this game, seen a little from above. */
	private void start(FakeGame newGame)
	{
		game = newGame;
		BufferedImage picture = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
		show = new HdShow((x, y, z) -> new Point2D.Double((x - YOUR_SPOT) / 2 + PICTURE_SIZE / 2.0,
			(y - YOUR_SPOT) / 4 - z / 2 + PICTURE_SIZE * 0.8), game.getClient(),
			new Pictures(id -> picture, id -> picture));
		show.setView(WorldView.TOPLEVEL, 0);
		show.movePet(YOUR_SPOT, YOUR_SPOT);
		show.measurePet(90, null);
	}

	/** Every reaction shows something at every effect size, never overflows, and puts all its models away. */
	@Test
	public void everyReactionFitsAndEnds()
	{
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			for (double size : EFFECT_SIZES)
			{
				show.setLook(size, true);
				show.play(ImmersivePetsPlugin.previewMoment(reaction));
				assertPlaysAndEnds(reaction + " at " + size);
			}
		}
	}

	/** Every size of drop does too, with and without an item to think of. */
	@Test
	public void everyDropFitsAndEnds()
	{
		for (Pets.Tier tier : Pets.Tier.values())
		{
			if (tier == Pets.Tier.NONE)
			{
				continue;
			}
			show.play(new Moment(Pets.Reaction.GASP, tier.text).tier(tier));
			assertPlaysAndEnds(tier + " without an item");
			show.play(new Moment(Pets.Reaction.GASP, tier.text).tier(tier).item(4151));
			assertPlaysAndEnds(tier + " with a whip");
		}
	}

	/** Every skill has a cape and its own effect, and its 99 fits. */
	@Test
	public void everySkillHasItsOwnCape()
	{
		Set<GameEffect> effects = new HashSet<>();
		Set<Integer> items = new HashSet<>();
		for (Skill skill : Skill.values())
		{
			SkillCape cape = SkillCape.of(skill);
			assertNotNull(skill + " has a cape", cape);
			assertTrue(skill + " has an effect of its own", effects.add(cape.effect));
			assertTrue(skill + " has capes of its own", items.add(cape.item(1)) && items.add(cape.item(2)));
			show.play(new Moment(Pets.Reaction.MAX_LEVEL, "99!").cape(cape, 1));
			assertPlaysAndEnds(skill + " 99");
		}
	}

	/** Models that aren't loaded yet are left out; the rest of the show still plays. */
	@Test
	public void missingModelsAreLeftOut()
	{
		start(new FakeGame());
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			show.play(ImmersivePetsPlugin.previewMoment(reaction));
			assertPlaysAndEnds(reaction + " without models");
			assertEquals(0, mostShown);
		}
	}

	/** With Words off nothing is written, and with it on everything but a nap and a small cheer says its words. */
	@Test
	public void wordsCanBeTurnedOff()
	{
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			show.setLook(1, false);
			show.play(ImmersivePetsPlugin.previewMoment(reaction));
			for (double time = 0; time < 2; time += FRAME_STEP)
			{
				frame();
				assertTrue(reaction + " is quiet", show.getWords().getLines().isEmpty());
			}
			show.clear();
		}
		show.setLook(1, true);
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			Moment moment = ImmersivePetsPlugin.previewMoment(reaction);
			boolean spoke = false;
			show.play(moment);
			for (double time = 0; time < 2; time += FRAME_STEP)
			{
				frame();
				spoke |= !show.getWords().getLines().isEmpty();
			}
			assertEquals(reaction + " says its words", reaction != Pets.Reaction.SLEEP
				&& reaction != Pets.Reaction.CHEER, spoke);
			show.clear();
		}
	}

	/** Two big shows take turns, and one that waited too long is skipped. */
	@Test
	public void bigShowsTakeTurns()
	{
		show.play(new Moment(Pets.Reaction.QUEST, "first"));
		show.play(new Moment(Pets.Reaction.CLUE, "second").item(19836));
		assertEquals("only the first plays", 1, show.getWords().getLines().size());
		play(HdReactions.headSeconds(new Moment(Pets.Reaction.QUEST, "")) + 2 * FRAME_STEP);
		assertEquals("then the second", "second", show.getWords().getLines().get(0).now());
		show.clear();
		int waiting = 6;
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < waiting; i++)
		{
			show.play(new Moment(Pets.Reaction.MAX_LEVEL, "number " + i));
		}
		for (double time = 0; time < waiting * 4; time += FRAME_STEP)
		{
			frame();
			show.getWords().getLines().forEach(line -> seen.add(line.now()));
		}
		assertEquals("the last ones came too late", 4, seen.size());
		assertTrue(show.isQuiet());
	}

	/** One kill can give a personal best, a new pet, a log slot and a drop, and all four play. */
	@Test
	public void oneLuckyKillShowsEverything()
	{
		show.play(new Moment(Pets.Reaction.PERSONAL_BEST, "best"));
		show.play(new Moment(Pets.Reaction.NEW_PET, "pet"));
		show.play(new Moment(Pets.Reaction.COLLECTION_LOG, "log"));
		show.play(new Moment(Pets.Reaction.GASP, "drop").tier(Pets.Tier.HUGE).item(4151));
		Set<String> seen = new HashSet<>();
		for (double time = 0; time < LONG_ENOUGH; time += FRAME_STEP)
		{
			frame();
			show.getWords().getLines().forEach(line -> seen.add(line.now()));
		}
		assertEquals(Set.of("best", "pet", "log", "drop"), seen);
	}

	/** Your death stops a celebration. */
	@Test
	public void sadnessStopsAParty()
	{
		show.play(new Moment(Pets.Reaction.QUEST, "party"));
		show.play(new Moment(Pets.Reaction.CLUE, "more party").item(19836));
		play(0.5);
		show.play(new Moment(Pets.Reaction.SAD, "Noooo!"));
		assertEquals(1, show.getWords().getLines().size());
		assertEquals("Noooo!", show.getWords().getLines().get(0).now());
		play(4);
		assertTrue("the party doesn't come back", show.isQuiet());
	}

	/** Snoring on makes one long nap rather than many bubbles, and waking up ends it. */
	@Test
	public void aNapGoesOnUntilYouAreBack()
	{
		Moment snore = new Moment(Pets.Reaction.SLEEP, "Zz");
		for (int i = 0; i < 4; i++)
		{
			show.play(snore);
			assertEquals("one bubble", 1, bubbles());
			play(2.5);
		}
		show.play(new Moment(Pets.Reaction.WAKE, "!"));
		frame();
		assertEquals("it pops", 0, bubbles());
		assertEquals("!", show.getWords().getLines().get(0).now());
		play(LONG_ENOUGH);
		assertTrue(show.isQuiet());
	}

	/** How many snore bubbles there are. */
	private long bubbles()
	{
		return show.getLights().getLive().stream().filter(light -> light instanceof SnoreBubble).count();
	}

	/** clear() stops everything at once and puts every model away. */
	@Test
	public void clearStopsEverything()
	{
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			show.play(ImmersivePetsPlugin.previewMoment(reaction));
			play(0.9);
			show.clear();
			assertTrue(show.isQuiet());
			assertEquals(0, game.shownCount());
			play(1);
			assertTrue(reaction + " stays away", show.isQuiet());
		}
	}

	/** A bigger Effect size means more bits. */
	@Test
	public void theSizeSettingCounts()
	{
		int before = 0;
		for (double size : EFFECT_SIZES)
		{
			show.setLook(size, true);
			show.play(new Moment(Pets.Reaction.QUEST, "Quest complete!"));
			play(0.4);
			int now = show.getHd().getParticles().getLive().size();
			assertTrue("more at " + size, now > before);
			before = now;
			show.clear();
		}
	}

	/** Only so many words at once, and they never go outside the window. */
	@Test
	public void wordsStayReadable()
	{
		for (int i = 0; i < HdWords.MOST_WORDS * 2; i++)
		{
			show.play(new Moment(Pets.Reaction.LEVEL_UP, "Woodcutting " + i + "!"));
		}
		play(0.3);
		assertEquals(HdWords.MOST_WORDS, show.getWords().getLines().size());
		show.clear();
		BufferedImage picture = new BufferedImage(PICTURE_SIZE * 2, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D wide = picture.createGraphics();
		show.play(new Moment(Pets.Reaction.LEVEL_UP, "Construction 98!"));
		show.movePet(YOUR_SPOT + PICTURE_SIZE, YOUR_SPOT);
		play(1);
		show.drawWords(wide, BOLD_FONT, GAME_WINDOW);
		for (int y = 0; y < PICTURE_SIZE; y++)
		{
			for (int x = PICTURE_SIZE; x < picture.getWidth(); x++)
			{
				assertEquals("nothing outside the window", 0, picture.getRGB(x, y));
			}
		}
	}

	/** Plays on until everything is gone, checking each frame that nothing piles up. */
	private void assertPlaysAndEnds(String what)
	{
		mostShown = 0;
		boolean played = false;
		for (double time = 0; time < LONG_ENOUGH; time += FRAME_STEP)
		{
			frame();
			int pieces = show.getHd().getParticles().getLive().size();
			int lights = show.getLights().getLive().size();
			played |= pieces + lights > 0;
			assertTrue(what + " has too many pieces: " + pieces, pieces < MOST_PIECES);
			assertTrue(what + " has too many lights: " + lights, lights < Lights.MAX_LIGHTS);
			mostShown = Math.max(mostShown, game.shownCount());
			if (show.isQuiet())
			{
				break;
			}
		}
		assertTrue(what + " never showed", played);
		assertTrue(what + " never ends", show.isQuiet());
		assertEquals(what + " leaves models behind", 0, game.shownCount());
	}

	/** Plays on for a while. */
	private void play(double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME_STEP)
		{
			frame();
		}
	}

	/** Plays one frame, and draws it now and then. */
	private void frame()
	{
		clock += FRAME_STEP;
		show.setCamera(clock);
		show.update(FRAME_STEP);
		if (frames++ % DRAW_EVERY == 0)
		{
			game.drawObjects();
			show.drawLight(brush);
			show.drawWords(brush, BOLD_FONT, GAME_WINDOW);
		}
		assertFalse("words never pile up", show.getWords().getLines().size() > HdWords.MOST_WORDS);
	}
}
