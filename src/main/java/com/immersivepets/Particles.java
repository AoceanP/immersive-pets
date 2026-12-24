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
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * WHAT: All the little specks drawn around your pet: sparks, droplets, glints, motes, stars, confetti, hearts and
 * crumbs, plus single glows. Each one is just a point with a speed, a size and a lifetime.
 * FUNCTION: A particle's life has three steps:
 * 1. burst() or single() makes it;
 * 2. update() moves it a bit every frame and lets gravity pull it down;
 * 3. the overlay draws it, and it's removed once its time is up.
 * Every spray kind has a named Spray tuning (SPARK_SPRAY, HEART_SPRAY and so on) in SPRAYS, so burst() holds no
 * numbers of its own.
 * WHY: Particles are the cheap, lively part of every effect. They move by real seconds, so they look the same at
 * any frame rate.
 * PRE: x and y are local units (a tile is 128), z is height above the ground, time is in seconds. Only the client
 * thread touches them, so there's no locking.
 * POST: Particles age every frame and disappear when their life ends.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
final class Particles
{
	/** The most particles alive at once, so a busy moment can never pile up thousands of them. */
	static final int MAX_PARTICLES = 400;
	/** A tint of 0 means "use the kind's own colour". */
	static final int NO_TINT = 0;
	/** The longest step update() takes at once, in seconds. */
	static final double MAX_STEP = 0.1;
	/** How much sideways speed a falling particle keeps when it hits the ground. */
	static final double SKID_KEEP = 0.6;
	/** Confetti colours: one is picked at random for each piece, unless the burst is tinted. */
	static final int[] CONFETTI_COLOURS = {0xFF5A6E, 0xFFC93C, 0x4CD3A0, 0x4AA8FF, 0xB57BFF, 0xFF8FD1};
	/** The widest random spin a particle gets, in radians per second (from -SPIN_RANGE / 2 to +SPIN_RANGE / 2). */
	static final double SPIN_RANGE = 14;
	/** The fastest spin either way: half of SPIN_RANGE. */
	static final double MAX_SPIN = SPIN_RANGE / 2;
	/** One full circle, in radians: bursts fly out in any direction around it. */
	static final double FULL_CIRCLE = 2 * Math.PI;

	/**
	 * WHAT: Every kind of particle. The kind decides how it flies (its Spray in SPRAYS) and how it looks (in the
	 * overlay). Most are sprays from burst(); GLOW is a single shape from single().
	 * FUNCTION: A plain list of names.
	 * WHY: Effects can just say "a burst of SPARK" instead of spelling out every number.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		SPARK, DROPLET, GLINT, MOTE, STAR, CONFETTI, HEART, CRUMB, GLOW
	}

	/**
	 * WHAT: How one kind of particle flies when it's thrown out by burst(). Each setting is a range, the lowest value
	 * plus a random part of the extra, so no two particles look the same.
	 * FUNCTION: Holds the eight numbers: outward speed, upward speed, gravity, life and size.
	 * WHY: Naming every tuning once, in one table, keeps burst() free of numbers and makes each kind easy to adjust.
	 * PRE: Speeds are local units per second, gravity is units per second per second, life is seconds and size is
	 * how big it's drawn. lifeLow is more than 0.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Spray
	{
		/** How fast it flies outward: at least speedLow, up to speedExtra faster. */
		final double speedLow;
		final double speedExtra;
		/** How fast it shoots upward: at least upLow, up to upExtra more (negative values drift down). */
		final double upLow;
		final double upExtra;
		/** How hard it's pulled back down; 0 means it floats. */
		final double gravity;
		/** How long it lives: at least lifeLow seconds, up to lifeExtra longer. */
		final double lifeLow;
		final double lifeExtra;
		/** How big it's drawn. */
		final float size;

		/**
		 * WHAT: Makes one spray tuning.
		 * FUNCTION: Stores the numbers.
		 * WHY: Each named constant below is one of these.
		 * PRE: See the class.
		 * POST: Not applicable.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Spray(double speedLow, double speedExtra, double upLow, double upExtra, double gravity, double lifeLow,
			double lifeExtra, float size)
		{
			this.speedLow = speedLow;
			this.speedExtra = speedExtra;
			this.upLow = upLow;
			this.upExtra = upExtra;
			this.gravity = gravity;
			this.lifeLow = lifeLow;
			this.lifeExtra = lifeExtra;
			this.size = size;
		}
	}

	// Each tuning, in order: outward speed and extra, upward speed and extra, gravity, life and extra, size.
	/** Sparks: fast, wide and gone in a blink. */
	static final Spray SPARK_SPRAY = new Spray(110, 160, 120, 200, 520, 0.35, 0.35, 1.6f);
	/** Droplets (tears and sweat): thrown a little up and out, then fall fast. */
	static final Spray DROPLET_SPRAY = new Spray(20, 40, 60, 60, 600, 0.6, 0.3, 2f);
	/** Glints: pop up and drift down softly. */
	static final Spray GLINT_SPRAY = new Spray(30, 50, 70, 80, 160, 0.5, 0.4, 3f);
	/** Motes: soft light drifting slowly up. */
	static final Spray MOTE_SPRAY = new Spray(6, 12, 40, 35, 0, 1.4, 0.8, 3f);
	/** Stars: twinkle like a glint, but drift slowly down instead of popping up. */
	static final Spray STAR_SPRAY = new Spray(6, 18, -10, -20, 90, 1.3, 0.5, 3f);
	/** Confetti: shot high, then flutters down slowly, so it hangs in the air for a moment. */
	static final Spray CONFETTI_SPRAY = new Spray(40, 70, 220, 120, 260, 1.2, 0.6, 3f);
	/** Hearts: float straight up, slowly, with only a little sideways drift. */
	static final Spray HEART_SPRAY = new Spray(4, 10, 45, 25, 0, 1.2, 0.5, 4f);
	/** Crumbs: tiny, hop out and fall at once. */
	static final Spray CRUMB_SPRAY = new Spray(25, 35, 70, 50, 520, 0.4, 0.3, 1.5f);

	/** Each spray kind's tuning. GLOW isn't here: it's a single shape, made with single(). */
	private static final Map<Kind, Spray> SPRAYS = new EnumMap<>(Kind.class);

	static
	{
		SPRAYS.put(Kind.SPARK, SPARK_SPRAY);
		SPRAYS.put(Kind.DROPLET, DROPLET_SPRAY);
		SPRAYS.put(Kind.GLINT, GLINT_SPRAY);
		SPRAYS.put(Kind.MOTE, MOTE_SPRAY);
		SPRAYS.put(Kind.STAR, STAR_SPRAY);
		SPRAYS.put(Kind.CONFETTI, CONFETTI_SPRAY);
		SPRAYS.put(Kind.HEART, HEART_SPRAY);
		SPRAYS.put(Kind.CRUMB, CRUMB_SPRAY);
	}

	/**
	 * WHAT: One particle: its kind, where it is, how fast it's going, its gravity, lifetime, age, spin,
	 * size and colour.
	 * FUNCTION: Plain fields that update() changes every frame.
	 * WHY: Plain fields keep the per-frame update fast, since hundreds can be alive at once.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable; see each method.
	 */
	static final class Particle
	{
		final Kind kind;
		// Where it is: across the ground (x, y) and height above it (z).
		double x;
		double y;
		double z;
		// How fast it's moving each way, in units per second. Gravity only changes vz.
		double vx;
		double vy;
		double vz;
		// How hard it's pulled down; 0 means it floats.
		final double gravity;
		// How long it lives, and how long it's been alive, in seconds.
		final double life;
		double age;
		// Its colour as 0xRRGGBB: a glow's colour, a confetti piece, or a tint (NO_TINT means the kind's own colour).
		int rgb;
		// How fast it tumbles, and how big it's drawn.
		final double spin;
		final float size;

		/**
		 * WHAT: Makes a particle that's ready to fly on its own.
		 * FUNCTION: Stores every value given.
		 * WHY: burst() and single() set the numbers once, then it looks after itself.
		 * PRE: life is more than 0. Speeds are units per second; gravity is units per second per second.
		 * POST: A new particle exists at age 0.
		 * RETURN: Nothing (a constructor).
		 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
		 */
		Particle(Kind kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
			double spin, float size)
		{
			this.kind = Checks.notNull(kind, "kind");
			Checks.above(life, 0, "life");
			this.x = x;
			this.y = y;
			this.z = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.gravity = gravity;
			this.life = life;
			this.spin = spin;
			this.size = size;
		}

		/**
		 * WHAT: How far through its life it is, from 0 (just born) to 1 (about to vanish).
		 * FUNCTION: age / life, clamped.
		 * WHY: The overlay fades and grows particles by this.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: age divided by life, kept between 0 and 1
		 * THROWS: Nothing.
		 */
		double progress()
		{
			return Motion.clamp(age / life);
		}
	}

	private final List<Particle> live = new ArrayList<>();
	private final Random random;
	// The colour the next bursts are tinted, as 0xRRGGBB, or NO_TINT for each kind's own colour. Tears and sweat are
	// the same droplet shape in two colours; Effects sets this around their burst and puts it back after.
	int tint = NO_TINT;

	/**
	 * WHAT: Makes an empty particle system with its own dice.
	 * FUNCTION: Seeds the random numbers.
	 * WHY: A fixed seed means tests get the same spray every time.
	 * PRE: seed is any number.
	 * POST: No particles yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particles(long seed)
	{
		random = new Random(seed);
	}

	/**
	 * WHAT: The particles alive right now.
	 * FUNCTION: Returns the list.
	 * WHY: The overlay draws from this list, and tests check it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live list itself (not a copy), so only read it
	 * THROWS: Nothing.
	 */
	List<Particle> getLive()
	{
		return live;
	}

	/**
	 * WHAT: The spray tuning for a kind, or null for the single shape (GLOW).
	 * FUNCTION: Looks the kind up in SPRAYS.
	 * WHY: Lets burst() refuse kinds that can't be sprayed, and lets tests check every spray kind has a tuning.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the tuning, or null
	 * THROWS: Nothing.
	 */
	static Spray sprayFor(Kind kind)
	{
		return kind == null ? null : SPRAYS.get(kind);
	}

	/**
	 * WHAT: Moves every particle on by dt seconds and removes the ones whose time is up.
	 * FUNCTION: Using one iterator, so removing is safe:
	 * 1. the step is capped at MAX_STEP, so a frozen or minimised client doesn't fling everything away;
	 * 2. each particle ages, and is removed if its life is over;
	 * 3. gravity slows its rise (or speeds its fall), then it moves by its speed;
	 * 4. if something falling hits the ground, it stops there and skids a little.
	 * WHY: Called once a frame, using real time, so motion is smooth at any frame rate.
	 * PRE: Client thread. dt is 0 or more; anything else is treated as 0.
	 * POST: Particles have moved and aged; dead ones are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, MAX_STEP) : 0;
		Iterator<Particle> it = live.iterator();
		while (it.hasNext())
		{
			Particle p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				it.remove();
				continue;
			}
			p.vz -= p.gravity * step;
			p.x += p.vx * step;
			p.y += p.vy * step;
			p.z += p.vz * step;
			if (p.z < 0 && p.gravity > 0)
			{
				// Things that fall stop on the ground and slide a little.
				p.z = 0;
				p.vz = 0;
				p.vx *= SKID_KEEP;
				p.vy *= SKID_KEEP;
			}
		}
	}

	/**
	 * WHAT: Removes every particle at once.
	 * FUNCTION: Empties the list.
	 * WHY: For logging out, hopping or a new area, where old positions no longer mean anything.
	 * PRE: Client thread.
	 * POST: No particles are left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		live.clear();
	}

	/**
	 * WHAT: Adds one still glow that swells and fades where it is.
	 * FUNCTION: Builds a Particle with no speed, gravity or spin and adds it.
	 * WHY: A flash of light is one shape, not a spray, so it has no speed or gravity.
	 * PRE: Client thread. rgb is 0xRRGGBB, size is its radius in local units, life is in seconds.
	 * POST: One particle is added, unless the cap is hit.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	void single(Kind kind, double x, double y, double z, int rgb, float size, double life)
	{
		if (live.size() >= MAX_PARTICLES)
		{
			return;
		}
		Particle p = new Particle(kind, x, y, z, 0, 0, 0, 0, life, 0, size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: A random number between low and high.
	 * FUNCTION: low + random.nextDouble() * (high - low), using the same seeded random as every burst.
	 * WHY: Spreads particles about so no two look the same.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: the number
	 * THROWS: Nothing.
	 */
	double between(double low, double high)
	{
		return low + random.nextDouble() * (high - low);
	}

	/**
	 * WHAT: A random tumble speed, from -MAX_SPIN to +MAX_SPIN radians per second.
	 * FUNCTION: between() centred on 0.
	 * WHY: A little spin makes each particle look different.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: the spin
	 * THROWS: Nothing.
	 */
	private double randomSpin()
	{
		return between(-MAX_SPIN, MAX_SPIN);
	}

	/**
	 * WHAT: Throws a handful of particles out from one spot, like confetti over your pet.
	 * FUNCTION: For each particle it picks a random direction around FULL_CIRCLE, then reads the kind's Spray: a
	 * speed, upward speed and life somewhere in each range, plus its gravity and size. Each particle takes the current
	 * tint; untinted confetti picks one of CONFETTI_COLOURS instead, so a burst is many colours.
	 * WHY: One call per moment gives a natural-looking spray, and every kind's tuning lives in its named Spray.
	 * PRE: Client thread. n is the count at normal size; amount scales it (the Effect size setting).
	 * POST: New particles are added, up to MAX_PARTICLES.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null or has no Spray (GLOW is made with single());
	 * IllegalArgumentException if n is negative or amount isn't a number above 0.
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount)
	{
		Checks.atLeast(n, 0, "n");
		Checks.above(amount, 0, "amount");
		Spray spray = Checks.notNull(sprayFor(Checks.notNull(kind, "kind")),
			kind + " spray (GLOW is made with single())");
		int count = (int) Math.round(n * amount);
		for (int i = 0; i < count && live.size() < MAX_PARTICLES; i++)
		{
			double angle = between(0, FULL_CIRCLE);
			double speed = between(spray.speedLow, spray.speedLow + spray.speedExtra);
			double up = between(spray.upLow, spray.upLow + spray.upExtra);
			double life = between(spray.lifeLow, spray.lifeLow + spray.lifeExtra);
			Particle made = new Particle(kind, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed, up,
				spray.gravity, life, randomSpin(), spray.size);
			made.rgb = kind == Kind.CONFETTI && tint == NO_TINT
				? CONFETTI_COLOURS[random.nextInt(CONFETTI_COLOURS.length)] : tint;
			live.add(made);
		}
	}
}
