package com.runetracker.companion;

import java.util.ArrayList;
import java.util.List;

/**
 * One thing worth reporting, in a form both the Runetracker server JSON and the Discord embed are built from.
 */
public final class TrackedEvent
{
	public enum Type
	{
		LOOT,
		COLLECTION_LOG,
		PET
	}

	/** One stack of a loot drop. {@code priceEach} is the client's GE price, or 0 when it has none. */
	public static final class Stack
	{
		public final int id;
		public final int quantity;
		public final String name;
		public final long priceEach;

		public Stack(int id, int quantity, String name, long priceEach)
		{
			this.id = id;
			this.quantity = quantity;
			this.name = name;
			this.priceEach = priceEach;
		}

		public long total()
		{
			return Math.max(0, priceEach) * quantity;
		}
	}

	public final Type type;
	public final String rsn;
	public final String eventId;
	/** Where it came from, such as "Vorkath". May be null. */
	public String source;
	public String category;
	public Integer killCount;
	public final List<Stack> items = new ArrayList<Stack>();
	/** Collection log item or pet name. May be null for a pet. */
	public String itemName;
	/** Item id for the icon, when it could be found. */
	public Integer itemId;
	/** Collection log slots filled and available. Null when the game has not told us. */
	public Integer completed;
	public Integer total;
	public boolean duplicate;

	public TrackedEvent(Type type, String rsn, String eventId)
	{
		this.type = type;
		this.rsn = rsn;
		this.eventId = eventId;
	}
}
