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
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A little toy star that bounces round your pet, squashes as it lands, then leaps up over its head and bursts. */
final class ToyStar extends Light
{
	/** How big it is, and how high it bounces. */
	private static final double STAR_SIZE = 5.5;
	private static final double HOP_HEIGHT = 26;
	/** How long the leap takes. */
	private static final double LEAP_SECONDS = 0.38;
	/** A star with corners one unit from its middle. */
	private static final Path2D STAR_SHAPE = star();

	private final HdBits bits;
	private final double angle;
	private final double phase;
	/** When it leaps. */
	private final double leap;
	private final int rgb;
	/** Where it is, counted from your pet's feet. */
	private Vec at = new Vec(0, 0, 0);

	/** Sets up a star that starts in this direction from your pet. */
	ToyStar(HdBits bits, double angle, double leap, int rgb)
	{
		super(leap + LEAP_SECONDS);
		this.bits = Checks.notNull(bits, "bits");
		this.angle = angle;
		this.leap = leap;
		this.rgb = rgb;
		phase = bits.between(0, 2 * Math.PI);
	}

	/** A star with five points. */
	private static Path2D star()
	{
		Path2D star = new Path2D.Double();
		for (int i = 0; i < 10; i++)
		{
			double turn = -Math.PI / 2 + i * Math.PI / 5;
			double reach = i % 2 == 0 ? 1 : 0.5;
			if (i == 0)
			{
				star.moveTo(Math.cos(turn) * reach, Math.sin(turn) * reach);
			}
			else
			{
				star.lineTo(Math.cos(turn) * reach, Math.sin(turn) * reach);
			}
		}
		star.closePath();
		return star;
	}

	@Override
	void move(double dt)
	{
		Spot spot = bits.getSpot();
		double up = Motion.smooth((age() - leap) / LEAP_SECONDS);
		double turn = angle + Math.min(age(), leap) * 1.5 + up * 1.5;
		double reach = (spot.getWide() + 26) * (1 - 0.8 * up);
		at = new Vec(Math.cos(turn) * reach, Math.sin(turn) * reach,
			Motion.lerp(Math.abs(Math.sin(age() * 5.6 + phase)) * HOP_HEIGHT, spot.top() + 6, up));
		if (isOver())
		{
			burst();
		}
	}

	/** Goes off at the top of its leap. */
	private void burst()
	{
		bits.flash(at, 0.25, 12, 0.6, rgb);
		bits.around(5, (turn, i) -> bits.mote(at, new Vec(Math.cos(turn) * 60, Math.sin(turn) * 60,
			bits.between(20, 70)), 160, 0, 0.7, 1.5, HdBits.paler(rgb, 0.4), 6));
	}

	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		Spot spot = bits.getSpot();
		painter.groundGlow(g, spot.getX() + at.x, spot.getY() + at.y, 0, STAR_SIZE * 1.6, Colours.BLACK_RGB,
			0.35 * Motion.clamp(age() / 0.2) * (1 - Motion.clamp(at.z / 90)));
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		double x = bits.getSpot().getX() + at.x;
		double y = bits.getSpot().getY() + at.y;
		Point2D on = painter.project(x, y, at.z);
		if (on == null)
		{
			return;
		}
		double k = STAR_SIZE * painter.scaleAt(x, y, at.z, on.getX(), on.getY()) * Motion.smooth(age() / 0.15);
		if (!(k > 0))
		{
			return;
		}
		double low = age() < leap ? 1 - Motion.clamp(at.z / 10) : 0;
		painter.soft(g, on.getX(), on.getY(), k * 2, rgb, 0.3);
		AffineTransform saved = g.getTransform();
		g.translate(on.getX(), on.getY() - k * 0.7);
		g.scale((1 + 0.3 * low) * k, (1 - 0.3 * low) * k);
		g.rotate(Math.sin(age() * 5 + phase) * 0.35);
		g.setStroke(new BasicStroke((float) Math.max(1 / k, 0.35), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(Colours.colour(Colours.shade(rgb, 0.55), 1));
		g.draw(STAR_SHAPE);
		g.setColor(Colours.colour(rgb, 1));
		g.fill(STAR_SHAPE);
		g.scale(0.5, 0.5);
		g.setColor(Colours.colour(HdBits.paler(rgb, 0.6), 1));
		g.fill(STAR_SHAPE);
		g.setTransform(saved);
	}
}
