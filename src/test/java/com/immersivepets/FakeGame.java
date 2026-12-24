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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Actor;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.Skill;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * WHAT: A pretend game for tests: just enough of RuneLite's Client to show game models and a pet.
 * FUNCTION: getClient() is a stand-in made with java.lang.reflect.Proxy. It answers a few calls and throws for any
 * other, so a test notices if the code starts asking the game for something new. Every model is a box.
 * WHY: The HD look can then be tested frame by frame without the game running.
 * PRE: One thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: UnsupportedOperationException from any call it doesn't know.
 */
public final class FakeGame
{
	/** The ground's height everywhere, as the game has it: up is negative. */
	public static final int GROUND_HEIGHT = -40;
	/** How many tiles the pretend map is across. */
	private static final int MAP_TILES = 104;
	/** The corners of each face of a box. Corner n is east if n has a 1, north if it has a 2 and high if it has a 4. */
	private static final int[][] BOX_FACES =
	{
		{
			0, 1, 3
		},
		{
			0, 3, 2
		},
		{
			4, 7, 5
		},
		{
			4, 6, 7
		},
		{
			0, 5, 1
		},
		{
			0, 4, 5
		},
		{
			2, 3, 7
		},
		{
			2, 7, 6
		},
		{
			0, 2, 6
		},
		{
			0, 6, 4
		},
		{
			1, 5, 7
		},
		{
			1, 7, 3
		}
	};
	/** How many corners a box has. */
	private static final int BOX_CORNERS = 8;
	/** How many floors it has. */
	private static final int MAP_FLOORS = 4;

	/** How tall you and your pet are, in local units. */
	private static final int ACTOR_HEIGHT = 90;
	/** How many moments every animation has, and how many client ticks each lasts. */
	private static final int ANIMATION_MOMENTS = 40;
	private static final int MOMENT_TICKS = 4;
	/** Where the camera is: south of the map's middle and high up. */
	private static final int CAMERA_BACK = 5000;
	private static final int CAMERA_HIGH = -1500;
	/** How far the camera is zoomed in, in the game's own units. */
	private static final int CAMERA_ZOOM = 512;
	/** How wide and tall the part of the window with the game in it is, in pixels. */
	private static final int WINDOW_WIDE = 765;
	private static final int WINDOW_TALL = 503;
	/** The size of every box that's made when everything exists. */
	private static final double PLAIN_SIZE = 90;

	/** The stand-in client. */
	private final Client client = fake(Client.class, (proxy, method, args) -> answer(method.getName(), args));
	/** The objects shown in the world now. */
	private final Set<Object> shown = Collections.newSetFromMap(new IdentityHashMap<>());
	/** The worldviews that exist, by id. */
	private final Map<Integer, WorldView> views = new HashMap<>();
	/** The items that exist, by id. */
	private final Map<Integer, ItemComposition> items = new HashMap<>();
	/** The game's own models, by id: their face colours. */
	private final Map<Integer, short[]> models = new HashMap<>();
	/** How wide, deep and tall each model is, by id. */
	private final Map<Integer, float[]> sizes = new HashMap<>();
	/** Whether every model, item and animation exists, whatever its number. */
	private boolean everything;
	/** The boats that exist, by the id of their worldview. */
	private final Map<Integer, WorldEntity> boats = new HashMap<>();
	/** The skills that aren't level 1. */
	private final Map<Skill, Integer> skills = new EnumMap<>(Skill.class);
	/** You, or null before standAt(). */
	private Player you;
	/** Your pet, or null before petAt(). */
	private NPC pet;
	/** The camera's turn, in the game's own units. */
	private int cameraYaw;
	/** The floor you're on. */
	private int floor;

	/**
	 * WHAT: Makes a pretend game with only the main world in it.
	 * FUNCTION: Adds the top-level worldview.
	 * WHY: Every test starts from the same empty world.
	 * PRE: None.
	 * POST: There are no items or objects, and nobody is there.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	public FakeGame()
	{
		addView(WorldView.TOPLEVEL);
	}

	/**
	 * WHAT: The stand-in client to hand to the tested classes.
	 * FUNCTION: Returns the field.
	 * WHY: The tested classes take a Client.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the client
	 * THROWS: Nothing.
	 */
	public Client getClient()
	{
		return client;
	}

	/**
	 * WHAT: Adds a worldview, such as a boat.
	 * FUNCTION: Stores a flat one at GROUND_HEIGHT under its id.
	 * WHY: Your pet can be on a boat.
	 * PRE: None.
	 * POST: The view exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addView(int id)
	{
		int[][][] heights = new int[MAP_FLOORS][MAP_TILES + 1][MAP_TILES + 1];
		for (int[][] level : heights)
		{
			for (int[] row : level)
			{
				Arrays.fill(row, GROUND_HEIGHT);
			}
		}
		byte[][][] settings = new byte[MAP_FLOORS][MAP_TILES][MAP_TILES];
		views.put(id, fake(WorldView.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getId":
					return id;
				case "getSizeX":
				case "getSizeY":
					return MAP_TILES;
				case "getTileHeights":
					return heights;
				case "getTileSettings":
					return settings;
				case "getPlane":
					return floor;
				case "worldEntities":
					return boatSet();
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/** Makes every model, item and animation exist. Each model is a box. */
	public void knowEverything()
	{
		everything = true;
	}

	/** Puts you on a spot and a floor of the main world. */
	public void standAt(int x, int y, int newFloor)
	{
		floor = newFloor;
		you = someone(Player.class, x, y, WorldView.TOPLEVEL);
	}

	/** Puts your pet on a spot of the main world. */
	public void petAt(int x, int y)
	{
		pet = someone(NPC.class, x, y, WorldView.TOPLEVEL);
	}

	/** Puts your pet on a spot of a boat's deck. */
	public void petAboard(int boat, int x, int y)
	{
		pet = someone(NPC.class, x, y, boat);
	}

	/** Adds a boat that's turned this far, in radians. Its deck is a worldview with the same number. */
	public void addBoat(int id, double turn)
	{
		addView(id);
		boats.put(id, fake(WorldEntity.class, (proxy, method, args) ->
		{
			if ("transformToMainWorld".equals(method.getName()))
			{
				LocalPoint deck = (LocalPoint) args[0];
				double east = deck.getX() * Math.cos(turn) - deck.getY() * Math.sin(turn);
				double north = deck.getX() * Math.sin(turn) + deck.getY() * Math.cos(turn);
				return new LocalPoint((int) Math.round(east), (int) Math.round(north), WorldView.TOPLEVEL);
			}
			throw unknown(method.getName());
		}));
	}

	/** The boats, as the game lists them. */
	private Object boatSet()
	{
		return fake(IndexedObjectSet.class, (proxy, method, args) ->
		{
			if ("byIndex".equals(method.getName()))
			{
				return boats.get((Integer) args[0]);
			}
			throw unknown(method.getName());
		});
	}

	/** Sets one of your real levels. */
	public void skillAt(Skill skill, int level)
	{
		skills.put(skill, level);
	}

	/** Picks your pet up. */
	public void pickUpPet()
	{
		pet = null;
	}

	/** Turns the camera. */
	public void turnCamera(int yaw)
	{
		cameraYaw = yaw;
	}

	/** You or your pet, standing on a spot of one of the worldviews. */
	private <T extends Actor> T someone(Class<T> type, int x, int y, int view)
	{
		LocalPoint spot = new LocalPoint(x, y, view);
		return fake(type, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getLocalLocation":
					return spot;
				case "getWorldView":
					return views.get(view);
				case "getLogicalHeight":
					return ACTOR_HEIGHT;
				case "getModel":
					return null;
				case "getName":
					return "Someone";
				case "isDead":
					return false;
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: Adds one of the game's own models.
	 * FUNCTION: Stores its face colours; the array itself is kept, so a test can check it's never changed.
	 * WHY: Items point at models by id.
	 * PRE: None.
	 * POST: The model can be loaded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addModel(int id, short[] faces)
	{
		models.put(id, faces);
	}

	/**
	 * WHAT: Adds an item of a given size, with a model of its own.
	 * FUNCTION: Makes a box of that size, its foot on the ground, whose six sides (two faces each) wear
	 * the given colour.
	 * WHY: Things float higher or lower by how big they are.
	 * PRE: Sizes are above 0.
	 * POST: The item exists; its model has the item's own id.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addBox(int id, double wide, double deep, double tall, int colour)
	{
		short[] faces = new short[BOX_FACES.length];
		Arrays.fill(faces, (short) colour);
		float[] size =
		{
			(float) wide, (float) deep, (float) tall
		};
		sizes.put(id, size);
		addModel(id, faces);
		addItem(id, id, null, null);
	}

	/**
	 * WHAT: Adds an item that wears a model with its colours swapped.
	 * FUNCTION: Stores a stand-in that answers with these values.
	 * WHY: Bronze and rune versions of an item share one model.
	 * PRE: from and to may be null for no swaps.
	 * POST: The item exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addItem(int id, int model, short[] from, short[] to)
	{
		items.put(id, fake(ItemComposition.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getName":
					return "Item " + id;
				case "getInventoryModel":
					return model;
				case "getColorToReplace":
					return from;
				case "getColorToReplaceWith":
					return to;
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/**
	 * WHAT: How many objects are shown in the world now.
	 * FUNCTION: The shown set's size.
	 * WHY: Proves nothing is left behind.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int shownCount()
	{
		return shown.size();
	}

	/** Asks every object that's shown for its model, as the game does on each frame. */
	public void drawObjects()
	{
		for (Object object : shown)
		{
			((RuneLiteObjectController) object).getModel();
		}
	}

	/**
	 * WHAT: Makes a stand-in for one of the game's interfaces.
	 * FUNCTION: A Proxy that answers toString(), equals() and hashCode() plainly and hands the rest to handler.
	 * WHY: The game's interfaces have hundreds of methods; tests need a few.
	 * PRE: type is an interface.
	 * POST: Nothing changes.
	 * RETURN: the stand-in
	 * THROWS: Nothing.
	 */
	public static <T> T fake(Class<T> type, InvocationHandler handler)
	{
		Class<?>[] types = new Class<?>[1];
		types[0] = type;
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), types, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "equals":
					return proxy == args[0];
				case "hashCode":
					return System.identityHashCode(proxy);
				default:
					return handler.invoke(proxy, method, args);
			}
		}));
	}

	/**
	 * WHAT: Answers one call to the client.
	 * FUNCTION: A switch on the method's name.
	 * WHY: Everything the tested classes may ask of the game is listed here.
	 * PRE: None.
	 * POST: Objects may be shown or hidden.
	 * RETURN: the answer
	 * THROWS: UnsupportedOperationException for a call it doesn't know.
	 */
	private Object answer(String call, Object[] args)
	{
		switch (call)
		{
			case "toString":
				return "the fake game";
			case "registerRuneLiteObject":
				shown.add(args[0]);
				return null;
			case "removeRuneLiteObject":
				shown.remove(args[0]);
				return null;
			case "isRuneLiteObjectRegistered":
				return shown.contains(args[0]);
			case "getWorldView":
				return views.get((Integer) args[0]);
			case "getTopLevelWorldView":
				return views.get(WorldView.TOPLEVEL);
			case "getRealSkillLevel":
				return skills.getOrDefault((Skill) args[0], 1);
			case "getItemDefinition":
				addMissing((Integer) args[0]);
				return items.get((Integer) args[0]);
			case "loadAnimation":
				return everything ? animation() : null;
			case "applyTransformations":
				return args[0];
			case "loadModelData":
				addMissing((Integer) args[0]);
				return load((Integer) args[0]);
			case "getLocalPlayer":
				return you;
			case "getFollower":
				return pet;
			case "getCameraYaw":
				return cameraYaw;
			case "getViewportXOffset":
			case "getViewportYOffset":
				return 0;
			case "getViewportWidth":
				return WINDOW_WIDE;
			case "getViewportHeight":
				return WINDOW_TALL;
			case "isGpu":
				return false;
			case "getScale":
				return CAMERA_ZOOM;
			case "getCameraPitch":
			case "getCameraX":
				return 0;
			case "getCameraY":
				return CAMERA_BACK;
			case "getCameraZ":
				return CAMERA_HIGH;
			default:
				throw unknown(call);
		}
	}

	/** Makes a box for a number that has none yet, when everything exists. */
	private void addMissing(int id)
	{
		if (everything && !models.containsKey(id))
		{
			addBox(id, PLAIN_SIZE, PLAIN_SIZE / 2, PLAIN_SIZE * 2, id);
		}
	}

	/** An animation of ANIMATION_MOMENTS moments. */
	private static Animation animation()
	{
		int[] lengths = new int[ANIMATION_MOMENTS];
		Arrays.fill(lengths, MOMENT_TICKS);
		return fake(Animation.class, (proxy, method, args) ->
		{
			if ("getFrameLengths".equals(method.getName()))
			{
				return lengths;
			}
			throw unknown(method.getName());
		});
	}

	/**
	 * WHAT: Loads one of the game's own models.
	 * FUNCTION: Wraps its face colours, not cloned, or null if there's no such model.
	 * WHY: The plugin must clone before it changes anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the model's data, or null
	 * THROWS: Nothing.
	 */
	private ModelData load(int id)
	{
		short[] faces = models.get(id);
		return faces == null ? null : data(faces, sizes.get(id), false, false);
	}

	/**
	 * WHAT: One model's data, which can be cloned, recoloured, resized and lit.
	 * FUNCTION: A stand-in over the face colours. It refuses to recolour or resize anything that wasn't cloned first.
	 * WHY: Changing the game's own copy would recolour every such item in the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the data
	 * THROWS: IllegalStateException, from its own methods, if something not cloned is changed.
	 */
	private static ModelData data(short[] faces, float[] size, boolean ownColours, boolean ownShape)
	{
		byte[] through = new byte[faces.length];
		float[][] at =
		{
			corners(size[0], 1, true), corners(-size[2], 2 * 2, false), corners(size[1], 2, true)
		};
		return fake(ModelData.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getFaceColors":
					return faces;
				case "shallowCopy":
					return data(faces, size, false, false);
				case "cloneVertices":
					return data(faces, size, ownColours, true);
				case "cloneColors":
					return data(faces.clone(), size, true, ownShape);
				case "recolor":
					needClone(ownColours);
					for (int i = 0; i < faces.length; i++)
					{
						faces[i] = faces[i] == (Short) args[0] ? (Short) args[1] : faces[i];
					}
					return proxy;
				case "cloneTransparencies":
					return proxy;
				case "getFaceTransparencies":
					return through;
				case "getVerticesCount":
					return BOX_CORNERS;
				case "getFaceCount":
					return faces.length;
				case "getVerticesX":
					return at[0];
				case "getVerticesY":
					return at[1];
				case "getVerticesZ":
					return at[2];
				case "getFaceIndices1":
					return cornersOf(0);
				case "getFaceIndices2":
					return cornersOf(1);
				case "getFaceIndices3":
					return cornersOf(2);
				case "light":
					return model(at, through);
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: Where a box's corners are in one direction.
	 * FUNCTION: A corner with the bit is on the far side, the others on the near side.
	 * WHY: A model lists its corners one direction at a time.
	 * PRE: bit is 1, 2 or 4.
	 * POST: Nothing changes.
	 * RETURN: one number per corner
	 * THROWS: Nothing.
	 */
	private static float[] corners(float size, int bit, boolean middled)
	{
		float[] at = new float[BOX_CORNERS];
		for (int i = 0; i < at.length; i++)
		{
			at[i] = ((i & bit) != 0 ? size : 0) - (middled ? size / 2 : 0);
		}
		return at;
	}

	/**
	 * WHAT: One corner of every face.
	 * FUNCTION: Reads that column of BOX_FACES.
	 * WHY: A model lists its faces one corner at a time.
	 * PRE: nth is 0, 1 or 2.
	 * POST: Nothing changes.
	 * RETURN: one corner per face
	 * THROWS: Nothing.
	 */
	private static int[] cornersOf(int nth)
	{
		int[] found = new int[BOX_FACES.length];
		for (int i = 0; i < found.length; i++)
		{
			found[i] = BOX_FACES[i][nth];
		}
		return found;
	}

	/**
	 * WHAT: Refuses a change to something that wasn't cloned.
	 * FUNCTION: Throws unless cloned is true.
	 * WHY: See data().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException if cloned is false.
	 */
	private static void needClone(boolean cloned)
	{
		if (!cloned)
		{
			throw new IllegalStateException("this would change the game's own model");
		}
	}

	/** A finished model, which can be moved and resized as often as the game asks. */
	private static Model model(float[][] at, byte[] through)
	{
		return fake(Model.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getFaceTransparencies":
					return through;
				case "getFaceCount":
					return through.length;
				case "getVerticesCount":
					return BOX_CORNERS;
				case "getVerticesX":
					return at[0];
				case "getVerticesY":
					return at[1];
				case "getVerticesZ":
					return at[2];
				case "translate":
				case "scale":
					return proxy;
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: The error for a call the pretend game doesn't know.
	 * FUNCTION: Names the call.
	 * WHY: The message says what to add.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the error, for the caller to throw
	 * THROWS: Nothing.
	 */
	private static UnsupportedOperationException unknown(String call)
	{
		return new UnsupportedOperationException("the fake game doesn't answer " + call + "()");
	}
}
