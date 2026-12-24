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
import com.immersivepets.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.function.Supplier;

/** Shows one of the game's own models for a while. Every frame, its pose says where the model is and how it looks. */
final class PieceLight extends Light
{
	/** How long its soft light takes to come and go. */
	private static final double GLOW_FADE = 0.3;

	/** Says where a model is and how it looks. */
	interface Pose
	{
		/** Sets it for this moment, and returns its spot next to your pet. left is how long it still has. */
		Vec at(GamePiece piece, double age, double left);
	}

	private final Spot spot;
	/** Makes the model. The game may not have it ready at first. */
	private final Supplier<GamePiece> maker;
	private final Pose pose;
	/** The model, or null until the game has loaded it. */
	private GamePiece piece;
	/** Where it was last put. */
	private Vec at;
	/** The soft light round it. */
	private double glowRadius;
	private double glowStrength;
	private int glowRgb;

	/** Sets up a model for this many seconds. */
	PieceLight(Spot spot, double life, Supplier<GamePiece> maker, Pose pose)
	{
		super(life);
		this.spot = Checks.notNull(spot, "spot");
		this.maker = Checks.notNull(maker, "maker");
		this.pose = Checks.notNull(pose, "pose");
	}

	/** Gives it a soft light. It's drawn over the model, so it has to stay faint. */
	PieceLight glow(double radius, double strength, int rgb)
	{
		glowRadius = radius;
		glowStrength = strength;
		glowRgb = rgb;
		return this;
	}

	@Override
	void move(double dt)
	{
		if (piece == null)
		{
			piece = maker.get();
		}
		if (piece != null && !isOver())
		{
			at = pose.at(piece, age(), life() - age());
		}
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		if (at == null || !(glowStrength > 0))
		{
			return;
		}
		double x = spot.getX() + at.x;
		double y = spot.getY() + at.y;
		Point2D on = painter.project(x, y, at.z);
		if (on != null)
		{
			painter.soft(g, on.getX(), on.getY(), glowRadius * painter.scaleAt(x, y, at.z, on.getX(), on.getY()),
				glowRgb, glowStrength * shown(GLOW_FADE, GLOW_FADE));
		}
	}

	@Override
	void end()
	{
		if (piece != null)
		{
			piece.hide();
		}
	}
}
