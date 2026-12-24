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
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes the game's own models ready to show: its effects, items and party balloons. Each is loaded once and kept. */
final class GamePieces
{
	private static final Logger LOG = LoggerFactory.getLogger(GamePieces.class);
	/** Says that a model keeps its own colours. */
	static final int OWN_COLOURS = -1;
	/** The game's bunch of a red, a yellow and a blue balloon. */
	static final int BALLOON_MODEL = 2227;

	/** One balloon of the bunch: its colour for the paper that falls out, and its colours in the model. */
	enum Balloon
	{
		/** The yellow one. */
		YELLOW(0xF4DC2C, 7841, 11200),
		/** The red one. */
		RED(0xF0463C, 949),
		/** The blue one. */
		BLUE(0x3C78FF, -27712);

		/** The colour of its paper. */
		final int rgb;
		/** The numbers of its colours in the model. */
		private final int[] faces;

		/** Holds one balloon's colours. */
		Balloon(int rgb, int... faces)
		{
			this.rgb = rgb;
			this.faces = faces;
		}

		/** Whether a face of the bunch belongs to this balloon. */
		boolean has(int face)
		{
			for (int mine : faces)
			{
				if (mine == face)
				{
					return true;
				}
			}
			return false;
		}
	}

	private final Client client;
	/** The models loaded so far, by number, just as the game has them. */
	private final Map<Integer, ModelData> loaded = new HashMap<>();

	/** Sets up the store, with nothing loaded. */
	GamePieces(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/** One of the game's effects, in our colour or its own. Null while the game hasn't loaded it. */
	GamePiece effect(GameEffect effect, int rgb)
	{
		ModelData data = copy(effect.model);
		Animation moves = client.loadAnimation(effect.animation);
		if (data == null || moves == null)
		{
			return null;
		}
		if (rgb != OWN_COLOURS)
		{
			GameColours.tone(data.getFaceColors(), rgb);
		}
		GamePiece piece = new GamePiece(client, data.light(), moves, (int) Math.round(effect.middleX / effect.resize),
			(int) Math.round(-effect.middleZ() / effect.resize), (int) Math.round(effect.middleY / effect.resize));
		piece.madeAt(effect.resize);
		return piece;
	}

	/** An item, tilted this far up from lying flat; a tilt below 0 turns it to its other side. Null if there's none. */
	GamePiece item(int itemId, double tilt)
	{
		ItemComposition item = client.getItemDefinition(itemId);
		ModelData data = item == null ? null : copy(item.getInventoryModel());
		if (data == null)
		{
			return null;
		}
		short[] from = item.getColorToReplace();
		short[] to = item.getColorToReplaceWith();
		for (int i = 0; from != null && to != null && i < Math.min(from.length, to.length); i++)
		{
			data.recolor(from[i], to[i]);
		}
		tilt(data, tilt);
		return new GamePiece(client, data.light(), null, middle(data, null));
	}

	/** One party balloon on its own. Null while the game hasn't loaded it. */
	GamePiece balloon(Balloon balloon)
	{
		ModelData data = copy(BALLOON_MODEL);
		if (data == null)
		{
			return null;
		}
		short[] faces = data.getFaceColors();
		byte[] through = data.getFaceTransparencies();
		for (int i = 0; i < faces.length; i++)
		{
			if (!balloon.has(faces[i]))
			{
				through[i] = GamePiece.NOT_THERE;
			}
		}
		Model model = data.light();
		return new GamePiece(client, model, null, middle(data, balloon));
	}

	/** Forgets every model. */
	void clear()
	{
		loaded.clear();
	}

	/** A copy of a model that can be changed freely, or null if the game doesn't have it. */
	private ModelData copy(int modelId)
	{
		if (modelId < 0)
		{
			return null;
		}
		ModelData data = loaded.get(modelId);
		if (data == null)
		{
			data = client.loadModelData(modelId);
			if (data == null)
			{
				LOG.debug("Model {} isn't loaded yet", modelId);
				return null;
			}
			loaded.put(modelId, data);
		}
		return data.shallowCopy().cloneVertices().cloneColors().cloneTransparencies(true);
	}

	/** Tips a model up towards whoever looks at it. */
	private static void tilt(ModelData data, double tilt)
	{
		if (tilt == 0)
		{
			return;
		}
		double cos = Math.cos(tilt);
		double sin = Math.sin(Math.abs(tilt));
		int side = tilt < 0 ? -1 : 1;
		float[] x = data.getVerticesX();
		float[] y = data.getVerticesY();
		float[] z = data.getVerticesZ();
		for (int i = 0; i < data.getVerticesCount(); i++)
		{
			double down = y[i];
			double deep = z[i] * side;
			x[i] *= side;
			y[i] = (float) (down * cos - deep * sin);
			z[i] = (float) (deep * cos + down * sin);
		}
	}

	/** The middle of a model, or of one balloon in it: across, down and deep. */
	private static int[] middle(ModelData data, Balloon balloon)
	{
		float[][] corners =
		{
			data.getVerticesX(), data.getVerticesY(), data.getVerticesZ()
		};
		int[][] faces =
		{
			data.getFaceIndices1(), data.getFaceIndices2(), data.getFaceIndices3()
		};
		int[] middle = new int[corners.length];
		for (int way = 0; way < corners.length; way++)
		{
			float low = Float.MAX_VALUE;
			float high = -Float.MAX_VALUE;
			for (int i = 0; i < data.getFaceCount(); i++)
			{
				if (balloon != null && !balloon.has(data.getFaceColors()[i]))
				{
					continue;
				}
				for (int[] corner : faces)
				{
					low = Math.min(low, corners[way][corner[i]]);
					high = Math.max(high, corners[way][corner[i]]);
				}
			}
			middle[way] = low > high ? 0 : Math.round((low + high) / 2);
		}
		return middle;
	}
}
