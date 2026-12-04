/*
UriOpener.java / Frost
Copyright (C) 2026  Frost Project <jtcfrost.sourceforge.net>

This program is free software; you can redistribute it and/or
modify it under the terms of the GNU General Public License as
published by the Free Software Foundation; either version 2 of
the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program; if not, write to the Free Software
Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
*/
package frost.ext;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import frost.Core;
import frost.Settings;

/**
 * Opens a URI in the user's browser, hiding the platform-specific details
 * from the caller: tries java.awt.Desktop first, and on Linux, if that is
 * unsupported and the user allowed it in the preferences, falls back to a
 * list of well-known "open URI" commands covering the common desktop
 * environments and distributions (same approach as Frost-Next).
 */
public final class UriOpener {

	private static final Logger logger = LoggerFactory.getLogger(UriOpener.class);

	private static final List<String[]> LINUX_FALLBACK_COMMANDS = List.of(
			new String[] { "xdg-open" },
			new String[] { "gio", "open" },
			new String[] { "gnome-open" },
			new String[] { "kde-open5" },
			new String[] { "kde-open" },
			new String[] { "exo-open" },
			new String[] { "x-www-browser" },
			new String[] { "sensible-browser" }
	);

	private UriOpener() {
	}

	/**
	 * @return true if {@link #open(URI)} has a way to open a URI, false otherwise
	 */
	public static boolean canOpen() {
		return isDesktopBrowseSupported() || isLinuxFallbackAllowed();
	}

	/**
	 * Opens the given URI, picking whichever supported method is available.
	 *
	 * @param uri the URI to open
	 * @return true if a method to open the URI was started, false otherwise
	 */
	public static boolean open(final URI uri) {
		if (isDesktopBrowseSupported()) {
			try {
				Desktop.getDesktop().browse(uri);
				return true;
			} catch (final IOException ex) {
				logger.error("IOException while opening URI with Desktop.browse", ex);
				return false;
			}
		}
		if (isLinuxFallbackAllowed()) {
			return openWithFallbackCommand(uri);
		}
		logger.warn("Cannot open URI, no supported method is available: {}", uri);
		return false;
	}

	private static boolean isDesktopBrowseSupported() {
		return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE);
	}

	/**
	 * Desktop BROWSE is often unsupported on Linux, this is an opt-in fallback.
	 */
	private static boolean isLinuxFallbackAllowed() {
		return Execute.isLinux() && Core.frostSettings.getBoolean(Settings.UNSAFE_OPEN_IN_BROWSER);
	}

	private static boolean openWithFallbackCommand(final URI uri) {
		final String uriString = uri.toASCIIString();
		for (final String[] command : LINUX_FALLBACK_COMMANDS) {
			try {
				Execute.runtimeExec(appendArg(command, uriString));
				logger.debug("Opened URI with '{}'", command[0]);
				return true;
			} catch (final IOException ex) {
				logger.debug("Command '{}' not available to open URI", command[0]);
			}
		}
		logger.warn("Could not open URI, none of the candidate commands are available: {}", uriString);
		return false;
	}

	private static String[] appendArg(final String[] command, final String arg) {
		final String[] result = new String[command.length + 1];
		System.arraycopy(command, 0, result, 0, command.length);
		result[command.length] = arg;
		return result;
	}
}
