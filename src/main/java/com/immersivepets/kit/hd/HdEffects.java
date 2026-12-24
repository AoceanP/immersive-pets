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
package com.immersivepets.kit.hd;

import com.immersivepets.kit.core.Checks;
import com.immersivepets.kit.paint.HdPainter;
import com.immersivepets.kit.particles.Particle;
import com.immersivepets.kit.particles.Particles;
import com.immersivepets.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * WHAT: The HD effects engine: the particle engine running the HD kinds, with their landings and their drawing.
 * FUNCTION: Owns a Particles of HdKind and an HdPainter. add() and still() put particles in with an HdLook attached.
 * update() runs the engine, then keeps each kind to its ground rule. Landings are heard through the engine's
 * LandingListener: sparks wink out and coins glint. draw() draws the ground pass, then the air pass. One switch,
 * detailed, picks the HD look or the Low look (half as many particles, no second layers).
 * WHY: The approved HD preview, built on the kit's own engine and painter so every plugin shares it.
 * PRE: Client thread for everything except setDetailed().
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class HdEffects
{
	/** How much of its life a puff takes to fade in, unless its recipe says otherwise. */
	public static final double DEFAULT_FADE_IN = 0.15;
	/** Where in its life a puff starts to fade out, unless its recipe says otherwise. */
	public static final double DEFAULT_FADE_OUT_FROM = 0.45;
	/** How much a puff's lit top is mixed toward white, unless its recipe says otherwise. */
	public static final double DEFAULT_SHINE = 0.22;
	/** How dark a shadow is, unless its recipe says otherwise. */
	public static final double DEFAULT_SHADOW_ALPHA = 0.32;
	/** The share of each count the Low look makes. */
	public static final double LOW_SHARE = 0.5;
	/** How long a spark glows on after it lands, in seconds. */
	public static final double SPARK_LANDED_SECONDS = 0.08;
	/** The chance a bouncing coin glints. */
	public static final double COIN_GLINT_CHANCE = 0.45;
	/** The height a coin's glint sits at, in local units. */
	public static final double COIN_GLINT_HEIGHT = 4;
	/** The life of a coin's glint, in seconds. */
	public static final double COIN_GLINT_LIFE = 0.25;
	/** The size of a coin's glint, in pixels at a scale of 1. */
	public static final float COIN_GLINT_SIZE = 5;
	/** The colour of a coin's glint. */
	public static final int COIN_GLINT_RGB = 0xFFF0C0;
	/** The share of its speed a skimming mote keeps as it bounces up off the ground. */
	public static final double MOTE_SKIM_KEEP = 0.3;
	/** How fast a piece that has come to rest slides to a stop, per second (as the particle's restSlide). */
	public static final double REST_SLIDE_RATE = 7;

	/** The particles. */
	private final Particles<HdKind> particles;
	/** The painter. */
	private final HdPainter painter;
	/** Draws each kind. */
	private final HdDraw drawing;
	/**
	 * WHAT: An HD effects engine with its own particles.
	 * FUNCTION: this(painter, new Particles of HdKind with the engine's defaults).
	 * WHY: Most plugins need just one. Its cap stays at Particles.DEFAULT_MAX_PARTICLES rather than the preview's
	 * 900, so a busy scene can't cost the game client frames; a plugin that wants more passes its own particles.
	 * The engine's shared limits stay too, so classic effects don't change: pieces bounce only above
	 * Particles.BOUNCE_FROM (120 units a second; the preview used 110), and one step is at most
	 * Particles.MAX_STEP (the preview capped it at 0.05 seconds).
	 * PRE: painter is not null.
	 * POST: The engine is ready, in the HD look if the painter is.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if painter is null.
	 */
	public HdEffects(HdPainter painter)
	{
		this(painter, new Particles<>());
	}

	/**
	 * WHAT: An HD effects engine on particles given.
	 * FUNCTION: Keeps both, and listens to the particles' landings.
	 * WHY: Tests give seeded particles so their numbers repeat; a plugin can set its own cap.
	 * PRE: Neither is null. Nothing else listens to these particles' landings.
	 * POST: The engine is ready.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if either is null.
	 */
	public HdEffects(HdPainter painter, Particles<HdKind> particles)
	{
		this.painter = Checks.notNull(painter, "painter");
		this.particles = Checks.notNull(particles, "particles");
		drawing = new HdDraw(this);
		particles.setLandingListener(this::landed);
	}

	/**
	 * WHAT: The particles.
	 * FUNCTION: Returns them.
	 * WHY: A plugin reads the count, sets the rings switch, or draws them with its own wall checks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particles
	 * THROWS: Nothing.
	 */
	public Particles<HdKind> getParticles()
	{
		return particles;
	}

	/**
	 * WHAT: The painter.
	 * FUNCTION: Returns it.
	 * WHY: The plugin sets its camera side once a frame, and draws its own firelight with it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the painter
	 * THROWS: Nothing.
	 */
	public HdPainter getPainter()
	{
		return painter;
	}

	/**
	 * WHAT: Whether the HD look is on.
	 * FUNCTION: The painter's switch.
	 * WHY: Recipes add their extra layers only in the HD look.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for HD, false for Low
	 * THROWS: Nothing.
	 */
	public boolean isDetailed()
	{
		return painter.isDetailed();
	}

	/**
	 * WHAT: Picks the HD look or the cheaper Low look.
	 * FUNCTION: Sets the painter's switch.
	 * WHY: A plugin's detail setting.
	 * PRE: Any thread.
	 * POST: From the next frame, the look follows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setDetailed(boolean detailed)
	{
		painter.setDetailed(detailed);
	}

	/**
	 * WHAT: How many particles to make for a count in the recipe.
	 * FUNCTION: The count in the HD look; LOW_SHARE of it, rounded and at least 1, in the Low look. Never more than
	 * the particles' cap, so a huge count from a plugin bug can't stall a frame or wrap round.
	 * WHY: The Low look is lighter but still shows every effect.
	 * PRE: n is 1 or more.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int count(double n)
	{
		double share = isDetailed() ? 1 : LOW_SHARE;
		return (int) Math.min(particles.getMaxParticles(), Math.max(1, Math.round(n * share)));
	}

	/**
	 * WHAT: A random number between two others.
	 * FUNCTION: The particles' between(), so a seeded test repeats.
	 * WHY: Recipes scatter everything a little.
	 * PRE: None.
	 * POST: The random numbers move on.
	 * RETURN: a number from low up to high
	 * THROWS: Nothing.
	 */
	public double between(double low, double high)
	{
		return particles.between(low, high);
	}

	/**
	 * WHAT: True a share of the time.
	 * FUNCTION: between(0, 1) below chance.
	 * WHY: "One spark in five forks."
	 * PRE: chance is 0 to 1.
	 * POST: The random numbers move on.
	 * RETURN: true about chance of the time
	 * THROWS: Nothing.
	 */
	public boolean chance(double chance)
	{
		return between(0, 1) < chance;
	}

	/**
	 * WHAT: One of a list of colours, at random.
	 * FUNCTION: Picks an index evenly.
	 * WHY: Bits of paper and grit come in a few shades.
	 * PRE: colours isn't empty.
	 * POST: The random numbers move on.
	 * RETURN: one of the colours
	 * THROWS: NullPointerException if colours is null; IllegalArgumentException if it's empty.
	 */
	public int pick(int... colours)
	{
		Checks.notNull(colours, "colours");
		Checks.atLeast(colours.length, 1, "colours");
		int i = (int) Math.min(colours.length - 1, Math.floor(between(0, colours.length)));
		return colours[i];
	}

	/**
	 * WHAT: Adds one HD particle with an HdLook, turned, flipped and phased at random.
	 * FUNCTION: The engine's aim(), then sets the gravity as given (rising things have it below 0), clears the
	 * random spin, sets a random angle, flip and phase, and attaches a new HdLook. It marks a SETTLES kind to settle
	 * and a HOLDS kind to glide, and gives every piece a restSlide of REST_SLIDE_RATE, so whatever comes to rest
	 * slides smoothly to a stop.
	 * WHY: Every recipe adds its particles this way.
	 * PRE: Client thread. Speeds in local units per second; gravity in local units per second squared; life in
	 * seconds; size in pixels at a scale of 1.
	 * POST: One particle is added, unless the cap is full.
	 * RETURN: the particle, or null when the cap is full
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<HdKind> add(HdKind kind, double x, double y, double z, double vx, double vy, double vz,
		double gravity, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.aim(kind, x, y, z, vx, vy, vz, 0, life, rgb, (float) size);
		if (p == null)
		{
			return null;
		}
		p.gravity = gravity;
		p.spin = 0;
		p.angle = between(0, Particles.FULL_CIRCLE);
		p.flip = between(0, Particles.FULL_CIRCLE);
		p.phase = between(0, Particles.FULL_CIRCLE);
		p.extra = new HdLook();
		p.settles = kind.ground() == HdKind.Ground.SETTLES;
		p.glides = kind.ground() == HdKind.Ground.HOLDS;
		p.restSlide = REST_SLIDE_RATE;
		return p;
	}

	/**
	 * WHAT: Places one still HD particle, such as a ring or a glow, with an HdLook.
	 * FUNCTION: The engine's single(), which skips ring kinds while rings are off, then attaches a new HdLook and
	 * a random phase.
	 * WHY: Rings, glows, flashes and pillars stay where the moment happened.
	 * PRE: As add().
	 * POST: One particle is added, unless skipped.
	 * RETURN: the particle, or null when skipped
	 * THROWS: As add().
	 */
	public Particle<HdKind> still(HdKind kind, double x, double y, double z, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.single(kind, x, y, z, life, rgb, (float) size);
		if (p == null)
		{
			return null;
		}
		p.phase = between(0, Particles.FULL_CIRCLE);
		p.extra = new HdLook();
		return p;
	}

	/**
	 * WHAT: Gives a particle a memory of its path.
	 * FUNCTION: Sets a new PathMemory of the size given, unless p is null.
	 * WHY: Curving trails.
	 * PRE: spots is PathMemory.MIN_SPOTS to PathMemory.MAX_SPOTS.
	 * POST: p remembers its path from the next update().
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if spots is out of range.
	 */
	public static void remember(Particle<HdKind> p, int spots)
	{
		if (p != null)
		{
			p.path = new PathMemory(spots);
		}
	}

	/**
	 * WHAT: A particle's HdLook.
	 * FUNCTION: Returns its extra as an HdLook, or a fresh default one if it has none (so drawing never fails).
	 * WHY: Every kind reads its look.
	 * PRE: p is not null.
	 * POST: Nothing changes.
	 * RETURN: the look
	 * THROWS: NullPointerException if p is null.
	 */
	public static HdLook look(Particle<HdKind> p)
	{
		Object extra = p.extra;
		if (extra instanceof HdLook)
		{
			return (HdLook) extra;
		}
		HdLook look = new HdLook();
		p.extra = look;
		return look;
	}

	/**
	 * WHAT: Runs an action a little later, on the particles' clock.
	 * FUNCTION: The particles' later().
	 * WHY: An effect's later beats: a second ring, the jet of a splash.
	 * PRE: delay is 0 or more.
	 * POST: As the particles' later().
	 * RETURN: Nothing.
	 * THROWS: As the particles' later().
	 */
	public void later(double delay, Runnable action)
	{
		particles.later(delay, action);
	}

	/**
	 * WHAT: Moves every HD particle on by a frame.
	 * FUNCTION: In order:
	 * 1. Gives each particle that was alive at the start its kind's motion for the frame (new particles added on the
	 *    way wait for the next frame).
	 * 2. Runs the engine's update(), which moves, lands and ages everything and reports landings.
	 * 3. Keeps each kind to its ground rule: HOLDS kinds stop at the ground and SKIMS kinds bounce softly off it.
	 * WHY: Called once a frame with real time.
	 * PRE: Client thread. dt in seconds.
	 * POST: Everything has moved on.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	public void update(double dt)
	{
		particles.update(dt);
		for (Particle<HdKind> p : particles.getLive())
		{
			holdToGround(p);
		}
	}

	/**
	 * WHAT: Draws every HD particle: the ground pass, then the air pass.
	 * FUNCTION: drawGround() for each, then drawAir() for each.
	 * WHY: The usual overlay call. A plugin that hides particles behind walls loops over getParticles().getLive()
	 * itself and calls drawGround() and drawAir() for the ones it shows.
	 * PRE: Client thread, while rendering; g in plain screen pixels.
	 * POST: Everything is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	public void draw(Graphics2D g)
	{
		List<Particle<HdKind>> live = particles.getLive();
		for (Particle<HdKind> p : live)
		{
			drawGround(g, p);
		}
		for (Particle<HdKind> p : live)
		{
			drawAir(g, p);
		}
	}

	/**
	 * WHAT: Draws one particle's ground pass: its shadow, ring or glow on the ground.
	 * FUNCTION: Hands it to the drawing if its kind is drawn on the ground.
	 * WHY: See draw().
	 * PRE: As draw().
	 * POST: It may be drawn.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null.
	 */
	public void drawGround(Graphics2D g, Particle<HdKind> p)
	{
		if (p.kind.onGround())
		{
			drawing.ground(g, p);
		}
	}

	/**
	 * WHAT: Draws one particle's air pass: the thing itself.
	 * FUNCTION: Hands it to the drawing if its kind is drawn in the air, with its screen spot (the one it keeps when
	 * it's on the screen, or its world spot projected). Skips it if it doesn't project.
	 * WHY: See draw().
	 * PRE: As draw().
	 * POST: It may be drawn.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if p is null.
	 */
	public void drawAir(Graphics2D g, Particle<HdKind> p)
	{
		if (!p.kind.inAir())
		{
			return;
		}
		Point2D spot = painter.project(p.x, p.y, p.z);
		if (spot != null)
		{
			drawing.air(g, p, spot.getX(), spot.getY());
		}
	}

	/**
	 * WHAT: Removes every particle and waiting action.
	 * FUNCTION: The particles' clear().
	 * WHY: The plugin is turned off or the player logs out.
	 * PRE: Client thread.
	 * POST: Nothing is left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		particles.clear();
	}

	/**
	 * WHAT: Keeps one particle to its kind's ground rule after the engine has moved it.
	 * FUNCTION: Below the ground, a HOLDS kind goes back to the ground with its downward speed stopped; a SKIMS kind
	 * goes back to the ground and bounces up at MOTE_SKIM_KEEP of its speed.
	 * WHY: The engine lets floating things sink; smoke must roll along the floor and motes skim it.
	 * PRE: Client thread.
	 * POST: p is at or above the ground if its kind holds or skims.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void holdToGround(Particle<HdKind> p)
	{
		if (!(p.z < 0))
		{
			return;
		}
		HdKind.Ground rule = p.kind.ground();
		if (rule == HdKind.Ground.HOLDS)
		{
			p.z = 0;
			p.vz = Math.max(0, p.vz);
		}
		else if (rule == HdKind.Ground.SKIMS)
		{
			p.z = 0;
			p.vz = Math.abs(p.vz) * MOTE_SKIM_KEEP;
		}
	}

	/**
	 * WHAT: Hears one particle touch the ground.
	 * FUNCTION: By kind:
	 * - A DIES kind ends at once.
	 * - A spark that comes down to stay glows on for SPARK_LANDED_SECONDS.
	 * - A bouncing coin glints COIN_GLINT_CHANCE of the time in the HD look.
	 * WHY: The engine's LandingListener; the reactions are what make landings feel solid.
	 * PRE: Client thread, inside the engine's update().
	 * POST: p may be ending; new particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void landed(Particle<HdKind> p, boolean bounced)
	{
		if (p.kind.ground() == HdKind.Ground.DIES)
		{
			p.endSoon(0);
			return;
		}
		if (p.kind == HdKind.SPARK && !bounced)
		{
			p.endSoon(SPARK_LANDED_SECONDS);
			return;
		}
		if (!bounced || !isDetailed())
		{
			return;
		}
		if (p.kind == HdKind.COIN && chance(COIN_GLINT_CHANCE))
		{
			add(HdKind.GLINT, p.x, p.y, COIN_GLINT_HEIGHT, 0, 0, 0, 0, COIN_GLINT_LIFE, COIN_GLINT_RGB,
				COIN_GLINT_SIZE);
		}
	}
}
