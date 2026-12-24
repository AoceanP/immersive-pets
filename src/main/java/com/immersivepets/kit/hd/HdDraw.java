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

import com.immersivepets.kit.core.Motion;
import com.immersivepets.kit.paint.Colours;
import com.immersivepets.kit.paint.Fades;
import com.immersivepets.kit.paint.HdPainter;
import com.immersivepets.kit.paint.ParticlePainter;
import com.immersivepets.kit.paint.Ramp;
import com.immersivepets.kit.particles.Particle;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * WHAT: How each HD kind is drawn.
 * FUNCTION: ground() draws a particle's ground pass (its shadow, ring or glow) and air() the thing itself at its
 * screen spot, each picked by kind. Sizes in pixels are scaled by the HD painter's scaleAt(), so they follow the
 * camera's zoom; sizes in the world are measured with its pixels(). The HD look adds the second
 * layers, gradients and details; the Low look leaves them out.
 * WHY: The approved preview's drawing, number for number, on the kit's painters.
 * PRE: Client thread, while rendering; g in plain screen pixels.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdDraw
{
	/** Pure white. */
	static final int WHITE_RGB = 0xFFFFFF;
	/** Pure black, for shadows. */
	static final int BLACK_RGB = 0x000000;
	/** How many seconds before its end a resting thing starts to fade. */
	static final double REST_FADE_SECONDS = 0.5;
	/** How much a flash grows over its life, as a share of its size. */
	static final double FLASH_GROWTH = 0.6;
	/** How far back a spark's trail reaches when its look doesn't say, in seconds. */
	static final double SPARK_TAIL = 0.05;
	/** How thick a spark's trail is when its look doesn't say, in pixels at a scale of 1. */
	static final double SPARK_LINE = 1.4;
	/** The smallest radius a puff is drawn at, in pixels. */
	static final double MIN_PUFF_RADIUS = 2;
	/** How far left of a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_LEFT = 0.18;
	/** How far above a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_UP = 0.26;
	/** The radius of a puff's lit top, as a share of its radius. */
	static final double LIT_TOP_SIZE = 0.62;
	/** How strong a lit top is, as a share of the puff. */
	static final double LIT_TOP_ALPHA = 0.5;
	/** The narrowest a flat piece is drawn when edge-on, as a share of its width. */
	static final double CHIP_MIN_ACROSS = 0.35;
	/** How dark a chip is when edge-on to the light. */
	static final double CHIP_SHADE_BASE = 0.62;
	/** How much lighter a chip gets as it turns face-on. */
	static final double CHIP_SHADE_GAIN = 0.5;
	/** How much lighter a chip's edge is than its face. */
	static final double CHIP_EDGE_SHADE = 1.3;
	/** How strong a chip's edge is. */
	static final double CHIP_EDGE_ALPHA = 0.7;
	/** How high off the ground a shadow has faded away, in local units. */
	static final double SHADOW_FADE_HEIGHT = 260;
	/** How strong a shadow stays once its thing has landed, as a share. */
	static final double SHADOW_RESTING_SHARE = 0.45;
	/** A speck's radius, as a share of its size. */
	static final double SPECK_SHARE = 0.55;
	/** How strong grit is. */
	static final double GRIT_ALPHA = 0.9;
	/** A coin's radius, in local units. */
	static final double COIN_RADIUS = 7;
	/** The radius of a coin's shadow, in local units. */
	static final double COIN_SHADOW = 9;
	/** How dark a coin's shadow is. */
	static final double COIN_SHADOW_ALPHA = 0.3;
	/** How high off the ground a coin's shadow has faded away, in local units. */
	static final double COIN_SHADOW_HEIGHT = 300;
	/** How high a resting coin's face sits, so it shows above the ground, in local units. */
	static final double COIN_REST_HEIGHT = 0.5;
	/** How many points a resting coin's face is drawn with. */
	static final int COIN_REST_POINTS = 16;
	/** The gold of a resting coin's face. */
	static final int COIN_REST_RGB = 0xE6B634;
	/** The dark gold of a resting coin's rim. */
	static final int COIN_REST_RIM_RGB = 0x8F6414;
	/** The radius of a resting coin's raised ring, in local units. */
	static final double COIN_REST_RING = 4.6;
	/** How high a resting coin's raised ring sits, in local units. */
	static final double COIN_REST_RING_HEIGHT = 0.6;
	/** How many points a resting coin's raised ring is drawn with. */
	static final int COIN_REST_RING_POINTS = 14;
	/** The colour of a coin's raised ring. */
	static final int COIN_RING_RGB = 0xB8862A;
	/** How strong a resting coin's raised ring is. */
	static final double COIN_REST_RING_ALPHA = 0.8;
	/** How thick a resting coin's raised ring is, in pixels. */
	static final double COIN_REST_RING_LINE = 0.7;
	/** How often a shiny resting coin glints, in seconds. */
	static final double COIN_BEAT = 1.1;
	/** The share of each beat a resting coin's glint lasts. */
	static final double COIN_GLINT_SHARE = 0.35;
	/** The size of a resting coin's glint, in pixels at a scale of 1. */
	static final double COIN_REST_GLINT_SIZE = 5;
	/** The colour of a coin's glints. */
	static final int COIN_STAR_RGB = 0xFFF4C8;
	/** The turn of a coin's glints, in radians. */
	static final double COIN_STAR_TURN = 0.3;
	/** The narrowest a flying coin is drawn when edge-on, as a share of its radius. */
	static final double COIN_MIN_ACROSS = 0.1;
	/** Below this share of face-on, a flying coin is drawn as its edge. */
	static final double COIN_EDGE_ON = 0.2;
	/** The thinnest a coin's edge is drawn, in pixels. */
	static final double COIN_EDGE_MIN = 0.8;
	/** The thinnest a coin's edge is drawn, as a share of its radius. */
	static final double COIN_EDGE_SHARE = 0.12;
	/** The colour of a coin's edge. */
	static final int COIN_EDGE_RGB = 0xA87A1C;
	/** The colour of the light along a coin's edge. */
	static final int COIN_EDGE_LIGHT_RGB = 0xE8C060;
	/** How strong the light along a coin's edge is. */
	static final double COIN_EDGE_LIGHT_ALPHA = 0.7;
	/** How wide the light along a coin's edge is, as a share of the edge. */
	static final double COIN_EDGE_LIGHT_SHARE = 0.4;
	/** How thick a coin looks from the side, as a share of its radius. */
	static final double COIN_THICKNESS = 0.2;
	/** The colour of a coin's side. */
	static final int COIN_SIDE_RGB = 0x8A5E14;
	/** The gold of a flying coin's face. */
	static final int COIN_FACE_RGB = 0xF0C23C;
	/** How dark a coin's face is when edge-on. */
	static final double COIN_SHADE_BASE = 0.72;
	/** How much lighter a coin's face gets as it turns face-on. */
	static final double COIN_SHADE_GAIN = 0.32;
	/** How thick a coin's rim is, as a share of its radius. */
	static final double COIN_RIM_SHARE = 0.12;
	/** The thinnest a coin's rim is, in pixels. */
	static final double COIN_RIM_MIN = 0.7;
	/** The colour of a flying coin's rim. */
	static final int COIN_RIM_RGB = 0x9A6A18;
	/** The radius of a coin's raised ring, as a share of its radius. */
	static final double COIN_RING_SHARE = 0.68;
	/** How thick a coin's raised ring is, as a share of its radius. */
	static final double COIN_RING_LINE_SHARE = 0.07;
	/** The thinnest a coin's raised ring is, in pixels. */
	static final double COIN_RING_LINE_MIN = 0.5;
	/** How strong a flying coin's raised ring is. */
	static final double COIN_RING_ALPHA = 0.7;
	/** How far left of the middle a coin's sheen sits, as a share of its width. */
	static final double COIN_SHEEN_LEFT = 0.28;
	/** How far above the middle a coin's sheen sits, as a share of its radius. */
	static final double COIN_SHEEN_UP = 0.32;
	/** The half-width of a coin's sheen, as a share of its width. */
	static final double COIN_SHEEN_WIDTH = 0.3;
	/** The half-height of a coin's sheen, as a share of its radius. */
	static final double COIN_SHEEN_HEIGHT = 0.24;
	/** The colour of a coin's sheen. */
	static final int COIN_SHEEN_RGB = 0xFFF4C0;
	/** How strong a coin's sheen is when face-on. */
	static final double COIN_SHEEN_ALPHA = 0.55;
	/** Above this share of face-on, a shiny flying coin glints. */
	static final double COIN_FLASH_FACING = 0.92;
	/** How far up and left of a flying coin's middle its glint sits, as a share of its radius. */
	static final double COIN_FLASH_OFFSET = 0.3;
	/** The size of a flying coin's glint, in pixels at a scale of 1. */
	static final double COIN_FLASH_SIZE = 6;
	/** How thick a ground ring is when its look doesn't say, in pixels. */
	static final double RING_LINE = 1.5;
	/** How steeply rings fade: their strength is (1 - age) to this power. */
	static final double RING_FADE_POWER = 1.3;
	/** The radius of a thick ring's inner echo, as a share of the ring. */
	static final double RING_ECHO_SIZE = 0.95;
	/** How strong a thick ring's inner echo is, as a share of the ring. */
	static final double RING_ECHO_ALPHA = 0.35;
	/** How much of its life a mote takes to fade in. */
	static final double MOTE_FADE_IN = 0.15;
	/** Where in its life a mote starts to fade out. */
	static final double MOTE_FADE_OUT_FROM = 0.85;
	/** How thick a mote's trail is, in pixels at a scale of 1. */
	static final double MOTE_LINE = 1.4;
	/** How strong a mote's curving trail is, as a share of the mote. */
	static final double MOTE_TRACE_ALPHA = 0.8;
	/** How far back a mote's straight trail reaches when its look doesn't say, in seconds. */
	static final double MOTE_TAIL = 0.09;
	/** The radius of a mote's halo, as a multiple of its size. */
	static final double MOTE_HALO = 2.6;
	/** How strong a mote's halo is, as a share of the mote. */
	static final double MOTE_HALO_ALPHA = 0.22;
	/**
	 * How many steps a ramp's colour moves through over a life. The baked-picture cache keeps one picture per colour,
	 * so a smooth ramp would bake a new one nearly every frame; at this many steps the change is too quick to see.
	 */
	static final int RAMP_STEPS = 16;
	/** How steeply a burst ring fades: its strength is (1 - age) to this power. */
	static final double BURST_FADE_POWER = 1.5;
	/** How thick a burst ring's soft outer stroke is, in pixels at a scale of 1. */
	static final double BURST_GLOW_LINE = 4;
	/** How strong a burst ring's soft outer stroke is, as a share. */
	static final double BURST_GLOW_ALPHA = 0.22;
	/** How thick a burst ring is when its look doesn't say, in pixels. */
	static final double BURST_LINE = 1.4;
	/** The most a burst ring's line grows with the zoom, as a scale. */
	static final double BURST_LINE_MAX_SCALE = 1.4;
	/** The engine whose particles these are. */
	private final HdEffects effects;
	/** The HD painter. */
	private final HdPainter painter;
	/**
	 * WHAT: The drawing for one HD engine.
	 * FUNCTION: Keeps the engine and its painter.
	 * WHY: The drawing reads the look switch, the clock and the painter through them.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdDraw(HdEffects effects)
	{
		this.effects = effects;
		painter = effects.getPainter();
	}

	/**
	 * WHAT: Draws one particle's ground pass.
	 * FUNCTION: Picks it by kind: shadows under flat pieces and coins, rings and glows.
	 * WHY: HdEffects.drawGround().
	 * PRE: Client thread, while rendering.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void ground(Graphics2D g, Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case CHIP:
				flatShadow(g, p, look);
				break;
			case COIN:
				if (!p.grounded)
				{
					painter.groundGlow(g, p.x, p.y, 0, COIN_SHADOW, BLACK_RGB,
						COIN_SHADOW_ALPHA * (1 - Motion.clamp(p.z / COIN_SHADOW_HEIGHT)));
				}
				break;
			case RING:
				ring(g, p, look);
				break;
			case GLOW:
				painter.groundGlow(g, p.x, p.y, p.z, look.startRadius, p.rgb,
					look.alpha * Fades.swell(p.progress()));
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: Draws one particle's air pass, at its screen spot.
	 * FUNCTION: Picks it by kind.
	 * WHY: HdEffects.drawAir().
	 * PRE: Client thread, while rendering; (x, y) is its screen spot.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void air(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case FLASH:
				flash(g, p, look, x, y);
				break;
			case SPARK:
				spark(g, p, look, x, y);
				break;
			case SMOKE:
				smoke(g, p, look, x, y);
				break;
			case CHIP:
				chip(g, p, look, x, y);
				break;
			default:
				airMore(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): grit, coins and glints.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airMore(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case GRIT:
				painter.dot(g, x, y, p.size * scale(p, x, y) * SPECK_SHARE, p.rgb, GRIT_ALPHA);
				break;
			case COIN:
				coin(g, p, look, x, y);
				break;
			case GLINT:
				painter.star(g, x, y, p.size * scale(p, x, y), Fades.swell(p.progress()) * look.alpha, p.rgb,
					p.angle);
				break;
			default:
				airRest(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): the kinds after the glint.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airRest(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case MOTE:
				mote(g, p, look, x, y);
				break;
			case BURST_RING:
				burstRing(g, p, look, x, y);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A flash: a light that swells a little and fades fast.
	 * FUNCTION: Grows by FLASH_GROWTH over its life; its strength falls as the square of what's left.
	 * WHY: The white-hot moment of a hit.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flash(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double left = 1 - u;
		painter.light(g, x, y, p.size * scale(p, x, y) * (1 + FLASH_GROWTH * u), p.rgb, left * left * look.alpha);
	}

	/**
	 * WHAT: A spark: a two-layer trail and a light, both cooling along its ramp.
	 * FUNCTION: Its place on the ramp runs from its ramp start to 1 over its life; its strength is 1 minus that place
	 * cubed, so it stays bright, then dies quickly.
	 * WHY: Forge sparks.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void spark(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double u = look.rampStart + (1 - look.rampStart) * p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = 1 - u * u * u;
		double tail = look.tail > 0 ? look.tail : SPARK_TAIL;
		double line = look.line > 0 ? look.line : SPARK_LINE;
		painter.trail(g, p, x, y, tail, line * k, colour, strength);
		painter.light(g, x, y, p.size * k, colour, strength);
	}

	/**
	 * WHAT: A puff of smoke or dust, with a lit top in the HD look.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), measured in the world; its colour
	 * follows its ramp if it has one; it fades in and out as its look says. The lit top is a smaller, paler puff up
	 * and to the left.
	 * WHY: Smoke and dust that read as round and lit, not flat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smoke(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = look.alpha * fade(u, look.fadeIn, look.fadeOutFrom);
		double r = puffRadius(p, look, x, y, u);
		painter.soft(g, x, y, r, colour, strength);
		if (effects.isDetailed() && look.litTop)
		{
			painter.soft(g, x - r * LIT_TOP_LEFT, y - r * LIT_TOP_UP, r * LIT_TOP_SIZE,
				Colours.blend(colour, WHITE_RGB, look.shine), strength * LIT_TOP_ALPHA);
		}
	}

	/**
	 * WHAT: A flat piece turning over, with an edge in the HD look.
	 * FUNCTION: Its size follows the world; it squashes as it flips (never thinner than CHIP_MIN_ACROSS) and shows its
	 * back when turned over, lit more as it faces up. The HD look edges the face. It fades out over the last
	 * REST_FADE_SECONDS of its life.
	 * WHY: Chips that read as solid pieces turning in the light.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void chip(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = painter.pixels(p.x, p.y, p.z, x, y, 1);
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0) || look.outline == null)
		{
			return;
		}
		double turn = Math.cos(p.flip);
		boolean face = turn >= 0;
		double facing = Math.abs(turn);
		int base = face ? p.rgb : look.backRgb;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle, Math.max(CHIP_MIN_ACROSS, facing), strength);
		g.setColor(Colours.colour(Colours.shade(base, CHIP_SHADE_BASE + CHIP_SHADE_GAIN * facing), 1));
		g.fill(look.outline);
		if (effects.isDetailed() && face)
		{
			stroke(g, look.outline, 1 / k, Colours.shade(base, CHIP_EDGE_SHADE), CHIP_EDGE_ALPHA);
		}
		saved.restore(g);
	}

	/**
	 * WHAT: A gold coin: spinning with a rim, a side, a raised ring and a sheen in the air; lying flat once it rests.
	 * FUNCTION: In the air its face squashes as it flips; nearly edge-on it's drawn as its edge, otherwise as a face
	 * with its side showing behind (HD), a rim, a raised ring and a sheen (HD). A shiny coin glints when it faces the
	 * camera. At rest it's an oval lying on the ground with a raised ring (HD), a shiny one glinting now and then. It
	 * fades over its last REST_FADE_SECONDS.
	 * WHY: Coins that read as real metal discs, not yellow dots.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void coin(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double strength = restFade(p);
		if (!(strength > 0))
		{
			return;
		}
		if (p.grounded)
		{
			restingCoin(g, p, look, x, y, strength);
			return;
		}
		double r = painter.pixels(p.x, p.y, p.z, x, y, COIN_RADIUS);
		if (!(r > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		double w = Math.max(COIN_MIN_ACROSS, facing) * r;
		boolean detailed = effects.isDetailed();
		Saved saved = new Saved(g);
		place(g, x, y, 1, p.tilt, 1, strength);
		if (facing < COIN_EDGE_ON)
		{
			double half = Math.max(w, Math.max(COIN_EDGE_MIN, r * COIN_EDGE_SHARE));
			g.setColor(Colours.colour(COIN_EDGE_RGB, 1));
			g.fill(new Rectangle2D.Double(-half, -r, half * 2, r * 2));
			if (detailed)
			{
				g.setColor(Colours.colour(COIN_EDGE_LIGHT_RGB, COIN_EDGE_LIGHT_ALPHA));
				g.fill(new Rectangle2D.Double(-half * COIN_EDGE_LIGHT_SHARE, -r, half * COIN_EDGE_LIGHT_SHARE, r * 2));
			}
		}
		else
		{
			coinFace(g, r, w, turn, Math.sin(p.flip), detailed);
		}
		saved.restore(g);
		if (look.shiny && facing > COIN_FLASH_FACING)
		{
			painter.star(g, x - r * COIN_FLASH_OFFSET, y - r * COIN_FLASH_OFFSET, COIN_FLASH_SIZE * scale(p, x, y),
				facing * strength, COIN_STAR_RGB, COIN_STAR_TURN);
		}
	}

	/**
	 * WHAT: A flying coin's face, with its side showing behind it and, in the HD look, a raised ring and a sheen.
	 * FUNCTION: In the HD look its side is an oval offset by the coin's thickness toward the side it's turning, joined
	 * by a band; then the face, shaded as it faces the camera, edged with a rim; then the ring and sheen.
	 * WHY: Splits coin() up.
	 * PRE: g is moved to the coin's middle and turned by its tilt; r and w are its radius and squashed width in
	 * pixels; turn and side are the cosine and sine of its flip.
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void coinFace(Graphics2D g, double r, double w, double turn, double side, boolean detailed)
	{
		double facing = Math.abs(turn);
		double thick = detailed ? Math.max(COIN_EDGE_MIN, r * COIN_THICKNESS) * side : 0;
		if (thick != 0)
		{
			g.setColor(Colours.colour(COIN_SIDE_RGB, 1));
			g.fill(new Ellipse2D.Double(thick - w, -r, w * 2, r * 2));
			g.fill(new Rectangle2D.Double(Math.min(0, thick), -r, Math.abs(thick), r * 2));
		}
		Ellipse2D face = new Ellipse2D.Double(-w, -r, w * 2, r * 2);
		g.setColor(Colours.colour(Colours.shade(COIN_FACE_RGB, COIN_SHADE_BASE + COIN_SHADE_GAIN * facing), 1));
		g.fill(face);
		stroke(g, face, Math.max(COIN_RIM_MIN, r * COIN_RIM_SHARE), COIN_RIM_RGB, 1);
		if (!detailed)
		{
			return;
		}
		double ring = COIN_RING_SHARE;
		stroke(g, new Ellipse2D.Double(-w * ring, -r * ring, w * ring * 2, r * ring * 2),
			Math.max(COIN_RING_LINE_MIN, r * COIN_RING_LINE_SHARE), COIN_RING_RGB, COIN_RING_ALPHA);
		double sheenX = -w * COIN_SHEEN_LEFT * Math.signum(turn);
		double sheenY = -r * COIN_SHEEN_UP;
		double sheenW = w * COIN_SHEEN_WIDTH;
		double sheenH = r * COIN_SHEEN_HEIGHT;
		g.setColor(Colours.colour(COIN_SHEEN_RGB, COIN_SHEEN_ALPHA * facing));
		g.fill(new Ellipse2D.Double(sheenX - sheenW, sheenY - sheenH, sheenW * 2, sheenH * 2));
	}

	/**
	 * WHAT: A coin lying flat on the ground.
	 * FUNCTION: A gold oval with a dark rim lying on the ground, a raised ring in the HD look, and for a shiny coin a
	 * glint at its far edge for COIN_GLINT_SHARE of every COIN_BEAT seconds.
	 * WHY: Splits coin() up.
	 * PRE: p has landed; strength is its rest fade.
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void restingCoin(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y, double strength)
	{
		ParticlePainter base = painter.getBase();
		Path2D face = base.groundOval(p.x, p.y, COIN_REST_HEIGHT, COIN_RADIUS, COIN_RADIUS, 0, COIN_REST_POINTS);
		if (face == null)
		{
			return;
		}
		Saved saved = new Saved(g);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) strength));
		g.setColor(Colours.colour(COIN_REST_RGB, 1));
		g.fill(face);
		stroke(g, face, 1, COIN_REST_RIM_RGB, 1);
		if (effects.isDetailed())
		{
			Path2D ring = base.groundOval(p.x, p.y, COIN_REST_RING_HEIGHT, COIN_REST_RING, COIN_REST_RING, 0,
				COIN_REST_RING_POINTS);
			if (ring != null)
			{
				stroke(g, ring, COIN_REST_RING_LINE, COIN_RING_RGB, COIN_REST_RING_ALPHA);
			}
		}
		saved.restore(g);
		double beat = (p.age % COIN_BEAT) / COIN_BEAT;
		if (look.shiny && beat < COIN_GLINT_SHARE)
		{
			Point2D far = painter.project(p.x, p.y - COIN_RADIUS, COIN_REST_HEIGHT);
			if (far != null)
			{
				painter.star(g, far.getX(), far.getY(), COIN_REST_GLINT_SIZE * scale(p, x, y),
					Fades.swell(beat / COIN_GLINT_SHARE) * strength, COIN_STAR_RGB, COIN_STAR_TURN);
			}
		}
	}

	/**
	 * WHAT: A ring on the ground, with an inner echo in the HD look when it's thick.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out); it fades as (1 - age) to
	 * RING_FADE_POWER. A ring with a line over 1 pixel gets an echo just inside it.
	 * WHY: Shockwaves that face you.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ring(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		double u = p.progress();
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double strength = look.alpha * Math.pow(1 - u, RING_FADE_POWER);
		double line = look.line > 0 ? look.line : RING_LINE;
		ParticlePainter base = painter.getBase();
		if (base.groundRing(g, p.x, p.y, p.z, r, (float) line, p.rgb, strength) && effects.isDetailed() && line > 1)
		{
			base.groundRing(g, p.x, p.y, p.z, r * RING_ECHO_SIZE, (float) line, p.rgb, strength * RING_ECHO_ALPHA);
		}
	}

	/**
	 * WHAT: A glowing mote on a curving trail (or a straight two-layer one with no path), with a halo in the HD look.
	 * FUNCTION: Fades in and out.
	 * WHY: Rune motes, gem motes, ink wisps.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void mote(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), MOTE_FADE_IN, MOTE_FADE_OUT_FROM);
		if (p.path != null)
		{
			painter.trace(g, p.path, x, y, MOTE_LINE * k, p.rgb, strength * MOTE_TRACE_ALPHA);
		}
		else
		{
			painter.trail(g, p, x, y, look.tail > 0 ? look.tail : MOTE_TAIL, MOTE_LINE * k, p.rgb, strength);
		}
		if (effects.isDetailed())
		{
			painter.soft(g, x, y, p.size * MOTE_HALO * k, p.rgb, strength * MOTE_HALO_ALPHA);
		}
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A ramp's colour at a point in a life, moved on in RAMP_STEPS steps rather than smoothly.
	 * FUNCTION: Rounds u down to the nearest step (a step of 1 at the end) and asks the ramp for that colour.
	 * WHY: Sparks and smoke draw baked pictures in their ramp colour; stepping keeps the pictures needed
	 * to a few dozen, so several effects at once don't push each other out of the cache.
	 * PRE: ramp isn't null.
	 * POST: Nothing changes.
	 * RETURN: the colour, 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int stepped(Ramp ramp, double u)
	{
		return ramp.at(Math.floor(u * RAMP_STEPS) / RAMP_STEPS);
	}

	/**
	 * WHAT: A ring facing the camera, with a soft outer stroke in the HD look.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), in pixels at its scale; it fades as
	 * (1 - age) to BURST_FADE_POWER. Its line grows with the zoom up to BURST_LINE_MAX_SCALE.
	 * WHY: The burst where something arrives or begins.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burstRing(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double k = scale(p, x, y);
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u)) * k;
		double strength = look.alpha * Math.pow(1 - u, BURST_FADE_POWER);
		if (!(r > 0) || !(strength > 0) || !Double.isFinite(x + y))
		{
			return;
		}
		Ellipse2D circle = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
		Saved saved = new Saved(g);
		if (effects.isDetailed())
		{
			stroke(g, circle, BURST_GLOW_LINE * k, p.rgb, strength * BURST_GLOW_ALPHA);
		}
		double line = look.line > 0 ? look.line : BURST_LINE;
		stroke(g, circle, line * Math.min(BURST_LINE_MAX_SCALE, k), p.rgb, strength);
		saved.restore(g);
	}

	/**
	 * WHAT: The shadow under a flat piece in the air, fainter once it's landed.
	 * FUNCTION: A ground glow in black of its shadow radius, fading with height (gone at SHADOW_FADE_HEIGHT), with its
	 * rest fade, at SHADOW_RESTING_SHARE once landed. Nothing for a shadow radius of 0.
	 * WHY: Shadows put falling pieces in the world.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flatShadow(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		if (!(look.shadow > 0))
		{
			return;
		}
		double strength = look.shadowAlpha * (1 - Motion.clamp(p.z / SHADOW_FADE_HEIGHT)) * restFade(p)
			* (p.grounded ? SHADOW_RESTING_SHARE : 1);
		painter.groundGlow(g, p.x, p.y, 0, look.shadow, BLACK_RGB, strength);
	}

	/**
	 * WHAT: The size of a puff on the screen.
	 * FUNCTION: Its start to end radius (eased out) at the age given, measured in the world at its spot;
	 * at least MIN_PUFF_RADIUS.
	 * WHY: A puff grows as the world does, so it stays the same size as things near it.
	 * PRE: (x, y) is its screen spot; u its age as a share of its life.
	 * POST: Nothing changes.
	 * RETURN: the radius in pixels
	 * THROWS: Nothing.
	 */
	private double puffRadius(Particle<HdKind> p, HdLook look, double x, double y, double u)
	{
		double units = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		return Math.max(MIN_PUFF_RADIUS, painter.pixels(p.x, p.y, p.z, x, y, units));
	}

	/**
	 * WHAT: The zoom scale at a particle's spot.
	 * FUNCTION: The HD painter's scaleAt().
	 * WHY: Every size drawn in pixels follows the camera.
	 * PRE: (x, y) is its screen spot.
	 * POST: Nothing changes.
	 * RETURN: the scale
	 * THROWS: Nothing.
	 */
	private double scale(Particle<HdKind> p, double x, double y)
	{
		return painter.scaleAt(p.x, p.y, p.z, x, y);
	}

	/**
	 * WHAT: How a resting thing fades near the end of its life.
	 * FUNCTION: Its remaining life over REST_FADE_SECONDS, kept to 0..1.
	 * WHY: Chips, leaves and coins lie a while, then melt away.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double restFade(Particle<HdKind> p)
	{
		return Motion.clamp((p.life - p.age) / REST_FADE_SECONDS);
	}

	/**
	 * WHAT: A fade in and out, safe with any numbers.
	 * FUNCTION: Rises to 1 over fadeIn (at once if fadeIn isn't above 0), and falls to 0 from fadeOutFrom to the end
	 * (not at all if fadeOutFrom isn't below 1); kept to 0..1.
	 * WHY: The same curve as Fades.fade(), but a plugin's odd look can't make drawing throw.
	 * PRE: u is the age as a share of the life.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double fade(double u, double fadeIn, double fadeOutFrom)
	{
		double rise = fadeIn > 0 ? Math.min(1, u / fadeIn) : 1;
		double fall = u > fadeOutFrom && fadeOutFrom < 1 ? 1 - (u - fadeOutFrom) / (1 - fadeOutFrom) : 1;
		return Motion.clamp(rise * fall);
	}

	/**
	 * WHAT: Moves g onto a flat piece: to its spot, turned, scaled and squashed, and faded.
	 * FUNCTION: Translates to (x, y), rotates by angle, scales by k along its length and k * across across it, and
	 * sets an alpha composite at strength.
	 * WHY: Every flat piece is drawn in its own units this way.
	 * PRE: The caller saved g's settings first and restores them after.
	 * POST: g is moved and faded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void place(Graphics2D g, double x, double y, double k, double angle, double across,
		double strength)
	{
		g.translate(x, y);
		g.rotate(angle);
		g.scale(k, k * across);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength)));
	}

	/**
	 * WHAT: Strokes a shape with round ends and joins.
	 * FUNCTION: Sets the stroke and colour and draws it.
	 * WHY: Edges and rims.
	 * PRE: width in the units g is in now; alpha 0 to 1. The caller restores g's settings after.
	 * POST: Drawn; g's stroke and paint are changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void stroke(Graphics2D g, Shape shape, double width, int rgb, double alpha)
	{
		g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(Colours.colour(rgb, alpha));
		g.draw(shape);
	}

	/**
	 * WHAT: g's paint, stroke, composite and transform, saved to put back after drawing.
	 * FUNCTION: The constructor reads them; restore() sets them back.
	 * WHY: Every piece leaves g as it found it.
	 * PRE: Client thread.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	private static final class Saved
	{
		/** The paint. */
		private final Paint paint;
		/** The stroke. */
		private final Stroke stroke;
		/** The composite. */
		private final Composite composite;
		/** The transform. */
		private final AffineTransform transform;

		/**
		 * WHAT: Saves g's settings.
		 * FUNCTION: Reads each one.
		 * WHY: See the class.
		 * PRE: g is not null.
		 * POST: They're saved.
		 * RETURN: Not applicable.
		 * THROWS: Nothing.
		 */
		Saved(Graphics2D g)
		{
			paint = g.getPaint();
			stroke = g.getStroke();
			composite = g.getComposite();
			transform = g.getTransform();
		}

		/**
		 * WHAT: Puts g's settings back.
		 * FUNCTION: Sets each one.
		 * WHY: See the class.
		 * PRE: g is the one saved from.
		 * POST: g is as it was.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void restore(Graphics2D g)
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setStroke(stroke);
			g.setPaint(paint);
		}
	}
}
