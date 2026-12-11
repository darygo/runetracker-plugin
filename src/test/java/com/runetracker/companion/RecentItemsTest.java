package com.runetracker.companion;

import org.junit.Assert;
import org.junit.Test;

public class RecentItemsTest
{
	@Test
	public void chatLineAndPopupForTheSameItemCountOnce()
	{
		RecentItems recent = new RecentItems();
		Assert.assertTrue(recent.firstSighting("Twisted bow", 100));
		Assert.assertFalse(recent.firstSighting("twisted bow ", 103));
		Assert.assertTrue(recent.firstSighting("Dragon claws", 103));
	}

	@Test
	public void theSameNameMuchLaterCountsAgain()
	{
		RecentItems recent = new RecentItems();
		Assert.assertTrue(recent.firstSighting("Ring of the gods", 100));
		Assert.assertTrue(recent.firstSighting("Ring of the gods", 100 + RecentItems.WINDOW_TICKS + 1));
	}

	@Test
	public void aTickCounterThatWentBackwardsDoesNotSuppress()
	{
		RecentItems recent = new RecentItems();
		Assert.assertTrue(recent.firstSighting("Ring of the gods", 5000));
		Assert.assertTrue(recent.firstSighting("Ring of the gods", 10));
	}
}
