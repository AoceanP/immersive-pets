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
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Item;

/** Remembers what's in your inventory, so it can tell what you just ate or drank. */
final class FoodWatch
{
	/** Says whether an item can be eaten or drunk. */
	private final IntPredicate isFood;
	/** How many of each item you had when it last looked. */
	private Map<Integer, Integer> before = new HashMap<>();
	/** The food that went since take() was last called, or 0. */
	private int eaten;

	/** Sets up the watch. */
	FoodWatch(IntPredicate isFood)
	{
		this.isFood = Checks.notNull(isFood, "isFood");
	}

	/** Looks at your inventory. A food or drink you have fewer of than last time is what you had. */
	void look(Item[] items)
	{
		Map<Integer, Integer> now = new HashMap<>();
		for (Item item : Checks.notNull(items, "items"))
		{
			if (item != null && item.getId() > 0)
			{
				now.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		for (Map.Entry<Integer, Integer> had : before.entrySet())
		{
			if (now.getOrDefault(had.getKey(), 0) < had.getValue() && isFood.test(had.getKey()))
			{
				eaten = had.getKey();
			}
		}
		before = now;
	}

	/** The food that went since the last call, or 0. */
	int take()
	{
		int last = eaten;
		eaten = 0;
		return last;
	}

	/** Forgets everything. */
	void clear()
	{
		before = new HashMap<>();
		eaten = 0;
	}
}
