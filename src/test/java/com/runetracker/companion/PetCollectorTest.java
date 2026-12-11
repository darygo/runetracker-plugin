package com.runetracker.companion;

import org.junit.Assert;
import org.junit.Test;

public class PetCollectorTest
{
	@Test
	public void sendsWithoutANameAfterTheWait()
	{
		PetCollector pets = new PetCollector();
		pets.onPetLine(false, 10);
		for (int tick = 10; tick < 10 + PetCollector.MAX_WAIT_TICKS; tick++)
		{
			Assert.assertNull("tick " + tick, pets.poll(tick));
		}
		PetCollector.Result result = pets.poll(10 + PetCollector.MAX_WAIT_TICKS);
		Assert.assertNotNull(result);
		Assert.assertNull(result.name);
		Assert.assertFalse(result.duplicate);
		Assert.assertFalse(pets.isPending());
		Assert.assertNull(pets.poll(40));
	}

	@Test
	public void usesTheCollectionLogNameThatFollows()
	{
		PetCollector pets = new PetCollector();
		pets.onPetLine(false, 10);
		pets.onName("Pet snakeling", 10);
		Assert.assertNull(pets.poll(10));
		PetCollector.Result result = pets.poll(11);
		Assert.assertEquals("Pet snakeling", result.name);
	}

	@Test
	public void usesANameThatArrivedBeforeThePetLine()
	{
		PetCollector pets = new PetCollector();
		pets.onName("Vorki", 10);
		pets.onPetLine(false, 11);
		Assert.assertNull(pets.poll(11));
		PetCollector.Result result = pets.poll(12);
		Assert.assertEquals("Vorki", result.name);
		Assert.assertNull(pets.poll(13));
	}

	@Test
	public void clanBroadcastNameWins()
	{
		PetCollector pets = new PetCollector();
		pets.onPetLine(false, 10);
		pets.onName("Pet snakeling", 10);
		pets.onClanName("Pet snakeling (clan)", 10);
		pets.onName("Baby mole", 11);
		Assert.assertEquals("Pet snakeling (clan)", pets.poll(11).name);
	}

	@Test
	public void clanBroadcastAloneIsIgnored()
	{
		PetCollector pets = new PetCollector();
		pets.onClanName("Vorki", 10);
		Assert.assertFalse(pets.isPending());
	}

	@Test
	public void duplicateIsKept()
	{
		PetCollector pets = new PetCollector();
		pets.onPetLine(true, 10);
		PetCollector.Result result = null;
		for (int tick = 10; result == null && tick < 30; tick++)
		{
			result = pets.poll(tick);
		}
		Assert.assertTrue(result.duplicate);
		Assert.assertNull(result.name);
	}

	@Test
	public void aNameAloneReportsAKnownPetAfterAShortGrace()
	{
		PetCollector pets = new PetCollector();
		pets.onName("Olmlet", 10);
		Assert.assertTrue(pets.isPending());
		Assert.assertNull(pets.poll(11));
		Assert.assertEquals("Olmlet", pets.poll(12).name);
	}

	@Test
	public void lookAlikesDoNotRaiseAPetOnTheirOwn()
	{
		PetCollector pets = new PetCollector();
		pets.onName("Baby impling jar", 10);
		pets.onName("Twisted bow", 10);
		Assert.assertFalse(pets.isPending());

		// but once the game said a pet dropped, the looser match is fine
		pets.onPetLine(false, 20);
		pets.onName("Baby impling jar", 20);
		Assert.assertEquals("Baby impling jar", pets.poll(21).name);
	}

	@Test
	public void resetDropsPendingWork()
	{
		PetCollector pets = new PetCollector();
		pets.onPetLine(false, 10);
		pets.reset();
		Assert.assertFalse(pets.isPending());
		Assert.assertNull(pets.poll(20));
	}
}
