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

import com.immersivepets.kit.core.Motion;
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.Fades;
import com.immersivepets.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** One paw print, pressed into the ground and fading. It stays where it was made. */
final class PawPrint extends Light
{
	private static final double PRINT_SECONDS = 1.5;
	private static final double PRINT_SIZE = 1.25;
	private static final double PRINT_STRENGTH = 0.85;
	/** Smooth enough for something this small. */
	private static final int PAD_CORNERS = 12;
	/** The pad and the three toes: how far ahead, how far to the left, and how big. */
	private static final double[][] PAD_PARTS =
	{
		{
			-1.5, 0, 3.6
		},
		{
			3, -3.6, 1.7
		},
		{
			4.4, 0, 1.8
		},
		{
			3, 3.6, 1.7
		}
	};

	private final double x;
	private final double y;
	private final double heading;
	private final int rgb;

	/** Sets up a print on the ground, pointing this way. */
	PawPrint(double x, double y, double heading, int rgb)
	{
		super(PRINT_SECONDS);
		this.x = x;
		this.y = y;
		this.heading = heading;
		this.rgb = rgb;
	}

	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		double k = PRINT_SIZE * (1 + 0.35 * (1 - Motion.smooth(age() / 0.16)));
		double cos = Math.cos(heading);
		double sin = Math.sin(heading);
		g.setColor(Colours.colour(rgb, PRINT_STRENGTH * Fades.fade(age() / life(), 0.06, 0.45)));
		for (double[] part : PAD_PARTS)
		{
			Path2D oval = painter.getBase().groundOval(x + (part[0] * cos - part[1] * sin) * k,
				y + (part[0] * sin + part[1] * cos) * k, 0.5, part[2] * k, part[2] * k, 0, PAD_CORNERS);
			if (oval != null)
			{
				g.fill(oval);
			}
		}
	}
}
