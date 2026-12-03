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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * WHAT: Tests for the particle engine: every spray kind has a tuning, bursts stay inside their tuning and the cap,
 * and bad requests are refused.
 * FUNCTION: Each test builds a Particles with a fixed seed and checks what it makes.
 * WHY: Every effect is built from these sprays; a missing or misread tuning would make a reaction look wrong or
 * throw the first time it played.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class ParticlesTest
{
	/** A fixed seed, so every run gets the same spray. */
	private static final long SEED = 7;
	/** How many particles a test burst asks for. */
	private static final int COUNT = 50;
	/** Normal effect size. */
	private static final double NORMAL = 1.0;
	/** Asking for this many times the cap must still stop at the cap. */
	private static final int OVER_THE_CAP = 2;
	/** How many confetti pieces and droplets the colour test bursts. */
	private static final int CONFETTI_PIECES = 20;
	private static final int DROPLETS = 5;

	/**
	 * WHAT: Every kind except the single shapes has a spray tuning.
	 * FUNCTION: Checks sprayFor() for each kind: GLOW has none, every other kind has one.
	 * WHY: A spray kind without a tuning would throw the first time it played.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everySprayKindHasATuning()
	{
		for (Particles.Kind kind : Particles.Kind.values())
		{
			if (kind == Particles.Kind.GLOW)
			{
				assertNull(kind + " is a single shape", Particles.sprayFor(kind));
			}
			else
			{
				assertNotNull(kind + " needs a Spray", Particles.sprayFor(kind));
			}
		}
	}

	/**
	 * WHAT: A burst's particles stay inside their kind's tuning.
	 * FUNCTION: Bursts every spray kind and checks the count, and that each particle's life, size, upward speed and
	 * spin fall in its ranges.
	 * WHY: Proves each Spray's numbers are read in the right order, so a slow heart never flies like a spark.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void burstsStayInsideTheirTuning()
	{
		for (Particles.Kind kind : Particles.Kind.values())
		{
			Particles.Spray spray = Particles.sprayFor(kind);
			if (spray == null)
			{
				continue;
			}
			Particles particles = new Particles(SEED);
			particles.burst(kind, 0, 0, 0, COUNT, NORMAL);
			assertEquals(COUNT, particles.getLive().size());
			double upA = spray.upLow;
			double upB = spray.upLow + spray.upExtra;
			for (Particles.Particle p : particles.getLive())
			{
				assertTrue(kind + " life", p.life >= spray.lifeLow && p.life <= spray.lifeLow + spray.lifeExtra);
				assertEquals(kind + " size", spray.size, p.size, 0);
				assertTrue(kind + " up", p.vz >= Math.min(upA, upB) && p.vz <= Math.max(upA, upB));
				assertTrue(kind + " spin", Math.abs(p.spin) <= Particles.MAX_SPIN);
			}
		}
	}

	/**
	 * WHAT: Bursts never go past MAX_PARTICLES.
	 * FUNCTION: Asks for far more than the cap and counts what's alive.
	 * WHY: The cap keeps a busy fight from piling up thousands of particles.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void burstsRespectTheCap()
	{
		Particles particles = new Particles(SEED);
		particles.burst(Particles.Kind.SPARK, 0, 0, 0, Particles.MAX_PARTICLES * OVER_THE_CAP, NORMAL);
		assertEquals(Particles.MAX_PARTICLES, particles.getLive().size());
	}

	/**
	 * WHAT: Spraying a single shape is refused, and a particle needs a life above 0.
	 * FUNCTION: burst(GLOW) must throw NullPointerException (GLOW has no spray), and a particle with a life of 0
	 * must throw IllegalArgumentException.
	 * WHY: Bad requests fail loudly inside the plugin's safety net instead of drawing something broken.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void badRequestsAreRefused()
	{
		assertThrows(NullPointerException.class,
			() -> new Particles(SEED).burst(Particles.Kind.GLOW, 0, 0, 0, COUNT, NORMAL));
		assertThrows(IllegalArgumentException.class,
			() -> new Particles.Particle(Particles.Kind.SPARK, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1f));
	}

	/**
	 * WHAT: Untinted confetti picks its colours from CONFETTI_COLOURS; tinted bursts use the tint.
	 * FUNCTION: Bursts confetti with no tint and checks every piece's colour is in the list, then bursts tinted
	 * droplets and checks each has the tint.
	 * WHY: Confetti is many colours, but tears and sweat must be their own colour.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void confettiIsColourfulAndTintsHold()
	{
		Particles particles = new Particles(SEED);
		particles.burst(Particles.Kind.CONFETTI, 0, 0, 0, CONFETTI_PIECES, NORMAL);
		List<Integer> colours = new ArrayList<>();
		for (int rgb : Particles.CONFETTI_COLOURS)
		{
			colours.add(rgb);
		}
		for (Particles.Particle p : particles.getLive())
		{
			assertTrue("Confetti colour from the list", colours.contains(p.rgb));
		}
		particles.clear();
		particles.tint = Effects.TEAR_BLUE;
		particles.burst(Particles.Kind.DROPLET, 0, 0, 0, DROPLETS, NORMAL);
		for (Particles.Particle p : particles.getLive())
		{
			assertEquals(Effects.TEAR_BLUE, p.rgb);
		}
	}
}
