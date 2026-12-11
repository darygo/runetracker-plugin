package com.runetracker.companion;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds the JSON body for a Discord webhook post with the client's injected Gson. Mentions are switched off so item
 * or player names can never ping anyone.
 */
public final class DiscordEmbeds
{
	static final String ICON_BASE = "https://static.runelite.net/cache/item/icon/";
	private static final int COLOR_LOOT = 0xF1C40F;
	private static final int COLOR_COLLECTION = 0x2ECC71;
	private static final int COLOR_PET = 0x9B59B6;
	private static final int MAX_ITEM_LINES = 15;
	private static final int MAX_DESCRIPTION = 3500;

	private DiscordEmbeds()
	{
	}

	public static String build(Gson gson, TrackedEvent event)
	{
		Map<String, Object> embed = new LinkedHashMap<String, Object>();
		List<Object> fields = new ArrayList<Object>();
		Integer iconId = null;

		switch (event.type)
		{
			case LOOT:
				embed.put("title", limit("Loot" + (event.source == null ? "" : " from " + event.source), 250));
				embed.put("description", lootDescription(event));
				embed.put("color", COLOR_LOOT);
				if (event.killCount != null)
				{
					fields.add(field("Kill count", format(event.killCount), true));
				}
				long total = 0;
				for (TrackedEvent.Stack stack : event.items)
				{
					total += stack.total();
				}
				if (total > 0)
				{
					fields.add(field("Total value", format(total) + " gp", true));
				}
				iconId = mostValuableId(event);
				break;
			case COLLECTION_LOG:
				embed.put("title", "New collection log item");
				embed.put("description", limit("**" + escape(event.rsn) + "** added **" + escape(event.itemName) + "** to their collection log.", MAX_DESCRIPTION));
				embed.put("color", COLOR_COLLECTION);
				if (event.completed != null && event.total != null)
				{
					fields.add(field("Slot", format(event.completed) + " / " + format(event.total), true));
				}
				if (event.source != null)
				{
					fields.add(field("Source", escape(event.source), true));
				}
				iconId = event.itemId;
				break;
			case PET:
				embed.put("title", event.duplicate ? "Duplicate pet drop" : "New pet");
				String pet = event.itemName == null ? "a pet" : "**" + escape(event.itemName) + "**";
				embed.put("description", event.duplicate
					? "**" + escape(event.rsn) + "** would have been followed by " + pet + ", but already has one."
					: "**" + escape(event.rsn) + "** has a funny feeling they're being followed by " + pet + ".");
				embed.put("color", COLOR_PET);
				if (event.source != null)
				{
					fields.add(field("Source", escape(event.source), true));
				}
				iconId = event.itemId;
				break;
			default:
				break;
		}

		if (!fields.isEmpty())
		{
			embed.put("fields", fields);
		}
		if (iconId != null && iconId > 0)
		{
			Map<String, Object> thumbnail = new LinkedHashMap<String, Object>();
			thumbnail.put("url", ICON_BASE + iconId + ".png");
			embed.put("thumbnail", thumbnail);
		}
		Map<String, Object> author = new LinkedHashMap<String, Object>();
		author.put("name", limit(event.rsn, 250));
		embed.put("author", author);
		Map<String, Object> footer = new LinkedHashMap<String, Object>();
		footer.put("text", "Runetracker");
		embed.put("footer", footer);

		List<Object> embeds = new ArrayList<Object>();
		embeds.add(embed);
		Map<String, Object> allowed = new LinkedHashMap<String, Object>();
		allowed.put("parse", new ArrayList<Object>());
		Map<String, Object> root = new LinkedHashMap<String, Object>();
		root.put("username", "Runetracker");
		root.put("allowed_mentions", allowed);
		root.put("embeds", embeds);
		return gson.toJson(root);
	}

	private static String lootDescription(TrackedEvent event)
	{
		StringBuilder sb = new StringBuilder("**").append(escape(event.rsn)).append("** received:");
		int shown = 0;
		for (TrackedEvent.Stack stack : event.items)
		{
			if (shown++ >= MAX_ITEM_LINES)
			{
				sb.append("\n…and ").append(event.items.size() - MAX_ITEM_LINES).append(" more");
				break;
			}
			sb.append("\n• ").append(format(stack.quantity)).append(" × ").append(escape(stack.name));
			if (stack.total() > 0)
			{
				sb.append(" (").append(format(stack.total())).append(" gp)");
			}
		}
		return limit(sb.toString(), MAX_DESCRIPTION);
	}

	private static Integer mostValuableId(TrackedEvent event)
	{
		Integer best = null;
		long bestValue = -1;
		for (TrackedEvent.Stack stack : event.items)
		{
			if (stack.total() > bestValue)
			{
				bestValue = stack.total();
				best = stack.id;
			}
		}
		return best;
	}

	private static Map<String, Object> field(String name, String value, boolean inline)
	{
		Map<String, Object> field = new LinkedHashMap<String, Object>();
		field.put("name", name);
		field.put("value", limit(value, 1000));
		field.put("inline", inline);
		return field;
	}

	static String format(long number)
	{
		return String.format(Locale.US, "%,d", number);
	}

	/** Escapes Discord markdown so names show as typed. */
	static String escape(String text)
	{
		if (text == null)
		{
			return "";
		}
		return text.replaceAll("([\\\\*_~`|>])", "\\\\$1");
	}

	static String limit(String text, int max)
	{
		if (text == null)
		{
			return "";
		}
		return text.length() <= max ? text : text.substring(0, max - 1) + "…";
	}
}
