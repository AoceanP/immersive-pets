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
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/** A thought bubble over your pet. It thinks of an item, or of your HP heart and then of food. */
final class ThoughtBubble extends Light
{
	/** How big a plain bubble is, and how high its middle floats over your pet. */
	static final double BUBBLE_REACH = 25;
	static final double BUBBLE_HEIGHT = 42;
	/** From far away the bubble stops shrinking here, so its picture always fits. */
	static final double LEAST_LENS = 0.8;
	/** How far the bubble and its small puffs reach under its middle, next to its size. */
	static final double BELOW_SHARE = 1.75;
	/** How far words must stay over your pet's head to be clear of the bubble, next to its size. */
	static final double CLEAR_SHARE = 2.9;
	private static final int EDGE_RGB = 0x3B3226;
	private static final int PAPER_RGB = 0xFBF5E4;
	private static final double EDGE_LINE = 1.6;
	/** The small puffs that lead to your pet: across, down and how big. */
	private static final double[][] SMALL_PUFFS =
	{
		{
			0.34, 1.28, 0.17
		},
		{
			0.16, 1.62, 0.1
		}
	};

	private final Spot spot;
	private final Pictures pictures;
	private final int itemId;
	/** How big the picture and the bubble are. */
	private final double pictureSize;
	private final double big;
	/** Whether it thinks of your HP heart first. */
	private final boolean heartFirst;

	/** Sets up a bubble. */
	ThoughtBubble(Spot spot, Pictures pictures, double life, int itemId, double pictureSize, double big,
		boolean heartFirst)
	{
		super(life);
		this.spot = Checks.notNull(spot, "spot");
		this.pictures = Checks.notNull(pictures, "pictures");
		this.itemId = itemId;
		this.pictureSize = pictureSize;
		this.big = big;
		this.heartFirst = heartFirst;
	}

	/** How big things are on screen here, but never smaller than the bubble may get. */
	static double lens(HdPainter painter, double x, double y, double z, Point2D on)
	{
		return Math.max(LEAST_LENS, painter.scaleAt(x, y, z, on.getX(), on.getY()));
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D head = painter.project(spot.getX(), spot.getY(), spot.top());
		Point2D high = painter.project(spot.getX(), spot.getY(), spot.top() + BUBBLE_HEIGHT * big);
		if (head == null || high == null)
		{
			return;
		}
		double lens = lens(painter, spot.getX(), spot.getY(), spot.top(), head);
		double full = BUBBLE_REACH * big * lens;
		double pop = Motion.smooth(age() / 0.18) * (1 + 0.18 * Math.sin(Motion.clamp(age() / 0.36) * Math.PI))
			* Motion.smooth((life() - age()) / 0.2);
		double r = full * pop;
		if (!(pop > 0.05))
		{
			return;
		}
		double x = high.getX();
		double y = Math.min(high.getY(), head.getY() - full * BELOW_SHARE) + Math.sin(age() * 2.4) * 2;
		puff(g, x, y, r, EDGE_LINE, EDGE_RGB);
		puff(g, x, y, r, 0, PAPER_RGB);
		double shown = pictureSize * pop * Math.max(1, Math.min(1.4, lens));
		if (!heartFirst)
		{
			Pictures.draw(g, pictures.item(itemId), x, y, shown);
			return;
		}
		double food = Motion.smooth((age() - 1) / 0.15);
		Pictures.draw(g, pictures.heart(), x, y,
			(1.25 + 0.3 * Math.max(0, Math.sin(age() * 17))) * shown * (1 - food));
		Pictures.draw(g, pictures.item(itemId), x, y, shown * food);
	}

	/** Fills the bubble and its small puffs, this much bigger all round. */
	private void puff(Graphics2D g, double x, double y, double r, double grow, int rgb)
	{
		g.setColor(Colours.colour(rgb, 1));
		for (int i = 0; i < 8; i++)
		{
			double turn = i * Math.PI / 4;
			dot(g, x + Math.cos(turn) * r * 0.62, y + Math.sin(turn) * r * 0.5, r * 0.44 + grow);
		}
		dot(g, x, y, r * 0.5);
		for (int i = 0; i < SMALL_PUFFS.length; i++)
		{
			double[] small = SMALL_PUFFS[i];
			dot(g, x + small[0] * r, y + small[1] * r,
				(small[2] * r + grow) * Motion.smooth((age() - 0.02 * i) / 0.1));
		}
	}

	/** Fills a circle. */
	private static void dot(Graphics2D g, double x, double y, double r)
	{
		g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
	}
}
