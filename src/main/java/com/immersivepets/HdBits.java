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
import com.immersivepets.kit.hd.HdEffects;
import com.immersivepets.kit.hd.HdKind;
import com.immersivepets.kit.hd.HdLook;
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.HdPainter;
import com.immersivepets.kit.paint.Ramp;
import com.immersivepets.kit.paint.Shapes;
import com.immersivepets.kit.particles.Particles;

/** The small things the HD look throws about. Every spot is counted from your pet's feet. */
final class HdBits
{
	/** Fewest and most of anything, next to the normal number. */
	static final double FEWEST_SHARE = 0.35;
	static final double MOST_SHARE = 1.6;
	/** How dark the back of a piece of paper is. */
	static final double PAPER_BACK = 0.72;

	/** Something done once for each of a ring of directions. */
	interface Turn
	{
		/** Does it once: the direction in radians, and how many came before. */
		void at(double angle, int turn);
	}

	private final HdEffects hd;
	private final Lights lights;
	private final Cues cues;
	/** Your pet. */
	private final Spot spot;
	/** The Effect size setting: 1 is 100%. */
	private double size = 1;

	/** Remembers where to put things. */
	HdBits(HdEffects hd, Lights lights, Cues cues, Spot spot)
	{
		this.hd = Checks.notNull(hd, "hd");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
		this.spot = Checks.notNull(spot, "spot");
	}

	/** Sets the Effect size: 1 is 100%. */
	void setSize(double newSize)
	{
		size = Checks.above(newSize, 0, "newSize");
	}

	/** The Effect size: 1 is 100%. */
	double getSize()
	{
		return size;
	}

	/** Your pet. */
	Spot getSpot()
	{
		return spot;
	}

	/** This many at 100%, fewer or more with the Effect size, and at least one. */
	int many(double number)
	{
		return (int) Math.max(1, Math.round(number * Math.max(FEWEST_SHARE, Math.min(MOST_SHARE, size))));
	}

	/** Any number between two others. */
	double between(double low, double high)
	{
		return hd.between(low, high);
	}

	/** One of these colours. */
	int pick(int... colours)
	{
		return hd.pick(colours);
	}

	/** A paler colour: a share of 0 changes nothing and 1 is white. */
	static int paler(int rgb, double share)
	{
		return Colours.blend(rgb, Colours.WHITE_RGB, share);
	}

	/** A spot this far to the right on your screen, this far away from you, and this high. */
	Vec beside(double right, double back, double height)
	{
		HdPainter painter = hd.getPainter();
		return new Vec(painter.getSideX() * right - painter.getSideY() * back,
			painter.getSideY() * right + painter.getSideX() * back, height);
	}

	/** Does something for each of a number of directions, all the way round. */
	void around(int number, Turn job)
	{
		for (int i = 0; i < number; i++)
		{
			job.at(Particles.FULL_CIRCLE * i / number, i);
		}
	}

	/** Shows a light. */
	void light(Light light)
	{
		lights.add(light);
	}

	/** Does something a moment from now. */
	void after(double delay, Runnable action)
	{
		cues.after(delay, action);
	}

	/** Throws one piece from a spot next to your pet. */
	Piece add(HdKind kind, Vec from, Vec speed, double life, double pieceSize, int rgb)
	{
		return new Piece(hd.add(kind, spot.getX() + from.x, spot.getY() + from.y, from.z, speed.x, speed.y,
			speed.z, 0, life, rgb, pieceSize));
	}

	/** Puts something that doesn't move on a spot next to your pet. */
	private Piece still(HdKind kind, Vec at, double life, double pieceSize, int rgb)
	{
		return new Piece(hd.still(kind, spot.getX() + at.x, spot.getY() + at.y, at.z, life, rgb, pieceSize));
	}

	/** A quick burst of light. */
	void flash(Vec at, double life, double pieceSize, double strength, int rgb)
	{
		still(HdKind.FLASH, at, life, pieceSize, rgb).look(look -> look.alpha = strength);
	}

	/** A ring that spreads across the ground from your pet's feet. */
	void ring(double start, double end, double life, double strength, double line, int rgb)
	{
		ringAt(new Vec(0, 0, 0), start, end, life, strength, line, rgb);
	}

	/** A ring that spreads across the ground. */
	void ringAt(Vec at, double start, double end, double life, double strength, double line, int rgb)
	{
		still(HdKind.RING, at, life, 1, rgb).look(look -> spread(look, start, end, strength, line));
	}

	/** A ring in the air that faces you, such as a bubble that pops. */
	void popRing(Vec at, double start, double end, double life, double strength, int rgb)
	{
		still(HdKind.BURST_RING, at, life, 1, rgb).look(look -> spread(look, start, end, strength, 0));
	}

	/** Sets how a ring spreads. */
	private static void spread(HdLook look, double start, double end, double strength, double line)
	{
		look.startRadius = start;
		look.endRadius = end;
		look.alpha = strength;
		look.line = line;
	}

	/** Soft light on the ground round your pet. */
	void glow(double radius, double life, double strength, int rgb)
	{
		light(new GroundGlow(spot, radius * size, life, strength, rgb));
	}

	/** A twinkle. */
	void glint(Vec at, double life, double pieceSize, int rgb)
	{
		add(HdKind.GLINT, at, new Vec(0, 0, 0), life, pieceSize, rgb).turning(between(-1, 1), 0);
	}

	/** A dot of light with a tail. */
	void mote(Vec at, Vec speed, double gravity, double drag, double life, double pieceSize, int rgb, int spots)
	{
		add(HdKind.MOTE, at, speed, life, pieceSize, rgb).air(gravity, drag).trail(spots);
	}

	/** Party paper: a small card that flips over as it falls. */
	void paper(Vec at, Vec speed, int rgb)
	{
		add(HdKind.CHIP, at, speed, between(2.2, 3), 1, rgb).air(330, 1.5)
			.turning(between(-2.5, 2.5), between(3, 5)).look(look ->
			{
				look.outline = Shapes.chip(between(4.5, 7), between(3, 4.5));
				look.backRgb = Colours.shade(rgb, PAPER_BACK);
				look.shadow = 4;
				look.shadowAlpha = 0.2;
			});
	}

	/** A gold coin that bounces and comes to rest. */
	void coin(Vec at, Vec speed)
	{
		add(HdKind.COIN, at, speed, 2.2, 1, Effects.GOLD).air(620, 0).turning(0, between(4, 8)).bouncing(2, 0.36, 0.45)
			.look(look -> look.shiny = hd.chance(0.4));
	}

	/** A hot spark that cools as it falls. */
	void spark(Vec at, Vec speed, double gravity, double life, Ramp cooling)
	{
		add(HdKind.SPARK, at, speed, life, 1.5, cooling.at(0)).air(gravity, 0).look(look ->
		{
			look.ramp = cooling;
			look.line = 1.3;
		});
	}

	/** A crumb. */
	void crumb(Vec at, Vec speed, int rgb)
	{
		add(HdKind.GRIT, at, speed, 1.2, 3.4, rgb).air(520, 0);
	}

	/** A puff of white smoke. */
	void smoke(Vec at, Vec speed, double life, double start, double end, double strength, int rgb)
	{
		add(HdKind.SMOKE, at, speed, life, 1, rgb).air(0, 2).look(look ->
		{
			spread(look, start, end, strength, 0);
			look.fadeIn = 0.05;
			look.fadeOutFrom = 0.3;
			look.litTop = false;
		});
	}
}
