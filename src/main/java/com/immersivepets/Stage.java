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
import net.runelite.api.coords.LocalPoint;

/** Where the show happens: your pet's spot, the part of the world it's in, and which way you're looking. */
final class Stage
{
	private final Spot spot;
	private final GamePieces pieces;
	/** The world, or boat, it's on, and the floor. */
	private int view = -1;
	private int plane;
	/** Which way a model must turn to face you, in radians. */
	private double facing;

	/** Sets up the stage. */
	Stage(Spot spot, GamePieces pieces)
	{
		this.spot = Checks.notNull(spot, "spot");
		this.pieces = Checks.notNull(pieces, "pieces");
	}

	/** Sets the world, or boat, it's on, and the floor. */
	void setView(int newView, int newPlane)
	{
		view = newView;
		plane = newPlane;
	}

	/** Sets which way a model must turn to face you. */
	void setFacing(double angle)
	{
		facing = Checks.finite(angle, "angle");
	}

	/** Which way a model must turn to face you. */
	double getFacing()
	{
		return facing;
	}

	/** Your pet. */
	Spot getSpot()
	{
		return spot;
	}

	/** The game's own models. */
	GamePieces getPieces()
	{
		return pieces;
	}

	/** Puts a model on a spot next to your pet. */
	void put(GamePiece piece, Vec at, double turn)
	{
		piece.place(new LocalPoint((int) Math.round(spot.getX() + at.x), (int) Math.round(spot.getY() + at.y), view),
			plane, at.z, turn);
	}
}
