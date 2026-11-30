package com.runetracker.companion;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.plugins.loottracker.LootTrackerPlugin;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Slf4j
@PluginDescriptor(
	name = "Runetracker",
	description = "Sends your own loot, collection log unlocks, and pets to a Runetracker server you configure. Nothing is sent until you turn on Send events.",
	tags = {"loot", "collection", "pet", "clan"},
	enabledByDefault = false
)
@PluginDependency(LootTrackerPlugin.class)
public class RuneTrackerPlugin extends Plugin
{
	private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
	private static final long RECENT_MS = 20_000L;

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
	private final Set<ScheduledFuture<?>> retries = ConcurrentHashMap.newKeySet();
	private volatile boolean running;
	private boolean warnedBadUrl;
	private String recentSource;
	private long recentSourceAt;
	private String recentPetName;
	private long recentPetNameAt;
	private String recentKillSource;
	private int recentKillCount;
	private long recentKillAt;

	@Override
	protected void startUp()
	{
		gson = baseGson.newBuilder().disableHtmlEscaping().serializeNulls().create();
		warnedBadUrl = false;
		running = true;
		log.debug("Runetracker started");
	}

	@Override
	protected void shutDown()
	{
		running = false;
		for (ScheduledFuture<?> retry : retries)
		{
			retry.cancel(false);
		}
		retries.clear();
	}

	@Subscribe
	public void onChatMessage(ChatMessage chatMessage)
	{
		if (chatMessage.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		ChatNotice notice = ChatEventParser.parse(chatMessage.getMessage());
		if (notice.kind == ChatNotice.Kind.KILL_COUNT)
		{
			recentKillSource = notice.name;
			recentKillCount = notice.count;
			recentKillAt = System.currentTimeMillis();
			return;
		}
		if (!config.sendEvents())
		{
			return;
		}
		String rsn = localRsn();
		if (rsn == null)
		{
			return;
		}
		if (notice.kind == ChatNotice.Kind.COLLECTION_LOG)
		{
			rememberPetName(notice.name);
			if (config.sendCollectionLog())
			{
				send(EventJson.collectionLog(gson, rsn, eventId(), notice.name, recentSource()), false);
			}
			if (config.sendPets() && ChatNotice.looksLikePet(notice.name))
			{
				send(EventJson.pet(gson, rsn, eventId(), notice.name, recentSource(), false), false);
			}
		}
		else if (notice.kind == ChatNotice.Kind.PET && config.sendPets())
		{
			String petName = fresh(recentPetName, recentPetNameAt) ? recentPetName : null;
			send(EventJson.pet(gson, rsn, eventId(), petName, recentSource(), notice.duplicate), false);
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

		List<int[]> items = new ArrayList<int[]>();
		List<String> names = new ArrayList<String>();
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
			items.add(new int[]{id, quantity});
			names.add(name);
			if (ChatNotice.looksLikePet(name))
			{
				rememberPetName(name);
			}
		}
		if (items.isEmpty())
		{
			return;
		}

		Integer killCount = null;
		if (fresh(recentKillSource, recentKillAt) && ChatEventParser.sourcesMatch(event.getName(), recentKillSource))
		{
			killCount = recentKillCount;
		}
		String category = event.getType() == null ? null : event.getType().name().toLowerCase();
		send(EventJson.loot(gson, rsn, eventId(), event.getName(), category, killCount, items, names), false);
	}

	private void rememberPetName(String name)
	{
		if (ChatNotice.looksLikePet(name))
		{
			recentPetName = name;
			recentPetNameAt = System.currentTimeMillis();
		}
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

	private static String eventId()
	{
		return UUID.randomUUID().toString().replace("-", "");
	}

	private void send(String json, boolean retry)
	{
		String url = ServerUrl.eventUrl(config.serverUrl());
		if (url == null)
		{
			if (!warnedBadUrl)
			{
				warnedBadUrl = true;
				log.warn("Runetracker server URL is empty or not allowed. Discord webhook URLs are refused.");
			}
			return;
		}
		Request.Builder builder = new Request.Builder()
			.url(url)
			.post(RequestBody.create(JSON, json));
		String code = config.clanCode() == null ? "" : config.clanCode().trim();
		if (!code.isEmpty())
		{
			builder.header("X-Clan-Code", code);
		}
		okHttpClient.newCall(builder.build()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("Runetracker request failed: {}", e.getMessage());
				scheduleRetry(json, retry);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				int status = response.code();
				response.close();
				if (status == 429 || status == 502 || status == 503)
				{
					scheduleRetry(json, retry);
				}
				else if (status >= 400)
				{
					log.debug("Runetracker rejected an event with HTTP {}", status);
				}
			}
		});
	}

	private void scheduleRetry(String json, boolean retry)
	{
		if (retry || !running)
		{
			return;
		}
		ScheduledFuture<?>[] holder = new ScheduledFuture<?>[1];
		holder[0] = executor.schedule(() ->
		{
			retries.remove(holder[0]);
			if (running)
			{
				send(json, true);
			}
		}, 5, TimeUnit.SECONDS);
		retries.add(holder[0]);
	}

	@Provides
	RuneTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(RuneTrackerConfig.class);
	}
}
