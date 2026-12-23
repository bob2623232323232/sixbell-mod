# Sixbell Studios

Client-side Fabric mod: one panel (RIGHT SHIFT) with money / team / auction trackers,
a 3D armor-trim preview, goals, Discord bot + chat bridge, badges and custom themes.

## What's new in 1.6.0
- **Discord bot:** `/bal`, `/team`, `/price <item>`, `/deals` and `/goal`. Money commands need your user ID and only you see the reply.
- **Automatic updates** (Discord > Updates): money changes, cheap `/ah` listings, goals reached and a summary every 15, 30 or 60 minutes. Off until you switch them on.
- **Name symbol:** yours is always on. Other people see it only when a badge server address is set, and nothing is sent without one.

## What's new in 1.5.5
- Updated the mod's description to match what is in it.

## What's new in 1.5.4
- The balance check no longer switches itself off when the server blocks commands in combat. It tries again.
- Removed the Combo tab and combo tracking.
- Simpler theme maker: pick a background, a colour and an effect.
- Settings has four pages: Main, Money, Look and Tabs.

## What's new in 1.5.3
- Fewer hotkeys: Refresh balance, Refresh team, Bot on / off and Money HUD on / off.

## What's new in 1.5.2
- Removed the Players, Voice Chat, Training, Season, Server, Keybinds and Symbols tabs.
- Hotkeys are now in Options > Controls > Key Binds, under Sixbell Studios.

## What's new in 1.5.1
- Saves can no longer leave a half-written file. A file that won't load is kept as `*.broken-<time>`.
- Money adverts (giveaways, sales, votes...) are no longer read as your balance.
- A mistyped command no longer switches the balance check off.
- Whispers are no longer uploaded to Discord (`dc.private=true` in `config/trim-studio.properties` to include them).
- The bot token moved to `config/sixbell-DISCORD-TOKEN-do-not-share.txt`.
- Badge server: redeploy `server/worker.js`. Optional: add a rate limit binding named `LIMIT`.
- Removed unused code.

## What's new in 1.3.0
- **Keybinds tab:** set your own hotkeys for tabs, balance, team, trim copy, the bot and the money HUD. Esc clears one.
- **Custom themes:** *Surprise me*, *Match accent* and clickable colour swatches.
- **Easy bot setup:** Discord > Bot: *Make bot*, *Paste*, *Invite*, *Video*. The channel box accepts a copied channel link.
- **Settings > Quick:** the common switches on one page.
- **Player badges:** see who else uses Sixbell Studios (name tag, tab list).

### Badge server (one time, free)
1. Cloudflare dashboard > Workers & Pages > create a Worker, paste `server/worker.js`, deploy.
2. Storage & Databases > D1 > create a database, then bind it to the Worker with the variable name `DB`.
3. In game: Settings > Quick, paste the Worker address. Friends do the same with the same address.

The server trusts whatever UUID it is sent, so treat badges as decoration, not proof.

## Season tab: Rewind
- **Rewind to a point in time.** Season tab > *Rewind* (top right). Pick 24h / 3d / 7d / 14d / 30d, or type your own (`10d`, `36h`, `2w`),
  and the server's data is cut back to that moment: balance, auction and teammate readings from before it are removed, newer ones stay,
  and the season start moves to that time (so "day N" and "This season" are right). Tick what to include; it shows how much stays and goes first.
  Combo, Goals and Roster have no dates, so if ticked they reset to zero.
- **Undo rewind.** Every rewind saves a backup first (`servers/<server>/rewind-backups/`, last 5 kept); *Undo rewind* puts the data back as it was
  just before (anything recorded since is lost; goals are not part of it).

## What's new in 1.2.0
- **/bal check: Auto / Once / Off.** Settings > Money > *Balance check*. *Auto* asks every few seconds (as before), *Once* asks one time each time you join a
  server, *Off* never sends it. The **R** button on Overview always reads your balance once, whatever the mode. Teammates have *Only check once per join* too (Settings > Team).
- **Goals follow your money.** New goals are `$ live` by default: their progress is your balance on the server you made them on (targets like `5m`, `250k`).
  Click the `$` on a goal to make it a manual counter again. The Overview ring follows your nearest unfinished `$` goal.
- **Teams are per server.** Every server keeps its own teammates (`config/esscodes/servers/<server>/teammates.json`). The team you had before moves to the
  first server you join after updating.
- **Custom themes.** Settings > Custom: pick the 5 colours (hex) and a background effect, watch the whole panel change live, then *Save and use theme*.
  Your themes show first in Settings > Theme. *Copy code* / *Paste code* shares a theme as one line (`SBT1;...`).
- **`money` folder.** The game folder now gets `money/` with `all-servers.txt`, one stats file per server (balance, today, 7 / 30 days, peak, low, total gained and spent,
  biggest gain, team, goals) and a `-history.csv` with every reading. Switch it off in Settings > Money > *Save money files*.
- **New icons**: every tab icon redrawn as a clean 16x16 set, plus a new mod icon.
- **Settings reworked**: Money page (balance mode, HUD, goal), Trackers page (auction + combo), Team page, a *Reset display settings* button, and the bottom button
  now saves settings (or saves the theme on the Custom page).

## What's new in 1.1.3 (and 1.1.2, 1.1.1)
- **No /bal? It stops.** If a server says "unknown command" for `/bal` (or never answers it 3 times in a row), the balance
  and teammate trackers stop sending commands and the money HUD hides. The state resets when you join another server, and
  the **R** button on Overview / Team tries again.
- **Bank helper removed for now** (menu, settings page and hooks). `BankHelper.java` is still in the source; call
  `BankHelper.register()` and `BankHelper.tick(mc)` from `EssCodesClient` to bring it back.
- **All icons redrawn**: tab icons (swords for Combo, bar chart for Overview, target for Training, ...), a new mod icon (an orange "S", no bell),
  and the swords on the Combo card. The sidebar keeps its round logo (no bell).
- **Settings > Tabs**: switch any tab on or off (Settings itself always stays on). Number-key shortcuts, the dock, the wheel and the tab row all follow it.
- **Training**: three new pages. *Track* (keep the cursor on a moving dot for 20s), *Memory* (repeat a growing number sequence on the keys 1-9) and *Burst* (10 second click test).
- Balance settings page now only has the Goal and the Track balance switch (command, regex, interval and hide-reply boxes removed; defaults are used).
- Fixes: other players' chat lines containing `$` are no longer read as your balance; a combo timeout of 0 no longer breaks the bar.

## What's new in 1.1.0
- **Money HUD can be turned off**: Settings > Trackers > "Show the money HUD" (also pop-ups and HUD corner).
- **Trim combos**: Trims tab > *Editing* row (Helmet / Chest / Legs / Boots / All). Each piece gets its own armor, pattern
  (Vex and all 18 patterns) and material. Copy gives the `/give` for the piece you are editing.
- **3D head** in the top-right of the panel (live player model, turns towards your cursor).
- **Bank helper reworked**: panel sits beside the chest (no more covering the bank at big GUI scales), the bank is
  recognised by its contents even if the title isn't "bank", bags are matched by name or item id (comma separated),
  and new **Wool / Anvil / Bag** buttons let you click the slot or bag once to teach it.

## Building
`gradle build` (Java 21). The jar is `build/libs/sixbell-studios-<version>.jar`.

## Minecraft versions
This source is written against **Minecraft 1.21.11** (Fabric, intermediary names). Other versions need their own build:
- 1.21.5 - 1.21.8: GUI input and key-binding categories use the older signatures (changed in 1.21.9).
- 26.1+: Minecraft is unobfuscated, so the whole source must move from intermediary names to Mojang names
  and the build to the new Loom plugin.
Publish each build with only the game version it was compiled for.

## Publishing to Modrinth
1. Create the project on modrinth.com (Mod, Fabric, client-side, MIT).
2. GitHub repo > Settings: secret `MODRINTH_TOKEN`, variable `MODRINTH_ID`.
3. Actions > *publish-modrinth* > Run workflow (or publish a GitHub release).
