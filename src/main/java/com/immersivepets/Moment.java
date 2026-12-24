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

/** What your pet reacts to, with everything the HD look needs to know about it. */
final class Moment
{
	/** What happened. */
	final Pets.Reaction reaction;
	/** The words over your pet, or null for none. */
	final String words;
	/** How big the drop was. Only a gasp uses it. */
	private Pets.Tier tier = Pets.Tier.GREAT;
	/** The item it's about: the drop, the food, the casket or the cape. 0 if there's none. */
	private int itemId;
	/** The cape of the skill that reached 99, or null. */
	private SkillCape cape;
	/** The kill count. */
	private int count;

	/** Notes what happened. */
	Moment(Pets.Reaction reaction, String words)
	{
		this.reaction = Checks.notNull(reaction, "reaction");
		this.words = words;
	}

	/** Adds how big the drop was. */
	Moment tier(Pets.Tier size)
	{
		tier = Checks.notNull(size, "size");
		return this;
	}

	/** Adds the item it's about. */
	Moment item(int id)
	{
		itemId = id;
		return this;
	}

	/** Adds the skill's cape: the trimmed one if you have more than one 99. */
	Moment cape(SkillCape skill, int maxedSkills)
	{
		cape = skill;
		itemId = skill == null ? 0 : skill.item(maxedSkills);
		return this;
	}

	/** Adds the kill count. */
	Moment count(int kills)
	{
		count = kills;
		return this;
	}

	/** How big the drop was. */
	Pets.Tier getTier()
	{
		return tier;
	}

	/** The item it's about, or 0. */
	int getItemId()
	{
		return itemId;
	}

	/** The cape of the skill that reached 99, or null. */
	SkillCape getCape()
	{
		return cape;
	}

	/** The kill count. */
	int getCount()
	{
		return count;
	}
}
