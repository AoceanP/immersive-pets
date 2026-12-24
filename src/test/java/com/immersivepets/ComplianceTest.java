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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.Test;

/**
 * WHAT: Checks the source against the Plugin Hub's rules and Jagex's third-party client guidelines.
 * FUNCTION: Each test scans the plugin's code (comments removed) for patterns that must never appear, or reads the
 * listing and icons:
 * - no reflection, network, processes or file access;
 * - no input automation or menu changes, and nothing that changes other players, NPCs or your pet;
 * - debug logging only, and Java 11 only;
 * - the panel never reads the game, and its buttons hop to the client thread;
 * - everything is cleaned up on shutdown, and the hub listing is valid.
 * WHY: These are the rules a hub reviewer checks by hand. Testing them on every build catches a slip before it ships.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class ComplianceTest
{
	/** Where the plugin's own code lives, relative to the project. */
	private static final Path SOURCES = Paths.get("src/main/java/com/immersivepets");
	/** How far into a method's body to look for its first statement, in characters. */
	private static final int BODY_START_CHARS = 80;
	/** The largest icon.png the Plugin Hub accepts, in pixels. */
	private static final int ICON_MAX_WIDTH = 48;
	private static final int ICON_MAX_HEIGHT = 72;

	/**
	 * WHAT: A source file as text.
	 * FUNCTION: Reads every byte and decodes it as UTF-8.
	 * WHY: Every test reads the code it checks.
	 * PRE: p is a file.
	 * POST: Nothing changes.
	 * RETURN: the file's text
	 * THROWS: IOException if it can't be read.
	 */
	private static String read(Path p) throws IOException
	{
		return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
	}

	/**
	 * WHAT: Every Java file in the plugin's code.
	 * FUNCTION: Walks SOURCES and the folders in it, and keeps the .java files.
	 * WHY: assertNone() checks them all, so a new file can't slip past.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the files
	 * THROWS: IOException if the folder can't be listed.
	 */
	private static List<Path> sources() throws IOException
	{
		try (Stream<Path> s = Files.walk(SOURCES))
		{
			return s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
		}
	}

	/**
	 * WHAT: The code of a source, with every comment removed.
	 * FUNCTION: Two regular expressions drop block comments and line comments.
	 * WHY: Comments may mention banned words to explain them; only code counts.
	 * PRE: source isn't null.
	 * POST: Nothing changes.
	 * RETURN: the code
	 * THROWS: Nothing.
	 */
	private static String code(String source)
	{
		return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
	}

	/**
	 * WHAT: Fails if any pattern is found in any source.
	 * FUNCTION: Checks every pattern against the code of every file, collects each match as "file: pattern", and fails
	 * with the list if it isn't empty.
	 * WHY: One helper gives every rule the same clear failure message.
	 * PRE: what names the rule; patterns are regular expressions.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	private static void assertNone(String what, String... patterns) throws IOException
	{
		List<String> found = new ArrayList<>();
		for (Path p : sources())
		{
			String c = code(read(p));
			for (String pattern : patterns)
			{
				if (Pattern.compile(pattern).matcher(c).find())
				{
					found.add(p.getFileName() + ": " + pattern);
				}
			}
		}
		assertTrue(what + ": " + found, found.isEmpty());
	}

	/**
	 * WHAT: No reflection, network, processes, threads or file access.
	 * FUNCTION: assertNone() looks for each banned class and call.
	 * WHY: The Plugin Hub refuses all of these.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void noReflectionNetworkProcessesOrFiles() throws IOException
	{
		assertNone("Banned by the Plugin Hub",
			"java\\.lang\\.reflect", "getDeclared(Field|Method|Constructor)", "setAccessible", "Class\\.forName",
			"java\\.net\\.", "HttpURLConnection", "OkHttpClient", "Runtime\\.getRuntime", "ProcessBuilder",
			"System\\.exit", "java\\.io\\.File\\b", "Files\\.(write|newOutputStream|delete)", "new Thread\\(",
			"Unsafe", "JNI", "loadLibrary");
	}

	/**
	 * WHAT: No input automation, menu changes, camera control or hidden widgets.
	 * FUNCTION: assertNone() looks for robots, fake events, menu calls, camera setters and widget changes.
	 * WHY: Jagex's guidelines allow visual changes only, never ones that play or click for you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void noInputAutomationOrMenuChanges() throws IOException
	{
		// Jagex's guidelines: nothing that clicks, types or changes menus for you.
		assertNone("Not a visual change",
			"java\\.awt\\.Robot", "dispatchEvent", "KeyEvent", "MenuEntry", "createMenuEntry", "menuAction",
			"MenuOptionClicked", "setMenuEntries", "invokeMenuAction", "setCameraYaw", "setCameraPitch",
			"client\\.set(Var|Skill|Selected)", "getWidget\\(.*\\)\\.set", "setHidden");
	}

	/**
	 * WHAT: Other players and NPCs are never listed, animated or changed.
	 * FUNCTION: assertNone() looks for the client calls that list or change actors.
	 * WHY: The plugin reads your pet and the NPC you're fighting (its combat level and whether it's dead), but it
	 * never lists, animates or changes any player or NPC.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void neverChangesOtherPlayersOrNpcs() throws IOException
	{
		// Actors are only ever read; every effect is drawn by the plugin's own overlay.
		assertNone("Players and NPCs are only read, never changed",
			"getPlayers\\(\\)", "getNpcs\\(\\)", "\\.setAnimation\\(", "\\.setPoseAnimation", "\\.setSpotAnim",
			"\\.setOverheadText", "setModelOverride");
	}

	/**
	 * WHAT: The plugin never moves, animates or changes your pet.
	 * FUNCTION: assertNone() looks for the client calls that would turn, move, animate or click on an NPC.
	 * WHY: Your pet stays exactly as the game draws it; this plugin only adds effects around it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void neverChangesThePet() throws IOException
	{
		assertNone("Your pet is left alone", "\\.setOrientation\\(", "\\.setIdlePoseAnimation", "\\.setGraphic\\(",
			"\\.setInteracting\\(", "menuAction", "\\.setDead\\(");
	}

	/**
	 * WHAT: Logging is at debug level only, with nothing printed.
	 * FUNCTION: assertNone() looks for info, warn and error logs on any logger (log or LOG, ignoring case),
	 * System.out, System.err and printStackTrace.
	 * WHY: The Plugin Hub asks plugins not to fill people's logs.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void loggingIsDebugOnly() throws IOException
	{
		assertNone("Hub plugins log at debug level only", "(?i)\\blog\\.(info|warn|error)\\(", "System\\.out",
			"System\\.err", "printStackTrace");
	}

	/**
	 * WHAT: The code uses nothing newer than Java 11.
	 * FUNCTION: assertNone() looks for records, text blocks, arrow switches, pattern matching, toList(),
	 * sealed and permits.
	 * WHY: The Plugin Hub builds with Java 11, so newer syntax would fail there even though it builds here.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void java11Only() throws IOException
	{
		// The hub builds with Java 11.
		assertNone("Needs a newer Java than 11", "\\brecord\\s+\\w+\\s*\\(", "\"\"\"", "case [^:\\n]*->",
			"instanceof \\w+ \\w+\\s*[)&|]", "\\.toList\\(\\)", "sealed ", "permits ");
	}

	/**
	 * WHAT: The panel never touches the client, and every panel button hops to the client thread.
	 * FUNCTION: Checks PetPanel has no client calls, that preview() and resetSession() start with onClientThread()
	 * (after an argument check), and that onClientThread() really uses clientThread.invokeLater().
	 * WHY: Game data may only be read on the client thread; the panel runs on Swing's.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void thePanelNeverReadsTheGame() throws IOException
	{
		String panel = code(read(SOURCES.resolve("PetPanel.java"))).replaceAll("(?m)^import .*$", "");
		assertTrue("The panel must not touch the client",
			!Pattern.compile("\\bclient\\.\\w+\\(").matcher(panel).find() && !panel.contains("Client "));
		String plugin = code(read(SOURCES.resolve("ImmersivePetsPlugin.java")));
		for (String preview : new String[]{"preview", "resetSession"})
		{
			int at = plugin.indexOf("void " + preview + "(");
			assertTrue(preview + " exists", at >= 0);
			int body = plugin.indexOf('{', at);
			// An argument check may come first, but nothing may read the game before the hop.
			String start = plugin.substring(body + 1, Math.min(plugin.length(), body + BODY_START_CHARS)).trim()
				.replaceFirst("^Checks\\.notNull\\(\\w+, \"\\w+\"\\);\\s*", "");
			assertTrue(preview + " must hop to the client thread", start.startsWith("onClientThread("));
		}
		assertTrue("onClientThread hops to the client thread",
			plugin.contains("clientThread.invokeLater(() -> safely(what, job))"));
	}

	/**
	 * WHAT: Turning the plugin off removes its overlay and sidebar button and clears every effect.
	 * FUNCTION: Reads the body of shutDown() and checks each clean-up call is there.
	 * WHY: Turning a plugin off must leave nothing behind.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void everythingIsCleanedUpOnShutdown() throws IOException
	{
		String plugin = code(read(SOURCES.resolve("ImmersivePetsPlugin.java")));
		int start = plugin.indexOf("protected void shutDown()");
		String body = plugin.substring(start, plugin.indexOf("private void resetState()", start));
		assertTrue("Overlay removed", body.contains("overlayManager.remove(overlay)"));
		assertTrue("Sidebar button removed", body.contains("clientToolbar.removeNavigation(navButton)"));
		assertTrue("Effects cleared", body.contains("overlay.clear()"));
		assertTrue("Game models put away", body.contains("overlay.getShow().shutDown()"));
	}

	/**
	 * WHAT: The hub listing, descriptor, icons and version all agree.
	 * FUNCTION: Loads runelite-plugin.properties and checks the name, author, class, description, descriptor name, icon
	 * size, sidebar icon and that PLUGIN_VERSION matches the listing's version.
	 * WHY: A mismatch here is the most common reason a hub PR is sent back.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError when a check fails.
	 */
	@Test
	public void pluginListingIsValid() throws IOException
	{
		Properties p = new Properties();
		try (InputStreamReader in = new InputStreamReader(new FileInputStream("runelite-plugin.properties"),
			StandardCharsets.UTF_8))
		{
			p.load(in);
		}
		assertEquals("Immersive Pets", p.getProperty("displayName"));
		assertEquals("AoceanP", p.getProperty("author"));
		assertEquals("com.immersivepets.ImmersivePetsPlugin", p.getProperty("plugins"));
		assertNotNull(p.getProperty("description"));
		assertTrue(Files.exists(SOURCES.resolve("ImmersivePetsPlugin.java")));
		String plugin = read(SOURCES.resolve("ImmersivePetsPlugin.java"));
		assertTrue("Descriptor name matches the listing", plugin.contains("name = \"Immersive Pets\""));
		BufferedImage icon = ImageIO.read(Paths.get("icon.png").toFile());
		assertNotNull("icon.png", icon);
		assertTrue("Hub icons are at most 48x72",
			icon.getWidth() <= ICON_MAX_WIDTH && icon.getHeight() <= ICON_MAX_HEIGHT);
		assertNotNull("Sidebar icon", getClass().getResource("/com/immersivepets/panel_icon.png"));
		assertEquals("Bump PLUGIN_VERSION with the release", p.getProperty("version"),
			ImmersivePetsPlugin.PLUGIN_VERSION);
	}
}
