package com.runetracker.companion;

import java.net.URI;

/**
 * Turns the configured origin into the versioned ingest URL.
 * <p>
 * The Server URL must be https. Plain http is only accepted for localhost so a developer can test against a local
 * server. Discord webhook hosts are refused here; they belong in the separate Discord webhook setting, which posts
 * Discord-shaped embeds instead of Runetracker JSON.
 */
public final class ServerUrl
{
	private static final String EVENTS_PATH = "/api/v1/events";

	private ServerUrl()
	{
	}

	/**
	 * @return the full ingest URL, or null when the setting is empty or not allowed (see {@link #problem(String)})
	 */
	public static String eventUrl(String configured)
	{
		if (problem(configured) != null)
		{
			return null;
		}
		String trimmed = configured.trim().replaceAll("/+$", "");
		if (trimmed.endsWith(EVENTS_PATH))
		{
			return trimmed;
		}
		return trimmed + EVENTS_PATH;
	}

	/**
	 * @return null when the value is usable, otherwise a short reason suitable for a log line
	 */
	public static String problem(String configured)
	{
		if (configured == null || configured.trim().isEmpty())
		{
			return "Server URL is empty";
		}
		String trimmed = configured.trim().replaceAll("/+$", "");
		URI uri;
		try
		{
			uri = URI.create(trimmed);
		}
		catch (IllegalArgumentException ex)
		{
			return "Server URL is not a valid URL";
		}
		String scheme = uri.getScheme();
		String host = uri.getHost();
		if (host == null || scheme == null)
		{
			return "Server URL is not a valid URL";
		}
		if (uri.getUserInfo() != null)
		{
			return "Server URL must not contain a username or password";
		}
		if (isDiscordHost(host))
		{
			return "Discord webhook URLs go in the Discord webhook setting, not Server URL";
		}
		if ("https".equalsIgnoreCase(scheme))
		{
			return null;
		}
		if ("http".equalsIgnoreCase(scheme) && isLocalHost(host))
		{
			return null;
		}
		return "Server URL must start with https:// (http:// is only allowed for localhost)";
	}

	public static boolean isLocalHost(String host)
	{
		String lower = host.toLowerCase();
		return lower.equals("localhost") || lower.equals("127.0.0.1") || lower.equals("[::1]") || lower.equals("::1");
	}

	public static boolean isDiscordHost(String host)
	{
		String lower = host.toLowerCase();
		return lower.equals("discord.com")
			|| lower.endsWith(".discord.com")
			|| lower.equals("discordapp.com")
			|| lower.endsWith(".discordapp.com");
	}
}
