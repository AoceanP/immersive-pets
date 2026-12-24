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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.IntFunction;

/** The game's own small pictures: items, and the heart of your HP orb. */
final class Pictures
{
	/** The heart of the HP orb. */
	static final int HEART_SPRITE = 1067;

	private final IntFunction<BufferedImage> items;
	private final IntFunction<BufferedImage> sprites;

	/** Remembers who has the pictures. Either may answer null while a picture isn't loaded. */
	Pictures(IntFunction<BufferedImage> items, IntFunction<BufferedImage> sprites)
	{
		this.items = Checks.notNull(items, "items");
		this.sprites = Checks.notNull(sprites, "sprites");
	}

	/** An item's picture, or null. */
	BufferedImage item(int itemId)
	{
		return itemId > 0 ? items.apply(itemId) : null;
	}

	/** The heart of the HP orb, or null. */
	BufferedImage heart()
	{
		return sprites.apply(HEART_SPRITE);
	}

	/** Draws a picture around a spot, this many times its own size. */
	static void draw(Graphics2D g, BufferedImage picture, double x, double y, double size)
	{
		if (picture == null || !(size > 0))
		{
			return;
		}
		int wide = (int) Math.round(picture.getWidth() * size);
		int tall = (int) Math.round(picture.getHeight() * size);
		if (wide <= 0 || tall <= 0)
		{
			return;
		}
		Object before = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(picture, (int) Math.round(x - wide / 2.0), (int) Math.round(y - tall / 2.0), wide, tall, null);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
			before == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : before);
	}
}
