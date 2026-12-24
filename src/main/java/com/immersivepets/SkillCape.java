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

import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

/** Every skill's cape: the plain one, the trimmed one, and what it does when you use its emote. */
enum SkillCape
{
	ATTACK(ItemID.SKILLCAPE_ATTACK, ItemID.SKILLCAPE_ATTACK_TRIMMED, GameEffect.ATTACK_CAPE),
	STRENGTH(ItemID.SKILLCAPE_STRENGTH, ItemID.SKILLCAPE_STRENGTH_TRIMMED, GameEffect.STRENGTH_CAPE),
	DEFENCE(ItemID.SKILLCAPE_DEFENCE, ItemID.SKILLCAPE_DEFENCE_TRIMMED, GameEffect.DEFENCE_CAPE),
	RANGED(ItemID.SKILLCAPE_RANGING, ItemID.SKILLCAPE_RANGING_TRIMMED, GameEffect.RANGED_CAPE),
	PRAYER(ItemID.SKILLCAPE_PRAYER, ItemID.SKILLCAPE_PRAYER_TRIMMED, GameEffect.PRAYER_CAPE),
	MAGIC(ItemID.SKILLCAPE_MAGIC, ItemID.SKILLCAPE_MAGIC_TRIMMED, GameEffect.MAGIC_CAPE),
	RUNECRAFT(ItemID.SKILLCAPE_RUNECRAFTING, ItemID.SKILLCAPE_RUNECRAFTING_TRIMMED, GameEffect.RUNECRAFT_CAPE),
	CONSTRUCTION(ItemID.SKILLCAPE_CONSTRUCTION, ItemID.SKILLCAPE_CONSTRUCTION_TRIMMED, GameEffect.CONSTRUCTION_CAPE),
	HITPOINTS(ItemID.SKILLCAPE_HITPOINTS, ItemID.SKILLCAPE_HITPOINTS_TRIMMED, GameEffect.HITPOINTS_CAPE),
	AGILITY(ItemID.SKILLCAPE_AGILITY, ItemID.SKILLCAPE_AGILITY_TRIMMED, GameEffect.AGILITY_CAPE),
	HERBLORE(ItemID.SKILLCAPE_HERBLORE, ItemID.SKILLCAPE_HERBLORE_TRIMMED, GameEffect.HERBLORE_CAPE),
	THIEVING(ItemID.SKILLCAPE_THIEVING, ItemID.SKILLCAPE_THIEVING_TRIMMED, GameEffect.THIEVING_CAPE),
	CRAFTING(ItemID.SKILLCAPE_CRAFTING, ItemID.SKILLCAPE_CRAFTING_TRIMMED, GameEffect.CRAFTING_CAPE),
	FLETCHING(ItemID.SKILLCAPE_FLETCHING, ItemID.SKILLCAPE_FLETCHING_TRIMMED, GameEffect.FLETCHING_CAPE),
	SLAYER(ItemID.SKILLCAPE_SLAYER, ItemID.SKILLCAPE_SLAYER_TRIMMED, GameEffect.SLAYER_CAPE),
	HUNTER(ItemID.SKILLCAPE_HUNTING, ItemID.SKILLCAPE_HUNTING_TRIMMED, GameEffect.HUNTER_CAPE),
	MINING(ItemID.SKILLCAPE_MINING, ItemID.SKILLCAPE_MINING_TRIMMED, GameEffect.MINING_CAPE),
	SMITHING(ItemID.SKILLCAPE_SMITHING, ItemID.SKILLCAPE_SMITHING_TRIMMED, GameEffect.SMITHING_CAPE),
	FISHING(ItemID.SKILLCAPE_FISHING, ItemID.SKILLCAPE_FISHING_TRIMMED, GameEffect.FISHING_CAPE),
	COOKING(ItemID.SKILLCAPE_COOKING, ItemID.SKILLCAPE_COOKING_TRIMMED, GameEffect.COOKING_CAPE),
	FIREMAKING(ItemID.SKILLCAPE_FIREMAKING, ItemID.SKILLCAPE_FIREMAKING_TRIMMED, GameEffect.FIREMAKING_CAPE),
	WOODCUTTING(ItemID.SKILLCAPE_WOODCUTTING, ItemID.SKILLCAPE_WOODCUTTING_TRIMMED, GameEffect.WOODCUTTING_CAPE),
	FARMING(ItemID.SKILLCAPE_FARMING, ItemID.SKILLCAPE_FARMING_TRIMMED, GameEffect.FARMING_CAPE),
	SAILING(ItemID.SKILLCAPE_SAILING, ItemID.SKILLCAPE_SAILING_TRIMMED, GameEffect.SAILING_CAPE);

	/** The cape you can buy with one 99. */
	final int plain;
	/** The cape you can buy with two or more. */
	final int trimmed;
	/** Its emote's effect. */
	final GameEffect effect;

	/** Holds one skill's cape. */
	SkillCape(int plain, int trimmed, GameEffect effect)
	{
		this.plain = plain;
		this.trimmed = trimmed;
		this.effect = effect;
	}

	/** The cape of a skill, or null if it has none. */
	static SkillCape of(Skill skill)
	{
		for (SkillCape cape : values())
		{
			if (skill != null && cape.name().equals(skill.name()))
			{
				return cape;
			}
		}
		return null;
	}

	/** The cape for this many skills at 99. */
	int item(int maxedSkills)
	{
		return maxedSkills > 1 ? trimmed : plain;
	}
}
