package com.runetracker.companion;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the version 1 JSON body with the client's injected Gson. Prices are intentionally absent.
 */
public final class EventJson
{
	private EventJson()
	{
	}

	public static String loot(Gson gson, String rsn, String eventId, String source, String category, Integer killCount, List<int[]> items, List<String> names)
	{
		Map<String, Object> loot = new LinkedHashMap<String, Object>();
		loot.put("source", source);
		loot.put("killCount", killCount);
		if (category != null)
		{
			loot.put("category", category);
		}
		List<Object> rows = new ArrayList<Object>();
		for (int i = 0; i < items.size(); i++)
		{
			int[] item = items.get(i);
			Map<String, Object> row = new LinkedHashMap<String, Object>();
			row.put("id", item[0]);
			row.put("quantity", item[1]);
			row.put("name", names.get(i));
			rows.add(row);
		}
		loot.put("items", rows);
		return document(gson, "loot", rsn, eventId, "loot", loot);
	}

	public static String collectionLog(Gson gson, String rsn, String eventId, String itemName, String source)
	{
		Map<String, Object> entry = new LinkedHashMap<String, Object>();
		entry.put("itemName", itemName);
		if (source != null)
		{
			entry.put("source", source);
		}
		return document(gson, "collection_log", rsn, eventId, "collectionLog", entry);
	}

	public static String pet(Gson gson, String rsn, String eventId, String petName, String source, boolean duplicate)
	{
		Map<String, Object> entry = new LinkedHashMap<String, Object>();
		if (petName != null)
		{
			entry.put("petName", petName);
		}
		if (source != null)
		{
			entry.put("source", source);
		}
		entry.put("duplicate", duplicate);
		return document(gson, "pet", rsn, eventId, "pet", entry);
	}

	public static boolean worthSending(long clientPriceEach, int quantity, int minimum)
	{
		if (quantity < 1)
		{
			return false;
		}
		if (clientPriceEach <= 0)
		{
			return true;
		}
		long total = (long) clientPriceEach * quantity;
		return total >= minimum;
	}

	private static String document(Gson gson, String type, String rsn, String eventId, String field, Map<String, Object> payload)
	{
		Map<String, Object> root = new LinkedHashMap<String, Object>();
		root.put("v", 1);
		root.put("type", type);
		root.put("rsn", rsn);
		root.put("eventId", eventId);
		root.put(field, payload);
		return gson.toJson(root);
	}
}
