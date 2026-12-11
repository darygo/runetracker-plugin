package com.runetracker.companion;

import org.junit.Assert;
import org.junit.Test;

public class ServerUrlTest
{
	@Test
	public void appendsTheEventPath()
	{
		Assert.assertEquals("https://tracker.example.com/api/v1/events", ServerUrl.eventUrl("https://tracker.example.com/"));
		Assert.assertEquals("https://tracker.example.com/api/v1/events", ServerUrl.eventUrl("  https://tracker.example.com/api/v1/events "));
		Assert.assertEquals(
			"https://runetracker-clan-production.up.railway.app/api/v1/events",
			ServerUrl.eventUrl(RuneTrackerConfig.DEFAULT_SERVER_URL)
		);
	}

	@Test
	public void requiresHttpsExceptForLocalhost()
	{
		Assert.assertNull(ServerUrl.eventUrl("http://tracker.example.com"));
		Assert.assertNull(ServerUrl.eventUrl("ftp://tracker.example.com"));
		Assert.assertNull(ServerUrl.eventUrl("tracker.example.com"));
		Assert.assertEquals("http://localhost:3000/api/v1/events", ServerUrl.eventUrl("http://localhost:3000"));
		Assert.assertEquals("http://127.0.0.1:3000/api/v1/events", ServerUrl.eventUrl("http://127.0.0.1:3000"));
		Assert.assertNull(ServerUrl.eventUrl("http://localhost.evil.example.com"));
	}

	@Test
	public void refusesEmptyCredentialsAndDiscordHosts()
	{
		Assert.assertNull(ServerUrl.eventUrl(""));
		Assert.assertNull(ServerUrl.eventUrl(null));
		Assert.assertNull(ServerUrl.eventUrl("https://user:pw@tracker.example.com"));
		Assert.assertNull(ServerUrl.eventUrl("https://discord.com/api/webhooks/1/token"));
		Assert.assertNull(ServerUrl.eventUrl("https://ptb.discord.com/api/webhooks/1/token"));
		Assert.assertTrue(ServerUrl.problem("https://discord.com/api/webhooks/1/token").contains("Discord webhook"));
		Assert.assertNull(ServerUrl.problem("https://tracker.example.com"));
	}
}
