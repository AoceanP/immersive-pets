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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.immersivepets.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Item;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/**
 * WHAT: Tests for the parts the HD look is made of.
 * FUNCTION: Each test uses one part on its own: the cues, the food watch, the game models, the overlay's following and
 * the look button.
 * WHY: A small part is easier to check alone than inside a whole show.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdPartsTest
{
	private static final int YOUR_SPOT = 6464;
	private static final int TILE_SIZE = 128;
	private static final double SMALL_ERROR = 1e-9;
	private static final int SHARK_ID = 385;
	private static final int BRONZE_AXE = 1351;
	private static final int BYTE_MASK = 0xFF;

	/** Things come in the order they're due, and one that fails doesn't stop the next. */
	@Test
	public void cuesComeInOrder()
	{
		Cues cues = new Cues();
		List<String> order = new ArrayList<>();
		cues.after(0.2, () -> order.add("later"));
		cues.after(0.1, () ->
		{
			throw new IllegalStateException("a step that fails");
		});
		cues.after(0.1, () -> order.add("first"));
		cues.after(-1, () -> order.add("now"));
		for (int i = 0; i < 5; i++)
		{
			cues.update(0.05);
		}
		assertEquals("[now, first, later]", order.toString());
		assertEquals(0, cues.count());
	}

	/** Food that goes is what you ate; other things, and food you get, aren't. */
	@Test
	public void theFoodWatchKnowsWhatYouAte()
	{
		FoodWatch watch = new FoodWatch(id -> id == SHARK_ID);
		watch.look(pack(SHARK_ID, SHARK_ID, BRONZE_AXE));
		assertEquals("the first look tells nothing", 0, watch.take());
		watch.look(pack(SHARK_ID, SHARK_ID));
		assertEquals("an axe isn't food", 0, watch.take());
		watch.look(pack(SHARK_ID));
		assertEquals("one shark went", SHARK_ID, watch.take());
		assertEquals("it's only told once", 0, watch.take());
		watch.look(pack(SHARK_ID, SHARK_ID));
		assertEquals("getting food isn't eating it", 0, watch.take());
		watch.clear();
		watch.look(pack());
		assertEquals("nothing is known after a clear", 0, watch.take());
	}

	/** An inventory with these items, and an empty slot. */
	private static Item[] pack(int... ids)
	{
		Item[] items = new Item[ids.length + 1];
		for (int i = 0; i < ids.length; i++)
		{
			items[i] = new Item(ids[i], 1);
		}
		items[ids.length] = new Item(-1, 0);
		return items;
	}

	/** A cape is trimmed once you have more than one 99, and each skill gets its own. */
	@Test
	public void capesAreTrimmedWithTwo()
	{
		assertSame(SkillCape.MINING, SkillCape.of(Skill.MINING));
		assertNull(SkillCape.of(null));
		assertEquals(9792, SkillCape.MINING.item(1));
		assertEquals(9793, SkillCape.MINING.item(2));
		assertEquals(9793, SkillCape.MINING.item(24));
	}

	/** The kill count ticks up to the real one and stops there. */
	@Test
	public void theKillCountTicksUp()
	{
		Moment moment = new Moment(Pets.Reaction.KILL_COUNT, "KC 250!").count(250);
		assertEquals("KC 247!", HdReactions.countWords(moment, 0));
		assertEquals("KC 250!", HdReactions.countWords(moment, 0.5));
		assertEquals("KC 250!", HdReactions.countWords(moment, 9));
		assertEquals("KC 1!", HdReactions.countWords(new Moment(Pets.Reaction.KILL_COUNT, "KC 1!").count(1), 0));
		assertEquals("no number, no ticking", "KC!", HdReactions.countWords(new Moment(Pets.Reaction.KILL_COUNT,
			"KC!"), 0));
	}

	/** Every effect of the game's loads, moves and fades, and a hidden one has no model. */
	@Test
	public void gameModelsShowAndFade()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		GamePieces pieces = new GamePieces(game.getClient());
		for (GameEffect effect : GameEffect.values())
		{
			GamePiece piece = pieces.effect(effect, Effects.GOLD);
			assertNotNull(effect + " loads", piece);
			piece.play(effect.seconds / 2, false);
			piece.look(1, 1);
			assertNotNull(effect + " shows", piece.getModel());
			piece.look(0, 1);
			assertNull(effect + " starts from nothing", piece.getModel());
		}
		GamePiece shark = pieces.item(SHARK_ID, 0.35);
		shark.look(1, 0.5);
		Model faded = shark.getModel();
		assertEquals("half there", 128, faded.getFaceTransparencies()[0] & BYTE_MASK);
		shark.look(1, 1);
		assertEquals("and back again", 0, shark.getModel().getFaceTransparencies()[0] & BYTE_MASK);
		assertNotNull(pieces.balloon(GamePieces.Balloon.RED).getModel());
		assertNull("not loaded yet", new GamePieces(new FakeGame().getClient()).effect(GameEffect.POP, Effects.GOLD));
	}

	/** The show follows your pet, finishes where it was when you pick your pet up, and stops on another floor. */
	@Test
	public void theShowFollowsYourPet()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		game.petAt(YOUR_SPOT + TILE_SIZE, YOUR_SPOT);
		PetOverlay overlay = new PetOverlay(game.getClient(), null, null);
		overlay.play(game.getClient().getFollower(), new Moment(Pets.Reaction.LEVEL_UP, "Mining 72!"), 1, true, false);
		assertEquals(YOUR_SPOT + TILE_SIZE, overlay.getShow().getSpot().getX(), SMALL_ERROR);
		Graphics2D brush = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics();
		game.petAt(YOUR_SPOT, YOUR_SPOT + TILE_SIZE);
		overlay.render(brush);
		assertEquals("it follows", YOUR_SPOT, overlay.getShow().getSpot().getX(), SMALL_ERROR);
		game.pickUpPet();
		overlay.render(brush);
		assertFalse("it finishes without your pet", overlay.getShow().isQuiet());
		assertEquals("where it was", YOUR_SPOT, overlay.getShow().getSpot().getX(), SMALL_ERROR);
		game.standAt(YOUR_SPOT, YOUR_SPOT, 1);
		game.petAt(YOUR_SPOT, YOUR_SPOT);
		overlay.render(brush);
		assertTrue("it stops upstairs", overlay.getShow().isQuiet());
	}

	/** What was still waiting its turn doesn't play once your pet is picked up. */
	@Test
	public void nothingWaitsForAPetThatIsGone()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		game.petAt(YOUR_SPOT, YOUR_SPOT);
		PetOverlay overlay = new PetOverlay(game.getClient(), null, null);
		overlay.play(game.getClient().getFollower(), new Moment(Pets.Reaction.QUEST, "first"), 1, true, false);
		overlay.play(game.getClient().getFollower(), new Moment(Pets.Reaction.NEW_PET, "second"), 1, true, false);
		game.pickUpPet();
		overlay.render(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics());
		for (double time = 0; time < 9; time += 0.05)
		{
			overlay.getShow().update(0.05);
			overlay.getShow().getWords().getLines().forEach(line -> assertEquals("first", line.now()));
		}
		assertTrue(overlay.getShow().isQuiet());
	}

	/** Without a pet out, a preview plays over you and follows you. */
	@Test
	public void aPreviewWithoutAPetPlaysOverYou()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		PetOverlay overlay = new PetOverlay(game.getClient(), null, null);
		overlay.play(game.getClient().getLocalPlayer(), ImmersivePetsPlugin.previewMoment(Pets.Reaction.SLEEP), 1,
			true, true);
		game.standAt(YOUR_SPOT + TILE_SIZE, YOUR_SPOT, 0);
		overlay.render(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics());
		assertFalse(overlay.getShow().isQuiet());
		assertEquals(YOUR_SPOT + TILE_SIZE, overlay.getShow().getSpot().getX(), SMALL_ERROR);
	}

	/** On a boat the camera counts from the deck, and stepping off stops the show. */
	@Test
	public void theShowPlaysOnABoat()
	{
		int boat = 3;
		int yaw = 512;
		FakeGame game = new FakeGame();
		game.knowEverything();
		game.addBoat(boat, Math.PI / 2);
		game.turnCamera(yaw);
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		game.petAboard(boat, YOUR_SPOT, YOUR_SPOT);
		PetOverlay overlay = new PetOverlay(game.getClient(), null, null);
		Graphics2D brush = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics();
		overlay.play(game.getClient().getFollower(), new Moment(Pets.Reaction.LEVEL_UP, "Mining 72!"), 1, true, false);
		overlay.render(brush);
		assertFalse("it plays on deck", overlay.getShow().isQuiet());
		assertEquals("the boat's turn is taken off", yaw * Perspective.UNIT14 - Math.PI / 2, overlay.cameraAngle(),
			0.01);
		game.petAt(YOUR_SPOT, YOUR_SPOT);
		overlay.render(brush);
		assertTrue("it stops ashore", overlay.getShow().isQuiet());
	}

	/** The direction between two spots, in radians. */
	@Test
	public void directionsAreMeasuredInRadians()
	{
		LocalPoint from = new LocalPoint(0, 0, WorldView.TOPLEVEL);
		assertEquals(0, PetOverlay.turnBetween(from, new LocalPoint(TILE_SIZE, 0, WorldView.TOPLEVEL)), SMALL_ERROR);
		assertEquals(Math.PI / 2, PetOverlay.turnBetween(from, new LocalPoint(0, TILE_SIZE, WorldView.TOPLEVEL)),
			SMALL_ERROR);
		assertEquals("no boat, no turn", 0, PetOverlay.turnBetween(null, from), SMALL_ERROR);
	}

	/** The look button offers the look you don't have. */
	@Test
	public void theLookButtonSaysWhatItDoes()
	{
		assertEquals("Use original look", PetPanel.lookText(true));
		assertEquals("Use HD look", PetPanel.lookText(false));
	}

	/** The size of a piece must stay steady while it drifts and the camera turns, though the game rounds to pixels. */
	@Test
	public void sizesStaySteadyWhenTheScreenRounds()
	{
		double perUnit = 1.4;
		for (int step = 0; step < 200; step++)
		{
			double yaw = step * 0.05;
			double across = Math.cos(yaw);
			double deep = Math.sin(yaw);
			HdPainter steady = new HdPainter((x, y, z) -> new Point2D.Double(
				Math.floor(400 + (x * across + y * deep) * perUnit), Math.floor(300 - z * perUnit)));
			steady.setCameraSide(across, deep);
			double x = step * 0.37;
			double y = step * 0.21;
			Point2D at = steady.project(x, y, 20);
			assertEquals(10 * perUnit, steady.pixels(x, y, 20, at.getX(), at.getY(), 10), 0.2);
		}
	}
}
