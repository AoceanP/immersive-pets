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
package com.immersivepets.kit.paint;

import com.immersivepets.kit.core.Checks;
import java.awt.geom.Path2D;

/**
 * WHAT: The outline of a chip, for particles that need a real shape.
 * FUNCTION: The chip is centred on 0, 0 at the size asked for.
 * WHY: An oval reads as a blob; a cut shape reads as a piece of paper. Each call builds a fresh path because a
 * Path2D can be changed: a plugin builds the ones it needs once and keeps them.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class Shapes
{
	/** Half of something: a rectangle reaches half its length and width either side of its middle. */
	private static final double HALF_SHARE = 0.5;
	/**
	 * WHAT: Not used: the class only holds static helpers.
	 * FUNCTION: Private, so nobody makes one.
	 * WHY: Keeps the class a plain toolbox.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private Shapes()
	{
	}

	/**
	 * WHAT: A chip: a plain rectangle.
	 * FUNCTION: Corners at half the length and half the width either side of the middle.
	 * WHY: A scrap of paper.
	 * PRE: length and width are above 0, in whatever units the painter scales by.
	 * POST: Nothing changes.
	 * RETURN: a new outline, centred on 0, 0
	 * THROWS: IllegalArgumentException if length or width isn't a number above 0.
	 */
	public static Path2D chip(double length, double width)
	{
		Checks.above(length, 0, "length");
		Checks.above(width, 0, "width");
		Path2D chip = new Path2D.Double();
		chip.moveTo(-length * HALF_SHARE, -width * HALF_SHARE);
		chip.lineTo(length * HALF_SHARE, -width * HALF_SHARE);
		chip.lineTo(length * HALF_SHARE, width * HALF_SHARE);
		chip.lineTo(-length * HALF_SHARE, width * HALF_SHARE);
		chip.closePath();
		return chip;
	}
}
