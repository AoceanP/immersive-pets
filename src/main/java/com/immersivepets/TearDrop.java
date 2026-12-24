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
import com.immersivepets.kit.paint.HdPainter;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A tear, a drop of sweat or a drop of rain. It points the way it flies and makes a small ring where it lands. */
final class TearDrop extends Light
{
	private static final BasicStroke EDGE_STROKE = new BasicStroke(0.8f);

	private final HdBits bits;
	private final double gravity;
	private final double size;
	private final int rgb;
	/** Where it is, counted from your pet's feet, and how fast it goes. */
	private Vec at;
	private Vec speed;

	/** Sets up a drop. */
	TearDrop(HdBits bits, Vec at, Vec speed, double gravity, double life, double size, int rgb)
	{
		super(life);
		this.bits = Checks.notNull(bits, "bits");
		this.at = Checks.notNull(at, "at");
		this.speed = Checks.notNull(speed, "speed");
		this.gravity = gravity;
		this.size = size;
		this.rgb = rgb;
	}

	@Override
	void move(double dt)
	{
		speed = new Vec(speed.x, speed.y, speed.z - gravity * dt);
		at = new Vec(at.x + speed.x * dt, at.y + speed.y * dt, at.z + speed.z * dt);
		if (at.z <= 0 && !isOver())
		{
			bits.ringAt(new Vec(at.x, at.y, 0), 2, bits.between(9, 15), 0.45, 0.6, 1, rgb);
			lastUntil(age());
		}
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		double x = bits.getSpot().getX() + at.x;
		double y = bits.getSpot().getY() + at.y;
		Point2D on = painter.project(x, y, at.z);
		Point2D before = painter.project(x - speed.x * 0.03, y - speed.y * 0.03, at.z - speed.z * 0.03);
		if (on == null || before == null)
		{
			return;
		}
		double k = size * painter.scaleAt(x, y, at.z, on.getX(), on.getY()) * Motion.smooth(age() / 0.08);
		double strength = 1 - Motion.smooth((age() / life() - 0.75) / 0.25);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		AffineTransform saved = g.getTransform();
		g.translate(on.getX(), on.getY());
		g.rotate(Math.atan2(on.getY() - before.getY(), on.getX() - before.getX()) - Math.PI / 2);
		Path2D drop = new Path2D.Double();
		drop.moveTo(0, -k * 2.1);
		drop.quadTo(k, -k * 0.6, k, 0);
		drop.curveTo(k, k * 1.33, -k, k * 1.33, -k, 0);
		drop.quadTo(-k, -k * 0.6, 0, -k * 2.1);
		drop.closePath();
		g.setColor(Colours.colour(rgb, strength));
		g.fill(drop);
		g.setStroke(EDGE_STROKE);
		g.setColor(Colours.colour(Colours.shade(rgb, 0.6), 0.8 * strength));
		g.draw(drop);
		double shine = k * 0.28;
		g.setColor(Colours.colour(Colours.WHITE_RGB, 0.85 * strength));
		g.fill(new Ellipse2D.Double(-k * 0.3 - shine, k * 0.05 - shine, shine * 2, shine * 2));
		g.setTransform(saved);
	}
}
