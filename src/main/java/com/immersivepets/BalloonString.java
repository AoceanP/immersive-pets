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

import com.immersivepets.kit.core.Checks;
import com.immersivepets.kit.core.Motion;
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.HdPainter;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.util.function.DoubleFunction;

/** The string that hangs under a party balloon and swings as it floats up. */
final class BalloonString extends Light
{
	private static final BasicStroke STRING_LINE = new BasicStroke(1);
	private static final int STRING_RGB = 0xF0EBDC;
	/** How long the string is. */
	private static final double STRING_LENGTH = 26;

	private final Spot spot;
	private final int number;
	/** Where the balloon's knot is, by how long it has been up. */
	private final DoubleFunction<Vec> knot;

	/** Sets up a string. number makes each one swing in its own time. */
	BalloonString(Spot spot, double life, int number, DoubleFunction<Vec> knot)
	{
		super(life);
		this.spot = Checks.notNull(spot, "spot");
		this.number = number;
		this.knot = Checks.notNull(knot, "knot");
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		double t = age();
		Vec at = knot.apply(t);
		double x = spot.getX() + at.x;
		double y = spot.getY() + at.y;
		Point2D from = painter.project(x, y, at.z);
		Point2D to = painter.project(x + Math.sin(t * 2.6 + number) * 5, y, Math.max(0, at.z - STRING_LENGTH));
		if (from == null || to == null)
		{
			return;
		}
		g.setStroke(STRING_LINE);
		g.setColor(Colours.colour(STRING_RGB, 0.7 * Motion.smooth((t - 0.1) / 0.3)));
		g.draw(new QuadCurve2D.Double(from.getX(), from.getY(), from.getX() + Math.sin(t * 3 + number) * 5,
			(from.getY() + to.getY()) / 2, to.getX(), to.getY()));
	}
}
