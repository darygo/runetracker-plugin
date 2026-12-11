# Runetracker

Posts your big drops, new collection log slots and pets to our clan's Discord. It can do that through the clan's Runetracker server, straight to a Discord webhook, or both.

## How it works

- When you get loot, a new collection log item or a pet, the plugin builds a small message about it.
- **Runetracker server (default):** the message goes to the clan's server. The server checks that your RSN is on the clan's tracked list, prices the drop from the OSRS Wiki, and posts it in the clan Discord. Which Discord channel each type of event goes to is set by the clan admins on the server, so you don't need to configure anything.
- **Discord webhook (optional):** if you paste a Discord webhook URL, the plugin posts an embed to that channel itself. No server is needed. You can turn the server off and use only the webhook.

## Setup

1. Install **Runetracker** from the Plugin Hub.
2. Open its settings and turn on **Send events**. Nothing is sent until you do.
3. Make sure the **Loot Tracker** plugin is on, since that's where loot comes from.
4. For collection log posts, turn on at least one of the in-game settings *Collection log - New addition notification* (the chat line) or *Collection log - New addition popup*. Either one works. If both are off and Runetracker is sending collection log items, the plugin tells you once per session in game chat.
5. For pet names, it helps to turn on *Loot drop notifications* and *Untradeable loot notifications* in the same in-game settings. Without them the pet is still posted, just sometimes without its name.
6. Ask a clan admin to add your RSN with `/track` in Discord if they haven't already (server option).

### Using only a Discord webhook

1. In Discord: channel settings > Integrations > Webhooks > New Webhook > Copy Webhook URL.
2. In the plugin settings, open **Discord webhook (optional)** and paste the URL into **Discord webhook URLs**. Put one URL per line to post to several channels.
3. Turn off **Send to Runetracker server** if you don't use a server.
4. Optionally paste different URLs into the **Loot**, **Collection log** or **Pet** override boxes to send that type of event to its own channel. An override replaces the main URLs for that type only.

The webhook URL is like a password: anyone who has it can post in that channel. Don't share it outside the clan. If it leaks, delete the webhook in Discord and make a new one. Only `https://discord.com/api/webhooks/...` style URLs (and the discordapp.com, canary.discord.com and ptb.discord.com equivalents) are accepted. Anything else is ignored.

## Settings

| Setting | What it does |
| --- | --- |
| Server URL | The clan's server. Must be `https://` (plain `http://` only works for `localhost`, for testing). Leave it as is unless your clan runs its own Runetracker. |
| Clan code | Optional. Only needed if your server asks for one. |
| Send events | Main switch for everything below. Off by default. |
| Send to Runetracker server | On by default. Turn off to use only Discord webhooks. |
| Send loot / collection log / pets | Pick what gets sent. |
| Local loot filter | Skips loot worth less than this (GE value) before sending. Default 50,000. Applies to the server and to webhooks. |
| Discord webhook URLs | Optional. One per line. |
| Loot / Collection log / Pet webhook override | Optional. Send that type of event to these URLs instead of the main ones. |

## What is detected, and how

- **Loot** comes from the Loot Tracker plugin's loot events.
- **Collection log** items are read from the game's "New item added to your collection log" chat line, and from the on-screen popup when the game setting is set to popup. If both appear for the same item it is only sent once. Whether the chat box is open, closed or filtered doesn't matter, because the plugin reads the game's messages and not what's drawn on screen. The only requirement is that at least one of the two in-game settings above is on. If both are off, the game doesn't announce new slots at all, so no plugin can see them. When the game has provided them, Discord embeds also show the slot count ("651 / 1,692"). The slot count is only known when the game has sent your collection log totals, which usually means you've opened the Character Summary tab once since logging in.
- **Pets** are detected from the game's "funny feeling" messages. The plugin then waits up to about 3 seconds (5 game ticks) for the pet's name, taken from the collection log line or popup, an "Untradeable drop:" line, or the clan broadcast about your own pet. If no name shows up the pet is sent without one.

## What gets sent

Only your own events, and only while **Send events** is on:

- your RSN
- the item IDs, names and quantities of the drop, plus the source (like "Vorkath") and kill count if the game showed it
- collection log item names and pet names

For the **server**, that goes to the address in **Server URL** over HTTPS (or to `localhost` for testing). For **Discord webhooks**, the plugin sends the same details, formatted as a Discord embed, to the webhook URL(s) you entered. Embeds can also include item pictures (loaded by Discord from RuneLite's item image server), GE values from the RuneLite client's price list, and the collection log slot count. Mentions are switched off, so item or player names can't ping anyone.

Like any web request, the server or Discord can see your IP address. Nothing about other players is sent. If you disable the plugin, any request that is still waiting to be sent or retried is cancelled.

## Building

`./gradlew build` compiles the plugin and runs the unit tests.

## License

BSD 2-Clause, see [LICENSE](LICENSE).
