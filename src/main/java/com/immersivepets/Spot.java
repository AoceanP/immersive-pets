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
import net.runelite.api.Model;

/** Where your pet is and how big it is. The whole HD look is placed round it, and follows it. */
final class Spot
{
	/** How far the top of the show starts over its head. */
	static final double HEAD_ROOM = 20;
	/** The height and width used when the game doesn't say. */
	static final double PLAIN_TALL = 100;
	static final double PLAIN_WIDE = 40;
	/** The narrowest and widest it counts as, from its middle to its side. */
	static final double LEAST_WIDE = 24;
	static final double MOST_WIDE = 64;
	/** How much of a model's own width counts, and how much is always added. */
	static final double WIDE_SHARE = 0.8;
	static final double WIDE_MARGIN = 6;

	/** Where it stands, in local units. */
	private double x;
	private double y;
	/** How tall it is, and how far its sides are from its middle. */
	private double tall = PLAIN_TALL;
	private double wide = PLAIN_WIDE;

	/** Moves with the pet. */
	void moveTo(double newX, double newY)
	{
		x = Checks.finite(newX, "newX");
		y = Checks.finite(newY, "newY");
	}

	/** Takes the pet's size. A height of 0 or less means the game doesn't know it. */
	void measure(int height, Model model)
	{
		tall = height > 0 ? height : PLAIN_TALL;
		wide = widthOf(model);
	}

	/** How far a model's sides are from its middle, on average, kept between the two limits. */
	static double widthOf(Model model)
	{
		if (model == null || model.getVerticesCount() <= 0)
		{
			return PLAIN_WIDE;
		}
		int count = model.getVerticesCount();
		double half = (spread(model.getVerticesX(), count) + spread(model.getVerticesZ(), count)) / 4;
		return Math.max(LEAST_WIDE, Math.min(MOST_WIDE, half * WIDE_SHARE + WIDE_MARGIN));
	}

	/** The distance between the lowest and the highest number. */
	private static double spread(float[] numbers, int count)
	{
		double low = Double.MAX_VALUE;
		double high = -Double.MAX_VALUE;
		for (int i = 0; i < count; i++)
		{
			low = Math.min(low, numbers[i]);
			high = Math.max(high, numbers[i]);
		}
		return high - low;
	}

	/** How far east it is. */
	double getX()
	{
		return x;
	}

	/** How far north it is. */
	double getY()
	{
		return y;
	}

	/** Its height. */
	double getTall()
	{
		return tall;
	}

	/** How far its sides are from its middle. */
	double getWide()
	{
		return wide;
	}

	/** Just over its head. */
	double top()
	{
		return tall + HEAD_ROOM;
	}
}
