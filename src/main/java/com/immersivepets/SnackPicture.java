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
import com.immersivepets.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/** The food you just had, held up to your pet's mouth and gone in three bites. */
final class SnackPicture extends Light
{
	/** When it takes each bite. The last one finishes it. */
	static final double[] BITE_TIMES =
	{
		0.55, 0.95, 1.35
	};
	/** How round a bite is, in pixels, and how long the food shakes. */
	private static final double BITE_REACH = 9;
	private static final double SHAKE_SECONDS = 0.14;

	private final HdBits bits;
	private final Pictures pictures;
	private final int itemId;

	/** Sets up the food. */
	SnackPicture(HdBits bits, Pictures pictures, int itemId)
	{
		super(BITE_TIMES[BITE_TIMES.length - 1]);
		this.bits = Checks.notNull(bits, "bits");
		this.pictures = Checks.notNull(pictures, "pictures");
		this.itemId = itemId;
	}

	/** Which food it is. */
	int getItemId()
	{
		return itemId;
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		BufferedImage picture = pictures.item(itemId);
		Spot spot = bits.getSpot();
		Vec at = bits.beside(spot.getWide() + 6, 0, spot.getTall() * 0.75 + Math.sin(age() * 3) * 2);
		Point2D on = painter.project(spot.getX() + at.x, spot.getY() + at.y, at.z);
		double size = Motion.smooth(age() / 0.25);
		if (picture == null || on == null || !(size > 0))
		{
			return;
		}
		int eaten = 0;
		double shake = 0;
		for (double bite : BITE_TIMES)
		{
			eaten += age() >= bite ? 1 : 0;
			shake += age() > bite && age() < bite + SHAKE_SECONDS ? 2 : 0;
		}
		double wide = picture.getWidth() * size;
		double tall = picture.getHeight() * size;
		double left = on.getX() - wide / 2 - shake;
		double top = on.getY() - tall / 2;
		Shape clip = g.getClip();
		if (eaten > 0)
		{
			g.clip(whatIsLeft(left + wide * eaten / BITE_TIMES.length, left + wide, top, tall));
		}
		Pictures.draw(g, picture, left + wide / 2, top + tall / 2, size);
		g.setClip(clip);
	}

	/** The part that isn't eaten: everything right of the last bite, with round teeth marks in its edge. */
	private static Area whatIsLeft(double from, double to, double top, double tall)
	{
		Area left = new Area(new Rectangle2D.Double(from - BITE_REACH / 2, top - 1, to - from + BITE_REACH, tall + 2));
		for (double y = top; y <= top + tall; y += BITE_REACH * 1.2)
		{
			left.subtract(new Area(new Ellipse2D.Double(from - BITE_REACH * 1.5, y - BITE_REACH, BITE_REACH * 2,
				BITE_REACH * 2)));
		}
		return left;
	}
}
