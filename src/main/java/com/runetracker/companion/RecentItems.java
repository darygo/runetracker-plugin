package com.runetracker.companion;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Remembers which collection log items were just handled so the chat line and the popup for the same item are only
 * reported once. No RuneLite dependencies, so it can be unit tested.
 */
public final class RecentItems
{
	/** About 6 seconds. The popup can lag the chat line by a few ticks. */
	public static final int WINDOW_TICKS = 10;

	private final Map<String, Integer> seen = new HashMap<String, Integer>();

	/**
	 * @return true the first time an item is seen inside the window, false for the repeat
	 */
	public boolean firstSighting(String itemName, int tick)
	{
		String key = itemName.trim().toLowerCase(Locale.ROOT);
		seen.values().removeIf(at -> tick - at > WINDOW_TICKS || tick < at);
		if (seen.containsKey(key))
		{
			return false;
		}
		seen.put(key, tick);
		return true;
	}

	public void clear()
	{
		seen.clear();
	}
}
