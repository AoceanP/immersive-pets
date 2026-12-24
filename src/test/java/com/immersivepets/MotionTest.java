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
import static org.junit.Assert.assertTrue;
import com.immersivepets.kit.core.Motion;
import org.junit.Test;

/**
 * WHAT: Tests for Motion, the easing maths every pop and particle moves by.
 * FUNCTION: Checks clamp(), smooth() and easeOut() at their ends, in the middle, and outside 0 to 1.
 * WHY: Every animation runs through these three; a slip here would make everything jump or overshoot.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class MotionTest
{
	/** How close two decimals must be to count as equal. */
	private static final double EPSILON = 1e-9;
	/** Halfway through, as a part of the whole. */
	private static final double HALFWAY = 0.5;
	/** A progress a little past the end, as a timer gives between frames. */
	private static final double JUST_PAST_THE_END = 1.05;
	/** A progress a little before the start. */
	private static final double JUST_BEFORE_THE_START = -0.2;

	/**
	 * WHAT: clamp() keeps progress between 0 and 1.
	 * FUNCTION: Checks a number inside is unchanged, and numbers either side are pulled to the nearest end.
	 * WHY: Timers run a little past the end between frames; clamping keeps every curve inside its start and end.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void clampKeepsProgressInside()
	{
		assertEquals(HALFWAY, Motion.clamp(HALFWAY), EPSILON);
		assertEquals(1, Motion.clamp(JUST_PAST_THE_END), EPSILON);
		assertEquals(0, Motion.clamp(JUST_BEFORE_THE_START), EPSILON);
	}

	/**
	 * WHAT: smooth() starts at 0, ends at 1, is halfway at halfway, and never leaves 0 to 1.
	 * FUNCTION: Checks both ends, the middle, and progress outside 0 to 1.
	 * WHY: Pops rise along this curve; it must start and end exactly where they should.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void smoothEasesInAndOut()
	{
		assertEquals(0, Motion.smooth(0), EPSILON);
		assertEquals(1, Motion.smooth(1), EPSILON);
		assertEquals(HALFWAY, Motion.smooth(HALFWAY), EPSILON);
		assertEquals(1, Motion.smooth(JUST_PAST_THE_END), EPSILON);
		assertEquals(0, Motion.smooth(JUST_BEFORE_THE_START), EPSILON);
	}

	/**
	 * WHAT: easeOut() moves most of the way early, then coasts to 1.
	 * FUNCTION: Checks both ends, that halfway is already well past half, and progress past the end.
	 * WHY: Bursts should leave fast and slow down, not drift out evenly.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void easeOutStartsFast()
	{
		assertEquals(0, Motion.easeOut(0), EPSILON);
		assertEquals(1, Motion.easeOut(1), EPSILON);
		assertTrue("Most of the move happens early", Motion.easeOut(HALFWAY) > HALFWAY);
		assertEquals(1, Motion.easeOut(JUST_PAST_THE_END), EPSILON);
	}
}
