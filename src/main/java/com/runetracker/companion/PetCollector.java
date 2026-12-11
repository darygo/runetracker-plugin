package com.runetracker.companion;

/**
 * Gathers the pieces of one pet drop before it is reported.
 * <p>
 * The game announces a pet with a "funny feeling" line, but the pet's name arrives separately and not always first:
 * as a collection log line or popup, an "Untradeable drop:" line, or a clan broadcast. This waits a few game ticks
 * for the name, then reports the pet with it, or without it if none showed up. It has no RuneLite dependencies so
 * it can be unit tested.
 */
public final class PetCollector
{
	/** Ticks (0.6 s each) to wait for a name after the "funny feeling" line. */
	public static final int MAX_WAIT_TICKS = 5;
	/** Ticks to wait for the "funny feeling" line when only a pet name has been seen. */
	static final int PET_LINE_GRACE_TICKS = 2;

	/** A finished pet drop. {@code name} is null when the game never told us. */
	public static final class Result
	{
		public final String name;
		public final boolean duplicate;

		Result(String name, boolean duplicate)
		{
			this.name = name;
			this.duplicate = duplicate;
		}
	}

	private boolean pending;
	private boolean sawPetLine;
	private boolean duplicate;
	private String name;
	private boolean nameFromClan;
	private int startTick;
	private int nameTick;

	/** The "You have a funny feeling..." line. */
	public void onPetLine(boolean duplicateDrop, int tick)
	{
		if (!pending)
		{
			start(tick);
		}
		sawPetLine = true;
		duplicate = duplicateDrop;
		startTick = tick;
	}

	/**
	 * A pet name from a collection log line or popup, or an "Untradeable drop:" line. Ignored unless it is a pet.
	 * Before the "funny feeling" line has been seen only listed pet names count; after it, look-alike names do too.
	 */
	public void onName(String candidate, int tick)
	{
		boolean accepted = pending && sawPetLine ? PetNames.isPet(candidate) : PetNames.isKnownPet(candidate);
		if (!accepted || nameFromClan)
		{
			return;
		}
		if (!pending)
		{
			start(tick);
		}
		name = candidate.trim();
		nameTick = tick;
	}

	/** A clan broadcast about our own pet. Its name wins over the other sources. */
	public void onClanName(String petName, int tick)
	{
		if (petName == null || petName.trim().isEmpty() || !pending)
		{
			// A clan broadcast alone, without a pet line, is not a drop we saw.
			return;
		}
		name = petName.trim();
		nameFromClan = true;
		nameTick = tick;
	}

	public boolean isPending()
	{
		return pending;
	}

	/**
	 * Call once per game tick. Returns the finished pet drop when it is ready, otherwise null.
	 */
	public Result poll(int tick)
	{
		if (!pending)
		{
			return null;
		}
		int waited = tick - startTick;
		boolean ready;
		if (sawPetLine)
		{
			ready = name != null ? tick > nameTick && waited >= 1 : waited >= MAX_WAIT_TICKS;
		}
		else
		{
			// Only a name so far: give the pet line a moment to show up and merge with it.
			ready = waited >= PET_LINE_GRACE_TICKS;
		}
		if (!ready)
		{
			return null;
		}
		Result result = new Result(name, duplicate);
		reset();
		return result;
	}

	public void reset()
	{
		pending = false;
		sawPetLine = false;
		duplicate = false;
		name = null;
		nameFromClan = false;
		startTick = 0;
		nameTick = 0;
	}

	private void start(int tick)
	{
		pending = true;
		sawPetLine = false;
		duplicate = false;
		name = null;
		nameFromClan = false;
		startTick = tick;
		nameTick = tick;
	}
}
