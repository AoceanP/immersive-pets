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
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.HdPainter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint.CycleMethod;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.function.IntConsumer;

/** A bubble at your sleeping pet's nose that swells and shrinks with each breath. A Z drifts off now and then. */
final class SnoreBubble extends Light
{
	/** How long a breath takes. */
	static final double BREATH_SECONDS = 2.4;
	/** When the first Z comes, how long there is between them, and how long before the end they stop. */
	static final double FIRST_SLEEPY = 0.5;
	static final double SLEEPY_GAP = 0.95;
	static final double LAST_SLEEPY = 0.9;
	/** How big it gets, and how long it takes to go if nothing wakes your pet. */
	private static final double BUBBLE_SIZE = 10;
	private static final double FADE_SECONDS = 0.3;
	private static final float[] SHINE_STOPS =
	{
		0, 0.7f, 1
	};
	private static final int MIDDLE_RGB = 0xBFD8FF;
	private static final int EDGE_RGB = 0xDCEBFF;

	private final HdBits bits;
	/** Lets one Z go. It's told how many came before. */
	private final IntConsumer sleepy;
	/** How many Zs have drifted off. */
	private int sent;

	/** Sets up the bubble. */
	SnoreBubble(HdBits bits, double life, IntConsumer sleepy)
	{
		super(life);
		this.bits = Checks.notNull(bits, "bits");
		this.sleepy = Checks.notNull(sleepy, "sleepy");
	}

	/** Where your pet's nose is. */
	static Vec nose(HdBits bits, double out)
	{
		Spot spot = bits.getSpot();
		return bits.beside(spot.getWide() * 0.45 + out, 0, spot.getTall() * 0.75);
	}

	@Override
	void move(double dt)
	{
		if (age() >= FIRST_SLEEPY + sent * SLEEPY_GAP && life() - age() > LAST_SLEEPY)
		{
			sleepy.accept(sent);
			sent++;
		}
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Spot spot = bits.getSpot();
		Vec at = nose(bits, 0);
		double wx = spot.getX() + at.x;
		double wy = spot.getY() + at.y;
		Point2D on = painter.project(wx, wy, at.z);
		if (on == null)
		{
			return;
		}
		double breath = 0.5 - 0.5 * Math.cos(age() * 2 * Math.PI / BREATH_SECONDS);
		double r = BUBBLE_SIZE * Math.sqrt(bits.getSize()) * (0.35 + 0.65 * breath)
			* painter.scaleAt(wx, wy, at.z, on.getX(), on.getY()) * shown(FADE_SECONDS, FADE_SECONDS);
		if (!(r > 0.5))
		{
			return;
		}
		double x = on.getX() + r;
		double y = on.getY();
		g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new Point2D.Double(x - r * 0.3,
			y - r * 0.3), SHINE_STOPS, new Color[]
			{
				Colours.colour(Colours.WHITE_RGB, 0.35), Colours.colour(MIDDLE_RGB, 0.28),
				Colours.colour(EDGE_RGB, 0.75)
			}, CycleMethod.NO_CYCLE));
		g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
		painter.dot(g, x - r * 0.4, y - r * 0.4, r * 0.18, Colours.WHITE_RGB, 0.95);
	}
}
