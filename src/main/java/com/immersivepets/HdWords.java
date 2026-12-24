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
import com.immersivepets.kit.particles.Particles;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleFunction;

/** The words over your pet. They hop in one letter at a time, and make room for each other. */
final class HdWords
{
	/** The most words at once. */
	static final int MOST_WORDS = 5;
	/** How far words float up while they show. */
	static final double RISE_HEIGHT = 22;
	/** How much room a line takes, in pixels. */
	static final double LINE_PIXELS = 20;
	/** How much bigger big words are. */
	static final double BIG_SIZE = 1.25;
	/** The closest words get to the edge of the game, in pixels. */
	static final int EDGE_PIXELS = 4;
	/** How quickly words slide out of each other's way. */
	private static final double SLIDE_RATE = 10;
	/** Where letters sit on their line, in pixels. */
	private static final int BASELINE_DROP = 5;
	/** When in its life a line starts to fade: from 0, when it appears, to 1, when it's gone. */
	private static final double FADE_FROM = 0.78;
	/** How much later each letter comes than the one before, and how long it takes to grow and to hop, in seconds. */
	private static final double LETTER_DELAY = 0.028;
	private static final double GROW_SECONDS = 0.16;
	private static final double HOP_SECONDS = 0.32;
	/** How high a letter hops, in pixels. */
	private static final double HOP_HEIGHT = 9;
	/** Big words keep bobbing: when that starts, how fast it goes, how far it's apart per letter and how high it is. */
	private static final double BOB_FROM = 0.5;
	private static final double BOB_RATE = 7;
	private static final double BOB_SPREAD = 0.55;
	private static final double BOB_HEIGHT = 2.5;
	/** How dark the edge is next to the words, and how much paler big words are. */
	private static final double EDGE_SHADE = 0.18;
	private static final double BIG_PALER = 0.12;
	private static final BasicStroke EDGE_STROKE = new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	/** One line of words. */
	static final class Line
	{
		/** The words, by how long they've been up. */
		private final DoubleFunction<String> text;
		private final double life;
		private final double lift;
		private final double clear;
		private final boolean big;
		private final int rgb;
		private double age;
		/** How far it's pushed up now, and how far it should be, in pixels. */
		private double push = -1;
		private double wanted;

		/** Sets up a line. */
		private Line(DoubleFunction<String> text, double life, double lift, double clear, boolean big, int rgb)
		{
			this.text = text;
			this.life = life;
			this.lift = lift;
			this.clear = clear;
			this.big = big;
			this.rgb = rgb;
		}

		/** The words it shows now. */
		String now()
		{
			return text.apply(age);
		}
	}

	private final Spot spot;
	/** The lines showing now, oldest first. */
	private final List<Line> lines = new ArrayList<>();

	/** Sets up the words over your pet. */
	HdWords(Spot spot)
	{
		this.spot = Checks.notNull(spot, "spot");
	}

	/**
	 * Shows a line for this many seconds. lift is how high it starts over your pet's head, and clear how many pixels it
	 * must stay above it at the normal zoom.
	 */
	void say(DoubleFunction<String> text, double life, double lift, double clear, boolean big, int rgb)
	{
		Checks.notNull(text, "text");
		Checks.above(life, 0, "life");
		if (lines.size() >= MOST_WORDS)
		{
			lines.remove(0);
		}
		lines.add(new Line(text, life, lift, clear, big, rgb));
	}

	/** Moves the words on. */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		for (Line line : lines)
		{
			line.age += step;
			if (line.push >= 0)
			{
				line.push += (line.wanted - line.push) * Math.min(1, step * SLIDE_RATE);
			}
		}
		lines.removeIf(line -> line.age >= line.life);
	}

	/** Draws every line, each clear of the ones that came before it. */
	void draw(Graphics2D g, HdPainter painter, Font font, Rectangle game)
	{
		Point2D head = painter.project(spot.getX(), spot.getY(), spot.top());
		if (head == null)
		{
			return;
		}
		double lens = ThoughtBubble.lens(painter, spot.getX(), spot.getY(), spot.top(), head);
		g.setFont(font);
		List<Double> taken = new ArrayList<>();
		for (Line line : lines)
		{
			Point2D at = painter.project(spot.getX(), spot.getY(),
				spot.top() + line.lift + RISE_HEIGHT * Motion.smooth(line.age / line.life));
			if (at == null)
			{
				continue;
			}
			double y = Math.min(at.getY(), head.getY() - line.clear * lens);
			double free = y;
			for (double other : taken)
			{
				free = Math.abs(free - other) < LINE_PIXELS ? other - LINE_PIXELS : free;
			}
			line.wanted = y - free;
			line.push = line.push < 0 ? line.wanted : line.push;
			taken.add(free);
			drawLine(g, line, at.getX(), Math.max(game.getMinY() + LINE_PIXELS, y - line.push), game);
		}
	}

	/** Draws one line around a spot. */
	private static void drawLine(Graphics2D g, Line line, double middle, double y, Rectangle game)
	{
		String text = line.now();
		double size = line.big ? BIG_SIZE : 1;
		double strength = 1 - Motion.smooth((line.age / line.life - FADE_FROM) / (1 - FADE_FROM));
		double wide = g.getFontMetrics().stringWidth(text) * size;
		double left = Math.max(game.getMinX() + EDGE_PIXELS, Math.min(game.getMaxX() - EDGE_PIXELS - wide,
			middle - wide / 2));
		for (int i = 0; i < text.length(); i++)
		{
			String letter = text.substring(i, i + 1);
			double own = g.getFontMetrics().stringWidth(letter) * size;
			double age = line.age - i * LETTER_DELAY;
			double in = Motion.smooth(age / GROW_SECONDS);
			double hop = Math.sin(Motion.clamp(age / HOP_SECONDS) * Math.PI) * HOP_HEIGHT;
			if (line.big)
			{
				hop += Math.max(0, Math.sin(line.age * BOB_RATE - i * BOB_SPREAD)) * BOB_HEIGHT
					* Motion.clamp(line.age - BOB_FROM);
			}
			if (in > 0 && strength > 0 && !letter.trim().isEmpty())
			{
				drawLetter(g, letter, left + own / 2, y - hop, in * size, line, strength);
			}
			left += own;
		}
	}

	/** Draws one letter with a dark edge. */
	private static void drawLetter(Graphics2D g, String letter, double x, double y, double size, Line line,
		double strength)
	{
		AffineTransform saved = g.getTransform();
		g.translate(x, y);
		g.scale(size, size);
		float left = -g.getFontMetrics().stringWidth(letter) / 2f;
		Shape edge = g.getFont().createGlyphVector(g.getFontRenderContext(), letter).getOutline(left, BASELINE_DROP);
		g.setStroke(EDGE_STROKE);
		g.setColor(Colours.colour(Colours.shade(line.rgb, EDGE_SHADE), strength));
		g.draw(edge);
		g.setColor(Colours.colour(line.big ? HdBits.paler(line.rgb, BIG_PALER) : line.rgb, strength));
		g.drawString(letter, left, BASELINE_DROP);
		g.setTransform(saved);
	}

	/** The lines showing now. */
	List<Line> getLines()
	{
		return Collections.unmodifiableList(lines);
	}

	/** Takes every line away. */
	void clear()
	{
		lines.clear();
	}
}
