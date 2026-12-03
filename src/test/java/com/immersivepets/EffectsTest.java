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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests for Effects, the recipe for every reaction, and the plugin's preview words.
 * FUNCTION: Plays every reaction into a fresh Particles and checks what it made, then checks the colours, pop
 * styles, celebration list and preview words.
 * WHY: Every preview button plays one of these; a reaction that throws or shows nothing would look broken.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class EffectsTest
{
	/** A fixed seed, so the random parts are the same every run. */
	private static final long SEED = 7;
	/** Normal effect size. */
	private static final double NORMAL = 1.0;

	/**
	 * WHAT: Every reaction plays without throwing, and all but sleep make particles.
	 * FUNCTION: Plays each one at the origin and counts the live particles.
	 * WHY: Sleep's "Zz" is its whole effect; every other reaction should be seen.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everyReactionPlays()
	{
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			Particles particles = new Particles(SEED);
			Effects.play(particles, reaction, 0, 0, 0, NORMAL);
			if (reaction == Pets.Reaction.SLEEP)
			{
				assertEquals("Sleep is words only", 0, particles.getLive().size());
			}
			else
			{
				assertTrue(reaction + " makes particles", particles.getLive().size() > 0);
			}
		}
	}

	/**
	 * WHAT: Tears and sweat are tinted, and the tint is put back after.
	 * FUNCTION: Plays SAD and WORRIED and checks the droplets' colours and that tint is NO_TINT again.
	 * WHY: A leaked tint would turn the next level up's sparks blue.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void dropletsAreTintedAndTheTintIsRestored()
	{
		Particles particles = new Particles(SEED);
		Effects.play(particles, Pets.Reaction.SAD, 0, 0, 0, NORMAL);
		assertEquals(Effects.TEAR_BLUE, particles.getLive().get(0).rgb);
		assertEquals(Particles.NO_TINT, particles.tint);
		particles.clear();
		Effects.play(particles, Pets.Reaction.WORRIED, 0, 0, 0, NORMAL);
		assertEquals(Effects.SWEAT_WHITE, particles.getLive().get(0).rgb);
		assertEquals(Particles.NO_TINT, particles.tint);
	}

	/**
	 * WHAT: A bigger amount makes more particles.
	 * FUNCTION: Plays a 99 at normal and at the largest Effect size and compares the counts, then checks an amount
	 * of 0 and a missing reaction are refused.
	 * WHY: The Effect size slider and the drop tiers both work through amount.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void amountScalesTheEffect()
	{
		Particles small = new Particles(SEED);
		Particles big = new Particles(SEED);
		Effects.play(small, Pets.Reaction.MAX_LEVEL, 0, 0, 0, NORMAL);
		Effects.play(big, Pets.Reaction.MAX_LEVEL, 0, 0, 0,
			ImmersivePetsConfig.MAX_EFFECT_SIZE / ImmersivePetsPlugin.PERCENT);
		assertTrue(big.getLive().size() > small.getLive().size());
		assertThrows(IllegalArgumentException.class, () -> Effects.play(small, Pets.Reaction.LEVEL_UP, 0, 0, 0, 0));
		assertThrows(NullPointerException.class, () -> Effects.play(small, null, 0, 0, 0, NORMAL));
	}

	/**
	 * WHAT: The pop styles, celebration list and colours are as designed.
	 * FUNCTION: Checks the BIG and SLEEPY reactions, a few celebrations and non-celebrations, and that the plugin's
	 * colourOf() matches Effects.
	 * WHY: The rarest moments must pop loudest, and the panel's colours must match the words.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void stylesAndColoursMatchTheDesign()
	{
		assertEquals(PetOverlay.PopStyle.BIG, Effects.popStyle(Pets.Reaction.MAX_LEVEL));
		assertEquals(PetOverlay.PopStyle.BIG, Effects.popStyle(Pets.Reaction.NEW_PET));
		assertEquals(PetOverlay.PopStyle.SLEEPY, Effects.popStyle(Pets.Reaction.SLEEP));
		assertEquals(PetOverlay.PopStyle.NORMAL, Effects.popStyle(Pets.Reaction.SNACK));
		assertTrue(Effects.isCelebration(Pets.Reaction.LEVEL_UP));
		assertTrue(Effects.isCelebration(Pets.Reaction.NEW_PET));
		assertFalse(Effects.isCelebration(Pets.Reaction.GASP));
		assertFalse(Effects.isCelebration(Pets.Reaction.SLEEP));
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			assertEquals(Effects.colourOf(reaction), ImmersivePetsPlugin.colourOf(reaction));
		}
	}

	/**
	 * WHAT: Every reaction but the boss cheer has preview words.
	 * FUNCTION: Checks previewWords() for each reaction.
	 * WHY: A preview should look just like the real moment, and the cheer has no words in the game either.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void previewsHaveWords()
	{
		for (Pets.Reaction reaction : Pets.Reaction.values())
		{
			if (reaction != Pets.Reaction.CHEER)
			{
				assertNotNull(reaction + " has words", ImmersivePetsPlugin.previewWords(reaction));
			}
		}
		assertNull(ImmersivePetsPlugin.previewWords(Pets.Reaction.CHEER));
	}
}
