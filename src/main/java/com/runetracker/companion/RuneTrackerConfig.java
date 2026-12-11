package com.runetracker.companion;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("runetracker-events")
public interface RuneTrackerConfig extends Config
{
	String DEFAULT_SERVER_URL = "https://runetracker-clan-production.up.railway.app";

	String THIRD_PARTY_WARNING = "This feature submits your IP address, your RSN and your loot, collection log and pet drops to a 3rd-party server (the Runetracker server and/or the Discord webhook you configure) not controlled or verified by RuneLite developers";

	@ConfigSection(
		name = "Discord webhook (optional)",
		description = "Post straight to a Discord channel instead of, or as well as, the Runetracker server",
		position = 20,
		closedByDefault = true
	)
	String webhookSection = "webhook";

	@ConfigItem(
		keyName = "serverUrl",
		name = "Server URL",
		description = "The clan's Runetracker server, with no path. Must be https. Leave as is unless your clan runs its own server.",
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
		description = "Send your own loot, collection log unlocks, and pets to the Runetracker server and/or Discord webhook below. Nothing is sent while this is off.",
		warning = THIRD_PARTY_WARNING,
		position = 2
	)
	default boolean sendEvents()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sendToServer",
		name = "Send to Runetracker server",
		description = "Send events to the Server URL above. Turn this off if you only want the Discord webhook.",
		position = 3
	)
	default boolean sendToServer()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sendLoot",
		name = "Send loot",
		description = "Include loot from the Loot Tracker, including raid and chest rewards it records. The server prices items from the OSRS Wiki.",
		position = 4
	)
	default boolean sendLoot()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sendCollectionLog",
		name = "Send collection log",
		description = "Include new collection log items. Needs at least one of the in-game settings 'Collection log - New addition notification' or 'Collection log - New addition popup'.",
		position = 5
	)
	default boolean sendCollectionLog()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sendPets",
		name = "Send pets",
		description = "Include pet drops. The pet's name is easiest to find with the in-game 'Untradeable loot notifications' setting on.",
		position = 6
	)
	default boolean sendPets()
	{
		return true;
	}

	@ConfigItem(
		keyName = "minimumClientValue",
		name = "Local loot filter",
		description = "Skip loot whose client GE value is below this before sending. 0 sends every drop. Items with no client price are still sent so the server can price them. The server applies its own minimum using wiki prices.",
		position = 7
	)
	default int minimumClientValue()
	{
		return 50_000;
	}

	@ConfigItem(
		keyName = "discordWebhooks",
		name = "Discord webhook URLs",
		description = "Optional. One https://discord.com/api/webhooks/... URL per line. Everything goes here unless an override below is set. Treat the URL like a password: anyone who has it can post to the channel.",
		section = webhookSection,
		position = 0
	)
	default String discordWebhooks()
	{
		return "";
	}

	@ConfigItem(
		keyName = "lootWebhooks",
		name = "Loot webhook override",
		description = "Optional. If set, loot goes to these webhook URLs (one per line) instead of the ones above.",
		section = webhookSection,
		position = 1
	)
	default String lootWebhooks()
	{
		return "";
	}

	@ConfigItem(
		keyName = "collectionLogWebhooks",
		name = "Collection log webhook override",
		description = "Optional. If set, collection log items go to these webhook URLs (one per line) instead of the ones above.",
		section = webhookSection,
		position = 2
	)
	default String collectionLogWebhooks()
	{
		return "";
	}

	@ConfigItem(
		keyName = "petWebhooks",
		name = "Pet webhook override",
		description = "Optional. If set, pets go to these webhook URLs (one per line) instead of the ones above.",
		section = webhookSection,
		position = 3
	)
	default String petWebhooks()
	{
		return "";
	}
}
