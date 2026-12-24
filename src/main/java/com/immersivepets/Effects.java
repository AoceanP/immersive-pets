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

/**
 * WHAT: The recipe for every reaction: which particles it throws, how many, and in what colour.
 * FUNCTION: It has three parts:
 * - play() throws one reaction's particles at a spot, scaled by an amount;
 * - colourOf() gives each reaction its colour, for its words and its panel button;
 * - popStyle() and isCelebration() say how its words pop and whether it counts as a celebration.
 * WHY: Keeping every recipe in one table, with named counts and colours, means the plugin only decides when a
 * reaction happens, and how it looks can be tuned here without touching any game logic.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
final class Effects
{
	/**
	 * Each reaction's colour, as 0xRRGGBB: its words and its bar on the panel's preview button (glows pick their
	 * own).
	 */
	static final int GOLD = 0xFFD34D;
	static final int PARTY_PINK = 0xFF7EB6;
	static final int HEART_PINK = 0xFF5C80;
	static final int WORRY_ORANGE = 0xFFA040;
	static final int SAD_GREY = 0xB0B0B8;
	static final int SLEEPY_LILAC = 0xB9A8FF;
	static final int AWAKE_YELLOW = 0xFFF27A;
	static final int CRUMB_BROWN = 0xD8A060;
	static final int CHEER_GREEN = 0x7CFF9A;
	/** Tears are blue; sweat is a pale blue-white, so the two kinds of droplet never look alike. */
	static final int TEAR_BLUE = 0x5AA9FF;
	static final int SWEAT_WHITE = 0xE8F4FF;

	/** Particle counts at an Effect size of 100%. */
	static final int LEVEL_SPARKS = 14;
	static final int LEVEL_STARS = 10;
	static final int MAX_CONFETTI = 40;
	static final int MAX_STARS = 16;
	static final int MAX_GLINTS = 12;
	static final int PARTY_CONFETTI = 28;
	static final int PARTY_STARS = 8;
	static final int PET_CONFETTI = 50;
	static final int PET_HEARTS = 10;
	static final int PET_STARS = 14;
	static final int GASP_GLINTS = 10;
	static final int GASP_SPARKS = 12;
	static final int SWEAT_DROPS = 5;
	static final int TEAR_DROPS = 8;
	static final int GLAD_HEARTS = 6;
	static final int GLAD_MOTES = 8;
	static final int CHEER_SPARKS = 8;
	static final int CHEER_STARS = 4;
	static final int KILL_CONFETTI = 18;
	static final int BEST_CONFETTI = 36;
	static final int BEST_GLINTS = 10;
	static final int WAKE_GLINTS = 4;
	static final int SNACK_CRUMBS = 10;
	static final int SNACK_HEARTS = 1;

	/** A glow's radius in local units, and how long it lasts in seconds. */
	static final float SMALL_GLOW = 40f;
	static final float BIG_GLOW = 90f;
	static final double GLOW_SECONDS = 0.6;
	static final double BIG_GLOW_SECONDS = 0.9;

	/**
	 * WHAT: A private constructor, so nobody makes an Effects object.
	 * FUNCTION: It's empty on purpose; the class only has static recipes.
	 * WHY: There's nothing to create, only recipes to play.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Effects()
	{
	}

	/**
	 * WHAT: Throws one reaction's particles at a spot.
	 * FUNCTION: Each reaction is a short list of bursts from the counts above, every count times amount (except the
 * snack's single heart, which is always one):
	 * - LEVEL_UP: sparks, stars and a small gold glow;
	 * - MAX_LEVEL: a confetti fountain, stars, glints and a big gold glow;
	 * - QUEST, COLLECTION_LOG and CLUE: confetti and stars;
	 * - NEW_PET: the most confetti, hearts and stars, and a big pink glow;
	 * - GASP: glints and sparks (the drop's tier is already in amount);
	 * - WORRIED: pale sweat droplets; SAD: blue teardrop droplets;
	 * - GLAD: hearts and motes; CHEER: sparks and stars;
	 * - KILL_COUNT: confetti; PERSONAL_BEST: confetti, glints and a big gold glow;
	 * - SLEEP: nothing, its "Zz" is the whole effect; WAKE: a few glints;
	 * - SNACK: crumbs and one heart.
	 * Tear and sweat droplets are tinted by setting particles.tint around the burst, then putting it back.
	 * WHY: One switch is the whole look of the plugin, easy to read and tune.
	 * PRE: Client thread. z is the height to burst from, in local units.
	 * POST: The particles are added, up to the particle cap.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if particles or reaction is null; IllegalArgumentException if amount isn't above 0.
	 */
	static void play(Particles particles, Pets.Reaction reaction, double x, double y, double z, double amount)
	{
		Checks.notNull(particles, "particles");
		Checks.notNull(reaction, "reaction");
		Checks.above(amount, 0, "amount");
		switch (reaction)
		{
			case LEVEL_UP:
				particles.burst(Particles.Kind.SPARK, x, y, z, LEVEL_SPARKS, amount);
				particles.burst(Particles.Kind.STAR, x, y, z, LEVEL_STARS, amount);
				particles.single(Particles.Kind.GLOW, x, y, z, GOLD, SMALL_GLOW, GLOW_SECONDS);
				break;
			case MAX_LEVEL:
				particles.burst(Particles.Kind.CONFETTI, x, y, z, MAX_CONFETTI, amount);
				particles.burst(Particles.Kind.STAR, x, y, z, MAX_STARS, amount);
				particles.burst(Particles.Kind.GLINT, x, y, z, MAX_GLINTS, amount);
				particles.single(Particles.Kind.GLOW, x, y, z, GOLD, BIG_GLOW, BIG_GLOW_SECONDS);
				break;
			case QUEST:
			case COLLECTION_LOG:
			case CLUE:
				particles.burst(Particles.Kind.CONFETTI, x, y, z, PARTY_CONFETTI, amount);
				particles.burst(Particles.Kind.STAR, x, y, z, PARTY_STARS, amount);
				break;
			case NEW_PET:
				particles.burst(Particles.Kind.CONFETTI, x, y, z, PET_CONFETTI, amount);
				particles.burst(Particles.Kind.HEART, x, y, z, PET_HEARTS, amount);
				particles.burst(Particles.Kind.STAR, x, y, z, PET_STARS, amount);
				particles.single(Particles.Kind.GLOW, x, y, z, PARTY_PINK, BIG_GLOW, BIG_GLOW_SECONDS);
				break;
			case GASP:
				particles.burst(Particles.Kind.GLINT, x, y, z, GASP_GLINTS, amount);
				particles.burst(Particles.Kind.SPARK, x, y, z, GASP_SPARKS, amount);
				break;
			case WORRIED:
				tinted(particles, SWEAT_WHITE, Particles.Kind.DROPLET, x, y, z, SWEAT_DROPS, amount);
				break;
			case SAD:
				tinted(particles, TEAR_BLUE, Particles.Kind.DROPLET, x, y, z, TEAR_DROPS, amount);
				break;
			case GLAD:
				particles.burst(Particles.Kind.HEART, x, y, z, GLAD_HEARTS, amount);
				particles.burst(Particles.Kind.MOTE, x, y, z, GLAD_MOTES, amount);
				break;
			case CHEER:
				particles.burst(Particles.Kind.SPARK, x, y, z, CHEER_SPARKS, amount);
				particles.burst(Particles.Kind.STAR, x, y, z, CHEER_STARS, amount);
				break;
			case KILL_COUNT:
				particles.burst(Particles.Kind.CONFETTI, x, y, z, KILL_CONFETTI, amount);
				break;
			case PERSONAL_BEST:
				particles.burst(Particles.Kind.CONFETTI, x, y, z, BEST_CONFETTI, amount);
				particles.burst(Particles.Kind.GLINT, x, y, z, BEST_GLINTS, amount);
				particles.single(Particles.Kind.GLOW, x, y, z, GOLD, BIG_GLOW, BIG_GLOW_SECONDS);
				break;
			case WAKE:
				particles.burst(Particles.Kind.GLINT, x, y, z, WAKE_GLINTS, amount);
				break;
			case SNACK:
				particles.burst(Particles.Kind.CRUMB, x, y, z, SNACK_CRUMBS, amount);
				particles.burst(Particles.Kind.HEART, x, y, z, SNACK_HEARTS, 1);
				break;
			case SLEEP:
			default:
				break;
		}
	}

	/**
	 * WHAT: One burst in a given colour.
	 * FUNCTION: It sets particles.tint, bursts, and puts the old tint back in a finally block.
	 * WHY: The tint must never leak into the next reaction's bursts, even if a burst throws.
	 * PRE: Client thread. rgb is 0xRRGGBB.
	 * POST: The particles are added; the tint is as it was.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException from burst() on a bad count or amount.
	 */
	private static void tinted(Particles particles, int rgb, Particles.Kind kind, double x, double y, double z,
		int n, double amount)
	{
		int before = particles.tint;
		particles.tint = rgb;
		try
		{
			particles.burst(kind, x, y, z, n, amount);
		}
		finally
		{
			particles.tint = before;
		}
	}

	/**
	 * WHAT: Each reaction's colour: its words, and its bar on the panel's preview button.
	 * FUNCTION: The switch groups them:
	 * - party pink for the big moments (99s, quests, log slots, clues, new pets, personal bests);
	 * - green for boss cheers and kill counts;
	 * - one colour each for worry, sadness, gladness, sleep, waking and snacks;
	 * - gold for level ups and drops.
	 * WHY: One table keeps the panel and the words matching.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour as 0xRRGGBB
	 * THROWS: NullPointerException if reaction is null.
	 */
	static int colourOf(Pets.Reaction reaction)
	{
		switch (Checks.notNull(reaction, "reaction"))
		{
			case MAX_LEVEL:
			case QUEST:
			case COLLECTION_LOG:
			case CLUE:
			case NEW_PET:
			case PERSONAL_BEST:
				return PARTY_PINK;
			case CHEER:
			case KILL_COUNT:
				return CHEER_GREEN;
			case WORRIED:
				return WORRY_ORANGE;
			case SAD:
				return SAD_GREY;
			case GLAD:
				return HEART_PINK;
			case SLEEP:
				return SLEEPY_LILAC;
			case WAKE:
				return AWAKE_YELLOW;
			case SNACK:
				return CRUMB_BROWN;
			case LEVEL_UP:
			case GASP:
			default:
				return GOLD;
		}
	}

	/**
	 * WHAT: How a reaction's words pop.
	 * FUNCTION: The once-in-a-while moments (99s, new pets, personal bests) pop BIG, sleep drifts up SLEEPY, and
	 * everything else is NORMAL. A HUGE drop's gasp is made BIG by the plugin, since only it knows the tier.
	 * WHY: The rarer the moment, the louder it should be.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the pop style
	 * THROWS: NullPointerException if reaction is null.
	 */
	static PetOverlay.PopStyle popStyle(Pets.Reaction reaction)
	{
		switch (Checks.notNull(reaction, "reaction"))
		{
			case MAX_LEVEL:
			case NEW_PET:
			case PERSONAL_BEST:
				return PetOverlay.PopStyle.BIG;
			case SLEEP:
				return PetOverlay.PopStyle.SLEEPY;
			default:
				return PetOverlay.PopStyle.NORMAL;
		}
	}

	/**
	 * WHAT: Whether a reaction counts as a celebration for the panel's session count.
	 * FUNCTION: Level ups, 99s, quests, log slots, clues and new pets count.
	 * WHY: The Session card shows how many times your pet celebrated with you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a celebration
	 * THROWS: NullPointerException if reaction is null.
	 */
	static boolean isCelebration(Pets.Reaction reaction)
	{
		switch (Checks.notNull(reaction, "reaction"))
		{
			case LEVEL_UP:
			case MAX_LEVEL:
			case QUEST:
			case COLLECTION_LOG:
			case CLUE:
			case NEW_PET:
				return true;
			default:
				return false;
		}
	}
}
