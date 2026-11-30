package com.runetracker.companion;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("runetracker-events")
public interface RuneTrackerConfig extends Config
{
	String DEFAULT_SERVER_URL = "https://runetracker-clan-production.up.railway.app";

	String THIRD_PARTY_WARNING = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers";

	@ConfigItem(
		keyName = "serverUrl",
		name = "Server URL",
		description = "The clan's Runetracker server, with no path. Leave as is unless your clan runs its own server.",
		position = 0
	)
	default String serverUrl()
	{
		return DEFAULT_SERVER_URL;
	}

	@ConfigItem(
		keyName = "clanCode",
		name = "Clan code",
		description = "Optional. Leave blank when your clan server matches your RSN to the tracked list. Paste the code from /clancode if the server asks for one.",
		position = 1
	)
	default String clanCode()
	{
		return "";
	}

	@ConfigItem(
		keyName = "sendEvents",
		name = "Send events",
		description = "Send your own loot, collection log unlocks, and pets to the server URL. Nothing is sent while this is off.",
		warning = THIRD_PARTY_WARNING,
		position = 2
	)
	default boolean sendEvents()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sendLoot",
		name = "Send loot",
		description = "Include loot from the Loot Tracker, including raid and chest rewards it records. The server prices items from the OSRS Wiki.",
		position = 3
	)
	default boolean sendLoot()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sendCollectionLog",
		name = "Send collection log",
		description = "Include new collection log items from the game chat message.",
		position = 4
	)
	default boolean sendCollectionLog()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sendPets",
		name = "Send pets",
		description = "Include pet chat messages and collection log items that are pets.",
		position = 5
	)
	default boolean sendPets()
	{
		return true;
	}

	@ConfigItem(
		keyName = "minimumClientValue",
		name = "Local loot filter",
		description = "Skip loot whose client GE value is below this before sending. 0 sends every drop. Items with no client price are still sent so the server can price them. The server applies its own minimum using wiki prices.",
		position = 6
	)
	default int minimumClientValue()
	{
		return 50_000;
	}
}
