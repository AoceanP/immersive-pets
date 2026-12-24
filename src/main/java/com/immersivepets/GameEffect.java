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

/** The game's own animated effects that the HD look uses. The numbers were measured from the game's files. */
enum GameEffect
{
	/** The fireworks of a level up. Spot animation 199. */
	FIREWORKS(411, 913, 1, 1.8, 2, 36, 55, 217),
	/** The fireworks of a 99. Spot animation 1389. */
	GRAND_FIREWORKS(33198, 7637, 1, 8.16, -3, -25.5, 51, 281),
	/** What the Quest cape does. Spot animation 816. */
	QUEST_CAPE(19086, 4946, 1, 8.5, -1.5, 3.5, -75, 345),
	/** A troll's heart from Troll Romance. Spot animation 574. */
	HEART(4938, 1479, 1, 2.36, 0.5, -46, 215, 252),
	/** The light bulb of the Idea emote. Spot animation 712. */
	LIGHT_BULB(15917, 4277, 1, 2.4, 0, 0, 220, 271),
	/** The Z of the Yawn emote. Spot animation 967. */
	SLEEPY_Z(3809, 5314, 1, 6.24, 60, 7, 192, 259),
	/** A small puff of smoke. Spot animation 931. */
	SMOKE_PUFF(9598, 5205, 0.75, 0.46, 4, 2, -40, 140),
	/** A burst of air. Spot animation 524. */
	POP(10738, 3051, 1, 0.22, 0, 0, -57, 57),
	/** Stars that go round and round. Spot animation 426. */
	CIRCLING_STARS(6854, 706, 1, 7.68, 2, 0, 71, 137),
	/** A flash of light. Spot animation 185. */
	FLASH_OF_LIGHT(3087, 663, 1, 0.48, 1, 22, -25, 25),
	/** A party balloon that pops. Object 123. */
	BALLOON_POP(2229, 499, 1, 0.3, -19.5, -0.5, -39, 68),
	/** A small pool of water. Object 684. */
	PUDDLE(2259, 480, 1, 0.44, 0, -8, 0, 8),
	/** What the Fletching cape does. Spot animation 812. */
	FLETCHING_CAPE(19079, 4938, 1, 7.68, 19.5, -32, -12, 250),
	/** What the Magic cape does. Spot animation 813. */
	MAGIC_CAPE(19083, 4940, 1, 3, 0.5, 2.5, 0, 277),
	/** What the Mining cape does. Spot animation 814. */
	MINING_CAPE(19084, 4942, 1, 4.3, 8.5, 5, -13, 275),
	/** What the Smithing cape does. Spot animation 815. */
	SMITHING_CAPE(19089, 4944, 1, 10.96, 9, -9.5, 0, 222),
	/** What the Runecraft cape does. Spot animation 817. */
	RUNECRAFT_CAPE(19069, 4948, 1, 6, -6, 0, -17, 200),
	/** What the Crafting cape does. Spot animation 818. */
	CRAFTING_CAPE(19074, 4950, 1, 7.58, -5.5, -1, 0, 269),
	/** What the Fishing cape does. Spot animation 819. */
	FISHING_CAPE(19078, 4952, 1, 7.12, 6.5, 74, -36, 362),
	/** What the Construction cape does. Spot animation 820. */
	CONSTRUCTION_CAPE(19072, 4954, 1, 6.78, 0, 0, -6, 861),
	/** What the Cooking cape does. Spot animation 821. */
	COOKING_CAPE(19073, 4956, 1, 14.48, 12.5, -12, 46, 596),
	/** What the Woodcutting cape does. Spot animation 822. */
	WOODCUTTING_CAPE(19092, 4958, 1, 11.76, 28.5, -36.5, -21, 300),
	/** What the Attack cape does. Spot animation 823. */
	ATTACK_CAPE(19071, 4960, 1, 3.24, -0.5, -3, -1, 305),
	/** What the Defence cape does. Spot animation 824. */
	DEFENCE_CAPE(19075, 4962, 1, 4.08, -6.5, -20.5, 91, 328),
	/** What the Farming cape does. Spot animation 825. */
	FARMING_CAPE(19076, 4964, 1, 6.98, 0, -8.5, -1, 188),
	/** What the Thieving cape does. Spot animation 826. */
	THIEVING_CAPE(19091, 4966, 1, 3, 18, -3, 71, 186),
	/** What the Slayer cape does. Spot animation 827. */
	SLAYER_CAPE(19088, 4968, 1, 2.4, 11, 31, -1, 413),
	/** What the Strength cape does. Spot animation 828. */
	STRENGTH_CAPE(19090, 4982, 1, 8.62, 0, -20, -3, 564),
	/** What the Prayer cape does. Spot animation 829. */
	PRAYER_CAPE(19085, 4980, 1, 5.8, 0, -20, 0, 389),
	/** What the Agility cape does. Spot animation 830. */
	AGILITY_CAPE(19070, 4978, 1, 3.84, 4, 3, 0, 494),
	/** What the Firemaking cape does. Spot animation 831. */
	FIREMAKING_CAPE(19077, 4976, 1, 4.2, 8.5, -25.5, 116, 241),
	/** What the Ranged cape does. Spot animation 832. */
	RANGED_CAPE(19087, 4974, 1, 4.8, 0, -31, 0, 963),
	/** What the Hitpoints cape does. Spot animation 833. */
	HITPOINTS_CAPE(19081, 4972, 1, 3.6, -7, -27, -9, 225),
	/** What the Herblore cape does. Spot animation 835. */
	HERBLORE_CAPE(19080, 4970, 1, 8.16, 5, -21.5, 58, 259),
	/** What the Hunter cape does. Spot animation 907. */
	HUNTER_CAPE(19978, 5159, 1, 6.3, -1, -16, -12, 294),
	/** What the Sailing cape does. Spot animation 3560. */
	SAILING_CAPE(59819, 13076, 1, 9.62, 3, 4.5, -47, 362);

	/** Its model and its animation. */
	final int model;
	final int animation;
	/** How big the game shows it: 1 is as the model was made. */
	final double resize;
	/** How long it plays, in seconds. */
	final double seconds;
	/** The middle of everything it does, east and north. */
	final double middleX;
	final double middleY;
	/** The lowest and highest it reaches. */
	final int low;
	final int high;

	/** Holds one effect's numbers. */
	GameEffect(int model, int animation, double resize, double seconds, double middleX, double middleY, int low,
		int high)
	{
		this.model = model;
		this.animation = animation;
		this.resize = resize;
		this.seconds = seconds;
		this.middleX = middleX;
		this.middleY = middleY;
		this.low = low;
		this.high = high;
	}

	/** Halfway up. */
	double middleZ()
	{
		return (low + high) / 2.0;
	}
}
