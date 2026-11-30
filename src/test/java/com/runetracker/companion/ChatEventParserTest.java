package com.runetracker.companion;

import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Assert;
import org.junit.Test;

public class ChatEventParserTest
{
	private static final Gson GSON = new Gson().newBuilder().disableHtmlEscaping().serializeNulls().create();

	@Test
	public void collectionLogStripsColorTags()
	{
		ChatNotice notice = ChatEventParser.parse("New item added to your collection log: <col=ff0000>Twisted bow");
		Assert.assertEquals(ChatNotice.Kind.COLLECTION_LOG, notice.kind);
		Assert.assertEquals("Twisted bow", notice.name);
		Assert.assertFalse(ChatNotice.looksLikePet(notice.name));
	}

	@Test
	public void petMessagesAndPetCollectionItems()
	{
		Assert.assertFalse(ChatEventParser.parse("You have a funny feeling like you're being followed").duplicate);
		Assert.assertEquals(ChatNotice.Kind.PET, ChatEventParser.parse("You feel something weird sneaking into your backpack").kind);
		ChatNotice duplicate = ChatEventParser.parse("You have a funny feeling like you would have been followed");
		Assert.assertTrue(duplicate.duplicate);
		Assert.assertTrue(ChatNotice.looksLikePet("Pet snakeling"));
		Assert.assertTrue(ChatNotice.looksLikePet("Baby mole"));
	}

	@Test
	public void killCountMatchesTheLootSource()
	{
		ChatNotice raid = ChatEventParser.parse("Your completed Chambers of Xeric count is: 1,234.");
		Assert.assertEquals(ChatNotice.Kind.KILL_COUNT, raid.kind);
		Assert.assertEquals(Integer.valueOf(1234), raid.count);
		Assert.assertTrue(ChatEventParser.sourcesMatch("Chambers of Xeric", raid.name));

		ChatNotice boss = ChatEventParser.parse("Your Zulrah kill count is: 50");
		Assert.assertEquals("Zulrah", boss.name);
		Assert.assertEquals(Integer.valueOf(50), boss.count);
		Assert.assertFalse(ChatEventParser.sourcesMatch("Cow", boss.name));
	}

	@Test
	public void serverUrlRejectsDiscordWebhooksAndAppendsTheEventPath()
	{
		Assert.assertEquals(
			"https://tracker.example.com/api/v1/events",
			ServerUrl.eventUrl("https://tracker.example.com/")
		);
		Assert.assertEquals(
			"https://tracker.example.com/api/v1/events",
			ServerUrl.eventUrl("https://tracker.example.com/api/v1/events")
		);
		Assert.assertNull(ServerUrl.eventUrl("https://discord.com/api/webhooks/1/token"));
		Assert.assertNull(ServerUrl.eventUrl(""));
	}

	@Test
	public void eventJsonOmitsPricesAndKeepsUnknownValueItems()
	{
		String json = EventJson.loot(
			GSON,
			"Zezima",
			"abc12345",
			"Tombs of Amascut",
			"event",
			60,
			Collections.singletonList(new int[]{27277, 1}),
			Collections.singletonList("Osmumten's fang")
		);
		Assert.assertTrue(json.contains("\"v\":1"));
		Assert.assertTrue(json.contains("\"type\":\"loot\""));
		Assert.assertTrue(json.contains("\"id\":27277"));
		Assert.assertTrue(json.contains("Osmumten's fang"));
		Assert.assertFalse(json.contains("price"));
		Assert.assertTrue(EventJson.worthSending(0, 1, 50_000));
		Assert.assertFalse(EventJson.worthSending(100, 1, 50_000));
		Assert.assertTrue(EventJson.worthSending(40_000, 2, 50_000));

		String pet = EventJson.pet(GSON, "Zezima", "pet12345", "Pet snakeling", null, false);
		Assert.assertTrue(pet.contains("\"type\":\"pet\""));
		Assert.assertTrue(pet.contains("\"duplicate\":false"));
		Assert.assertEquals(2, Arrays.asList(json, pet).size());
	}
}
