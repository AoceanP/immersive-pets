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
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.Fades;
import com.immersivepets.kit.paint.HdPainter;
import com.immersivepets.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** A curl of party ribbon that flies out of a popper. */
final class Streamer extends Light
{
	private static final double RIBBON_GRAVITY = 300;
	private static final double RIBBON_DRAG = 1.1;
	/** How far it curls, and how fast. */
	private static final double CURL_REACH = 90;
	private static final double CURL_RATE = 13;
	/** How many spots its ribbon has. */
	private static final int RIBBON_SPOTS = 15;

	private final PathMemory path = new PathMemory(RIBBON_SPOTS);
	private final double phase;
	private final int rgb;
	/** Where it is in the world, and how fast it goes. */
	private Vec at;
	private Vec speed;

	/** Sets up a ribbon. at is a spot in the world. */
	Streamer(Vec at, Vec speed, double life, double phase, int rgb)
	{
		super(life);
		this.at = Checks.notNull(at, "at");
		this.speed = Checks.notNull(speed, "speed");
		this.phase = phase;
		this.rgb = rgb;
	}

	@Override
	void move(double dt)
	{
		double kept = Math.exp(-RIBBON_DRAG * dt);
		speed = new Vec(speed.x * kept, speed.y * kept, (speed.z - RIBBON_GRAVITY * dt) * kept);
		double turn = age() * CURL_RATE + phase;
		at = new Vec(at.x + (speed.x + Math.cos(turn) * CURL_REACH) * dt,
			at.y + (speed.y + Math.sin(turn) * CURL_REACH) * dt, Math.max(0, at.z + speed.z * dt));
		path.record(at.x, at.y, at.z, age());
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D on = painter.project(at.x, at.y, at.z);
		if (on == null)
		{
			return;
		}
		double k = painter.scaleAt(at.x, at.y, at.z, on.getX(), on.getY());
		double strength = Fades.fade(age() / life(), 0.02, 0.7);
		painter.pathRibbon(g, path, on.getX(), on.getY(), 3.4 * k, Colours.shade(rgb, 0.7), strength);
		painter.pathRibbon(g, path, on.getX(), on.getY(), 2 * k, rgb, strength);
	}
}
