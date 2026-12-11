package com.runetracker.companion;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Parses the Discord webhook settings. Only https Discord webhook URLs are accepted
 * ({@code https://discord.com/api/webhooks/<id>/<token>}, or the discordapp.com, canary. and ptb. equivalents), so the
 * setting cannot be used to point the plugin at an arbitrary host.
 */
public final class WebhookUrls
{
	private static final Set<String> HOSTS = Collections.unmodifiableSet(new LinkedHashSet<String>(java.util.Arrays.asList(
		"discord.com",
		"canary.discord.com",
		"ptb.discord.com",
		"discordapp.com"
	)));
	private static final String PATH_PREFIX = "/api/webhooks/";

	private WebhookUrls()
	{
	}

	/**
	 * Splits a multi-line setting (one URL per line, commas also accepted) into the valid webhook URLs, without
	 * duplicates, in order. Invalid lines are skipped.
	 */
	public static List<String> parse(String configured)
	{
		List<String> urls = new ArrayList<String>();
		if (configured == null)
		{
			return urls;
		}
		Set<String> seen = new LinkedHashSet<String>();
		for (String part : configured.split("[\\r\\n,]+"))
		{
			String candidate = part.trim();
			if (!candidate.isEmpty() && isValid(candidate) && seen.add(candidate))
			{
				urls.add(candidate);
			}
		}
		return urls;
	}

	/**
	 * Counts the non-empty entries that were rejected, so the plugin can log one helpful warning.
	 */
	public static int countInvalid(String configured)
	{
		if (configured == null)
		{
			return 0;
		}
		int invalid = 0;
		for (String part : configured.split("[\\r\\n,]+"))
		{
			String candidate = part.trim();
			if (!candidate.isEmpty() && !isValid(candidate))
			{
				invalid++;
			}
		}
		return invalid;
	}

	/**
	 * Picks the destinations for one event type: the override when it has at least one valid URL, otherwise the
	 * primary list.
	 */
	public static List<String> resolve(String primary, String override)
	{
		List<String> overrides = parse(override);
		return overrides.isEmpty() ? parse(primary) : overrides;
	}

	public static boolean isValid(String url)
	{
		URI uri;
		try
		{
			uri = URI.create(url);
		}
		catch (IllegalArgumentException ex)
		{
			return false;
		}
		if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
		{
			return false;
		}
		if (uri.getPort() != -1 && uri.getPort() != 443)
		{
			return false;
		}
		if (!HOSTS.contains(uri.getHost().toLowerCase()))
		{
			return false;
		}
		String path = uri.getPath();
		if (path == null || !path.startsWith(PATH_PREFIX))
		{
			return false;
		}
		String[] rest = path.substring(PATH_PREFIX.length()).split("/");
		return rest.length >= 2 && !rest[0].isEmpty() && !rest[1].isEmpty() && rest[0].matches("\\d+");
	}
}
