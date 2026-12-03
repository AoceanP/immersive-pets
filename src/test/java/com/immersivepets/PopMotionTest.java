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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * WHAT: Tests for how pops and particles move on screen: the bounce, the BIG punch, the fade, the sleepy timing,
 * the lanes, and how a particle swells.
 * FUNCTION: Each test checks the static maths in PetOverlay at key moments of a pop's or particle's life, and that a
 * Pop refuses bad input.
 * WHY: The motion is what people see; a "99 Mining!" must punch, and "Zz" must linger.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PopMotionTest
{
	/** How close two decimals must be to count as equal. */
	private static final double EPSILON = 1e-9;
	/** How many steps the bounce is sampled at to find its peak. */
	private static final int OVERSHOOT_STEPS = 100;
	/** Halfway through a life, as a part of it. */
	private static final double HALFWAY = 0.5;
	/** An age past the end of a life, which must still be safe. */
	private static final double PAST_THE_END = 2;
	/** Plain white, as 0xRRGGBB. */
	private static final int WHITE = 0xFFFFFF;
	/** The lane a third pop gets when two arrived with it. */
	private static final int THIRD_LANE = 2;

	/**
	 * WHAT: A normal pop bounces in and settles to normal size, and a sleepy one settles the same way.
	 * FUNCTION: Checks the start size, that its peak (sampled over the bounce) overshoots 1, that it's 1 at
	 * BOUNCE_PART, and that a sleepy pop is normal size at the end of its life.
	 * WHY: The bounce makes small pops feel alive without being loud.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void normalPopsBounceAndSettle()
	{
		assertEquals(PetOverlay.BOUNCE_START, PetOverlay.popScale(PetOverlay.PopStyle.NORMAL, 0), EPSILON);
		double biggest = 0;
		for (int step = 0; step <= OVERSHOOT_STEPS; step++)
		{
			double age = PetOverlay.BOUNCE_PART * step / OVERSHOOT_STEPS;
			biggest = Math.max(biggest, PetOverlay.popScale(PetOverlay.PopStyle.NORMAL, age));
		}
		assertTrue("It overshoots on the way in", biggest > 1);
		assertEquals(1, PetOverlay.popScale(PetOverlay.PopStyle.NORMAL, PetOverlay.BOUNCE_PART), EPSILON);
		assertEquals("Sleepy pops bounce like normal ones", 1,
			PetOverlay.popScale(PetOverlay.PopStyle.SLEEPY, 1), EPSILON);
	}

	/**
	 * WHAT: A BIG pop punches in big and settles bigger than normal.
	 * FUNCTION: Checks the punch at 0, BIG_SIZE from BIG_PUNCH_PART to the end, and that a missing style throws.
	 * WHY: The punch is what makes a "99 Mining!" feel like a big deal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void bigPopsPunch()
	{
		assertEquals(PetOverlay.BIG_PUNCH, PetOverlay.popScale(PetOverlay.PopStyle.BIG, 0), EPSILON);
		assertEquals(PetOverlay.BIG_SIZE, PetOverlay.popScale(PetOverlay.PopStyle.BIG, PetOverlay.BIG_PUNCH_PART),
			EPSILON);
		assertEquals(PetOverlay.BIG_SIZE, PetOverlay.popScale(PetOverlay.PopStyle.BIG, 1), EPSILON);
		assertThrows(NullPointerException.class, () -> PetOverlay.popScale(null, 0));
	}

	/**
	 * WHAT: Pops fade in, hold and fade out, never outside 0 to 1.
	 * FUNCTION: Checks the alpha at the start, between the fades, at the end, and before and past both ends.
	 * WHY: Pops must leave gently, never blink.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popsFadeSmoothly()
	{
		double between = PetOverlay.POP_FADE_IN + (PetOverlay.POP_FADE_OUT_FROM - PetOverlay.POP_FADE_IN) * HALFWAY;
		assertEquals(0, PetOverlay.popAlpha(0), EPSILON);
		assertEquals(1, PetOverlay.popAlpha(between), EPSILON);
		assertEquals(0, PetOverlay.popAlpha(1), EPSILON);
		assertEquals(0, PetOverlay.popAlpha(-1), EPSILON);
		assertEquals(0, PetOverlay.popAlpha(PAST_THE_END), EPSILON);
	}

	/**
	 * WHAT: Sleepy pops show longer than the rest.
	 * FUNCTION: Makes one pop of each style and checks seconds().
	 * WHY: "Zz" drifts slowly, so it needs more time on screen.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void sleepyPopsLinger()
	{
		assertEquals(PetOverlay.SLEEPY_POP_SECONDS, pop(0, PetOverlay.PopStyle.SLEEPY).seconds(), EPSILON);
		assertEquals(PetOverlay.POP_SECONDS, pop(0, PetOverlay.PopStyle.NORMAL).seconds(), EPSILON);
		assertEquals(PetOverlay.POP_SECONDS, pop(0, PetOverlay.PopStyle.BIG).seconds(), EPSILON);
		assertTrue(PetOverlay.SLEEPY_POP_SECONDS > PetOverlay.POP_SECONDS);
	}

	/**
	 * WHAT: Pops that arrive together take separate lanes; later ones reuse lane 0.
	 * FUNCTION: Adds two pops at the same moment and checks they get lanes 0 and 1, that a third would get lane 2,
	 * and that a pop well after them gets lane 0.
	 * WHY: A level up and a drop on the same tick must both be readable.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popsTogetherStack()
	{
		List<PetOverlay.Pop> pops = new ArrayList<>();
		PetOverlay.Pop first = pop(0, PetOverlay.PopStyle.NORMAL);
		first.lane = PetOverlay.freeLane(pops, first.start);
		pops.add(first);
		PetOverlay.Pop second = pop(0, PetOverlay.PopStyle.NORMAL);
		second.lane = PetOverlay.freeLane(pops, second.start);
		pops.add(second);
		assertEquals(0, first.lane);
		assertEquals(1, second.lane);
		assertEquals(THIRD_LANE, PetOverlay.freeLane(pops, 0));
		assertEquals(0, PetOverlay.freeLane(pops, PetOverlay.TOGETHER_SECONDS * PAST_THE_END));
	}

	/**
	 * WHAT: A Pop refuses missing words or style.
	 * FUNCTION: Checks both throw NullPointerException.
	 * WHY: A bad pop should fail where it's made, not later while drawing.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popsRefuseBadInput()
	{
		assertThrows(NullPointerException.class,
			() -> new PetOverlay.Pop(null, 0, 0, 0, 0, 0, PetOverlay.PopStyle.NORMAL));
		assertThrows(NullPointerException.class, () -> new PetOverlay.Pop("Zz", 0, 0, 0, 0, 0, null));
	}

	/**
	 * WHAT: A particle swells once: nothing at birth, fullest halfway, nothing at the end.
	 * FUNCTION: Checks PetOverlay.swell() at 0, halfway and 1.
	 * WHY: Motes, glints and glows breathe with it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void particlesSwellOnce()
	{
		assertEquals(0, PetOverlay.swell(0), EPSILON);
		assertEquals(1, PetOverlay.swell(HALFWAY), EPSILON);
		assertEquals(0, PetOverlay.swell(1), EPSILON);
	}

	/**
	 * WHAT: Makes a plain white pop.
	 * FUNCTION: A Pop at the origin with the given start and style.
	 * WHY: Keeps the tests short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the pop
	 * THROWS: NullPointerException if style is null.
	 */
	private static PetOverlay.Pop pop(double start, PetOverlay.PopStyle style)
	{
		return new PetOverlay.Pop("Hi", WHITE, 0, 0, 0, start, style);
	}
}
