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
package com.immersivepets.kit.particles;

import com.immersivepets.kit.core.Checks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Every live particle a plugin draws, and the physics that moves them.
 * FUNCTION:
 * 1. Effects add particles: single() places one still shape and aim() fires one exactly as told.
 * 2. later() holds an action until the particles' own clock reaches it, so an effect can play in beats.
 * 3. update() runs once a frame: it moves the clock, runs due actions, then ages, pulls down, slows, moves, sways
 *    and lands every particle, remembers paths, drops the dead ones, and tells a LandingListener about each
 *    touchdown.
 * 4. The plugin's overlay draws getLive().
 * The kinds belong to the plugin (see ParticleKind); only the bookkeeping and physics live here.
 * WHY: Every Immersive plugin had its own copy of this class, and the copies drifted apart: a fix made in one never
 * reached the others. One engine, tested once, fixes that.
 * PRE: Client thread only, so there's no locking. Positions are local units (a tile is GameUnits.TILE_SIZE), z is
 * height above the ground, time is seconds.
 * POST: Particles age every frame and disappear when their life ends.
 * RETURN: Not applicable.
 * THROWS: See each method: the emitters and later() check their arguments.
 *
 * @param <K> the plugin's own particle kind
 */
public final class Particles<K extends ParticleKind>
{
	/** The usual most particles alive at once; past it, new ones are skipped. */
	public static final int DEFAULT_MAX_PARTICLES = 400;
	/** The usual share of its sideways speed a particle keeps when it lands, so it skids a little. */
	public static final double DEFAULT_SKID_KEEP = 0.6;
	/** The longest step update() takes, in seconds, so a frozen or minimised client doesn't fling everything away. */
	public static final double MAX_STEP = 0.1;
	/** The full range of random spin, in radians per second: from -MAX_SPIN to MAX_SPIN. */
	public static final double SPIN_RANGE = 14;
	/** The fastest random spin either way: half of SPIN_RANGE. */
	public static final double MAX_SPIN = SPIN_RANGE / 2;
	/** The landing speed, in local units per second, above which a bouncing kind bounces. */
	public static final double BOUNCE_FROM = 120;
	/** The share of its landing speed a bouncing kind keeps on the way back up. */
	public static final double BOUNCE_KEEP = 0.35;
	/** The most actions waiting in later() at once, so a busy fight can't queue up without end. */
	public static final int MAX_PENDING = 96;
	/** One full circle, in radians: bursts fly out in any direction around it. */
	public static final double FULL_CIRCLE = 2 * Math.PI;
	/** The share of its spin a particle keeps when it bounces (with maxBounces set), so it tumbles less each time. */
	public static final double SPIN_KEPT_ON_BOUNCE = 0.55;
	/** The share of its flip rate a particle keeps when it bounces (with maxBounces set). */
	public static final double FLIP_KEPT_ON_BOUNCE = 0.5;
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger DEBUG_LOG = LoggerFactory.getLogger(Particles.class);

	/** Every particle alive now. */
	private final List<Particle<K>> live = new ArrayList<>();
	/** A read-only view of live, for the overlay. */
	private final List<Particle<K>> liveView = Collections.unmodifiableList(live);
	/** Actions waiting for their beat, in the order they were added. */
	private final List<Pending> pending = new ArrayList<>();
	/** The random numbers behind every burst; seeded in tests so results repeat. */
	private final Random random;
	/** The most particles alive at once. */
	private final int maxParticles;
	/** The share of its sideways speed a particle keeps when it lands. */
	private final double skidKeep;
	/** The particles' own clock, in seconds; it only runs while frames are drawn. */
	private double clock;
	/** Whether ring kinds may be placed (the "Ground rings" setting). */
	private boolean rings = true;
	/** Told about each touchdown after update() has moved everything, or null for nobody. */
	private LandingListener<K> landingListener;
	/** This frame's touchdowns, kept until the move loop is done; only filled while there's a listener. */
	private List<Touchdown<K>> touchdowns = new ArrayList<>();
	/** The list being handed to the listener, swapped with touchdowns each frame so neither is copied. */
	private List<Touchdown<K>> reporting = new ArrayList<>();

	/**
	 * WHAT: Makes an empty set of particles with the usual cap and skid, and unseeded randomness.
	 * FUNCTION: Calls the full constructor with a new Random, DEFAULT_MAX_PARTICLES and DEFAULT_SKID_KEEP.
	 * WHY: What a plugin normally wants.
	 * PRE: None.
	 * POST: Nothing is alive and nothing is waiting.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	public Particles()
	{
		this(new Random(), DEFAULT_MAX_PARTICLES, DEFAULT_SKID_KEEP);
	}

	/**
	 * WHAT: Makes an empty set of particles with the usual cap and skid, and seeded randomness.
	 * FUNCTION: Calls the full constructor with new Random(seed).
	 * WHY: Tests seed it so the same burst comes out the same every run.
	 * PRE: None.
	 * POST: Nothing is alive and nothing is waiting.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	public Particles(long seed)
	{
		this(new Random(seed), DEFAULT_MAX_PARTICLES, DEFAULT_SKID_KEEP);
	}

	/**
	 * WHAT: Makes an empty set of particles with its own cap and skid.
	 * FUNCTION: Checks and stores each value.
	 * WHY: Plugins differ: Immersive World keeps up to 600 ambient particles and lets them skid less.
	 * PRE: random isn't null; maxParticles is 1 or more; skidKeep is 0 to 1.
	 * POST: Nothing is alive and nothing is waiting.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if random is null; IllegalArgumentException if maxParticles is below 1 or skidKeep
	 * isn't 0 to 1.
	 */
	public Particles(Random random, int maxParticles, double skidKeep)
	{
		this.random = Checks.notNull(random, "random");
		this.maxParticles = Checks.atLeast(maxParticles, 1, "maxParticles");
		this.skidKeep = Checks.inRange(skidKeep, 0, 1, "skidKeep");
	}

	/**
	 * WHAT: Every particle alive now, for drawing.
	 * FUNCTION: A read-only view of the live list.
	 * WHY: The overlay draws them but must not add or remove any; that goes through the emitters and update().
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live particles, oldest first
	 * THROWS: Nothing.
	 */
	public List<Particle<K>> getLive()
	{
		return liveView;
	}

	/**
	 * WHAT: Whether there's room for another particle.
	 * FUNCTION: True while fewer than the cap are alive.
	 * WHY: Ambient effects check before doing any work for particles that would be skipped anyway.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true if one more would be added
	 * THROWS: Nothing.
	 */
	public boolean hasRoom()
	{
		return live.size() < maxParticles;
	}

	/**
	 * WHAT: The most particles this engine keeps alive at once.
	 * FUNCTION: Returns the cap it was made with.
	 * WHY: The HD engine never asks for more particles in one go than could ever fit.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the cap, 1 or more
	 * THROWS: Nothing.
	 */
	public int getMaxParticles()
	{
		return maxParticles;
	}

	/**
	 * WHAT: Sets who hears about particles touching the ground.
	 * FUNCTION: Stores the listener; null stops the reports.
	 * WHY: The HD effects react to landings (dust from a bouncing chip, a scorch mark from a spark).
	 * PRE: Client thread.
	 * POST: From the next update(), each bounce and each landing that keeps a particle down is reported.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setLandingListener(LandingListener<K> listener)
	{
		landingListener = listener;
	}

	/**
	 * WHAT: Places one still shape, such as a ring, a glow or a ray, that grows and fades where it is.
	 * FUNCTION: Adds a particle with no speed, gravity or spin, unless the cap is hit or it's a ring kind while
	 * rings are off.
	 * WHY: A ring on the ground or a glow at the chest stays where the moment happened.
	 * PRE: Client thread. life is in seconds; rgb is 0xRRGGBB; size is up to the overlay.
	 * POST: One particle is added, unless skipped.
	 * RETURN: the particle, or null if it was skipped
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<K> single(K kind, double x, double y, double z, double life, int rgb, float size)
	{
		checkKindAndLife(kind, life);
		if (!hasRoom() || (kind.isRing() && !rings))
		{
			return null;
		}
		return add(new Particle<>(kind, x, y, z, 0, 0, 0, 0, life, rgb, size));
	}

	/**
	 * WHAT: Fires one particle with exactly the speed, gravity, life, colour and size given, and a random spin.
	 * FUNCTION: Adds it unless the cap is hit.
	 * WHY: Every spark and scrap of paper is thrown its own way.
	 * PRE: Client thread. Speeds are local units per second; gravity is 0 or more; rgb is 0xRRGGBB.
	 * POST: One particle is added, unless the cap is hit.
	 * RETURN: the particle, or null if the cap was hit
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<K> aim(K kind, double x, double y, double z, double vx, double vy, double vz, double gravity,
		double life, int rgb, float size)
	{
		checkKindAndLife(kind, life);
		if (!hasRoom())
		{
			return null;
		}
		Particle<K> made = new Particle<>(kind, x, y, z, vx, vy, vz, gravity, life, rgb, size);
		made.spin = randomSpin();
		return add(made);
	}

	/**
	 * WHAT: Runs an action a little later, on the particles' own clock.
	 * FUNCTION: A delay of 0 runs it now. Otherwise it waits until update() has moved the clock on by delay seconds.
	 * Once MAX_PENDING are waiting, new ones are dropped.
	 * WHY: Choreography: an effect's later beats wait their turn, and since the clock only moves while frames are
	 * drawn, a beat never fires into a minimised client.
	 * PRE: Client thread. delay is 0 or more.
	 * POST: The action has run, or is waiting, or was dropped.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if action is null; IllegalArgumentException if delay is negative, NaN or
	 * infinite; anything the action throws when delay is 0.
	 */
	public void later(double delay, Runnable action)
	{
		Checks.notNull(action, "action");
		Checks.notNegative(delay, "delay");
		if (delay <= 0)
		{
			action.run();
			return;
		}
		if (pending.size() < MAX_PENDING)
		{
			pending.add(new Pending(clock + delay, action));
		}
	}

	/**
	 * WHAT: Moves everything on by dt seconds.
	 * FUNCTION:
	 * 1. Cap the step at MAX_STEP (and treat anything not above 0 as 0).
	 * 2. Move the clock on by the step and run the later() actions that are due.
	 * 3. For each particle: age it, and remove it if its life is over. If it's on the ground with a restSlide, it
	 *    only slides on, slowing by its restSlide, and keeps its path; steps 4 to 7 are skipped.
	 * 4. Let gravity slow its rise.
	 * 5. Slow it by its air drag, if it has any.
	 * 6. Move it by its speed, turn its angle by its spin and its flip by its flip rate, and sway it if it sways
	 *    and isn't on the ground.
	 * 7. Below the ground: something falling that glides goes back to the ground and stops falling. Anything
	 *    else falling either bounces (if it has bounces left of its maxBounces and lands faster
	 *    than BOUNCE_FROM) or lands and skids, keeping skidKeep of its sideways speed (its own
	 *    skidKeep, if set). The first landing that keeps it down marks it grounded and, if it settles, stops its
	 *    tumble and lays it flat. Something floating is removed if its kind vanishesBelowGround().
	 * 8. Remember its spot, if it keeps a path.
	 * 9. Tell the landing listener, if there is one, about each touchdown this frame.
	 * WHY: Called once a frame with real time, so motion is smooth at any frame rate. A particle that uses none of
	 * the HD extras (air drag, maxBounces, settles, restSlide, glides, sway, a path) moves exactly as it did
	 * before those extras were added.
	 * PRE: Client thread. dt is the time since the last frame, in seconds.
	 * POST: Due waiting actions have run, particles have moved and aged, and dead ones are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own. A waiting action or landing listener that throws a RuntimeException is logged at
	 * debug level and skipped; anything the plugin's kind methods throw passes through.
	 */
	public void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, MAX_STEP) : 0;
		clock += step;
		runDue();
		Iterator<Particle<K>> it = live.iterator();
		while (it.hasNext())
		{
			Particle<K> p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				it.remove();
				continue;
			}
			if (p.grounded && p.restSlide > 0)
			{
				slide(p, step);
				continue;
			}
			p.vz -= p.gravity * step;
			if (p.airDrag > 0)
			{
				double kept = Math.exp(-p.airDrag * step);
				p.vx *= kept;
				p.vy *= kept;
				p.vz *= kept;
			}
			p.x += p.vx * step;
			p.y += p.vy * step;
			p.z += p.vz * step;
			p.angle += p.spin * step;
			p.flip += p.flipRate * step;
			if (p.swayReach > 0 && !p.grounded)
			{
				double along = Math.cos(p.age * p.swayRate + p.phase) * p.swayReach * step;
				p.x += p.swayX * along;
				p.y += p.swayY * along;
			}
			if (p.z < 0 && !land(p))
			{
				it.remove();
				continue;
			}
			if (p.path != null)
			{
				p.path.record(p.x, p.y, p.z, p.age);
			}
		}
		reportTouchdowns();
	}

	/**
	 * WHAT: Removes every particle and every waiting action at once.
	 * FUNCTION: Empties the live list and the pending list.
	 * WHY: For logging out, hopping or a new area, where old positions no longer mean anything.
	 * PRE: Client thread.
	 * POST: No particles or waiting actions are left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		live.clear();
		pending.clear();
		touchdowns.clear();
	}

	/**
	 * WHAT: A random number between low and high.
	 * FUNCTION: low + random.nextDouble() * (high - low), from the same random as every burst.
	 * WHY: Effects spread their own particles about with it, so a seeded test repeats exactly.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: the number, from low up to (not including) high
	 * THROWS: Nothing.
	 */
	public double between(double low, double high)
	{
		return low + random.nextDouble() * (high - low);
	}

	/**
	 * WHAT: A random spin.
	 * FUNCTION: between(-MAX_SPIN, MAX_SPIN).
	 * WHY: Tumbling chips and sparks look alive; no two spin alike.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: radians per second, either way
	 * THROWS: Nothing.
	 */
	public double randomSpin()
	{
		return between(-MAX_SPIN, MAX_SPIN);
	}

	/**
	 * WHAT: Checks an emitter's kind and life.
	 * FUNCTION: Checks.notNull on kind and Checks.above on life.
	 * WHY: Checked before the cap, so a bad call is caught even when the screen is full.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	private static void checkKindAndLife(ParticleKind kind, double life)
	{
		Checks.notNull(kind, "kind");
		Checks.above(life, 0, "life");
	}

	/**
	 * WHAT: Adds a particle and hands it back.
	 * FUNCTION: live.add(), then returns it.
	 * WHY: Keeps each emitter's last line short.
	 * PRE: The caller has checked there's room.
	 * POST: The particle is alive.
	 * RETURN: the particle
	 * THROWS: Nothing.
	 */
	private Particle<K> add(Particle<K> made)
	{
		live.add(made);
		return made;
	}

	/**
	 * WHAT: Deals with a particle that has gone below the ground.
	 * FUNCTION: Something with gravity that glides goes back to the ground with its fall stopped, and is never
	 * marked grounded. Anything else with gravity bounces or lands:
	 * 1. One with bounces left of its maxBounces landing faster than BOUNCE_FROM goes back up at its
	 *    bounceKeep (BOUNCE_KEEP if 0), keeps skidKeep of its sideways speed (its own, if set), SPIN_KEPT_ON_BOUNCE
	 *    of its spin and FLIP_KEPT_ON_BOUNCE of its flip rate.
	 * 2. Otherwise it lands: z and vz go to 0 and sideways speed keeps skidKeep (its own, if set). The first
	 *    time, it's marked grounded and, if it settles, its spin and flip rate stop and its flip turns to the
	 *    nearest flat side.
	 * Each bounce and first landing is kept for the listener, if there is one. A grounded particle comes back here
	 * every frame, so it keeps slowing until it stops. Something floating stays as it is, unless
	 * its kind vanishesBelowGround().
	 * WHY: Things that fall should stop on the ground; mist that sinks should melt away. Chips and coins bounce a
	 * few times, then lie flat. Fluff that drifts down keeps drifting along the floor.
	 * PRE: p.z is below 0.
	 * POST: p is on the ground, bouncing, or unchanged.
	 * RETURN: false if p should be removed
	 * THROWS: Nothing.
	 */
	private boolean land(Particle<K> p)
	{
		if (p.gravity <= 0)
		{
			return !p.kind.vanishesBelowGround();
		}
		p.z = 0;
		if (p.glides)
		{
			p.vz = 0;
			return true;
		}
		double skid = p.skidKeep > 0 ? p.skidKeep : skidKeep;
		if (p.bounces < p.maxBounces && p.vz < -BOUNCE_FROM)
		{
			p.vz = -p.vz * (p.bounceKeep > 0 ? p.bounceKeep : BOUNCE_KEEP);
			p.vx *= skid;
			p.vy *= skid;
			p.spin *= SPIN_KEPT_ON_BOUNCE;
			p.flipRate *= FLIP_KEPT_ON_BOUNCE;
			p.bounces++;
			noteTouchdown(p, true);
			return true;
		}
		p.vz = 0;
		p.vx *= skid;
		p.vy *= skid;
		if (!p.grounded)
		{
			p.grounded = true;
			if (p.settles)
			{
				p.spin = 0;
				p.flipRate = 0;
				p.flip = Math.rint(p.flip / Math.PI) * Math.PI;
			}
			noteTouchdown(p, false);
		}
		return true;
	}

	/**
	 * WHAT: Moves on a particle that has come down to stay and slows with a restSlide.
	 * FUNCTION: Multiplies its sideways speed by e to the minus its restSlide times the step, moves it by that
	 * speed along the ground, and records its spot if it keeps a path. Gravity, drag, turning and sway don't
	 * touch it while it rests.
	 * WHY: A chip that has landed should slide to a stop smoothly, the same at any frame rate, instead of losing a
	 * share of its speed every frame.
	 * PRE: p is grounded and its restSlide is above 0; step is 0 or more.
	 * POST: p has slid on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static <K extends ParticleKind> void slide(Particle<K> p, double step)
	{
		double kept = Math.exp(-p.restSlide * step);
		p.vx *= kept;
		p.vy *= kept;
		p.x += p.vx * step;
		p.y += p.vy * step;
		if (p.path != null)
		{
			p.path.record(p.x, p.y, p.z, p.age);
		}
	}

	/**
	 * WHAT: Keeps one touchdown for the landing listener.
	 * FUNCTION: Adds it to this frame's list, but only while there is a listener.
	 * WHY: The listener is told after the move loop, so it can add particles safely; with no listener, nothing is
	 * kept and nothing is made.
	 * PRE: Client thread, inside update().
	 * POST: The touchdown may be kept.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void noteTouchdown(Particle<K> p, boolean bounced)
	{
		if (landingListener != null)
		{
			touchdowns.add(new Touchdown<>(p, bounced));
		}
	}

	/**
	 * WHAT: Tells the landing listener about this frame's touchdowns.
	 * FUNCTION: Swaps the list for the empty spare one, then hands each one over inside its own guard, so a
	 * listener that fails can't stop the rest, and empties it after.
	 * WHY: update() calls it once the move loop is done.
	 * PRE: Client thread.
	 * POST: The list is empty.
	 * RETURN: Nothing.
	 * THROWS: Nothing; a failing listener is logged at debug level and skipped.
	 */
	private void reportTouchdowns()
	{
		if (touchdowns.isEmpty())
		{
			return;
		}
		List<Touchdown<K>> now = touchdowns;
		touchdowns = reporting;
		reporting = now;
		LandingListener<K> listener = landingListener;
		if (listener != null)
		{
			for (Touchdown<K> touchdown : now)
			{
				try
				{
					listener.landed(touchdown.particle, touchdown.bounced);
				}
				catch (RuntimeException e)
				{
					DEBUG_LOG.debug("Skipped one landing after an error", e);
				}
			}
		}
		now.clear();
	}

	/**
	 * WHAT: Runs every waiting action whose time has come.
	 * FUNCTION: Takes the due ones out first, then runs each inside its own guard, so an action that schedules
	 * another can't upset the loop and one that fails can't stop the rest.
	 * WHY: update() calls it once a frame.
	 * PRE: Client thread.
	 * POST: Due actions have run and are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing; a failing action is logged at debug level and skipped.
	 */
	private void runDue()
	{
		if (pending.isEmpty())
		{
			return;
		}
		List<Runnable> due = new ArrayList<>();
		Iterator<Pending> it = pending.iterator();
		while (it.hasNext())
		{
			Pending next = it.next();
			if (next.due <= clock)
			{
				due.add(next.action);
				it.remove();
			}
		}
		for (Runnable action : due)
		{
			try
			{
				action.run();
			}
			catch (RuntimeException e)
			{
				DEBUG_LOG.debug("Skipped one waiting beat after an error", e);
			}
		}
	}

	/**
	 * WHAT: One touchdown waiting to be reported: the particle, and whether it bounced.
	 * FUNCTION: Two plain fields.
	 * WHY: update() keeps each touchdown here until its move loop is done.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 *
	 * @param <K> the plugin's own particle kind
	 */
	private static final class Touchdown<K extends ParticleKind>
	{
		/** The particle that touched down. */
		final Particle<K> particle;
		/** True for a bounce, false for the landing that keeps it down. */
		final boolean bounced;

		/**
		 * WHAT: Makes one touchdown.
		 * FUNCTION: Stores both values.
		 * WHY: noteTouchdown() makes one for each.
		 * PRE: particle isn't null.
		 * POST: It's ready to keep.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Touchdown(Particle<K> particle, boolean bounced)
		{
			this.particle = particle;
			this.bounced = bounced;
		}
	}

	/**
	 * WHAT: One action waiting to run: when it's due, on the particles' own clock, and what it does.
	 * FUNCTION: Two plain fields.
	 * WHY: later() holds each beat here.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Pending
	{
		/** When it runs, on the particles' clock. */
		final double due;
		/** What it does. */
		final Runnable action;

		/**
		 * WHAT: Makes one waiting action.
		 * FUNCTION: Stores both values.
		 * WHY: later() makes one for each beat.
		 * PRE: action isn't null.
		 * POST: It's ready to queue.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Pending(double due, Runnable action)
		{
			this.due = due;
			this.action = action;
		}
	}
}
