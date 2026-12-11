package com.runetracker.companion;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Best-effort list of pet item names, used to tell a pet apart from the other items named in the same chat window.
 * A pet that is not listed is still reported, just without its name.
 */
public final class PetNames
{
	private static final Set<String> NAMES = new HashSet<String>(Arrays.asList(
		"abyssal orphan", "abyssal protector", "baby chinchompa", "baby mole", "baron", "beaver", "beef", "bloodhound",
		"bran", "butch", "callisto cub", "chompy chick", "dom", "giant squirrel", "hellpuppy", "herbi", "heron",
		"huberte", "ikkle hydra", "jal-nib-rek", "kalphite princess", "lil' creator", "lil' zik", "lil'viathan",
		"little nightmare", "maggot marquess", "moxi", "muphin", "nexling", "nid", "noon", "olmlet",
		"phoenix", "prince black dragon", "quetzin", "rift guardian", "rock golem", "rocky", "scorpia's offspring",
		"scurry", "skotos", "smol heredit", "smolcano", "soup", "sraracha", "tangleroot", "tiny tempor",
		"tumeken's guardian", "tzrek-jad", "venenatis spiderling", "vet'ion jr.", "vorki", "wisp", "yami", "youngllef"
	));

	private PetNames()
	{
	}

	/**
	 * Strict check: a listed pet, or an item named "Pet ...". Used when nothing but a name tells us a pet dropped, so
	 * look-alikes such as "Baby impling jar" cannot raise a false pet.
	 */
	public static boolean isKnownPet(String itemName)
	{
		if (itemName == null)
		{
			return false;
		}
		String lower = itemName.trim().toLowerCase(Locale.ROOT);
		return NAMES.contains(lower) || lower.startsWith("pet ");
	}

	/**
	 * Loose check, only used after the game has already said a pet dropped: also accepts "Baby ..." and "... pet".
	 */
	public static boolean isPet(String itemName)
	{
		if (itemName == null)
		{
			return false;
		}
		String lower = itemName.trim().toLowerCase(Locale.ROOT);
		return NAMES.contains(lower) || ChatNotice.looksLikePet(itemName);
	}
}
