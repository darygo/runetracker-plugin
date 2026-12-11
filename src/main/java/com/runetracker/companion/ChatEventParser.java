package com.runetracker.companion;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Collection log, pet, and kill-count lines from the game chat.
 * Color tags such as {@code <col=ff0000>} are stripped before matching.
 */
public final class ChatEventParser
{
	private static final Pattern COLLECTION_LOG = Pattern.compile("^New item added to your collection log: (.+)$");
	private static final Pattern KILL_COUNT = Pattern.compile("^Your (.+?) kill count is:? ([\\d,]+)\\.?$");
	private static final Pattern COMPLETION_COUNT = Pattern.compile("^Your completed (.+?) count is:? ([\\d,]+)\\.?$");

	private static final Pattern UNTRADEABLE_DROP = Pattern.compile("^Untradeable drop: (.+)$");
	private static final Pattern CLAN_PET = Pattern.compile(
		"^(?<user>[\\w\\s-]+?) (?:has a funny feeling like .+ followed|feels something weird sneaking into .+ backpack|feels like .+ acquired something special): (?:(?<pet>.+?) at .+|(?<pet2>.+?))\\.?$");
	private static final String POPUP_TITLE = "Collection log";
	private static final String POPUP_PREFIX = "New item:";

	private ChatEventParser()
	{
	}

	public static ChatNotice parse(String raw)
	{
		if (raw == null)
		{
			return ChatNotice.none();
		}
		String message = stripTags(raw);
		if (message.isEmpty())
		{
			return ChatNotice.none();
		}

		if (message.equals("You have a funny feeling like you're being followed"))
		{
			return ChatNotice.pet(false);
		}
		if (message.equals("You feel something weird sneaking into your backpack"))
		{
			return ChatNotice.pet(false);
		}
		if (message.equals("You have a funny feeling like you would have been followed"))
		{
			return ChatNotice.pet(true);
		}

		Matcher collection = COLLECTION_LOG.matcher(message);
		if (collection.matches())
		{
			return ChatNotice.collectionLog(collection.group(1).trim());
		}

		Matcher untradeable = UNTRADEABLE_DROP.matcher(message);
		if (untradeable.matches())
		{
			return ChatNotice.untradeableDrop(untradeable.group(1).trim());
		}

		Matcher kill = KILL_COUNT.matcher(message);
		if (kill.matches())
		{
			return ChatNotice.killCount(kill.group(1).trim(), parseCount(kill.group(2)));
		}
		Matcher completion = COMPLETION_COUNT.matcher(message);
		if (completion.matches())
		{
			return ChatNotice.killCount(completion.group(1).trim(), parseCount(completion.group(2)));
		}
		return ChatNotice.none();
	}

	/**
	 * Parses a clan broadcast such as "Zezima has a funny feeling like he's being followed: Pet snakeling at 1,000
	 * killcount." Returns {@link ChatNotice#none()} for anything else.
	 */
	public static ChatNotice parseClanBroadcast(String raw)
	{
		if (raw == null)
		{
			return ChatNotice.none();
		}
		Matcher matcher = CLAN_PET.matcher(stripTags(raw));
		if (!matcher.matches())
		{
			return ChatNotice.none();
		}
		String pet = matcher.group("pet") != null ? matcher.group("pet") : matcher.group("pet2");
		return ChatNotice.clanPet(matcher.group("user").trim(), pet.trim());
	}

	/**
	 * Parses the on-screen popup the game shows when the new-addition setting is set to popup. The title is
	 * "Collection log" and the body is "New item:" followed by the item name.
	 */
	public static ChatNotice parsePopup(String title, String body)
	{
		if (title == null || body == null || !POPUP_TITLE.equalsIgnoreCase(stripTags(title)))
		{
			return ChatNotice.none();
		}
		String text = stripTags(body);
		if (!text.startsWith(POPUP_PREFIX))
		{
			return ChatNotice.none();
		}
		String item = text.substring(POPUP_PREFIX.length()).trim();
		return item.isEmpty() ? ChatNotice.none() : ChatNotice.collectionLog(item);
	}

	public static boolean sourcesMatch(String lootSource, String killCountSource)
	{
		String left = normalize(lootSource);
		String right = normalize(killCountSource);
		if (left.isEmpty() || right.isEmpty())
		{
			return false;
		}
		return left.equals(right) || left.contains(right) || right.contains(left);
	}

	static String stripTags(String raw)
	{
		return raw.replace('\u00a0', ' ')
			.replaceAll("<col=[0-9a-fA-F]*>", "")
			.replaceAll("(?i)</col>", "")
			.replaceAll("<[^>]+>", "")
			.replaceAll("\\s+", " ")
			.trim();
	}

	private static String normalize(String value)
	{
		return value == null ? "" : value.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim().toLowerCase();
	}

	private static int parseCount(String digits)
	{
		return Integer.parseInt(digits.replace(",", ""));
	}
}
