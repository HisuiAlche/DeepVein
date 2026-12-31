# Deep Vein operator guide

## Before opening a hall

From 0.1.0-beta.2, players right-click a placed cabinet with an empty hand to sit down. There is no J-key practice mode or configuration switch to enable it. Control access to the hall and to cabinet items until opening day. Update clients too. Updating the server alone cannot remove local practice from older clients. The mod and the PC demo are both free. The PC demo runs without Minecraft.

## Accounting

The balls flying across the board are independent of the balance. Launching is free. The machine reserves the cost of a queued draw and commits it when that draw starts. Unstarted draws are refunded when the player leaves. There is no need to stop firing between spins.

By default a spin costs 75 balls. The machine uses available balls first. With a two-token stake it takes two tokens when there are too few balls and converts every 75 balls back to two tokens on settlement. Three rounds pay 450 balls and ten pay 1,500. The spin counter includes ST spins and resets when a win is announced or the business day changes. Changing players preserves the cabinet's counter.

Players with a full inventory can free space, leave the machine and run `/deepveinclaim`. Use `/deepveinhistory` for the last ten transactions.

## Cabinets and items

| Item ID | Use |
| --- | --- |
| `deepvein:machine` | Place a cabinet. The default setting is 3 and the stake is one token. |
| `deepvein:setting_key` | The owner can hold it in the main hand and right-click an empty machine to manage it. |
| `deepvein:token` | Default play and exchange currency. |
| `deepvein:counter` | Place directly above a machine. Right-click for daily and lifetime totals. The owner can sneak and right-click with the key to retrieve it. |
| `deepvein:exchange` | Trade for items and claim first-time rewards for streaks of 3, 7 and 10. |

Select settings 1–6 or stakes of 1, 2, 5 or 10 in single-currency mode. Resetting the day or removing a cabinet requires two presses in the management screen. A new day begins at 09:00 in Tokyo by default.

## Configuration

The first run creates `config/deepvein.ini` from the [example](../deepvein.example.ini). Existing files are preserved. Stop the server or quit single player, save the file as UTF-8 and restart.

- Under `[economy]`, choose 50, 75 or 150 for `balls_per_stake`. In single mode set `token` to a registered stackable item. Items with extra tags or modified data components cannot be used for payment.
- Under `[features]`, enable normal offers with `prize_exchange`, record streaks with `achievements` and allow first-time claims with `achievement_rewards`. All three default to true.
- Each `offer` in `[exchange]` lists an item ID, price and quantity. Use up to 36 entries. The currency cannot be a prize.
- Under `[spectator]`, choose a radius of 0–24 blocks and 4, 5 or 10 updates per second. Zero radius disables nearby audio and status displays. Set the 24-hour `reset_time` and named `time_zone` under `[hall]`.

## Multiple denominations

Replace only the economy section with the following example. Consider crafting and how readily the items can be obtained before using ordinary materials.

```ini
[economy]
currency_mode=denomination
currency_name=Coin
auto_exchange=true
balls_per_stake=75

[currency]
1=minecraft:iron_nugget
9=minecraft:iron_ingot
81=minecraft:iron_block

[bet]
allowed=1,9,81
default=1
```

Include denomination 1. Use distinct item IDs and make each higher denomination a multiple of the previous one. Auto exchange gives change. With it disabled, play requires the exact denomination and regular offers use units of one.

Before switching currency, settle every cabinet, resolve pending claims, stop the server and back up the configuration and world together. Missing currency registrations suspend payments. Check the logs and restore the original currency configuration to recover claims in another currency. A changed currency scheme or a disallowed saved stake resets a cabinet to the minimum stake.

## Language and maintenance

Each client selects its own language. Keep option names, values and item IDs unchanged. Choose a currency name your players can read. For access errors, check the seat, owner, settings key in the main hand and clearance above the cabinet. If payments stop, correct the option identified in the startup log and restart. Collect pending balances under the original currency settings. Back up the world and configuration together before updating or changing currency.
