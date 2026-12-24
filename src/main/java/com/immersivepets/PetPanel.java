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
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The sidebar panel, in five cards, then Report bug and Suggest:
 * - Your pet: which pet is following you and how it's feeling;
 * - Session: how many times it has celebrated, gasped, cheered and napped;
 * - Reactions: a switch for each thing it reacts to;
 * - Look: the Effect size slider and the Words switch;
 * - Preview: a button for every reaction, so you can see each one without waiting for it.
 * FUNCTION: The constructor stacks a header and the cards made by card(). Switches and the slider save straight to
 * RuneLite's settings with configManager.setConfiguration(), and refresh() makes them agree when a setting changes
 * elsewhere. showPet() and showSession() fill in what the plugin sends. The panel never reads the game; the Preview
 * and Reset buttons ask the plugin, which hops to the client thread itself.
 * WHY: Everything you'd want while playing is one click away, grouped so it reads at a glance.
 * PRE: Built on the Swing thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
class PetPanel extends PluginPanel
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(PetPanel.class);

	/** The page for a new GitHub issue on this plugin. */
	private static final String ISSUES_LINK = "https://github.com/AoceanP/immersive-pets/issues/new";
	/** The darker colour behind buttons. */
	private static final Color BUTTON_COLOUR = new Color(22, 22, 22);
	/** A button under the mouse. */
	private static final Color HOVER_COLOUR = new Color(44, 44, 44);
	/** Labels and small print. */
	private static final Color SUBTLE_COLOUR = new Color(140, 140, 140);
	/** How round the button and card corners are. */
	private static final int BUTTON_ROUND = 8;
	private static final int CARD_ROUND = 10;
	/** Space around the panel's edge, inside a card, between cards and between rows, in pixels. */
	private static final int EDGE_GAP = 10;
	private static final int CARD_PAD = 8;
	private static final int CARD_GAP = 8;
	private static final int ROW_GAP = 5;
	private static final int BUTTON_GAP = 4;
	/** Padding inside a button, top and bottom then left and right. */
	private static final int BUTTON_PAD_Y = 4;
	private static final int BUTTON_PAD_X = 6;
	/** How wide the colour bar on a preview button is, in pixels. */
	private static final int ACCENT_WIDTH = 3;
	/** The slider moves in steps of this many percent. */
	private static final int SLIDER_STEP = 5;
	/** A switch that's on, and one that's off. */
	private static final Color ON_COLOUR = new Color(96, 220, 140);
	private static final Color OFF_COLOUR = new Color(70, 70, 70);
	/** A switch's size, the height of its track, and the gap around its knob, in pixels. */
	private static final int SWITCH_WIDTH = 28;
	private static final int SWITCH_HEIGHT = 16;
	private static final int TRACK_HEIGHT = 14;
	private static final int KNOB_GAP = 2;
	/** Halving a gap centres something in it; doubling KNOB_GAP covers both sides of the knob. */
	private static final int HALVES = 2;
	/** The header has two rows: the title and the "Visual only" line. */
	private static final int TITLE_ROWS = 2;
	/** Preview buttons sit this many to a row. */
	private static final int PREVIEWS_PER_ROW = 3;
	/** What the Your pet card says when no pet is following you. */
	static final String NO_PET = "No pet out";

	/** Every switch, by its setting's key, so refresh() can make each agree with the settings. */
	private final Map<String, Toggle> switches = new LinkedHashMap<>();
	/** How each switch reads its setting. */
	private final Map<String, Predicate<ImmersivePetsConfig>> readers = new LinkedHashMap<>();
	private final ImmersivePetsConfig config;
	private final ConfigManager configManager;
	private final JSlider sizeBar;
	private final JLabel sizeValue;
	/** Switches between the HD look and the original one. */
	private final JLabel lookButton;
	private final JLabel petValue = value();
	private final JLabel moodValue = value();
	private final JLabel celebratedValue = value();
	private final JLabel gaspedValue = value();
	private final JLabel cheeredValue = value();
	private final JLabel nappedValue = value();
	// True while refresh() moves the slider, so it doesn't save the value straight back.
	private boolean refreshing;

	/**
	 * WHAT: Builds the panel.
	 * FUNCTION: A DynamicGridLayout stacks, top to bottom:
	 * 1. the header;
	 * 2. Your pet, with the pet's name and mood, which showPet() fills in;
	 * 3. Session, with four counts and a Reset button (plugin::resetSession);
	 * 4. Reactions, a switch for each reaction setting;
	 * 5. Look, with the Effect size slider and the Words switch;
	 * 6. Preview, a button for every Pets.Reaction, PREVIEWS_PER_ROW to a row, each calling plugin.preview();
	 * 7. Report bug and Suggest, which open their links with LinkBrowser.browse().
	 * WHY: Everything the plugin offers is reachable from one sidebar page, with the most-used parts at the top.
	 * PRE: Swing thread. plugin is the running plugin.
	 * POST: The panel is ready to show in the sidebar.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if plugin, config or configManager is null.
	 */
	PetPanel(ImmersivePetsPlugin plugin, ImmersivePetsConfig config, ConfigManager configManager)
	{
		super(false);
		Checks.notNull(plugin, "plugin");
		this.config = Checks.notNull(config, "config");
		this.configManager = Checks.notNull(configManager, "configManager");
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, CARD_GAP));
		stack.setBackground(ColorScheme.DARK_GRAY_COLOR);
		stack.setBorder(BorderFactory.createEmptyBorder(EDGE_GAP, EDGE_GAP, EDGE_GAP, EDGE_GAP));

		JPanel titles = new JPanel(new GridLayout(TITLE_ROWS, 1));
		titles.setOpaque(false);
		titles.add(label("Immersive Pets", Color.WHITE, true));
		titles.add(label("Visual only. Only you can see it.", SUBTLE_COLOUR, false));
		stack.add(titles);

		lookButton = button("", null, "Switches between the HD look and the original one. Nothing else changes",
			() -> configManager.setConfiguration(ImmersivePetsConfig.CONFIG_GROUP, "hdLook", !config.hdLook()));
		showLook(config.hdLook());
		stack.add(lookButton);

		showPet(null, null);
		stack.add(card("Your pet",
			valueRow("Following you", petValue),
			valueRow("Feeling", moodValue)));

		showSession(0, 0, 0, 0);
		stack.add(card("Session",
			valueRow("Celebrations", celebratedValue),
			valueRow("Drops gasped at", gaspedValue),
			valueRow("Boss cheers", cheeredValue),
			valueRow("Naps", nappedValue),
			button("Reset", null, "Starts the session counts again from zero", plugin::resetSession)));

		stack.add(card("Reactions",
			switchRow("Celebrate", "Level ups, 99s, quests, collection log slots, clues and new pets", "celebrate",
				ImmersivePetsConfig::celebrate),
			switchRow("Gasp at drops", "A gasp and gold glints for valuable drops", "gasp", ImmersivePetsConfig::gasp),
			switchRow("Worry at low HP", "Sweat drops and \"!?\" when your HP gets low", "worry",
				ImmersivePetsConfig::worry),
			switchRow("Sad and glad", "Tears when you die, hearts when you're back", "sadGlad",
				ImmersivePetsConfig::sadGlad),
			switchRow("Boss cheer", "Cheers in boss fights, kill counts and personal bests", "bossCheer",
				ImmersivePetsConfig::bossCheer),
			switchRow("Sleep when AFK", "\"Zz\" while you're away, \"!\" when you're back", "sleep",
				ImmersivePetsConfig::sleep),
			switchRow("Snack time", "Crumbs and a heart when you eat or drink", "snack", ImmersivePetsConfig::snack)));

		sizeValue = label("", Color.WHITE, false);
		sizeBar = new JSlider(ImmersivePetsConfig.MIN_EFFECT_SIZE, ImmersivePetsConfig.MAX_EFFECT_SIZE,
			clampSize(config.effectSize()));
		stack.add(card("Look",
			slider(),
			switchRow("Words", "Short words over your pet, like \"Mining 72!\" or \"Zz\"", "words",
				ImmersivePetsConfig::words)));

		stack.add(card("Preview", previewRows(plugin)));

		stack.add(row(
			button("Report bug", null, "Opens the plugin's GitHub page to report a bug",
				() -> LinkBrowser.browse(bugLink())),
			button("Suggest", null, "Opens the plugin's GitHub page to suggest an idea",
				() -> LinkBrowser.browse(ISSUES_LINK + "?labels=enhancement"))));

		add(stack, BorderLayout.NORTH);
	}

	/**
	 * WHAT: The words on the look button.
	 * FUNCTION: With the HD look on it offers the original look, and the other way round.
	 * WHY: They say what pressing it does.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the words
	 * THROWS: Nothing.
	 */
	static String lookText(boolean hd)
	{
		return hd ? "Use original look" : "Use HD look";
	}

	/**
	 * WHAT: Makes the look button match the setting.
	 * FUNCTION: setText() with the words from lookText().
	 * WHY: The setting can also be changed in RuneLite's own settings.
	 * PRE: Swing thread.
	 * POST: The button says what pressing it does now.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void showLook(boolean hd)
	{
		lookButton.setText(lookText(hd));
	}

	/**
	 * WHAT: The Preview card's rows: a button for every reaction.
	 * FUNCTION: It walks Pets.Reaction in order and puts PREVIEWS_PER_ROW buttons in each row. Each button has the
	 * reaction's colour as its bar (ImmersivePetsPlugin.colourOf()) and calls plugin.preview() with its reaction. A
	 * short last row is padded with empty space so its buttons stay the same width as the rest.
	 * WHY: Sixteen buttons by hand would be sixteen near-identical lines; one loop keeps them in step with the list.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the rows, ready for card()
	 * THROWS: Nothing.
	 */
	private static JComponent[] previewRows(ImmersivePetsPlugin plugin)
	{
		Pets.Reaction[] all = Pets.Reaction.values();
		int rows = (all.length + PREVIEWS_PER_ROW - 1) / PREVIEWS_PER_ROW;
		JComponent[] out = new JComponent[rows];
		for (int r = 0; r < rows; r++)
		{
			JComponent[] parts = new JComponent[PREVIEWS_PER_ROW];
			for (int c = 0; c < PREVIEWS_PER_ROW; c++)
			{
				int i = r * PREVIEWS_PER_ROW + c;
				if (i >= all.length)
				{
					JPanel blank = new JPanel();
					blank.setOpaque(false);
					parts[c] = blank;
					continue;
				}
				Pets.Reaction reaction = all[i];
				parts[c] = button(reaction.label, new Color(ImmersivePetsPlugin.colourOf(reaction)),
					"Shows your pet's " + reaction.label + " reaction",
					() -> plugin.preview(reaction));
			}
			out[r] = row(parts);
		}
		return out;
	}

	/**
	 * WHAT: Shows which pet is following you and how it feels.
	 * FUNCTION: A null name shows NO_PET; a null mood shows a dash.
	 * WHY: So you can tell at a glance that the plugin has found your pet.
	 * PRE: Swing thread.
	 * POST: The two values show.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void showPet(String name, String mood)
	{
		petValue.setText(name != null ? name : NO_PET);
		moodValue.setText(mood != null ? mood : "-");
	}

	/**
	 * WHAT: A rounded card with a bold title and its rows stacked under it.
	 * FUNCTION: A RoundPanel in ColorScheme.DARKER_GRAY_COLOR, CARD_PAD inside, rows ROW_GAP apart.
	 * WHY: Cards group the panel into parts you can find at a glance.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private static JPanel card(String title, JComponent... rows)
	{
		JPanel card = new RoundPanel(CARD_ROUND);
		card.setLayout(new DynamicGridLayout(0, 1, 0, ROW_GAP));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createEmptyBorder(CARD_PAD, CARD_PAD, CARD_PAD, CARD_PAD));
		card.add(label(title, Color.WHITE, true));
		for (JComponent row : rows)
		{
			card.add(row);
		}
		return card;
	}

	/**
	 * WHAT: A label on the left and its value on the right.
	 * FUNCTION: A BorderLayout with the name WEST and value EAST.
	 * WHY: The Session numbers read like a list: name, then number.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private static JPanel valueRow(String name, JLabel value)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(label(name, SUBTLE_COLOUR, false), BorderLayout.WEST);
		row.add(value, BorderLayout.EAST);
		return row;
	}

	/**
	 * WHAT: An empty white value label for a Your pet or Session row.
	 * FUNCTION: It makes a plain, not bold, white label with no text yet.
	 * WHY: showPet() and showSession() fill it in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel value()
	{
		return label("", Color.WHITE, false);
	}

	/**
	 * WHAT: Shows the Session counts.
	 * FUNCTION: Each count is written with thousands separators.
	 * WHY: The plugin counts as you play and sends the totals here.
	 * PRE: Swing thread. Every count is 0 or more.
	 * POST: The four values show.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void showSession(int celebrated, int gasped, int cheered, int napped)
	{
		NumberFormat f = NumberFormat.getIntegerInstance(Locale.ROOT);
		f.setGroupingUsed(true);
		celebratedValue.setText(f.format(celebrated));
		gaspedValue.setText(f.format(gasped));
		cheeredValue.setText(f.format(cheered));
		nappedValue.setText(f.format(napped));
	}

	/**
	 * WHAT: The Effect size slider with its name and value above it.
	 * FUNCTION: Moving it shows the value rounded to SLIDER_STEP, and saves it to effectSize when you let go, unless
	 * refresh() is the one moving it.
	 * WHY: Sizing reactions while watching them is much easier than typing a number.
	 * PRE: Swing thread; sizeBar and sizeValue are made.
	 * POST: Nothing changes until it's moved.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel slider()
	{
		JPanel row = new JPanel(new BorderLayout(0, BUTTON_GAP));
		row.setOpaque(false);
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(label("Effect size", SUBTLE_COLOUR, false), BorderLayout.WEST);
		top.add(sizeValue, BorderLayout.EAST);
		row.add(top, BorderLayout.NORTH);
		sizeValue.setText(sizeBar.getValue() + "%");
		sizeBar.setOpaque(false);
		sizeBar.setToolTipText("How many particles each reaction makes");
		sizeBar.addChangeListener(e ->
		{
			try
			{
				int v = Math.round(sizeBar.getValue() / (float) SLIDER_STEP) * SLIDER_STEP;
				sizeValue.setText(v + "%");
				if (!sizeBar.getValueIsAdjusting() && !refreshing)
				{
					configManager.setConfiguration(ImmersivePetsConfig.CONFIG_GROUP, "effectSize", v);
				}
			}
			catch (RuntimeException ex)
			{
				LOG.debug("Effect size slider failed", ex);
			}
		});
		row.add(sizeBar, BorderLayout.CENTER);
		return row;
	}

	/**
	 * WHAT: An effect size kept inside the slider's ends.
	 * FUNCTION: Clamps to MIN_EFFECT_SIZE..MAX_EFFECT_SIZE.
	 * WHY: A hand-edited settings file can hold any number, and JSlider throws if it's out of range.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the clamped size
	 * THROWS: Nothing.
	 */
	private static int clampSize(int size)
	{
		return Math.max(ImmersivePetsConfig.MIN_EFFECT_SIZE, Math.min(ImmersivePetsConfig.MAX_EFFECT_SIZE, size));
	}

	/**
	 * WHAT: A row with a setting's name on the left and an on/off switch on the right.
	 * FUNCTION: The switch starts at read(config). Clicking it saves the opposite to key with
	 * configManager.setConfiguration(), the same setting as in RuneLite's settings, and flips to match. The switch
	 * and reader are kept so refresh() can update it.
	 * WHY: Turning a reaction off mid-fight shouldn't mean digging through the settings.
	 * PRE: Swing thread. key is one of the config's boolean keys and read reads that same setting.
	 * POST: Nothing changes until you click it.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel switchRow(String name, String tooltip, String key, Predicate<ImmersivePetsConfig> read)
	{
		Toggle toggle = new Toggle();
		toggle.setOn(read.test(config));
		toggle.setToolTipText(tooltip);
		toggle.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				try
				{
					boolean on = !read.test(config);
					configManager.setConfiguration(ImmersivePetsConfig.CONFIG_GROUP, key, on);
					toggle.setOn(on);
				}
				catch (RuntimeException ex)
				{
					LOG.debug("Switch {} failed", key, ex);
				}
			}
		});
		switches.put(key, toggle);
		readers.put(key, read);
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		JLabel text = label(name, SUBTLE_COLOUR, false);
		text.setToolTipText(tooltip);
		row.add(text, BorderLayout.CENTER);
		row.add(toggle, BorderLayout.EAST);
		return row;
	}

	/**
	 * WHAT: Makes every switch and the slider agree with the settings.
	 * FUNCTION: Each switch is set from its reader, and the slider from config.effectSize(), with refreshing on so the
	 * slider doesn't save the value straight back.
	 * WHY: Settings can change in RuneLite's own settings panel; the plugin calls this so both agree.
	 * PRE: Swing thread.
	 * POST: The panel shows the current settings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void refresh()
	{
		showLook(config.hdLook());
		for (Map.Entry<String, Toggle> e : switches.entrySet())
		{
			e.getValue().setOn(readers.get(e.getKey()).test(config));
		}
		refreshing = true;
		try
		{
			sizeBar.setValue(clampSize(config.effectSize()));
		}
		finally
		{
			refreshing = false;
		}
	}

	/**
	 * WHAT: A row of equal-width parts.
	 * FUNCTION: A GridLayout with one row and a column per part, BUTTON_GAP apart.
	 * WHY: Buttons line up in neat rows.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private static JPanel row(JComponent... parts)
	{
		JPanel row = new JPanel(new GridLayout(1, parts.length, BUTTON_GAP, 0));
		row.setOpaque(false);
		for (JComponent part : parts)
		{
			row.add(part);
		}
		return row;
	}

	/**
	 * WHAT: The link for a new bug report, with the version and a few questions filled in.
	 * FUNCTION: It writes the version and two questions into body, runs it through encode(), and adds it to
	 * ISSUES_LINK with ?labels=bug.
	 * WHY: Reports are much more useful when they say which version and which pet.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the link
	 * THROWS: Nothing.
	 */
	static String bugLink()
	{
		String body = "Plugin version: " + ImmersivePetsPlugin.PLUGIN_VERSION + "\n\n"
			+ "What happened:\n\n"
			+ "Which pet, and what you were doing:\n";
		return ISSUES_LINK + "?labels=bug&body=" + encode(body);
	}

	/**
	 * WHAT: Makes text safe to put in a link.
	 * FUNCTION: Letters, digits and -_.~ stay; everything else becomes %XX.
	 * WHY: Spaces and new lines would break the link otherwise.
	 * PRE: text isn't null, and is plain ASCII (the bug report text always is).
	 * POST: Nothing changes.
	 * RETURN: the encoded text
	 * THROWS: Nothing.
	 */
	static String encode(String text)
	{
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray())
		{
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || "-_.~".indexOf(c) >= 0)
			{
				out.append(c);
			}
			else
			{
				out.append(String.format("%%%02X", (int) c));
			}
		}
		return out.toString();
	}

	/**
	 * WHAT: A label in RuneLite's font.
	 * FUNCTION: Bold uses the bold font, otherwise the small one, in colour.
	 * WHY: Matches the rest of RuneLite's sidebar.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel label(String text, Color colour, boolean bold)
	{
		JLabel l = new JLabel(text);
		l.setFont(bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
		l.setForeground(colour);
		return l;
	}

	/**
	 * WHAT: A rounded button, with an optional colour bar on its left edge.
	 * FUNCTION: A RoundLabel that lightens to HOVER_COLOUR under the mouse, goes back to its resting colour
	 * after, and runs onClick on a left click. Anything that goes wrong in onClick is logged at debug level so
	 * the panel keeps working.
	 * WHY: The bar shows each preview's colour at a glance; plain buttons have none.
	 * PRE: Swing thread. accent may be null.
	 * POST: Nothing changes until it's clicked.
	 * RETURN: the button
	 * THROWS: Nothing.
	 */
	private static JLabel button(String text, Color accent, String tooltip, Runnable onClick)
	{
		RoundLabel b = new RoundLabel(text, BUTTON_ROUND, accent);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setForeground(Color.WHITE);
		b.setBackground(BUTTON_COLOUR);
		b.setToolTipText(tooltip);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.setBorder(BorderFactory.createEmptyBorder(BUTTON_PAD_Y, BUTTON_PAD_X, BUTTON_PAD_Y, BUTTON_PAD_X));
		b.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				b.setBackground(HOVER_COLOUR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				b.setBackground(b.getResting());
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (b.contains(e.getPoint()) && e.getButton() == MouseEvent.BUTTON1)
				{
					try
					{
						onClick.run();
					}
					catch (RuntimeException ex)
					{
						// A button that fails (say, no web browser for Report bug) mustn't break the panel.
						LOG.debug("Panel button {} failed", text, ex);
					}
				}
			}
		});
		return b;
	}

	/**
	 * WHAT: A panel painted as a rounded rectangle in its background colour.
	 * FUNCTION: paintComponent() fills a RoundRectangle2D with radius corners.
	 * WHY: Cards look softer and match the buttons.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundPanel extends JPanel
	{
		private final int radius;

		/**
		 * WHAT: Makes a rounded panel.
		 * FUNCTION: Stores radius and turns off the square background.
		 * WHY: Only the rounded shape should be painted.
		 * PRE: radius is 0 or more.
		 * POST: The panel is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundPanel(int radius)
		{
			this.radius = radius;
			setOpaque(false);
		}

		/**
		 * WHAT: Paints the rounded background.
		 * FUNCTION: Fills a rounded rectangle the size of the panel in getBackground().
		 * WHY: Custom painting is how the rounded corners are drawn.
		 * PRE: Swing thread.
		 * POST: The background is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: A label painted as a rounded button, with an optional colour bar on the left.
	 * FUNCTION: paintComponent() fills a rounded rectangle in the background colour, then the accent bar,
	 * then the text.
	 * WHY: Swing's own buttons look out of place in RuneLite's dark sidebar.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundLabel extends JLabel
	{
		private final int radius;
		private final Color accent;
		// The colour it shows when the mouse isn't over it.
		private final Color resting = BUTTON_COLOUR;

		/**
		 * WHAT: Makes a rounded button label.
		 * FUNCTION: Centres the text and stores radius and accent.
		 * WHY: Every panel button is one of these.
		 * PRE: accent may be null for no bar.
		 * POST: The label is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundLabel(String text, int radius, Color accent)
		{
			super(text, SwingConstants.CENTER);
			this.radius = radius;
			this.accent = accent;
			setOpaque(false);
		}

		/**
		 * WHAT: The colour the button rests at.
		 * FUNCTION: It hands back the colour given when the button was made.
		 * WHY: The hover code puts it back after the mouse leaves.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the colour, never null
		 * THROWS: Nothing.
		 */
		Color getResting()
		{
			return resting;
		}

		/**
		 * WHAT: Paints the button.
		 * FUNCTION: A rounded rectangle in getBackground(), then an ACCENT_WIDTH bar in accent clipped to the same
		 * rounded shape, then the text on top.
		 * WHY: Custom painting is how the rounded look and the colour bar are drawn.
		 * PRE: Swing thread.
		 * POST: The button is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius);
			g2.setColor(getBackground());
			g2.fill(shape);
			if (accent != null)
			{
				g2.clip(shape);
				g2.setColor(accent);
				g2.fillRect(0, 0, ACCENT_WIDTH, getHeight());
			}
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: An on/off switch.
	 * FUNCTION: on decides the look: ON_COLOUR with the knob on the right, or OFF_COLOUR with it on the left.
	 * WHY: A checkbox looks out of place in RuneLite's dark sidebar; a switch reads at a glance.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class Toggle extends JComponent
	{
		private boolean on;

		/**
		 * WHAT: Makes a switch.
		 * FUNCTION: SWITCH_WIDTH by SWITCH_HEIGHT makes it a small pill, with a hand cursor.
		 * WHY: The size fits neatly at the end of a row.
		 * PRE: None.
		 * POST: The switch is ready, showing off until setOn() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Toggle()
		{
			setPreferredSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		/**
		 * WHAT: Shows the switch as on or off.
		 * FUNCTION: It stores on and repaints.
		 * WHY: Called when you click it and when the setting changes elsewhere.
		 * PRE: Swing thread.
		 * POST: The switch repaints.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setOn(boolean on)
		{
			this.on = on;
			repaint();
		}

		/**
		 * WHAT: Paints the switch.
		 * FUNCTION: It fills a rounded track TRACK_HEIGHT tall in ON_COLOUR or OFF_COLOUR, then a white knob KNOB_GAP
		 * in from the right (on) or the left (off).
		 * WHY: Custom painting is how the switch is drawn.
		 * PRE: Swing thread.
		 * POST: The switch is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int y = (getHeight() - TRACK_HEIGHT) / HALVES;
			int w = getWidth();
			g2.setColor(on ? ON_COLOUR : OFF_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, y, w, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT));
			g2.setColor(Color.WHITE);
			int knob = TRACK_HEIGHT - KNOB_GAP * HALVES;
			g2.fill(new Ellipse2D.Float(on ? w - TRACK_HEIGHT + KNOB_GAP : KNOB_GAP, y + KNOB_GAP, knob, knob));
			g2.dispose();
		}
	}
}
