package com.runetracker.companion;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.http.api.item.ItemPrice;
import okhttp3.OkHttpClient;

@Slf4j
@PluginDescriptor(
	name = "Runetracker",
	description = "Sends your own loot, collection log unlocks, and pets to a Runetracker server and/or Discord webhook you configure. Nothing is sent until you turn on Send events.",
	tags = {"loot", "collection", "pet", "clan", "discord", "webhook"}
)
public class RuneTrackerPlugin extends Plugin
{
	private static final long RECENT_MS = 20_000L;
	/** Ticks after login before the game settings are read. */
	private static final int SETTING_CHECK_DELAY_TICKS = 5;
	/** A varp change this soon after our own count is the game catching up, so it is not used to resync. */
	private static final int CLOG_RESYNC_QUIET_TICKS = 15;

	@Inject
	private Client client;

	@Inject
	private RuneTrackerConfig config;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OkHttpClient okHttpClient;

	@Inject
	private Gson baseGson;

	@Inject
	private ScheduledExecutorService executor;

	private Gson gson;
	private EventSender sender;
	private final PetCollector pets = new PetCollector();
	private final RecentItems recentItems = new RecentItems();

	private boolean warnedBadUrl;
	private boolean warnedBadWebhook;
	private boolean warnedClogSetting;
	private int loggedInTicks;
	private boolean popupStarted;

	private String recentSource;
	private long recentSourceAt;
	private String recentKillSource;
	private int recentKillCount;
	private long recentKillAt;

	/** Collection log slots filled, kept locally because the varp lags the chat line. -1 when unknown. */
	private int clogCompleted = -1;
	private int lastClogTick = -100;

	@Override
	protected void startUp()
	{
		gson = baseGson.newBuilder().disableHtmlEscaping().serializeNulls().create();
		sender = new EventSender(okHttpClient, executor);
		warnedBadUrl = false;
		warnedBadWebhook = false;
		warnedClogSetting = false;
		loggedInTicks = 0;
		popupStarted = false;
		clogCompleted = -1;
		pets.reset();
		recentItems.clear();
		log.debug("Runetracker started");
	}

	@Override
	protected void shutDown()
	{
		if (sender != null)
		{
			sender.shutdown();
			sender = null;
		}
		pets.reset();
		recentItems.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGGED_IN)
		{
			loggedInTicks = 0;
		}
		else if (state != GameState.HOPPING && state != GameState.LOADING)
		{
			loggedInTicks = 0;
			clogCompleted = -1;
			popupStarted = false;
			pets.reset();
			recentItems.clear();
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		loggedInTicks++;

		if (clogCompleted < 0)
		{
			int count = client.getVarpValue(VarPlayerID.COLLECTION_COUNT);
			if (count > 0)
			{
				clogCompleted = count;
			}
		}

		PetCollector.Result pet = pets.poll(client.getTickCount());
		if (pet != null)
		{
			sendPet(pet);
		}

		if (!warnedClogSetting && loggedInTicks >= SETTING_CHECK_DELAY_TICKS && loggedInTicks % 5 == 0)
		{
			warnIfCollectionLogSettingOff();
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarpId() == VarPlayerID.COLLECTION_COUNT
			&& client.getTickCount() - lastClogTick > CLOG_RESYNC_QUIET_TICKS
			&& event.getValue() > 0)
		{
			clogCompleted = event.getValue();
		}
		else if (event.getVarbitId() == VarbitID.OPTION_COLLECTION_NEW_ITEM && loggedInTicks >= SETTING_CHECK_DELAY_TICKS)
		{
			warnIfCollectionLogSettingOff();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if ("runetracker-events".equals(event.getGroup()) && loggedInTicks >= SETTING_CHECK_DELAY_TICKS)
		{
			warnIfCollectionLogSettingOff();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage chatMessage)
	{
		if (chatMessage.getType() == ChatMessageType.CLAN_MESSAGE)
		{
			ChatNotice clan = ChatEventParser.parseClanBroadcast(chatMessage.getMessage());
			if (clan.kind == ChatNotice.Kind.CLAN_PET && sameName(clan.user, localRsn()))
			{
				pets.onClanName(clan.name, client.getTickCount());
			}
			return;
		}
		if (chatMessage.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		int tick = client.getTickCount();
		ChatNotice notice = ChatEventParser.parse(chatMessage.getMessage());
		switch (notice.kind)
		{
			case KILL_COUNT:
				recentKillSource = notice.name;
				recentKillCount = notice.count;
				recentKillAt = System.currentTimeMillis();
				break;
			case COLLECTION_LOG:
				handleCollectionLog(notice.name);
				break;
			case UNTRADEABLE_DROP:
				pets.onName(notice.name, tick);
				break;
			case PET:
				pets.onPetLine(notice.duplicate, tick);
				break;
			default:
				break;
		}
	}

	/**
	 * The popup shown when the in-game new-addition setting is "popup". RuneLite's own Screenshot plugin reads it the
	 * same way: script 3346 starts the notification and script 3347 fires once the title and text are filled in.
	 */
	@Subscribe
	public void onScriptPreFired(ScriptPreFired event)
	{
		if (event.getScriptId() == ScriptID.NOTIFICATION_START)
		{
			popupStarted = true;
		}
		else if (event.getScriptId() == ScriptID.NOTIFICATION_DELAY)
		{
			boolean started = popupStarted;
			popupStarted = false;
			if (!started)
			{
				return;
			}
			ChatNotice popup = ChatEventParser.parsePopup(
				client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE),
				client.getVarcStrValue(VarClientID.NOTIFICATION_MAIN)
			);
			if (popup.kind == ChatNotice.Kind.COLLECTION_LOG)
			{
				handleCollectionLog(popup.name);
			}
		}
	}

	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		if (event.getName() != null)
		{
			recentSource = event.getName();
			recentSourceAt = System.currentTimeMillis();
		}
		if (!config.sendEvents() || !config.sendLoot() || event.getItems() == null)
		{
			return;
		}
		String rsn = localRsn();
		if (rsn == null)
		{
			return;
		}

		TrackedEvent tracked = new TrackedEvent(TrackedEvent.Type.LOOT, rsn, eventId());
		int minimum = Math.max(0, config.minimumClientValue());
		for (ItemStack stack : event.getItems())
		{
			int id = itemManager.canonicalize(stack.getId());
			int quantity = stack.getQuantity();
			long clientPrice = itemManager.getItemPrice(id);
			if (!EventJson.worthSending(clientPrice, quantity, minimum))
			{
				continue;
			}
			String name = itemManager.getItemComposition(id).getName();
			if (name == null || name.equals("null"))
			{
				name = "Item " + id;
			}
			tracked.items.add(new TrackedEvent.Stack(id, quantity, name, clientPrice));
			pets.onName(name, client.getTickCount());
		}
		if (tracked.items.isEmpty())
		{
			return;
		}

		tracked.source = event.getName();
		if (fresh(recentKillSource, recentKillAt) && ChatEventParser.sourcesMatch(event.getName(), recentKillSource))
		{
			tracked.killCount = recentKillCount;
		}
		tracked.category = event.getType() == null ? null : event.getType().name().toLowerCase();
		send(tracked);
	}

	private void handleCollectionLog(String itemName)
	{
		int tick = client.getTickCount();
		if (!recentItems.firstSighting(itemName, tick))
		{
			// The chat line and the popup both fired for this item.
			return;
		}
		lastClogTick = tick;
		if (clogCompleted >= 0)
		{
			clogCompleted++;
		}
		pets.onName(itemName, tick);

		if (!config.sendEvents() || !config.sendCollectionLog())
		{
			return;
		}
		String rsn = localRsn();
		if (rsn == null)
		{
			return;
		}
		TrackedEvent tracked = new TrackedEvent(TrackedEvent.Type.COLLECTION_LOG, rsn, eventId());
		tracked.itemName = itemName;
		tracked.source = recentSource();
		int total = client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MAX);
		if (total > 0 && clogCompleted > 0)
		{
			tracked.completed = clogCompleted;
			tracked.total = total;
		}
		tracked.itemId = findItemId(itemName);
		send(tracked);
	}

	private void sendPet(PetCollector.Result pet)
	{
		if (!config.sendEvents() || !config.sendPets())
		{
			return;
		}
		String rsn = localRsn();
		if (rsn == null)
		{
			return;
		}
		TrackedEvent tracked = new TrackedEvent(TrackedEvent.Type.PET, rsn, eventId());
		tracked.itemName = pet.name;
		tracked.duplicate = pet.duplicate;
		tracked.source = recentSource();
		if (pet.name != null)
		{
			tracked.itemId = findItemId(pet.name);
		}
		send(tracked);
	}

	/**
	 * Sends one event to the Runetracker server and/or the Discord webhook(s), as configured.
	 */
	private void send(TrackedEvent event)
	{
		EventSender out = sender;
		if (out == null || !config.sendEvents())
		{
			return;
		}

		if (config.sendToServer())
		{
			String problem = ServerUrl.problem(config.serverUrl());
			String url = problem == null ? ServerUrl.eventUrl(config.serverUrl()) : null;
			if (url == null)
			{
				if (!warnedBadUrl)
				{
					warnedBadUrl = true;
					log.warn("Runetracker server not used: {}", problem);
				}
			}
			else
			{
				out.post(url, serverJson(event), config.clanCode());
			}
		}

		List<String> hooks = WebhookUrls.resolve(config.discordWebhooks(), overrideFor(event.type));
		if (hooks.isEmpty())
		{
			warnAboutIgnoredWebhooks();
			return;
		}
		String body = DiscordEmbeds.build(gson, event);
		for (String hook : hooks)
		{
			out.post(hook, body, null);
		}
	}

	private String overrideFor(TrackedEvent.Type type)
	{
		switch (type)
		{
			case LOOT:
				return config.lootWebhooks();
			case COLLECTION_LOG:
				return config.collectionLogWebhooks();
			default:
				return config.petWebhooks();
		}
	}

	private void warnAboutIgnoredWebhooks()
	{
		if (warnedBadWebhook)
		{
			return;
		}
		int bad = WebhookUrls.countInvalid(config.discordWebhooks())
			+ WebhookUrls.countInvalid(config.lootWebhooks())
			+ WebhookUrls.countInvalid(config.collectionLogWebhooks())
			+ WebhookUrls.countInvalid(config.petWebhooks());
		if (bad > 0)
		{
			warnedBadWebhook = true;
			log.warn("Runetracker ignored {} Discord webhook URL(s): only https://discord.com/api/webhooks/<id>/<token> is accepted", bad);
		}
	}

	private String serverJson(TrackedEvent event)
	{
		switch (event.type)
		{
			case LOOT:
				List<int[]> items = new java.util.ArrayList<int[]>();
				List<String> names = new java.util.ArrayList<String>();
				for (TrackedEvent.Stack stack : event.items)
				{
					items.add(new int[]{stack.id, stack.quantity});
					names.add(stack.name);
				}
				return EventJson.loot(gson, event.rsn, event.eventId, event.source, event.category, event.killCount, items, names);
			case COLLECTION_LOG:
				return EventJson.collectionLog(gson, event.rsn, event.eventId, event.itemName, event.source);
			default:
				return EventJson.pet(gson, event.rsn, event.eventId, event.itemName, event.source, event.duplicate);
		}
	}

	/**
	 * Tells the player once per session, in game chat, when the game setting that produces collection log messages
	 * and popups is off.
	 */
	private void warnIfCollectionLogSettingOff()
	{
		if (warnedClogSetting || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (!config.sendEvents() || !config.sendCollectionLog())
		{
			return;
		}
		if (client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) != 0)
		{
			return;
		}
		warnedClogSetting = true;
		client.addChatMessage(
			ChatMessageType.CONSOLE,
			"",
			"Runetracker: new collection log items can't be reported while the in-game settings 'Collection log - New addition notification' and 'Collection log - New addition popup' are both off. "
				+ "Turn on either one in the game settings.",
			null
		);
	}

	/**
	 * Best-effort item id, for the Discord thumbnail only. Looks in the inventory and worn items first, then the
	 * client's price list. Returns null when it can't be found, and the embed just has no picture.
	 */
	private Integer findItemId(String itemName)
	{
		if (itemName == null || WebhookUrls.parse(config.discordWebhooks() + "\n" + config.lootWebhooks() + "\n"
			+ config.collectionLogWebhooks() + "\n" + config.petWebhooks()).isEmpty())
		{
			return null;
		}
		int[] containers = {InventoryID.INV, InventoryID.WORN};
		for (int containerId : containers)
		{
			ItemContainer container = client.getItemContainer(containerId);
			if (container == null)
			{
				continue;
			}
			for (Item item : container.getItems())
			{
				if (item.getId() > 0 && itemName.equalsIgnoreCase(itemManager.getItemComposition(item.getId()).getName()))
				{
					return itemManager.canonicalize(item.getId());
				}
			}
		}
		for (ItemPrice price : itemManager.search(itemName))
		{
			if (itemName.equalsIgnoreCase(price.getName()))
			{
				return price.getId();
			}
		}
		return null;
	}

	private String recentSource()
	{
		return fresh(recentSource, recentSourceAt) ? recentSource : null;
	}

	private boolean fresh(String value, long at)
	{
		return value != null && System.currentTimeMillis() - at < RECENT_MS;
	}

	private String localRsn()
	{
		if (client.getLocalPlayer() == null || client.getLocalPlayer().getName() == null)
		{
			return null;
		}
		String name = client.getLocalPlayer().getName().replace('\u00a0', ' ').trim();
		return name.isEmpty() ? null : name;
	}

	private static boolean sameName(String a, String b)
	{
		return a != null && b != null && a.replace('\u00a0', ' ').trim().equalsIgnoreCase(b.replace('\u00a0', ' ').trim());
	}

	private static String eventId()
	{
		return UUID.randomUUID().toString().replace("-", "");
	}

	@Provides
	RuneTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(RuneTrackerConfig.class);
	}
}
