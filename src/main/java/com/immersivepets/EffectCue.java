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

/** How one of the game's effects should play: its colour, speed, size and how it comes and goes. */
final class EffectCue
{
	/** How long it takes to appear, when it fades. */
	private static final double FADE_IN = 0.15;

	private final GameEffect effect;
	private int rgb = GamePieces.OWN_COLOURS;
	private double speed = 1;
	private double strength = 1;
	private double firm = 1;
	/** How long it takes to go, or 0 to not fade at all. */
	private double fadeOut;
	/** How long it goes round and round, or 0 to play once. */
	private double loopSeconds;
	/** Whether its lowest part stands on the spot, instead of its middle. */
	private boolean stands;

	/** Starts with the effect just as the game plays it. */
	EffectCue(GameEffect effect)
	{
		this.effect = Checks.notNull(effect, "effect");
	}

	/** Gives it one of our colours. */
	EffectCue colour(int colour)
	{
		rgb = colour;
		return this;
	}

	/** Plays it faster: 2 is twice as fast. */
	EffectCue speed(double times)
	{
		speed = Checks.above(times, 0, "times");
		return this;
	}

	/** Shows only this much of it: 1 is all of it. */
	EffectCue strength(double share)
	{
		strength = share;
		return this;
	}

	/** Makes its see-through parts more solid. */
	EffectCue firmer(double times)
	{
		firm = Checks.above(times, 0, "times");
		return this;
	}

	/** Fades it in, and out over this many seconds. */
	EffectCue fade(double seconds)
	{
		fadeOut = Checks.above(seconds, 0, "seconds");
		return this;
	}

	/** Lets it go round and round for this many seconds. */
	EffectCue loopFor(double seconds)
	{
		loopSeconds = Checks.above(seconds, 0, "seconds");
		return this;
	}

	/** Stands it on the spot. */
	EffectCue standing()
	{
		stands = true;
		return this;
	}

	/** How long it shows, in seconds. */
	double seconds()
	{
		return loopSeconds > 0 ? loopSeconds : effect.seconds / speed;
	}

	/** Makes it, on a spot next to your pet and this big. */
	PieceLight at(Stage stage, Vec spot, double size)
	{
		double height = stands ? spot.z + (effect.high - effect.low) / 2.0 * size : spot.z;
		Vec middle = new Vec(spot.x, spot.y, height);
		return new PieceLight(stage.getSpot(), seconds(), () -> stage.getPieces().effect(effect, rgb),
			(piece, age, left) ->
			{
				double seen = fadeOut > 0 ? Motion.smooth(age / FADE_IN) * Motion.smooth(left / fadeOut) : 1;
				piece.firmer(firm);
				piece.play(age * speed, loopSeconds > 0);
				piece.look(size, strength * seen);
				stage.put(piece, middle, stage.getFacing());
				return middle;
			});
	}
}
