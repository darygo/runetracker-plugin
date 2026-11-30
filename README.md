# Runetracker

Posts your big drops, new collection log slots and pets to our clan's Discord, through the clan's Runetracker server.

## How it works

- When you get loot, a new collection log item or a pet, the plugin sends a small message about it to the clan's Runetracker server.
- The server checks that your RSN is on the clan's tracked list, prices the drop from the OSRS Wiki, and posts it in the clan Discord.
- The plugin never talks to Discord directly.

## Setup

1. Install **Runetracker** from the Plugin Hub.
2. Open its settings and turn on **Send events**. Nothing is sent until you do.
3. Make sure the **Loot Tracker** plugin is on, since that's where loot comes from.
4. For collection log posts, turn on the in-game setting *Collection log - New addition notification*.
5. Ask a clan admin to add your RSN with `/track` in Discord if they haven't already.

## Settings

| Setting | What it does |
| --- | --- |
| Server URL | The clan's server. Leave it as is unless your clan runs its own Runetracker. |
| Clan code | Optional. Only needed if your server asks for one. |
| Send events | Main switch. Off by default. |
| Send loot / collection log / pets | Pick what gets sent. |
| Local loot filter | Skips loot worth less than this (GE value) before sending. Default 50,000. |

## What gets sent

Only your own events, and only while **Send events** is on:

- your RSN
- the item IDs, names and quantities of the drop, plus the source (like "Vorkath") and kill count if the game showed it
- collection log item names and pet names

It goes to the server in **Server URL** over HTTPS. Like any web request, the server can see your IP address. Nothing about other players is sent.

## License

BSD 2-Clause, see [LICENSE](LICENSE).
