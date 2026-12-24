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

import com.immersivepets.kit.particles.ParticleKind;

/**
 * WHAT: The kinds of particle the HD effects are made of.
 * FUNCTION: Each kind says where it's drawn (on the ground first, in the air after, or both) and how it meets the
 * ground. HdDraw draws each kind.
 * WHY: The kit's engine runs any plugin's own kinds. These are the kit's own, so every plugin that turns on the HD
 * effects gets the same sparks, chips and glints, and a fix to one reaches all of them.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
public enum HdKind implements ParticleKind
{
	/** A burst of light that swells a little and fades fast. */
	FLASH(Layer.AIR, Ground.FREE),
	/** A hot spark with a two-layer trail that cools along a colour ramp. */
	SPARK(Layer.AIR, Ground.FREE),
	/** A soft puff of smoke or dust that grows as it rises, lit from above in the HD look. */
	SMOKE(Layer.AIR, Ground.HOLDS),
	/** A flat piece, such as a scrap of paper, that tumbles, bounces and lies flat. */
	CHIP(Layer.BOTH, Ground.SETTLES),
	/** A speck of grit that's gone the moment it lands. */
	GRIT(Layer.AIR, Ground.DIES),
	/** A gold coin with a rim and a face that spins up, clinks and lies flat. */
	COIN(Layer.BOTH, Ground.SETTLES),
	/** A turning star glint. */
	GLINT(Layer.AIR, Ground.HOLDS),
	/** A ring lying flat on the ground that widens and fades. */
	RING(Layer.GROUND, Ground.FREE),
	/** A soft glow lying flat on the ground. */
	GLOW(Layer.GROUND, Ground.FREE),
	/** A glowing mote with a trail. */
	MOTE(Layer.AIR, Ground.SKIMS),
	/** A ring facing the camera that widens and fades. */
	BURST_RING(Layer.AIR, Ground.FREE);
	/**
	 * WHAT: Where a kind is drawn.
	 * FUNCTION: GROUND kinds are drawn first, under everything; AIR kinds after; BOTH kinds in both passes (a
	 * shadow on the ground, then the thing itself).
	 * WHY: A chip's shadow must never cover another chip.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	public enum Layer
	{
		/** Drawn only in the ground pass. */
		GROUND,
		/** Drawn only in the air pass. */
		AIR,
		/** Drawn in both passes. */
		BOTH
	}

	/**
	 * WHAT: How a kind meets the ground.
	 * FUNCTION: FREE kinds do what the engine does (land and skid if they fall; stay as they are if they float).
	 * DIES kinds end the moment they touch it. HOLDS kinds are kept at the ground and stop sinking, even if they
	 * fall, and drift on along it. SKIMS kinds bounce up softly. SETTLES kinds bounce as their particle sets,
	 * then lie flat on the ground.
	 * WHY: Smoke rolls along the floor, grit winks out, motes skim and chips settle.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	public enum Ground
	{
		/** What the engine does. */
		FREE,
		/** Ends on touching the ground. */
		DIES,
		/** Kept at the ground, with its downward speed stopped. */
		HOLDS,
		/** Kept at the ground and bounced softly back up. */
		SKIMS,
		/** Bounces as set, then lies flat. */
		SETTLES
	}

	/** Where the kind is drawn. */
	private final Layer layer;
	/** How the kind meets the ground. */
	private final Ground ground;

	/**
	 * WHAT: Makes one kind.
	 * FUNCTION: Stores where it's drawn and how it meets the ground.
	 * WHY: Each constant says both at a glance.
	 * PRE: Neither is null.
	 * POST: The kind is ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdKind(Layer layer, Ground ground)
	{
		this.layer = layer;
		this.ground = ground;
	}

	/**
	 * WHAT: Where the kind is drawn.
	 * FUNCTION: Returns it.
	 * WHY: HdEffects.draw() picks the passes from it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the layer
	 * THROWS: Nothing.
	 */
	public Layer layer()
	{
		return layer;
	}

	/**
	 * WHAT: How the kind meets the ground.
	 * FUNCTION: Returns it.
	 * WHY: HdEffects follows it after each update.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the ground rule
	 * THROWS: Nothing.
	 */
	public Ground ground()
	{
		return ground;
	}

	/**
	 * WHAT: Whether the kind is drawn in the ground pass.
	 * FUNCTION: True for GROUND and BOTH.
	 * WHY: Keeps the draw loop short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if drawn on the ground
	 * THROWS: Nothing.
	 */
	public boolean onGround()
	{
		return layer != Layer.AIR;
	}

	/**
	 * WHAT: Whether the kind is drawn in the air pass.
	 * FUNCTION: True for AIR and BOTH.
	 * WHY: Keeps the draw loop short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true if drawn in the air
	 * THROWS: Nothing.
	 */
	public boolean inAir()
	{
		return layer != Layer.GROUND;
	}

	/**
	 * WHAT: Whether the kind is a ring on the ground.
	 * FUNCTION: True for RING.
	 * WHY: Rings lie flat, so they're drawn under everything else.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a ring kind
	 * THROWS: Nothing.
	 */
	@Override
	public boolean isRing()
	{
		return this == RING;
	}

	/**
	 * WHAT: Whether the kind melts away below the ground when it floats.
	 * FUNCTION: True for DIES kinds.
	 * WHY: A rising ember that sinks is gone, as it is when it falls.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a kind that melts away
	 * THROWS: Nothing.
	 */
	@Override
	public boolean vanishesBelowGround()
	{
		return ground == Ground.DIES;
	}
}
