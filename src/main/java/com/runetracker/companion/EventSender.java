package com.runetracker.companion;

import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Posts JSON with the client's injected OkHttpClient, and retries once after a short delay on a network error, 429,
 * 502 or 503. {@link #shutdown()} cancels the pending retries and any request still in flight.
 */
@Slf4j
public final class EventSender
{
	private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
	private static final long RETRY_SECONDS = 5L;

	private final OkHttpClient httpClient;
	private final ScheduledExecutorService executor;
	private final Set<ScheduledFuture<?>> retries = ConcurrentHashMap.newKeySet();
	private final Set<Call> inFlight = Collections.newSetFromMap(new ConcurrentHashMap<Call, Boolean>());
	private volatile boolean running = true;

	public EventSender(OkHttpClient httpClient, ScheduledExecutorService executor)
	{
		this.httpClient = httpClient;
		this.executor = executor;
	}

	/**
	 * @param clanCode optional X-Clan-Code header for the Runetracker server; null or empty for none
	 */
	public void post(String url, String json, String clanCode)
	{
		post(url, json, clanCode, false);
	}

	private void post(String url, String json, String clanCode, boolean isRetry)
	{
		if (!running)
		{
			return;
		}
		Request.Builder builder = new Request.Builder()
			.url(url)
			.post(RequestBody.create(JSON, json));
		if (clanCode != null && !clanCode.trim().isEmpty())
		{
			builder.header("X-Clan-Code", clanCode.trim());
		}
		Call call = httpClient.newCall(builder.build());
		inFlight.add(call);
		call.enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				inFlight.remove(call);
				if (running)
				{
					log.debug("Runetracker request failed: {}", e.getMessage());
					scheduleRetry(url, json, clanCode, isRetry);
				}
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				inFlight.remove(call);
				int status = response.code();
				response.close();
				if (status == 429 || status == 502 || status == 503)
				{
					scheduleRetry(url, json, clanCode, isRetry);
				}
				else if (status >= 400)
				{
					log.debug("Runetracker request rejected with HTTP {}", status);
				}
			}
		});
	}

	private void scheduleRetry(String url, String json, String clanCode, boolean isRetry)
	{
		if (isRetry || !running)
		{
			return;
		}
		ScheduledFuture<?>[] holder = new ScheduledFuture<?>[1];
		holder[0] = executor.schedule(() ->
		{
			retries.remove(holder[0]);
			post(url, json, clanCode, true);
		}, RETRY_SECONDS, TimeUnit.SECONDS);
		retries.add(holder[0]);
	}

	public void shutdown()
	{
		running = false;
		for (ScheduledFuture<?> retry : retries)
		{
			retry.cancel(false);
		}
		retries.clear();
		for (Call call : inFlight)
		{
			call.cancel();
		}
		inFlight.clear();
	}
}
