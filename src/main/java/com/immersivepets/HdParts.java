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
import com.immersivepets.kit.paint.Fades;
import com.immersivepets.kit.paint.Ramp;

/** The bigger things several reactions share: fireworks, poppers, balloons, hearts, paw prints and items. */
final class HdParts
{
	/** Colours. */
	static final int CREAM_WHITE = 0xFFF3D0;
	static final int SOFT_WHITE = 0xFFF6E8;
	static final int SLEEPY_LILAC = 0xC4B4FF;
	static final int HERB_GREEN = 0x5FB84E;
	/** How a spark cools. */
	private static final Ramp HOT_GOLD = new Ramp(Colours.WHITE_RGB).then(0.4, Effects.GOLD).then(1, 0xB06A1C);
	/** How many paw prints one lap has. */
	static final int PRINTS_PER_LAP = 14;
	/** How long a balloon takes to pop, and how many moments of the game's own pop it shows. */
	static final double POP_SECONDS = 0.2;
	static final int POP_MOMENTS = 5;
	/** The moment of the heart's animation that shows it whole. */
	static final int HEART_MOMENT = 8;
	/** How far to the right, and how far back, each of the three balloons floats. */
	private static final double[] BALLOON_SIDES =
	{
		-1, 1, 0.1
	};
	private static final double[] BALLOON_REACH =
	{
		30, 28, 0
	};
	private static final double[] BALLOON_BACK =
	{
		16, 10, 46
	};

	private final HdBits bits;
	private final Stage stage;
	private final Spot spot;

	/** Remembers what to build with. */
	HdParts(HdBits bits, Stage stage)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.stage = Checks.notNull(stage, "stage");
		spot = stage.getSpot();
	}

	/** Paw prints that run round your pet. */
	void paws(double reach, double laps, double seconds, int rgb)
	{
		int prints = (int) Math.round(laps * PRINTS_PER_LAP);
		for (int i = 0; i < prints; i++)
		{
			double turn = 2 * Math.PI * i / PRINTS_PER_LAP + 0.6;
			double out = reach + (i % 2 == 0 ? -6 : 6);
			bits.after(seconds * i / prints, () -> bits.light(new PawPrint(spot.getX() + Math.cos(turn) * out,
				spot.getY() + Math.sin(turn) * out, turn + Math.PI / 2, rgb)));
		}
	}

	/** The game's own heart, floating off with a swing and a beat. */
	void heart(Vec from, Vec speed, double life, double size, int rgb)
	{
		bits.light(new PieceLight(spot, life, () -> stage.getPieces().effect(GameEffect.HEART, rgb),
			(piece, age, left) ->
			{
				Vec swing = bits.beside(Math.sin(age * 2.4 + from.x) * 5, 0, 0);
				Vec at = new Vec(from.x + speed.x * age + swing.x, from.y + speed.y * age + swing.y,
					from.z + speed.z * age);
				piece.hold(HEART_MOMENT);
				piece.look(size * (1 + 0.1 * Math.sin(age * 8)) * Motion.smooth(age / 0.18),
					Motion.smooth(age / 0.15) * Motion.smooth(left / 0.5));
				stage.put(piece, at, stage.getFacing() + Math.sin(age * 3 + from.y) * 0.5);
				return at;
			}).glow(34 * size, 0.2, rgb));
	}

	/** Hearts that float up round your pet, one after another. */
	void hearts(int number, double seconds, double reach)
	{
		bits.around(number, (angle, i) -> bits.after(seconds * i / number, () -> heart(
			new Vec(Math.cos(angle * 3) * reach, Math.sin(angle * 3) * reach, spot.getTall() * 0.6),
			new Vec(Math.cos(angle * 3) * 10, Math.sin(angle * 3) * 10, bits.between(40, 56)), 1.8,
			bits.between(0.34, 0.5), Effects.HEART_PINK)));
	}

	/** The game's own fireworks in one of our colours, with our sparks falling out of them. */
	void fireworks(EffectCue cue, double height, double size, int rgb, int sparks)
	{
		cue.colour(rgb).firmer(1.7);
		bits.light(cue.at(stage, new Vec(0, 0, height), size));
		bits.around(bits.many(sparks), (angle, i) -> bits.after(bits.between(0.1, 0.8) * cue.seconds(), () ->
		{
			double turn = bits.between(0, 2 * Math.PI);
			double out = bits.between(0.3, 1) * 80 * size;
			bits.mote(new Vec(Math.cos(turn) * out, Math.sin(turn) * out, height + bits.between(-40, 70) * size),
				new Vec(Math.cos(turn) * 24, Math.sin(turn) * 24, 20), 90, 0, bits.between(0.7, 1.1), 1.7,
				HdBits.paler(rgb, 0.35), 8);
		}));
	}

	/** Twinkles round your pet between two heights, spread over a while. */
	void sparkle(int number, double low, double high, int rgb, double seconds)
	{
		bits.around(number, (angle, i) -> bits.after(bits.between(0, seconds), () ->
		{
			double turn = bits.between(0, 2 * Math.PI);
			double out = bits.between(0.3, 1) * (spot.getWide() + 24);
			bits.glint(new Vec(Math.cos(turn) * out, Math.sin(turn) * out, bits.between(low, high)),
				bits.between(0.4, 0.8), bits.between(5, 9), rgb);
		}));
	}

	/** Toy stars that bounce round your pet and leap. */
	void toys(int number, double leap, int... colours)
	{
		bits.around(number, (angle, i) -> bits.light(new ToyStar(bits, angle, leap + i * 0.07,
			colours[i % colours.length])));
	}

	/** Two party poppers, one on each side, fired over your pet's head. */
	void poppers(int number, int... colours)
	{
		popper(-1, number, colours);
		bits.after(0.16, () -> popper(1, number, colours));
	}

	/** One popper: a flash, smoke, party paper and ribbons. */
	private void popper(int side, int number, int... colours)
	{
		double reach = (spot.getWide() + 38) * side;
		Vec from = bits.beside(reach, 0, 4);
		bits.flash(bits.beside(reach, 0, 10), 0.25, 18, 0.8, CREAM_WHITE);
		bits.around(3, (angle, i) -> bits.smoke(from, new Vec(bits.between(-20, 20), bits.between(-20, 20), 24), 0.6,
			4, 16, 0.3, SOFT_WHITE));
		bits.around(bits.many(number), (angle, i) -> bits.paper(from, aim(side), colours[i % colours.length]));
		bits.around(bits.many(3), (angle, i) -> bits.light(new Streamer(new Vec(spot.getX() + from.x,
			spot.getY() + from.y, from.z), aim(side), bits.between(1.4, 1.9), bits.between(0, 2 * Math.PI),
			colours[i % colours.length])));
	}

	/** How a piece leaves a popper: up and across your pet. */
	private Vec aim(int side)
	{
		Vec across = bits.beside(-side * bits.between(10, 150), 0, 0);
		return new Vec(across.x + bits.between(-45, 45), across.y + bits.between(-45, 45),
			bits.between(190, 330) + spot.getTall() * 0.9);
	}

	/** Three of the game's party balloons float up round your pet, then pop. */
	void balloons(double life, GamePieces.Balloon... colours)
	{
		for (int i = 0; i < colours.length && i < BALLOON_SIDES.length; i++)
		{
			balloon(i, colours[i], life + i * 0.12);
		}
	}

	/** One balloon with its string. It pops at the top, and party paper falls out. */
	private void balloon(int number, GamePieces.Balloon colour, double life)
	{
		double up = life - POP_SECONDS;
		bits.light(new BalloonString(spot, up, number, age -> balloonAt(number, age, life)));
		bits.light(new PieceLight(spot, up, () -> stage.getPieces().balloon(colour), (piece, age, left) ->
		{
			Vec low = balloonAt(number, age, life);
			Vec at = new Vec(low.x, low.y, low.z + 8);
			piece.look(0.62 * Motion.smooth(age / 0.35), 1);
			stage.put(piece, at, stage.getFacing() + 1 + Math.sin(age + number) * 0.4);
			return at;
		}));
		bits.after(up, () -> pop(balloonAt(number, up, life), colour.rgb));
	}

	/** Where the bottom of a balloon is after this long. */
	private Vec balloonAt(int number, double age, double life)
	{
		Vec at = bits.beside(BALLOON_SIDES[number] * (spot.getWide() + BALLOON_REACH[number]), BALLOON_BACK[number],
			6 + (spot.getTall() + 95) * (0.35 * Motion.easeOut(age / 0.7) + 0.65 * Motion.clamp(age / life)));
		return new Vec(at.x + Math.sin(age * 1.7 + number * 2) * 6, at.y + Math.cos(age * 1.4 + number) * 5, at.z);
	}

	/** The game's own balloon pop, with party paper in the balloon's colour. */
	private void pop(Vec low, int rgb)
	{
		Vec middle = new Vec(low.x, low.y, low.z + 14);
		bits.light(new PieceLight(spot, POP_SECONDS, () -> stage.getPieces().effect(GameEffect.BALLOON_POP, rgb),
			(piece, age, left) ->
			{
				piece.hold(Math.min(POP_MOMENTS, 1 + (int) (age / POP_SECONDS * POP_MOMENTS)));
				piece.look(0.62, 1);
				stage.put(piece, middle, stage.getFacing());
				return middle;
			}));
		bits.around(bits.many(9), (angle, i) -> bits.paper(new Vec(low.x, low.y, low.z + 8), new Vec(
			Math.cos(angle) * bits.between(30, 80), Math.sin(angle) * bits.between(30, 80), bits.between(20, 110)),
			i % 3 == 0 ? CREAM_WHITE : rgb));
	}

	/**
	 * One of the game's items hops up over your pet, spins once and shrinks away. stand is how far it's tipped up from
	 * lying flat; below 0 shows its other side.
	 */
	void treat(int itemId, double size, double life, double stand)
	{
		if (itemId <= 0)
		{
			return;
		}
		double lift = stand == 0 ? 12 : 22;
		bits.light(new PieceLight(spot, life, () -> stage.getPieces().item(itemId, stand), (piece, age, left) ->
		{
			Vec at = new Vec(0, 0, lift + Motion.lerp(spot.getTall() * 0.6, spot.top() + 14, Motion.easeOut(age / 0.45))
				+ 14 * Math.sin(Motion.clamp(age / 0.6) * Math.PI) + Math.sin(age * 3) * 2);
			piece.look(size * Motion.smooth(age / 0.3) * Motion.smooth(left / 0.3), 1);
			stage.put(piece, at, stage.getFacing() + 2 * Math.PI * Motion.easeOut(age) + Math.sin(age * 1.6) * 0.3);
			return at;
		}).glow(34, 0.22, Effects.GOLD));
	}

	/** What a skill's own cape does, small and beside your pet, with our sparks flying off it. */
	void capeEffect(GameEffect effect)
	{
		EffectCue cue = new EffectCue(effect).speed(effect.seconds / 3.19).standing().fade(0.3);
		if (effect == GameEffect.HERBLORE_CAPE)
		{
			// The game makes its potions in five bright colours at once. One herb green is calmer.
			cue.colour(HERB_GREEN);
		}
		double tall = effect.high - effect.low;
		double size = 0.42 * Math.max(0.7, Math.min(1.35, Math.sqrt(288 / tall)));
		Vec beside = bits.beside(spot.getWide() + 62, 0, 0);
		bits.light(cue.at(stage, beside, size));
		Vec from = new Vec(beside.x, beside.y, 22);
		for (int beat = 0; beat < 3; beat++)
		{
			bits.after(0.75 + beat * 0.5, () -> bits.around(bits.many(8), (angle, i) -> bits.spark(from, new Vec(
				Math.cos(angle) * bits.between(30, 90), Math.sin(angle) * bits.between(30, 90), bits.between(60, 170)),
				420, bits.between(0.35, 0.6), HOT_GOLD)));
		}
	}

	/** One of the Zs from the game's own yawn, drifting off your pet. */
	void sleepyZ(int number)
	{
		double life = 2.3;
		double size = 0.62 + number % 3 * 0.2;
		bits.light(new PieceLight(spot, life, () -> stage.getPieces().effect(GameEffect.SLEEPY_Z, SLEEPY_LILAC),
			(piece, age, left) ->
			{
				double swing = Math.sin(age * 2.4);
				Vec at = bits.beside(13 * age + swing * 6, 0, spot.top() - 4 + 28 * age);
				piece.hold(34);
				piece.firmer(3);
				piece.look(size * (0.7 + 0.5 * Motion.easeOut(age / life)), Fades.fade(age / life, 0.12, 0.6));
				stage.put(piece, at, stage.getFacing() + swing * 0.5);
				return at;
			}));
	}
}
