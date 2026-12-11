package com.runetracker.companion;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Assert;
import org.junit.Test;

public class WebhookUrlsTest
{
	private static final String ONE = "https://discord.com/api/webhooks/123456789/abc_DEF-ghi";
	private static final String TWO = "https://discordapp.com/api/webhooks/987654321/xyz";

	@Test
	public void acceptsDiscordWebhooks()
	{
		Assert.assertTrue(WebhookUrls.isValid(ONE));
		Assert.assertTrue(WebhookUrls.isValid(TWO));
		Assert.assertTrue(WebhookUrls.isValid("https://canary.discord.com/api/webhooks/1/t"));
		Assert.assertTrue(WebhookUrls.isValid(ONE + "?thread_id=42"));
	}

	@Test
	public void rejectsEverythingElse()
	{
		Assert.assertFalse(WebhookUrls.isValid("http://discord.com/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://discord.com.evil.example/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://evil.example/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://discord.com/api/other/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://discord.com/api/webhooks/1"));
		Assert.assertFalse(WebhookUrls.isValid("https://discord.com/api/webhooks/abc/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://user@discord.com/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://discord.com:8443/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("https://cdn.discord.com/api/webhooks/1/t"));
		Assert.assertFalse(WebhookUrls.isValid("not a url"));
	}

	@Test
	public void parsesOnePerLineAndSkipsJunkAndDuplicates()
	{
		String text = ONE + "\n\n  " + TWO + " \r\nhttps://evil.example/x\n" + ONE;
		Assert.assertEquals(Arrays.asList(ONE, TWO), WebhookUrls.parse(text));
		Assert.assertEquals(1, WebhookUrls.countInvalid(text));
		Assert.assertEquals(Collections.emptyList(), WebhookUrls.parse(null));
		Assert.assertEquals(Collections.emptyList(), WebhookUrls.parse("   "));
	}

	@Test
	public void overrideReplacesThePrimaryOnlyWhenItHasAValidUrl()
	{
		Assert.assertEquals(Collections.singletonList(TWO), WebhookUrls.resolve(ONE, TWO));
		Assert.assertEquals(Collections.singletonList(ONE), WebhookUrls.resolve(ONE, ""));
		Assert.assertEquals(Collections.singletonList(ONE), WebhookUrls.resolve(ONE, "https://evil.example/x"));
		Assert.assertEquals(Collections.emptyList(), WebhookUrls.resolve("", ""));
	}
}
