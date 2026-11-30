package com.runetracker.companion;

import java.net.URI;

/**
 * Turns the configured origin into the versioned ingest URL.
 * Discord webhook hosts are refused so this plugin cannot be used as one.
 */
public final class ServerUrl
{
	private ServerUrl()
	{
	}

	public static String eventUrl(String configured)
	{
		if (configured == null)
		{
			return null;
		}
		String trimmed = configured.trim().replaceAll("/+$", "");
		if (trimmed.isEmpty())
		{
			return null;
		}
		URI uri;
		try
		{
			uri = URI.create(trimmed);
		}
		catch (IllegalArgumentException ex)
		{
			return null;
		}
		String scheme = uri.getScheme();
		if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))
		{
			return null;
		}
		String host = uri.getHost();
		if (host == null || isDiscordHost(host))
		{
			return null;
		}
		if (trimmed.endsWith("/api/v1/events"))
		{
			return trimmed;
		}
		return trimmed + "/api/v1/events";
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
