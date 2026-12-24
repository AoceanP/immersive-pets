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
import java.util.function.DoubleFunction;
import net.runelite.api.gameval.ItemID;

/** What your pet does for every reaction in the HD look. Each one is its own little show. */
final class HdReactions
{
	/** Colours only the HD look uses. */
	static final int QUEST_BLUE = 0x5FA8FF;
	static final int LOG_GREEN = 0x5FC27A;
	static final int CASKET_RED = 0xE0524A;
	static final int PALE_PINK = 0xFFE6F4;
	static final int PAW_PINK = 0xFFB3C6;
	static final int SWEAT_BLUE = 0xCFE6FF;
	static final int BUBBLE_BLUE = 0xDCEBFF;
	static final int CLOUD_GREY = 0x8A92A2;
	static final int PUDDLE_BLUE = 0x4F8CC8;
	static final int SAD_WHITE = 0xD8D8E0;
	static final int BULB_YELLOW = 0xFFF08A;
	private static final int[] CRUMB_COLOURS =
	{
		Effects.CRUMB_BROWN, 0xE8C08A, 0xB07A44
	};
	/** The moments of the game's animations that are held still: the whole cloud and the whole bulb. */
	static final int CLOUD_MOMENT = 6;
	static final int BULB_MOMENT = 9;
	/** How long your pet sleeps in a preview, and how long before a preview wakes it. */
	static final double NAP_SECONDS = 7.2;
	static final double DOZE_SECONDS = 0.9;
	/** How long the bubble lasts after each sign that you're still away. They come every 2.4 seconds. */
	static final double SNORE_ON_SECONDS = 3.4;

	private final HdBits bits;
	private final HdParts parts;
	private final Stage stage;
	private final Spot spot;
	private final HdWords words;
	private final Pictures pictures;
	/** The bubble at your sleeping pet's nose, or null. */
	private SnoreBubble snore;
	/** Whether words may show. */
	private boolean wordy = true;

	/** Remembers what to build with. */
	HdReactions(HdBits bits, Stage stage, HdWords words, Pictures pictures)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.stage = Checks.notNull(stage, "stage");
		this.words = Checks.notNull(words, "words");
		this.pictures = Checks.notNull(pictures, "pictures");
		spot = stage.getSpot();
		parts = new HdParts(bits, stage);
	}

	/** Shows or hides words from now on. */
	void setWordy(boolean shown)
	{
		wordy = shown;
	}

	/** How long a reaction keeps the space over your pet's head busy, in seconds. 0 means it needs none. */
	static double headSeconds(Moment moment)
	{
		switch (moment.reaction)
		{
			case MAX_LEVEL:
			case NEW_PET:
				return 3.3;
			case QUEST:
				return 2.9;
			case COLLECTION_LOG:
			case CLUE:
				return 2.4;
			case PERSONAL_BEST:
				return 2.8;
			case GASP:
				return gaspSeconds(moment.getTier());
			default:
				return 0;
		}
	}

	/** Plays a reaction. crowded says that something else is over your pet's head. */
	void play(Moment moment, boolean crowded)
	{
		switch (moment.reaction)
		{
			case LEVEL_UP:
				levelUp(moment);
				break;
			case MAX_LEVEL:
				maxLevel(moment);
				break;
			case QUEST:
				quest(moment);
				break;
			case COLLECTION_LOG:
				collectionLog(moment);
				break;
			case CLUE:
				clue(moment);
				break;
			case NEW_PET:
				newPet(moment);
				break;
			case GASP:
				gasp(moment);
				break;
			case WORRIED:
				worried(moment, crowded);
				break;
			case SAD:
				sad(moment);
				break;
			case GLAD:
				glad(moment);
				break;
			case CHEER:
				cheer();
				break;
			case KILL_COUNT:
				killCount(moment);
				break;
			case PERSONAL_BEST:
				personalBest(moment);
				break;
			case SLEEP:
				sleep();
				break;
			case WAKE:
				wake(moment);
				break;
			case SNACK:
				snack(moment);
				break;
			default:
				break;
		}
	}

	/** Forgets the sleeping pet. */
	void clear()
	{
		snore = null;
	}

	/** Says a reaction's words over your pet. */
	private void say(Moment moment, double life, double lift, boolean big, int rgb)
	{
		say(moment, age -> moment.words, life, lift, 0, big, rgb);
	}

	/** Says words that can change while they show. */
	private void say(Moment moment, DoubleFunction<String> text, double life, double lift, double clear, boolean big,
		int rgb)
	{
		if (wordy && moment.words != null)
		{
			words.say(text, life, lift, clear, big, rgb);
		}
	}

	/** Toy stars bounce round your pet, leap up, and set off fireworks. */
	private void levelUp(Moment moment)
	{
		bits.glow(spot.getWide() + 50, 1.7, 0.42, Effects.GOLD);
		parts.toys(bits.many(6), 0.85, Effects.GOLD, HdParts.CREAM_WHITE);
		bits.after(1.2, () -> parts.fireworks(new EffectCue(GameEffect.FIREWORKS), spot.top() + 16, 0.55, Effects.GOLD,
			14));
		say(moment, 2, 26, false, Effects.GOLD);
	}

	/** The skill's own cape and what it does, with the biggest fireworks and balloons that pop. */
	private void maxLevel(Moment moment)
	{
		bits.glow(spot.getWide() + 85, 3, 0.6, Effects.GOLD);
		parts.toys(bits.many(5), 0.8, Effects.GOLD, HdParts.CREAM_WHITE, Effects.PARTY_PINK);
		bits.after(1.1, () -> parts.fireworks(new EffectCue(GameEffect.GRAND_FIREWORKS).speed(2.8), spot.top() + 30,
			0.95, Effects.GOLD, 24));
		if (moment.getCape() != null)
		{
			parts.capeEffect(moment.getCape().effect);
		}
		parts.treat(moment.getItemId(), 0.6, 3, -1.25);
		bits.after(0.75, () ->
		{
			parts.poppers(9, Effects.GOLD, HdParts.CREAM_WHITE, Effects.PARTY_PINK);
			bits.ring(14, (spot.getWide() + 90) * bits.getSize(), 0.9, 0.7, 1.8, Effects.GOLD);
		});
		parts.balloons(3, GamePieces.Balloon.YELLOW, GamePieces.Balloon.RED, GamePieces.Balloon.YELLOW);
		bits.after(0.7, () -> parts.sparkle(bits.many(12), 10, spot.top() + 60, HdParts.CREAM_WHITE, 1.8));
		say(moment, 3.2, 92, true, Effects.PARTY_PINK);
	}

	/** What the Quest cape does, round your pet. */
	private void quest(Moment moment)
	{
		parts.balloons(2.8, GamePieces.Balloon.BLUE, GamePieces.Balloon.YELLOW, GamePieces.Balloon.BLUE);
		bits.light(new EffectCue(GameEffect.QUEST_CAPE).speed(3.2).standing().fade(0.4).strength(0.85).at(stage,
			new Vec(0, 0, 0), (spot.getTall() + 70) / 420));
		bits.glow(spot.getWide() + 50, 2.6, 0.45, QUEST_BLUE);
		parts.poppers(13, Effects.GOLD, HdParts.CREAM_WHITE, QUEST_BLUE);
		say(moment, 2.4, 74, false, Effects.PARTY_PINK);
	}

	/** The collection log hops up, with stars going round it. */
	private void collectionLog(Moment moment)
	{
		parts.treat(ItemID.COLLECTION_LOG, 1.2, 2.3, 0.35);
		bits.after(0.3, () -> circle(spot.top() + 30, 0.62, 1.9, 2.2));
		bits.after(0.35, () -> parts.poppers(11, Effects.GOLD, HdParts.CREAM_WHITE, LOG_GREEN));
		say(moment, 2.4, 60, false, Effects.PARTY_PINK);
	}

	/** The game's stars, going round and round in gold. */
	private void circle(double height, double size, double life, double speed)
	{
		bits.light(new EffectCue(GameEffect.CIRCLING_STARS).colour(Effects.GOLD).speed(speed).loopFor(life).fade(0.35)
			.at(stage, new Vec(0, 0, height), size));
	}

	/** The casket opens in a flash and coins tumble out. */
	private void clue(Moment moment)
	{
		parts.treat(moment.getItemId(), 0.6, 2.4, 0);
		bits.after(0.5, () ->
		{
			bits.light(new EffectCue(GameEffect.FLASH_OF_LIGHT).colour(Effects.GOLD).strength(0.8).at(stage,
				new Vec(0, 0, spot.top() + 26), 0.9));
			bits.around(bits.many(9), (angle, i) -> bits.coin(new Vec(0, 0, spot.top() + 20), new Vec(
				Math.cos(angle) * bits.between(30, 85), Math.sin(angle) * bits.between(30, 85),
				bits.between(60, 160))));
			parts.poppers(9, Effects.GOLD, HdParts.CREAM_WHITE, CASKET_RED);
		});
		say(moment, 2.4, 66, false, Effects.PARTY_PINK);
	}

	/** Paw prints run a lap, then a big heart bursts into pink fireworks. */
	private void newPet(Moment moment)
	{
		int pink = Effects.PARTY_PINK;
		bits.glow(spot.getWide() + 85, 3.2, 0.6, pink);
		parts.paws(spot.getWide() + 26, 1.6, 1.4, pink);
		parts.hearts(bits.many(9), 1.8, spot.getWide() + 14);
		bits.after(0.55, () ->
		{
			parts.poppers(15, pink, HdParts.CREAM_WHITE, Effects.GOLD);
			parts.heart(new Vec(0, 0, spot.top() + 26), new Vec(0, 0, 6), 2.3, 1.25 * Math.sqrt(bits.getSize()), pink);
			parts.sparkle(bits.many(10), spot.getTall() * 0.5, spot.top() + 60, PALE_PINK, 1.4);
		});
		bits.after(1.05, () -> parts.fireworks(new EffectCue(GameEffect.FIREWORKS), spot.top() + 26, 0.75, pink, 16));
		parts.balloons(3.1, GamePieces.Balloon.RED, GamePieces.Balloon.YELLOW, GamePieces.Balloon.RED);
		say(moment, 3.1, 72, true, pink);
	}

	/** How long a gasp lasts. A bigger drop lasts longer. */
	private static double gaspSeconds(Pets.Tier tier)
	{
		return tier == Pets.Tier.HUGE ? 2.7 : tier == Pets.Tier.GREAT ? 2.4 : 2.1;
	}

	/** Your pet dreams of what just dropped. The bubble shows the item itself. */
	private void gasp(Moment moment)
	{
		Pets.Tier tier = moment.getTier();
		boolean huge = tier == Pets.Tier.HUGE;
		boolean great = tier == Pets.Tier.GREAT;
		double big = huge ? 1.25 : great ? 1 : 0.85;
		double life = gaspSeconds(tier);
		bits.light(new ThoughtBubble(spot, pictures, life, moment.getItemId(), huge ? 1.25 : great ? 1 : 0.9, big,
			false));
		bits.after(0.15, () -> parts.sparkle(bits.many(huge ? 16 : great ? 9 : 4), spot.top() + 10,
			spot.top() + 80 * big, HdParts.CREAM_WHITE, huge ? 1.7 : great ? 1.3 : 0.9));
		if (great)
		{
			bits.glow(spot.getWide() + 55, 1.8, 0.42, Effects.GOLD);
			circle(spot.top() + ThoughtBubble.BUBBLE_HEIGHT, 1.15, 2.1, 2);
		}
		if (huge)
		{
			bits.glow(spot.getWide() + 80, 1.8, 0.54, Effects.GOLD);
			bits.after(0.3, () -> parts.fireworks(new EffectCue(GameEffect.GRAND_FIREWORKS).speed(3.6), spot.top() + 50,
				1.05, Effects.GOLD, 26));
			parts.toys(bits.many(7), 0.95, Effects.GOLD, HdParts.CREAM_WHITE);
			bits.ring(12, (spot.getWide() + 80) * bits.getSize(), 0.8, 0.7, 1.8, Effects.GOLD);
		}
		say(moment, age -> moment.words, life, 92 * big, ThoughtBubble.BUBBLE_REACH * ThoughtBubble.CLEAR_SHARE * big,
			huge, Effects.GOLD);
	}

	/** Sweat flies off your pet. It thinks of your HP heart, then of food. */
	private void worried(Moment moment, boolean crowded)
	{
		for (int beat = 0; beat < 4; beat++)
		{
			bits.after(beat * 0.34, () -> bits.around(bits.many(3), (angle, i) ->
			{
				int side = i % 2 == 0 ? -1 : 1;
				Vec from = bits.beside(side * spot.getWide() * 0.4, 0, spot.getTall() * 0.92);
				Vec speed = bits.beside(side * bits.between(45, 85), bits.between(-20, 20), bits.between(70, 130));
				bits.light(new TearDrop(bits, from, speed, 330, 1.4, 2.6, SWEAT_BLUE));
			}));
		}
		if (!crowded)
		{
			bits.light(new ThoughtBubble(spot, pictures, 2.1, ItemID.SHARK, 1, 1, true));
		}
		double clear = crowded ? 0 : ThoughtBubble.BUBBLE_REACH * ThoughtBubble.CLEAR_SHARE;
		say(moment, age -> moment.words, 2.1, 92, clear, true, Effects.WORRY_ORANGE);
	}

	/** A small rain cloud, with a puddle that grows in front of your pet. */
	private void sad(Moment moment)
	{
		double life = 3.4;
		bits.light(new PieceLight(spot, life, () -> stage.getPieces().effect(GameEffect.PUDDLE, PUDDLE_BLUE),
			(piece, age, left) ->
			{
				Vec at = bits.beside(0, -spot.getWide() * 0.8 - 16, 3);
				piece.firmer(2);
				piece.play(age * 0.7, true);
				piece.look((0.3 + spot.getWide() / 110) * Motion.smooth((age - 0.6) / 1.4), 0.75 * cloudy(age, left));
				stage.put(piece, at, stage.getFacing());
				return at;
			}));
		bits.light(new PieceLight(spot, life, () -> stage.getPieces().effect(GameEffect.SMOKE_PUFF, CLOUD_GREY),
			(piece, age, left) ->
			{
				Vec at = new Vec(Math.sin(age * 1.3) * 5, 0, spot.top() + 40 + Math.sin(age * 2.2) * 2);
				piece.firmer(3);
				piece.hold(CLOUD_MOMENT);
				piece.look(0.95 * Math.sqrt(bits.getSize()) * Motion.smooth(age / 0.4), cloudy(age, left));
				stage.put(piece, at, stage.getFacing());
				return at;
			}));
		int drops = bits.many(26);
		for (int i = 0; i < drops; i++)
		{
			bits.after(0.5 + 2.1 * i / drops, () -> bits.light(new TearDrop(bits, new Vec(bits.between(-20, 20),
				bits.between(-14, 14), spot.top() + 24), new Vec(0, 0, -30), 380, 2, 1.7, Effects.TEAR_BLUE)));
		}
		say(moment, 3, 92, false, SAD_WHITE);
	}

	/** How much of the cloud shows. */
	private static double cloudy(double age, double left)
	{
		return Motion.smooth(age / 0.4) * Motion.smooth(left / 0.5);
	}

	/** Happy paw prints run a lap, and hearts float up. */
	private void glad(Moment moment)
	{
		bits.glow(spot.getWide() + 45, 2, 0.35, Effects.HEART_PINK);
		parts.paws(spot.getWide() + 24, 1.3, 1.1, PAW_PINK);
		parts.hearts(bits.many(7), 1.2, spot.getWide() + 12);
		say(moment, 2.3, 14, false, Effects.HEART_PINK);
	}

	/** Pom-poms on the left, on the right and up high, then fireworks. */
	private void cheer()
	{
		bits.after(0, () -> pomPom(-1));
		bits.after(0.38, () -> pomPom(1));
		bits.after(0.76, () ->
		{
			pomPom(0);
			parts.fireworks(new EffectCue(GameEffect.FIREWORKS), spot.top() + 14, 0.8, Effects.CHEER_GREEN, 8);
		});
	}

	/** One pom-pom: short ribbons that burst open and droop. A side of 0 is the one up high. */
	private void pomPom(int side)
	{
		Vec at = bits.beside(side * (spot.getWide() + 22), 0, side == 0 ? spot.top() + 12 : spot.getTall() * 0.75);
		double speed = side == 0 ? 115 : 85;
		bits.flash(at, 0.2, 12, 0.6, Effects.CHEER_GREEN);
		bits.around(bits.many(side == 0 ? 17 : 11), (angle, i) ->
		{
			double tilt = bits.between(-0.4, 1.4);
			bits.mote(at, new Vec(Math.cos(angle) * Math.cos(tilt) * speed, Math.sin(angle) * Math.cos(tilt) * speed,
				Math.sin(tilt) * speed + 30), 210, 2.2, bits.between(0.6, 0.95), 1.9,
				i % 2 == 0 ? HdParts.CREAM_WHITE : Effects.CHEER_GREEN, 9);
		});
	}

	/** The number ticks up and lands with a pop. */
	private void killCount(Moment moment)
	{
		int green = Effects.CHEER_GREEN;
		bits.ring(12, (spot.getWide() + 60) * bits.getSize(), 0.8, 0.7, 1.8, green);
		bits.after(0.42, () ->
		{
			bits.light(new EffectCue(GameEffect.POP).colour(green).speed(0.7).strength(0.8).at(stage,
				new Vec(0, 0, spot.top() + 18), 0.95));
			bits.around(bits.many(20), (angle, i) -> bits.paper(new Vec(Math.cos(angle) * spot.getWide() * 0.6,
				Math.sin(angle) * spot.getWide() * 0.6, 8), new Vec(Math.cos(angle) * 75, Math.sin(angle) * 75,
				bits.between(170, 260)), i % 3 == 0 ? green : i % 3 == 1 ? HdParts.CREAM_WHITE : Effects.GOLD));
		});
		parts.toys(bits.many(4), 0.9, green, Effects.GOLD);
		say(moment, age -> countWords(moment, age), 2.2, 20, 0, false, green);
	}

	/** The kill count while it ticks up over its last three kills. */
	static String countWords(Moment moment, double age)
	{
		int count = moment.getCount();
		if (count <= 0)
		{
			return moment.words;
		}
		return "KC " + Math.max(1, Math.min(count, count - 3 + (int) (age / 0.14))) + "!";
	}

	/** A watch and one fast lap of light, then fireworks. */
	private void personalBest(Moment moment)
	{
		bits.glow(spot.getWide() + 80, 2.8, 0.55, Effects.GOLD);
		parts.treat(ItemID.TRAIL_WATCH, 1.2, 2.7, 1.25);
		int ticks = 36;
		bits.around(ticks, (angle, i) -> bits.after(i * 0.018, () ->
		{
			double reach = spot.getWide() + 30;
			bits.mote(new Vec(Math.cos(-angle) * reach, Math.sin(-angle) * reach, 4), new Vec(0, 0, 10), 0, 0, 0.9,
				2.6, i % 3 == 0 ? HdParts.CREAM_WHITE : Effects.GOLD, 2);
		}));
		bits.after(0.68, () ->
		{
			bits.ring(spot.getWide() + 30, (spot.getWide() + 105) * bits.getSize(), 0.8, 0.9, 2.4, Effects.GOLD);
			parts.poppers(14, Effects.GOLD, HdParts.CREAM_WHITE, Effects.PARTY_PINK);
			parts.fireworks(new EffectCue(GameEffect.GRAND_FIREWORKS).speed(4), spot.top() + 30, 0.85, Effects.GOLD,
				20);
		});
		say(moment, 2.8, 66, true, Effects.PARTY_PINK);
	}

	/** A bubble at your pet's nose that breathes. It stays while you're away. */
	private void sleep()
	{
		if (isAsleep())
		{
			snore.lastUntil(snore.age() + SNORE_ON_SECONDS);
			return;
		}
		doze(SNORE_ON_SECONDS);
	}

	/** Shows a nap from start to end, for the preview. */
	void nap()
	{
		if (!isAsleep())
		{
			doze(NAP_SECONDS);
		}
	}

	/** Whether the bubble is up. */
	private boolean isAsleep()
	{
		return snore != null && !snore.isOver();
	}

	/** Puts up the bubble. */
	private void doze(double seconds)
	{
		snore = new SnoreBubble(bits, seconds, number ->
		{
			if (wordy)
			{
				parts.sleepyZ(number);
			}
		});
		bits.light(snore);
	}

	/** The bubble pops and a light bulb switches on. */
	private void wake(Moment moment)
	{
		if (isAsleep())
		{
			snore.lastUntil(snore.age());
			awake(moment);
			return;
		}
		doze(DOZE_SECONDS);
		bits.after(DOZE_SECONDS, () -> awake(moment));
	}

	/** Pops the bubble. */
	private void awake(Moment moment)
	{
		snore = null;
		Vec nose = SnoreBubble.nose(bits, 9);
		bits.popRing(nose, 5, 17, 0.3, 0.9, BUBBLE_BLUE);
		bits.around(7, (angle, i) -> bits.light(new TearDrop(bits, nose, new Vec(Math.cos(angle) * 60,
			Math.sin(angle) * 60, bits.between(30, 90)), 330, 0.6, 1.4, SWEAT_BLUE)));
		bits.light(new EffectCue(GameEffect.POP).colour(BUBBLE_BLUE).strength(0.8).at(stage, nose, 0.4));
		double on = 0.2;
		bulb(0, on, GamePieces.OWN_COLOURS);
		bits.after(on, () -> bulb(on, 1.7, BULB_YELLOW));
		bits.after(0.15, () -> parts.sparkle(bits.many(7), spot.top(), spot.top() + 50, Effects.AWAKE_YELLOW, 0.4));
		say(moment, 1.5, 44, true, Effects.AWAKE_YELLOW);
	}

	/** The light bulb between two moments, dark or lit. */
	private void bulb(double from, double to, int rgb)
	{
		PieceLight bulb = new PieceLight(spot, to - from, () -> stage.getPieces().effect(GameEffect.LIGHT_BULB, rgb),
			(piece, age, left) ->
			{
				double since = from + age;
				Vec at = new Vec(0, 0, spot.top() + 22 + 10 * Math.sin(Motion.clamp(since / 0.4) * Math.PI));
				piece.hold(BULB_MOMENT);
				piece.look(0.8 * Motion.smooth(since / 0.2) * (from > 0 ? Motion.smooth(left / 0.2) : 1), 1);
				stage.put(piece, at, stage.getFacing());
				return at;
			});
		bits.light(from > 0 ? bulb.glow(36, 0.32, Effects.AWAKE_YELLOW) : bulb);
	}

	/** Your pet eats what you just ate, in three bites. */
	private void snack(Moment moment)
	{
		if (moment.getItemId() > 0)
		{
			bits.light(new SnackPicture(bits, pictures, moment.getItemId()));
		}
		for (double bite : SnackPicture.BITE_TIMES)
		{
			bits.after(bite, () -> bits.around(bits.many(6), (angle, i) -> bits.crumb(bits.beside(spot.getWide() + 2, 0,
				spot.getTall() * 0.75), new Vec(Math.cos(angle) * bits.between(20, 55), Math.sin(angle)
				* bits.between(20, 55), bits.between(50, 120)), bits.pick(CRUMB_COLOURS))));
		}
		bits.after(1.5, () -> parts.hearts(1, 0.1, 0));
		say(moment, 1.9, 0, false, Effects.CRUMB_BROWN);
	}
}
