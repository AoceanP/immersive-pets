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
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The drawing layer on top of the game: the particles around your pet and the words that pop up over it.
 * FUNCTION: Every frame RuneLite calls render(), which:
 * 1. moves the particles on by however much time has passed;
 * 2. draws each particle in its own style with drawParticle();
 * 3. draws each pop with drawPop(), and removes pops that are finished.
 * It stops early when there's nothing to draw, so an idle pet costs nothing.
 * WHY: Hearts, confetti and floating words are cheap to draw as an overlay, and they move smoothly at any frame
 * rate. Nothing about the pet itself is changed.
 * PRE: Everything runs on the client thread, the same thread that adds particles and pops.
 * POST: Particles and pops age with real time and are removed when they're done.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
class PetOverlay extends Overlay
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(PetOverlay.class);

	private static final Color SPARK_TRAIL_COLOUR = new Color(255, 205, 90, 220); // a spark's streak
	private static final Color SPARK_HEAD_COLOUR = new Color(255, 250, 220, 240); // a spark's bright tip
	private static final Color DROPLET_COLOUR = new Color(150, 200, 255, 220); // a tear or a sweat droplet
	private static final Color GLINT_COLOUR = new Color(255, 236, 170, 230); // glints and stars
	private static final Color MOTE_GLOW_COLOUR = new Color(255, 240, 190, 150); // a mote's halo
	private static final Color MOTE_CORE_COLOUR = new Color(255, 255, 235, 230); // a mote's core
	private static final Color HEART_COLOUR = new Color(255, 92, 128, 235); // a heart
	private static final Color HEART_SHINE_COLOUR = new Color(255, 220, 230, 200); // the shine on a heart
	private static final Color CRUMB_COLOUR = new Color(196, 142, 84, 230); // a crumb

	/** The alpha of a fully solid colour, and the mask that keeps one colour channel (0 to 255). */
	static final double OPAQUE = 255.0;
	static final int CHANNEL_MASK = 0xFF;
	/** Where red and green sit in a 0xRRGGBB colour, in bits from the right. */
	static final int RED_SHIFT = 16;
	static final int GREEN_SHIFT = 8;
	/** Nanoseconds in one second, for turning System.nanoTime() into seconds. */
	static final double NANOS_PER_SECOND = 1e9;
	/** The seed for the particles' random numbers. Any number works; a fixed one keeps tests repeatable. */
	static final long PARTICLE_SEED = 11;
	/** No worldview chosen yet. */
	static final int NO_VIEW = -1;
	/** How far apart boatTurn()'s two spots are, in local units: 8 tiles. */
	static final int TURN_REACH = 1024;
	/** Particles fade in over this first part of their life, and start fading out at this point. */
	static final double FADE_IN = 0.08;
	static final double FADE_OUT_FROM = 0.66;
	/** A gradient from a solid centre (0) to a clear edge (1). */
	private static final float[] CENTRE_TO_EDGE = {0f, 1f};

	/** Spark: its streak is as long as the distance it covers in this many seconds, and its tip's radius in pixels. */
	static final double SPARK_TAIL_SECONDS = 0.03;
	static final double SPARK_HEAD_RADIUS = 1;
	/** A droplet: its round bottom's radius, and how far its pointed top reaches above the centre, in pixels. */
	static final double DROPLET_RADIUS = 1.8;
	static final double DROPLET_TIP = 3.2;
	/** Where a droplet's sides start curving in towards the tip, as a part of its radius above the centre. */
	static final double DROPLET_SHOULDER = 0.4;
	/** A glint or star: its smallest arm length and line width, in pixels. Its size is added at full twinkle. */
	static final double GLINT_MIN_ARM = 1;
	static final float GLINT_LINE = 1.2f;
	/** A mote's halo and core, as radii in pixels. */
	static final double MOTE_GLOW_RADIUS = 6;
	static final double MOTE_CORE_RADIUS = 1.2;
	/** Confetti: a little card this many times its size wide, and at most this many times its size tall (its height
	 * swings to nothing and back as it flips). */
	static final double CONFETTI_WIDTH = 1.0;
	static final double CONFETTI_HEIGHT = 1.1;
	/** Confetti flutters: how many times a second it seems to flip over as it falls. */
	static final double CONFETTI_FLIPS = 2.5;
	/** A heart grows from this part of its size as it rises, to full size, and sways this many pixels side to side. */
	static final double HEART_START = 0.6;
	static final double HEART_SWAY_PIXELS = 2;
	/** How many times a heart sways from side to side over its life. */
	static final double HEART_SWAYS = 1.5;
	/** The shine on a heart: how far left and up of centre (as parts of its size) and how big, in pixels. */
	static final double HEART_SHINE_LEFT = 0.45;
	static final double HEART_SHINE_UP = 0.45;
	static final double HEART_SHINE_PIXELS = 1.4;
	/**
	 * The heart's outline, as parts of its size: how far out its sides bulge, how high its shoulders sit, where the
	 * top of each bump is (across and up), and how deep the dip between the bumps is.
	 */
	static final double HEART_SIDE = 1.6;
	static final double HEART_SHOULDER = 0.2;
	static final double HEART_BUMP_X = 0.9;
	static final double HEART_BUMP_Y = 1.4;
	static final double HEART_DIP = 0.5;
	/** A crumb's radius, in pixels. */
	static final double CRUMB_RADIUS = 1.1;
	/**
	 * A glow: the part of its radius allowed off screen before it's skipped, its smallest radius in pixels, the part
	 * of its radius it starts at, where its gradient changes, and how solid its core and middle are.
	 */
	static final double GLOW_OFFSCREEN_PART = 0.25;
	static final double GLOW_MIN_RADIUS = 4;
	static final double GLOW_START = 0.6;
	private static final float[] GLOW_STOPS = {0f, 0.4f, 1f};
	static final double GLOW_CORE_ALPHA = 0.55;
	static final double GLOW_MIDDLE_ALPHA = 0.2;

	/** How long a pop lasts, in seconds. A sleepy pop lasts longer, since it drifts slowly. */
	static final double POP_SECONDS = 1.6;
	static final double SLEEPY_POP_SECONDS = 2.4;
	/** How far a pop rises over its life, in local units. A sleepy pop also sways side to side. */
	static final int POP_RISE = 45;
	static final double SLEEPY_SWAY_PIXELS = 6;
	/** A pop fades in over this first part of its life, and starts fading out at this point. */
	static final double POP_FADE_IN = 0.12;
	static final double POP_FADE_OUT_FROM = 0.6;
	/**
	 * A normal pop's bounce: over BOUNCE_PART it grows from BOUNCE_START by BOUNCE_GROW, then settles back by
	 * BOUNCE_SETTLE, starting at BOUNCE_SETTLE_FROM and taking BOUNCE_SETTLE_PART.
	 */
	static final double BOUNCE_PART = 0.18;
	static final double BOUNCE_START = 0.5;
	static final double BOUNCE_GROW = 0.7;
	static final double BOUNCE_SETTLE = 0.2;
	static final double BOUNCE_SETTLE_FROM = 0.1;
	static final double BOUNCE_SETTLE_PART = 0.08;
	/**
	 * A big pop (a 99, a new pet, a personal best) punches in at BIG_PUNCH times normal size and settles to
	 * BIG_SIZE over BIG_PUNCH_PART of its life.
	 */
	static final double BIG_PUNCH = 2.4;
	static final double BIG_SIZE = 1.5;
	static final double BIG_PUNCH_PART = 0.15;
	/** Pop text: how far its shadow sits from it, and where the text sits below the pop's point, in pixels. */
	static final int SHADOW_OFFSET = 1;
	static final int TEXT_BASELINE = 4;
	/** Halving a width centres it. */
	static final int HALVES = 2;
	/** At most this many pops at once, so a busy moment doesn't stack a tower of them. */
	static final int MAX_POPS = 5;
	/** Pops starting this close together (seconds) share the screen, so they take separate lanes. */
	static final double TOGETHER_SECONDS = 0.5;
	/** How far apart the lanes are, in pixels. */
	static final int LANE_PIXELS = 18;

	/**
	 * WHAT: How a pop moves.
	 * FUNCTION: NORMAL bounces in and rises; BIG punches in large (for the best moments); SLEEPY drifts up slowly and
	 * sways, for the "Zz" letters.
	 * WHY: A "99 Mining!" should feel bigger than a "Mining 72!", and sleep should feel slow and soft.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PopStyle
	{
		NORMAL, BIG, SLEEPY
	}

	/**
	 * WHAT: One pop: the words, their colour, where and when, and how it moves.
	 * FUNCTION: lane is the lane it rises in, counting up from 0, so pops that arrive together don't overlap.
	 * WHY: A level up and a drop can land on the same tick, so each pop remembers its own lane.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable; see each method.
	 */
	static final class Pop
	{
		final String text;
		final int rgb;
		final double x;
		final double y;
		final double z;
		final double start;
		final PopStyle style;
		// Its lane when several arrive together: 0 is the lowest.
		int lane;

		/**
		 * WHAT: Makes a pop.
		 * FUNCTION: It checks text and style, then stores everything.
		 * WHY: The plugin makes one for each reaction that has words.
		 * PRE: rgb is the text colour as 0xRRGGBB. (x, y) are local units; z is the starting height above the ground,
		 * just above your pet; start is in seconds.
		 * POST: The pop exists; it shows once addPop() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: NullPointerException if text or style is null.
		 */
		Pop(String text, int rgb, double x, double y, double z, double start, PopStyle style)
		{
			this.text = Checks.notNull(text, "text");
			this.style = Checks.notNull(style, "style");
			this.rgb = rgb;
			this.x = x;
			this.y = y;
			this.z = z;
			this.start = start;
		}

		/**
		 * WHAT: How long this pop shows, in seconds.
		 * FUNCTION: SLEEPY_POP_SECONDS for sleepy pops, POP_SECONDS for the rest.
		 * WHY: Sleep letters drift slowly, so they need longer on screen.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the time in seconds
		 * THROWS: Nothing.
		 */
		double seconds()
		{
			return style == PopStyle.SLEEPY ? SLEEPY_POP_SECONDS : POP_SECONDS;
		}
	}

	private final Client client;
	private final Particles particles = new Particles(PARTICLE_SEED);
	private final List<Pop> pops = new ArrayList<>();
	private int plane;
	private int view = NO_VIEW;
	private long lastNanos;
	/** The HD look. */
	private final HdShow show;
	/** Whether the HD look plays over you: a preview while no pet is out. */
	private boolean overYou;

	/**
	 * WHAT: Sets the overlay up to draw over the world.
	 * FUNCTION: OverlayPosition.DYNAMIC and OverlayLayer.ABOVE_SCENE draw it over the game world, and PRIORITY_LOW
	 * keeps it under RuneLite's more important overlays.
	 * WHY: The effects belong in the world, on top of the game but out of the way of other overlays.
	 * PRE: Made by RuneLite's injector when the plugin starts. The HD look gets its small pictures from the managers.
	 * POST: The overlay is ready; it draws once the plugin adds it to the overlay manager.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	@Inject
	PetOverlay(Client client, ItemManager itemManager, SpriteManager spriteManager)
	{
		this.client = client;
		show = new HdShow(this::projectSpot, client, new Pictures(item -> itemManager.getImage(item),
			sprite -> spriteManager.getSprite(sprite, 0)));
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	/**
	 * WHAT: The overlay's particle system.
	 * FUNCTION: Returns the one list every reaction adds its particles to.
	 * WHY: One list means one place that draws, and one cap on how many there are.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particle system
	 * THROWS: Nothing.
	 */
	Particles getParticles()
	{
		return particles;
	}

	/**
	 * WHAT: The HD look.
	 * FUNCTION: Returns the show.
	 * WHY: The plugin tidies it up when it's turned off, and tests look inside it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the show
	 * THROWS: Nothing.
	 */
	HdShow getShow()
	{
		return show;
	}

	/**
	 * WHAT: Plays a reaction in the HD look.
	 * FUNCTION: It puts the show on the anchor's spot, floor and worldview, measures the anchor if nothing else is
	 * showing, passes on your settings, and lets HdShow play it. A preview of Sleep shows a whole nap.
	 * WHY: The show is built round your pet, so it has to know where your pet is and how big it is first.
	 * PRE: Client thread. anchor is your pet, or you for a preview without one. size is the Effect size, 1 for 100%.
	 * POST: The reaction plays, or waits for its turn.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if anchor or moment is null; IllegalArgumentException if size isn't above 0.
	 */
	void play(Actor anchor, Moment moment, double size, boolean words, boolean preview)
	{
		Checks.notNull(anchor, "anchor");
		overYou = anchor == client.getLocalPlayer();
		if (!follow(anchor))
		{
			show.clear();
			setView(viewOf(anchor), floorOf(anchor));
			follow(anchor);
		}
		if (show.isQuiet())
		{
			show.measurePet(anchor.getLogicalHeight(), anchor.getModel());
		}
		show.setCamera(cameraAngle());
		show.setLook(size, words);
		if (preview && moment.reaction == Pets.Reaction.SLEEP)
		{
			show.nap();
			return;
		}
		show.play(moment);
	}

	/**
	 * WHAT: Moves the HD look to where its pet is now.
	 * FUNCTION: If the pet is still on the show's worldview and floor, the show gets its spot.
	 * WHY: The effects follow your pet while it walks. On another floor or boat they'd be in the wrong place.
	 * PRE: Client thread.
	 * POST: The show has moved, unless the pet went to another worldview or floor.
	 * RETURN: false if it did
	 * THROWS: Nothing.
	 */
	private boolean follow(Actor anchor)
	{
		LocalPoint at = anchor.getLocalLocation();
		if (at == null)
		{
			return true;
		}
		if (viewOf(anchor) != view || floorOf(anchor) != plane)
		{
			return false;
		}
		show.setView(view, plane);
		show.movePet(at.getX(), at.getY());
		return true;
	}

	/**
	 * WHAT: The id of the worldview someone is on.
	 * FUNCTION: Their own worldview's id, or the main world's if they have none.
	 * WHY: Boats have worldviews of their own.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the id
	 * THROWS: Nothing.
	 */
	private static int viewOf(Actor anchor)
	{
		WorldView here = anchor.getWorldView();
		return here == null ? WorldView.TOPLEVEL : here.getId();
	}

	/**
	 * WHAT: The floor someone is on.
	 * FUNCTION: Their worldview's plane, or the last known one if they have none.
	 * WHY: Effects are drawn at the height of that floor.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the floor, 0 to 3
	 * THROWS: Nothing.
	 */
	private int floorOf(Actor anchor)
	{
		WorldView here = anchor.getWorldView();
		return here == null ? plane : here.getPlane();
	}

	/**
	 * WHAT: Sets which worldview and floor effects are drawn on.
	 * FUNCTION: It stores both; project() uses them to place things on screen.
	 * WHY: On a boat your pet belongs to the boat's worldview, and on a different floor the projection must use that
	 * floor, or effects would appear in the wrong place.
	 * PRE: view is a worldview id; plane is the floor (0 to 3).
	 * POST: Drawing uses that view and floor from now on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setView(int view, int plane)
	{
		this.view = view;
		this.plane = plane;
	}

	/**
	 * WHAT: Shows a new pop.
	 * FUNCTION: If MAX_POPS are already showing, the oldest is dropped. freeLane() finds a lane that isn't busy, and
	 * the pop is added.
	 * WHY: Two reactions can land together, and pops drawn on top of each other can't be read.
	 * PRE: Client thread.
	 * POST: The pop is showing.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if pop is null.
	 */
	void addPop(Pop pop)
	{
		Checks.notNull(pop, "pop");
		if (pops.size() >= MAX_POPS)
		{
			pops.remove(0);
		}
		pop.lane = freeLane(pops, pop.start);
		pops.add(pop);
	}

	/**
	 * WHAT: The lowest free lane for a new pop.
	 * FUNCTION: It collects the lanes used by pops that started within TOGETHER_SECONDS of start, then counts up from 0
	 * to the first free lane.
	 * WHY: Pops that arrive together stack upward in neat lanes instead of overlapping. Kept static so it
	 * can be tested.
	 * PRE: pops are the pops showing now; start is the new pop's start time.
	 * POST: Nothing changes.
	 * RETURN: the lane number, 0 being the lowest
	 * THROWS: Nothing.
	 */
	static int freeLane(List<Pop> pops, double start)
	{
		Set<Integer> taken = new HashSet<>();
		for (Pop other : pops)
		{
			if (Math.abs(other.start - start) < TOGETHER_SECONDS)
			{
				taken.add(other.lane);
			}
		}
		int lane = 0;
		while (taken.contains(lane))
		{
			lane++;
		}
		return lane;
	}

	/**
	 * WHAT: Removes everything drawn.
	 * FUNCTION: It empties the particles, the pops and the HD look.
	 * WHY: Logging out, hopping worlds or a new map means none of it is in the right place any more.
	 * PRE: Client thread.
	 * POST: Nothing is drawn until new reactions play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		particles.clear();
		pops.clear();
		show.clear();
	}

	/**
	 * WHAT: Draws one frame of effects.
	 * FUNCTION: In order:
	 * 1. dt is the time since the last frame, from System.nanoTime(), and particles.update(dt) moves everything on.
	 * 2. moveShow() does the same for the HD look.
	 * 3. With nothing to draw, it returns straight away.
	 * 4. It draws every particle, then every pop that's still young enough, removing finished ones.
	 * 5. It draws the HD look: its lights, then its words.
	 * Each piece is drawn through guardedDraw(), so one that fails is skipped and the rest still show.
	 * WHY: RuneLite calls this every frame. Moving things by real time keeps the motion smooth at any frame rate.
	 * PRE: Client thread. g is the game's graphics.
	 * POST: Particles have moved and finished pops are gone.
	 * RETURN: null, because this overlay doesn't take up a box of its own
	 * THROWS: Nothing; anything unexpected is caught and logged by guardedDraw().
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		long nanos = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : (nanos - lastNanos) / NANOS_PER_SECOND;
		lastNanos = nanos;
		// Guarded like the drawing below, so a bad frame time costs one frame, never the overlay.
		guardedDraw(g, () -> particles.update(dt));
		moveShow(dt);
		boolean quiet = show.isQuiet();
		if (particles.getLive().isEmpty() && pops.isEmpty() && quiet)
		{
			return null;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		for (Particles.Particle p : particles.getLive())
		{
			guardedDraw(g, () -> drawParticle(g, p));
		}
		double now = nanos / NANOS_PER_SECOND;
		Iterator<Pop> it = pops.iterator();
		while (it.hasNext())
		{
			Pop pop = it.next();
			double age = (now - pop.start) / pop.seconds();
			if (age >= 1)
			{
				it.remove();
				continue;
			}
			guardedDraw(g, () -> drawPop(g, pop, age));
		}
		if (!quiet)
		{
			guardedDraw(g, () -> show.drawLight(g));
			guardedDraw(g, () -> show.drawWords(g, FontManager.getRunescapeBoldFont(), gameArea()));
		}
		return null;
	}

	/**
	 * WHAT: Moves the HD look on by one frame.
	 * FUNCTION: While something shows, it follows your pet (or you) and the camera, then moves the show on. If your
	 * pet went to another floor or boat, or anything fails, the show is cleared. A pet that was picked up leaves what
	 * was showing where it was, and nothing that was still waiting plays.
	 * WHY: The show has to stay round your pet, and one that fails mustn't fail again on every frame.
	 * PRE: Client thread. dt is the time since the last frame, in seconds.
	 * POST: The show is one frame further, or gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private void moveShow(double dt)
	{
		if (show.isQuiet())
		{
			return;
		}
		try
		{
			Actor anchor = overYou ? client.getLocalPlayer() : client.getFollower();
			if (anchor == null)
			{
				show.forgetWaiting();
			}
			else if (!follow(anchor))
			{
				show.clear();
				return;
			}
			show.setCamera(cameraAngle());
			show.update(dt);
		}
		catch (RuntimeException e)
		{
			LOG.debug("Stopped the HD look after an error", e);
			show.clear();
		}
	}

	/**
	 * WHAT: How far round the camera is, as seen from the ground your pet stands on.
	 * FUNCTION: The camera's turn, less the turn of the boat if your pet is on one.
	 * WHY: On a turned boat, "to the right on your screen" is another way along the deck.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the angle in radians
	 * THROWS: Nothing.
	 */
	double cameraAngle()
	{
		return client.getCameraYaw() * Perspective.UNIT14 - boatTurn();
	}

	/**
	 * WHAT: How far your pet's boat is turned.
	 * FUNCTION: It takes two spots on the deck, one TURN_REACH east of the other, and measures their direction out in
	 * the main world.
	 * WHY: The game gives a boat's spots, not its turn in radians.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the turn in radians, or 0 on land
	 * THROWS: Nothing.
	 */
	private double boatTurn()
	{
		if (view == WorldView.TOPLEVEL || view == NO_VIEW)
		{
			return 0;
		}
		WorldEntity boat = client.getTopLevelWorldView().worldEntities().byIndex(view);
		if (boat == null)
		{
			return 0;
		}
		return turnBetween(boat.transformToMainWorld(new LocalPoint(0, 0, view)),
			boat.transformToMainWorld(new LocalPoint(TURN_REACH, 0, view)));
	}

	/**
	 * WHAT: The direction from one spot to another.
	 * FUNCTION: Math.atan2() of the distance north and the distance east.
	 * WHY: boatTurn() needs it, and on its own it can be tested without a boat.
	 * PRE: Either may be null.
	 * POST: Nothing changes.
	 * RETURN: the angle in radians, or 0 if a spot is missing
	 * THROWS: Nothing.
	 */
	static double turnBetween(LocalPoint from, LocalPoint to)
	{
		return from == null || to == null ? 0 : Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
	}

	/**
	 * WHAT: The part of the window that shows the game world.
	 * FUNCTION: The viewport's place and size.
	 * WHY: Words are kept inside it, so none are cut off.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the area in pixels
	 * THROWS: Nothing.
	 */
	private Rectangle gameArea()
	{
		return new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(), client.getViewportWidth(),
			client.getViewportHeight());
	}

	/**
	 * WHAT: Draws one thing, and puts the drawing settings back afterwards even if it fails.
	 * FUNCTION: It saves g's transform, composite (transparency), paint and stroke, runs draw inside a try, and
	 * restores all four in finally. A RuntimeException is logged at debug level and that one thing is skipped.
	 * WHY: Drawing changes those settings as it goes; if one particle failed halfway, every later one would be drawn
	 * moved, tinted or see-through. This keeps one bad particle from spoiling the frame.
	 * PRE: Client thread, while rendering.
	 * POST: g's settings are as they were before.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void guardedDraw(Graphics2D g, Runnable draw)
	{
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		try
		{
			draw.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped drawing one effect after an error", e);
		}
		finally
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setPaint(paint);
			g.setStroke(stroke);
		}
	}

	/**
	 * WHAT: Turns a spot in the world into a spot on the screen.
	 * FUNCTION: Perspective.localToCanvas() turns a world spot and height into a spot on your screen.
	 * WHY: Everything the overlay draws lives in the world but is painted on the flat screen.
	 * PRE: Client thread. (x, y) are local units; z is the height above the ground.
	 * POST: Nothing changes.
	 * RETURN: the screen point, or null when it's off screen or behind the camera
	 * THROWS: Nothing.
	 */
	private Point project(double x, double y, double z)
	{
		LocalPoint lp = new LocalPoint((int) x, (int) y, view);
		return Perspective.localToCanvas(client, lp, plane, (int) z);
	}

	/**
	 * WHAT: Turns a spot in the world into a spot on your screen, for the HD look.
	 * FUNCTION: project(), as a Point2D. A spot that isn't a real number, or that the game can't place, gives null.
	 * WHY: The HD look measures its sizes by projecting many spots, and one bad spot mustn't stop the rest.
	 * PRE: Client thread. x, y and z are local units; z is the height above the ground.
	 * POST: Nothing changes.
	 * RETURN: the spot in pixels, or null if it isn't in view
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private Point2D projectSpot(double x, double y, double z)
	{
		if (!Double.isFinite(x + y + z))
		{
			return null;
		}
		try
		{
			Point at = project(x, y, z);
			return at == null ? null : new Point2D.Double(at.getX(), at.getY());
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not place a spot on screen", e);
			return null;
		}
	}

	/**
	 * WHAT: One of the named particle colours, faded.
	 * FUNCTION: It keeps the colour's red, green and blue, and sets its alpha to base.getAlpha() * fraction, so 1 is
	 * as solid as that particle gets and 0 is invisible.
	 * WHY: Every particle fades in and out; this keeps each colour named in one place.
	 * PRE: fraction is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the faded colour
	 * THROWS: Nothing.
	 */
	private static Color shade(Color base, double fraction)
	{
		return new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (base.getAlpha() * fraction));
	}

	/**
	 * WHAT: Makes a see-through colour from a hex colour and an alpha.
	 * FUNCTION: It splits 0xRRGGBB into red, green and blue with RED_SHIFT, GREEN_SHIFT and CHANNEL_MASK, and turns
	 * alpha (0 to 1) into 0 to OPAQUE.
	 * WHY: Glows, confetti and tinted droplets carry their own colour, and fade like everything else.
	 * PRE: alpha can be any number; it's clamped to 0..1 here.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color colour(int rgb, double alpha)
	{
		return new Color((rgb >> RED_SHIFT) & CHANNEL_MASK, (rgb >> GREEN_SHIFT) & CHANNEL_MASK, rgb & CHANNEL_MASK,
			(int) Math.round(OPAQUE * Motion.clamp(alpha)));
	}

	/**
	 * WHAT: A particle's colour: its tint if it has one, or the kind's own colour, faded.
	 * FUNCTION: When p.rgb is Particles.NO_TINT it returns shade(base, fraction). Otherwise it uses the tint, with the
	 * same most-solid opacity as base, through colour().
	 * WHY: Tears and sweat are the same droplet shape in different colours. This keeps one drawing for each shape.
	 * PRE: fraction is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color particleColour(Color base, Particles.Particle p, double fraction)
	{
		if (p.rgb == Particles.NO_TINT)
		{
			return shade(base, fraction);
		}
		return colour(p.rgb, base.getAlpha() / OPAQUE * fraction);
	}

	/**
	 * WHAT: A circle around (x, y) with radius r, as a shape to fill or outline.
	 * FUNCTION: An Ellipse2D whose box runs from r left and up of the centre to r right and down.
	 * WHY: Many particles are circles; this keeps each drawing line to its size alone.
	 * PRE: r is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the circle
	 * THROWS: Nothing.
	 */
	private static Ellipse2D circle(double x, double y, double r)
	{
		return new Ellipse2D.Double(x - r, y - r, r + r, r + r);
	}

	/**
	 * WHAT: A soft round light: solid colour at the centre fading to clear at radius r.
	 * FUNCTION: Fills circle(x, y, r) with a RadialGradientPaint from centre to clear over CENTRE_TO_EDGE.
	 * WHY: Motes are soft lights; this keeps their look in one place.
	 * PRE: Client thread, while rendering. r is more than 0.
	 * POST: The light is drawn; g's paint is left changed (guardedDraw() puts it back).
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void softLight(Graphics2D g, double x, double y, double r, Color centre)
	{
		Color clear = new Color(centre.getRed(), centre.getGreen(), centre.getBlue(), 0);
		g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, CENTRE_TO_EDGE,
			new Color[]{centre, clear}));
		g.fill(circle(x, y, r));
	}

	/**
	 * WHAT: How much a particle has swelled: 0 at birth, 1 halfway, 0 again at the end.
	 * FUNCTION: The first half of a sine wave over its life.
	 * WHY: Motes, glints and glows breathe in and out once as they live.
	 * PRE: life is 0..1.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	static double swell(double life)
	{
		return Math.sin(Motion.clamp(life) * Math.PI);
	}

	/**
	 * WHAT: A heart shape centred on (x, y), r pixels across from the middle to each side.
	 * FUNCTION: Two round bumps on top and a point at the bottom, drawn as curves in a Path2D:
	 * 1. start at the bottom point;
	 * 2. curve up the left side and over the left bump to the dip in the middle;
	 * 3. mirror that over the right bump and back down to the point.
	 * WHY: Hearts are the warmest thing a pet can show, and a drawn shape stays sharp at any size.
	 * PRE: r is more than 0.
	 * POST: Nothing changes.
	 * RETURN: the heart shape
	 * THROWS: Nothing.
	 */
	static Path2D heart(double x, double y, double r)
	{
		Path2D path = new Path2D.Double();
		path.moveTo(x, y + r);
		path.curveTo(x - r * HEART_SIDE, y - r * HEART_SHOULDER, x - r * HEART_BUMP_X, y - r * HEART_BUMP_Y,
			x, y - r * HEART_DIP);
		path.curveTo(x + r * HEART_BUMP_X, y - r * HEART_BUMP_Y, x + r * HEART_SIDE, y - r * HEART_SHOULDER,
			x, y + r);
		path.closePath();
		return path;
	}

	/**
	 * WHAT: Draws one particle in the style of its kind.
	 * FUNCTION: It projects the particle to the screen and works out alpha, which fades in over FADE_IN and fades out
	 * from FADE_OUT_FROM. Then each kind draws its own shape:
	 * - SPARK: a short streak with a bright tip;
	 * - DROPLET: a teardrop, tinted blue for tears or pale for sweat;
	 * - GLINT and STAR: a four-point twinkle;
	 * - MOTE: a soft breathing light;
	 * - CONFETTI: a small card in its own colour that seems to flip as it falls;
	 * - HEART: a heart that grows a little and sways as it rises;
	 * - CRUMB: a tiny brown dot;
	 * - GLOW: a soft flash in its own colour.
	 * Every size is a named constant above.
	 * WHY: Each kind has its own look, so a burst of confetti looks nothing like a tear.
	 * PRE: Client thread, while rendering.
	 * POST: The particle is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing; guardedDraw() catches anything that goes wrong.
	 */
	private void drawParticle(Graphics2D g, Particles.Particle p)
	{
		Point at = project(p.x, p.y, p.z);
		if (at == null)
		{
			return;
		}
		double life = p.progress();
		float alpha = (float) (Math.min(1, life / FADE_IN)
			* (life > FADE_OUT_FROM ? 1 - (life - FADE_OUT_FROM) / (1 - FADE_OUT_FROM) : 1));
		int x = at.getX();
		int y = at.getY();
		switch (p.kind)
		{
			case SPARK:
			{
				Point tail = project(p.x - p.vx * SPARK_TAIL_SECONDS, p.y - p.vy * SPARK_TAIL_SECONDS,
					p.z - p.vz * SPARK_TAIL_SECONDS);
				g.setStroke(new BasicStroke(p.size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(particleColour(SPARK_TRAIL_COLOUR, p, alpha));
				if (tail != null)
				{
					g.draw(new Line2D.Double(tail.getX(), tail.getY(), x, y));
				}
				g.setColor(shade(SPARK_HEAD_COLOUR, alpha));
				g.fill(circle(x, y, SPARK_HEAD_RADIUS));
				break;
			}
			case DROPLET:
			{
				// A round bottom with a pointed top, like a classic cartoon tear.
				Path2D drop = new Path2D.Double();
				drop.moveTo(x, y - DROPLET_TIP);
				drop.quadTo(x + DROPLET_RADIUS, y - DROPLET_RADIUS * DROPLET_SHOULDER, x + DROPLET_RADIUS, y);
				drop.quadTo(x + DROPLET_RADIUS, y + DROPLET_RADIUS, x, y + DROPLET_RADIUS);
				drop.quadTo(x - DROPLET_RADIUS, y + DROPLET_RADIUS, x - DROPLET_RADIUS, y);
				drop.quadTo(x - DROPLET_RADIUS, y - DROPLET_RADIUS * DROPLET_SHOULDER, x, y - DROPLET_TIP);
				g.setColor(particleColour(DROPLET_COLOUR, p, alpha));
				g.fill(drop);
				break;
			}
			case GLINT:
			case STAR:
			{
				// A four-point twinkle that grows and shrinks.
				double arm = GLINT_MIN_ARM + p.size * swell(life);
				g.setStroke(new BasicStroke(GLINT_LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(particleColour(GLINT_COLOUR, p, alpha));
				g.draw(new Line2D.Double(x - arm, y, x + arm, y));
				g.draw(new Line2D.Double(x, y - arm, x, y + arm));
				break;
			}
			case MOTE:
			{
				// A soft halo with a bright core, breathing as it rises.
				double glow = swell(life);
				softLight(g, x, y, MOTE_GLOW_RADIUS, particleColour(MOTE_GLOW_COLOUR, p, glow));
				g.setColor(shade(MOTE_CORE_COLOUR, glow));
				g.fill(circle(x, y, MOTE_CORE_RADIUS));
				break;
			}
			case CONFETTI:
			{
				// The card's height swings through zero and back, so it looks like it's flipping over as it falls.
				double flip = Math.abs(Math.cos(p.age * CONFETTI_FLIPS * Math.PI));
				double w = p.size * CONFETTI_WIDTH;
				double h = Math.max(1, p.size * CONFETTI_HEIGHT * flip);
				g.rotate(p.spin * p.age, x, y);
				g.setColor(colour(p.rgb, alpha));
				g.fill(new Rectangle2D.Double(x - w / HALVES, y - h / HALVES, w, h));
				break;
			}
			case HEART:
			{
				double r = p.size * (HEART_START + (1 - HEART_START) * Motion.easeOut(life));
				double sway = HEART_SWAY_PIXELS * Math.sin(life * HEART_SWAYS * Particles.FULL_CIRCLE);
				g.setColor(particleColour(HEART_COLOUR, p, alpha));
				g.fill(heart(x + sway, y, r));
				g.setColor(shade(HEART_SHINE_COLOUR, alpha));
				g.fill(circle(x + sway - r * HEART_SHINE_LEFT, y - r * HEART_SHINE_UP, HEART_SHINE_PIXELS));
				break;
			}
			case CRUMB:
				g.setColor(particleColour(CRUMB_COLOUR, p, alpha));
				g.fill(circle(x, y, CRUMB_RADIUS));
				break;
			case GLOW:
			{
				// A flash of light: swells and fades.
				double k = swell(life);
				Point edge = project(p.x + p.size, p.y, p.z);
				double r = edge == null ? p.size * GLOW_OFFSCREEN_PART
					: Math.max(GLOW_MIN_RADIUS, Math.hypot(edge.getX() - x, edge.getY() - y))
						* (GLOW_START + (1 - GLOW_START) * k);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, GLOW_STOPS,
					new Color[]{colour(p.rgb, GLOW_CORE_ALPHA * k), colour(p.rgb, GLOW_MIDDLE_ALPHA * k),
						colour(p.rgb, 0)}));
				g.fill(circle(x, y, r));
				break;
			}
			default:
				// A kind with no drawing yet: draw nothing rather than guess.
				break;
		}
	}

	/**
	 * WHAT: How big a pop is drawn, part way through its life.
	 * FUNCTION: A BIG pop punches in at BIG_PUNCH and settles to BIG_SIZE over BIG_PUNCH_PART. The others bounce in
	 * from BOUNCE_START, overshoot a little and settle to 1 by BOUNCE_PART.
	 * WHY: The punch is what makes a "99!" feel like a big deal.
	 * PRE: age is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the scale, 1 being normal
	 * THROWS: NullPointerException if style is null.
	 */
	static double popScale(PopStyle style, double age)
	{
		if (Checks.notNull(style, "style") == PopStyle.BIG)
		{
			return age < BIG_PUNCH_PART
				? BIG_PUNCH + (BIG_SIZE - BIG_PUNCH) * Motion.smooth(age / BIG_PUNCH_PART)
				: BIG_SIZE;
		}
		if (age >= BOUNCE_PART)
		{
			return 1;
		}
		return BOUNCE_START + BOUNCE_GROW * Motion.smooth(age / BOUNCE_PART)
			- BOUNCE_SETTLE * Motion.smooth((age - BOUNCE_SETTLE_FROM) / BOUNCE_SETTLE_PART);
	}

	/**
	 * WHAT: How see-through a pop is, part way through its life.
	 * FUNCTION: It fades in over POP_FADE_IN, holds, then fades out smoothly from POP_FADE_OUT_FROM, clamped to 0..1.
	 * WHY: Pops appear and leave gently instead of blinking in and out.
	 * PRE: age is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the alpha, 0 to 1
	 * THROWS: Nothing.
	 */
	static float popAlpha(double age)
	{
		double a = age < POP_FADE_IN ? age / POP_FADE_IN
			: 1 - Motion.smooth((age - POP_FADE_OUT_FROM) / (1 - POP_FADE_OUT_FROM));
		return (float) Motion.clamp(a);
	}

	/**
	 * WHAT: Draws one pop, rising and fading.
	 * FUNCTION: In order:
	 * 1. It rises POP_RISE over its life, eased with Motion.smooth(), from just above your pet.
	 * 2. A SLEEPY pop also sways side to side; the others don't.
	 * 3. popScale() sizes it and popAlpha() fades it.
	 * 4. The words are drawn centred, in the pop's colour with a black shadow, in its own lane.
	 * WHY: Pops say what your pet feels at a glance, like "Mining 72!", "Wow!" or "Zz".
	 * PRE: Client thread, while rendering. age is 0..1 through the pop's life.
	 * POST: The pop is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing; guardedDraw() catches anything that goes wrong.
	 */
	private void drawPop(Graphics2D g, Pop pop, double age)
	{
		Point at = project(pop.x, pop.y, pop.z + Motion.smooth(age) * POP_RISE);
		if (at == null)
		{
			return;
		}
		double sway = pop.style == PopStyle.SLEEPY ? SLEEPY_SWAY_PIXELS * Math.sin(age * Particles.FULL_CIRCLE) : 0;
		double scale = popScale(pop.style, age);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, popAlpha(age)));
		g.translate(at.getX() + sway, at.getY() - pop.lane * LANE_PIXELS);
		g.scale(scale, scale);
		g.setFont(FontManager.getRunescapeBoldFont());
		int textX = -g.getFontMetrics().stringWidth(pop.text) / HALVES;
		g.setColor(Color.BLACK);
		g.drawString(pop.text, textX + SHADOW_OFFSET, TEXT_BASELINE + SHADOW_OFFSET);
		g.setColor(colour(pop.rgb, 1));
		g.drawString(pop.text, textX, TEXT_BASELINE);
	}
}
