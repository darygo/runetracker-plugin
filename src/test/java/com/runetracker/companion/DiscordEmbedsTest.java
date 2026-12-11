package com.runetracker.companion;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.Assert;
import org.junit.Test;

public class DiscordEmbedsTest
{
	private static final Gson GSON = new Gson().newBuilder().disableHtmlEscaping().serializeNulls().create();

	private static JsonObject embed(TrackedEvent event)
	{
		JsonObject root = GSON.fromJson(DiscordEmbeds.build(GSON, event), JsonObject.class);
		Assert.assertEquals(0, root.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
		JsonArray embeds = root.getAsJsonArray("embeds");
		Assert.assertEquals(1, embeds.size());
		return embeds.get(0).getAsJsonObject();
	}

	@Test
	public void lootEmbedListsItemsValueAndKillCount()
	{
		TrackedEvent event = new TrackedEvent(TrackedEvent.Type.LOOT, "Zezima", "id");
		event.source = "Vorkath";
		event.killCount = 1234;
		event.items.add(new TrackedEvent.Stack(11286, 1, "Draconic visage", 5_000_000));
		event.items.add(new TrackedEvent.Stack(995, 100, "Coins", 1));
		JsonObject embed = embed(event);
		Assert.assertEquals("Loot from Vorkath", embed.get("title").getAsString());
		String description = embed.get("description").getAsString();
		Assert.assertTrue(description.contains("Draconic visage"));
		Assert.assertTrue(description.contains("5,000,000 gp"));
		Assert.assertEquals(DiscordEmbeds.ICON_BASE + "11286.png", embed.getAsJsonObject("thumbnail").get("url").getAsString());
		Assert.assertEquals("1,234", embed.getAsJsonArray("fields").get(0).getAsJsonObject().get("value").getAsString());
		Assert.assertEquals("Zezima", embed.getAsJsonObject("author").get("name").getAsString());
	}

	@Test
	public void collectionLogEmbedShowsTheSlotWhenKnown()
	{
		TrackedEvent event = new TrackedEvent(TrackedEvent.Type.COLLECTION_LOG, "Zezima", "id");
		event.itemName = "Twisted bow";
		event.completed = 651;
		event.total = 1692;
		JsonObject embed = embed(event);
		Assert.assertTrue(embed.get("description").getAsString().contains("Twisted bow"));
		Assert.assertEquals("651 / 1,692", embed.getAsJsonArray("fields").get(0).getAsJsonObject().get("value").getAsString());
		Assert.assertFalse(embed.has("thumbnail"));

		event.completed = null;
		Assert.assertFalse(embed(event).has("fields"));
	}

	@Test
	public void petEmbedHandlesAMissingNameAndDuplicates()
	{
		TrackedEvent event = new TrackedEvent(TrackedEvent.Type.PET, "Zezima", "id");
		JsonObject unnamed = embed(event);
		Assert.assertEquals("New pet", unnamed.get("title").getAsString());
		Assert.assertTrue(unnamed.get("description").getAsString().contains("a pet"));

		event.itemName = "Vorki";
		event.duplicate = true;
		JsonObject duplicate = embed(event);
		Assert.assertEquals("Duplicate pet drop", duplicate.get("title").getAsString());
		Assert.assertTrue(duplicate.get("description").getAsString().contains("Vorki"));
	}

	@Test
	public void markdownIsEscapedAndLongListsAreCut()
	{
		Assert.assertEquals("a\\_b\\*c", DiscordEmbeds.escape("a_b*c"));
		TrackedEvent event = new TrackedEvent(TrackedEvent.Type.LOOT, "Zezima", "id");
		for (int i = 0; i < 40; i++)
		{
			event.items.add(new TrackedEvent.Stack(i + 1, 1, "Item number " + i, 0));
		}
		String description = embed(event).get("description").getAsString();
		Assert.assertTrue(description.contains("and 25 more"));
		Assert.assertTrue(description.length() <= 3500);
		Assert.assertEquals(8, DiscordEmbeds.limit("123456789", 8).length());
	}
}
