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
	public void untradeableDropLineIsParsed()
	{
		ChatNotice notice = ChatEventParser.parse("<col=ef1020>Untradeable drop: Vorki</col>");
		Assert.assertEquals(ChatNotice.Kind.UNTRADEABLE_DROP, notice.kind);
		Assert.assertEquals("Vorki", notice.name);
	}

	@Test
	public void popupIsParsedLikeTheChatLine()
	{
		ChatNotice popup = ChatEventParser.parsePopup("Collection log", "New item:<br><br><col=ffffff>Chompy bird hat</col>");
		Assert.assertEquals(ChatNotice.Kind.COLLECTION_LOG, popup.kind);
		Assert.assertEquals("Chompy bird hat", popup.name);

		Assert.assertEquals(ChatNotice.Kind.NONE, ChatEventParser.parsePopup("Combat Task Completed!", "New item:<br>Nothing").kind);
		Assert.assertEquals(ChatNotice.Kind.NONE, ChatEventParser.parsePopup("Collection log", "Something else").kind);
		Assert.assertEquals(ChatNotice.Kind.NONE, ChatEventParser.parsePopup(null, null).kind);
		Assert.assertEquals(ChatNotice.Kind.NONE, ChatEventParser.parsePopup("Collection log", "New item:<br><br>").kind);
	}

	@Test
	public void clanBroadcastGivesUserAndPetName()
	{
		ChatNotice milestone = ChatEventParser.parseClanBroadcast("Zezima has a funny feeling like he's being followed: Pet snakeling at 1,000 killcount.");
		Assert.assertEquals(ChatNotice.Kind.CLAN_PET, milestone.kind);
		Assert.assertEquals("Zezima", milestone.user);
		Assert.assertEquals("Pet snakeling", milestone.name);

		ChatNotice plain = ChatEventParser.parseClanBroadcast("Iron Man feels something weird sneaking into his backpack: Baby mole");
		Assert.assertEquals(ChatNotice.Kind.CLAN_PET, plain.kind);
		Assert.assertEquals("Iron Man", plain.user);
		Assert.assertEquals("Baby mole", plain.name);

		Assert.assertEquals(ChatNotice.Kind.NONE, ChatEventParser.parseClanBroadcast("Zezima received a drop: Twisted bow (1,000,000 coins)").kind);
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
