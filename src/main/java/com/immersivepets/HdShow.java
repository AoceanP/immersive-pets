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
import com.immersivepets.kit.hd.HdEffects;
import com.immersivepets.kit.paint.HdPainter;
import com.immersivepets.kit.paint.Projector;
import com.immersivepets.kit.particles.Particles;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayDeque;
import java.util.Deque;
import net.runelite.api.Client;
import net.runelite.api.Model;

/** Runs the HD look: it plays each reaction, keeps the big ones from piling up over your pet, and draws everything. */
final class HdShow
{
	/**
	 * The longest a reaction waits for its turn, in seconds. Later than that, the moment has passed. It's long enough
	 * for a personal best, a new pet, a collection log slot and a drop from one kill.
	 */
	static final double LONGEST_WAIT = 12;

	/** A reaction waiting for its turn. */
	private static final class Waiting
	{
		private final Moment moment;
		/** When it was asked for, on the show's clock. */
		private final double since;

		/** Notes a reaction. */
		private Waiting(Moment moment, double since)
		{
			this.moment = moment;
			this.since = since;
		}
	}

	private final Spot spot = new Spot();
	private final Cues cues = new Cues();
	private final Lights lights = new Lights();
	private final HdWords words = new HdWords(spot);
	private final HdEffects hd;
	private final HdBits bits;
	private final GamePieces pieces;
	private final Stage stage;
	private final HdReactions reactions;
	/** Big reactions that wait until the space over your pet's head is free. */
	private final Deque<Waiting> queue = new ArrayDeque<>();
	/** The show's own clock, and when that space is free again, in seconds. */
	private double clock;
	private double freeAt;

	/** Sets up the show. */
	HdShow(Projector projector, Client client, Pictures pictures)
	{
		hd = new HdEffects(new HdPainter(Checks.notNull(projector, "projector")));
		bits = new HdBits(hd, lights, cues, spot);
		pieces = new GamePieces(client);
		stage = new Stage(spot, pieces);
		reactions = new HdReactions(bits, stage, words, pictures);
	}

	/** Sets the Effect size, where 1 is 100%, and whether words show. */
	void setLook(double size, boolean wordy)
	{
		bits.setSize(size);
		reactions.setWordy(wordy);
	}

	/** Plays a reaction, or lets it wait for its turn. */
	void play(Moment moment)
	{
		Checks.notNull(moment, "moment");
		if (moment.reaction == Pets.Reaction.SAD)
		{
			clear();
		}
		if (HdReactions.headSeconds(moment) > 0)
		{
			queue.add(new Waiting(moment, clock));
			nextInLine();
			return;
		}
		reactions.play(moment, clock < freeAt);
	}

	/** Shows a nap from start to end, for the panel's preview. */
	void nap()
	{
		reactions.nap();
	}

	/** Starts the next waiting reaction if there's room for it. */
	private void nextInLine()
	{
		while (clock >= freeAt && !queue.isEmpty())
		{
			Waiting next = queue.remove();
			if (clock - next.since <= LONGEST_WAIT)
			{
				freeAt = clock + HdReactions.headSeconds(next.moment);
				reactions.play(next.moment, false);
			}
		}
	}

	/** Drops the reactions still waiting for their turn. What's showing now finishes. */
	void forgetWaiting()
	{
		queue.clear();
	}

	/** Keeps up with your pet. */
	void movePet(double x, double y)
	{
		spot.moveTo(x, y);
	}

	/** Takes your pet's size. */
	void measurePet(int height, Model model)
	{
		spot.measure(height, model);
	}

	/** Sets the world, or boat, your pet is on, and its floor. */
	void setView(int view, int plane)
	{
		stage.setView(view, plane);
	}

	/** Keeps up with the camera. angle is how far round it is, in radians. */
	void setCamera(double angle)
	{
		hd.getPainter().setCameraSide(Math.cos(angle), Math.sin(angle));
		stage.setFacing(angle);
	}

	/** Moves everything on by one frame. */
	void update(double dt)
	{
		clock += dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		nextInLine();
		cues.update(dt);
		hd.update(dt);
		lights.update(dt);
		words.update(dt);
	}

	/** Draws the effects. */
	void drawLight(Graphics2D g)
	{
		lights.drawGround(g, hd.getPainter());
		hd.draw(g);
		lights.drawAir(g, hd.getPainter());
	}

	/** Draws the words, inside the game's own part of the window. */
	void drawWords(Graphics2D g, Font font, Rectangle game)
	{
		words.draw(g, hd.getPainter(), font, game);
	}

	/** Whether nothing is showing or waiting. */
	boolean isQuiet()
	{
		return cues.count() == 0 && queue.isEmpty() && lights.getLive().isEmpty() && words.getLines().isEmpty()
			&& hd.getParticles().getLive().isEmpty();
	}

	/** Takes everything away at once. */
	void clear()
	{
		queue.clear();
		freeAt = clock;
		cues.clear();
		lights.clear();
		words.clear();
		hd.clear();
		reactions.clear();
	}

	/** Takes everything away and forgets the game's models. */
	void shutDown()
	{
		clear();
		pieces.clear();
	}

	/** The particles. */
	HdEffects getHd()
	{
		return hd;
	}

	/** The lights. */
	Lights getLights()
	{
		return lights;
	}

	/** The words. */
	HdWords getWords()
	{
		return words;
	}

	/** Your pet's spot. */
	Spot getSpot()
	{
		return spot;
	}
}
