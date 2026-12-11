package com.runetracker.companion;

/**
 * A game-chat line this plugin knows how to forward.
 * Parsing stays free of the RuneLite client so it can be unit tested.
 */
public final class ChatNotice
{
	public enum Kind
	{
		NONE,
		COLLECTION_LOG,
		PET,
		KILL_COUNT,
		UNTRADEABLE_DROP,
		CLAN_PET
	}

	public final Kind kind;
	public final String name;
	public final Integer count;
	public final boolean duplicate;
	/** The player a clan broadcast is about; only set for {@link Kind#CLAN_PET}. */
	public final String user;

	private ChatNotice(Kind kind, String name, Integer count, boolean duplicate)
	{
		this(kind, name, count, duplicate, null);
	}

	private ChatNotice(Kind kind, String name, Integer count, boolean duplicate, String user)
	{
		this.kind = kind;
		this.name = name;
		this.count = count;
		this.duplicate = duplicate;
		this.user = user;
	}

	public static ChatNotice none()
	{
		return new ChatNotice(Kind.NONE, null, null, false);
	}

	public static ChatNotice collectionLog(String itemName)
	{
		return new ChatNotice(Kind.COLLECTION_LOG, itemName, null, false);
	}

	public static ChatNotice pet(boolean duplicate)
	{
		return new ChatNotice(Kind.PET, null, null, duplicate);
	}

	public static ChatNotice killCount(String source, int count)
	{
		return new ChatNotice(Kind.KILL_COUNT, source, count, false);
	}

	public static ChatNotice untradeableDrop(String itemName)
	{
		return new ChatNotice(Kind.UNTRADEABLE_DROP, itemName, null, false);
	}

	public static ChatNotice clanPet(String user, String petName)
	{
		return new ChatNotice(Kind.CLAN_PET, petName, null, false, user);
	}

	public static boolean looksLikePet(String itemName)
	{
		if (itemName == null)
		{
			return false;
		}
		String lower = itemName.toLowerCase();
		return lower.startsWith("pet ") || lower.startsWith("baby ") || lower.endsWith(" pet");
	}
}
