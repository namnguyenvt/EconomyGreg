# EconomyGreg 1.0.1-rc3

Minecraft Java 1.20.1 • Forge 47.4.13 • TerraFirmaGreg Modern 0.13.21 • Java 17

## Install

1. Extract the outer ZIP. Close Minecraft. Back up the entire world and work in a separate CurseForge profile.
2. Move all older EconomyGreg jars, including economygreg-dev.jar, out of mods. Put ONLY the JAR from the distribution's mods folder in the instance's mods folder. Install the same JAR on a dedicated server and each client. No separate KubeJS files are needed.
3. Start with a disposable survival world with cheats on. Check Mods for EconomyGreg and run /economygreg balance. If you upgrade a Stage 2 or RC1 world, the first save after a change upgrades the accounts file. To downgrade, restore the whole pre-upgrade backup.
4. In survival run /economygreg admin give @s 500 then /economygreg withdraw 10 3. Expect three bronze coins and 470 credits. Run /economygreg deposit 10 3 to restore 500. Open /economygreg market and buy one item with a left click. Sell the same unmodified item in the second row. The spread costs money.

Currencies. Hover to check the action. Left-click to withdraw or deposit a single note or coin. Use survival mode. For bulk actions use a denomination token and a count from 1 through 64.

| Item | Denomination tokens |
| --- | --- |
| Notes | 100, 50, 20, 10, 5 |
| Dollar coins | 2, 1 |
| Cent coins | 50c, 20c, 10c, 5c |

~~~text
/economygreg aud admin give @s 188.85
/economygreg aud balance
/economygreg aud withdraw 100 1
/economygreg aud withdraw 50c 2
/economygreg aud deposit 50c 2
/economygreg aud pay Steve 12.55
/economygreg aud admin take @s 5.00
~~~

Use a player name in place of Steve. Admin give and take require level 2. Enter dollar amounts without a currency symbol. For physical cash, 50 means a $50 note and 50c means a fifty-cent coin. Redeem a high note then withdraw smaller denominations to make change.

## Original credit commands

All commands start with /economygreg. Angle brackets indicate values, omit them when typing.

| Suffix | Effect |
| --- | --- |
| balance | Wallet, savings and loan due |
| history | Last 12 changes for this UUID, oldest first |
| pay <online player> <credits> | Transfer from your wallet to another player |
| withdraw <denomination> <count> | Convert credits into physical coins |
| deposit <denomination> <count> | Redeem ordinary coins from inventory |
| market | Open the global market |
| bank | Open ATM |
| bank save <credits> | Move wallet funds into savings |
| bank draw <credits> | Move unlocked savings to wallet |
| bank borrow <credits> | Take one secured loan |
| bank repay | Repay all principal and accrued interest from wallet |
| admin give <online player> <credits> | Create credits, permission level 2 |
| admin take <online player> <credits> | Remove credits, permission level 2 |
| admin shop | Spawn a stationary villager clerk at your position, permission level 2 |

Amounts are positive integers. Coin counts run from 1 through 64. Denominations are copper 1, bronze 10, silver 100, gold 1000 and platinum 10000. The denomination argument is numeric. Items can be carried, dropped, traded and lost. There is no crafting or metal-to-coin minting. Operators, creative players and other mods able to create items must be trusted. Creative and spectator players cannot exchange items at the counter. Only unmodified stacks in the hotbar and main inventory qualify. Keep tools, custom NBT and named goods separate.

## Market and banking

Left-click a button once. Hover for a quote. The top row buys one unit, the second sells one. The book shows your account. The same prices apply at every clerk and terminal across dimensions. The shop has 64 units of each good initially and capacity 128. Buying raises scarcity, selling increases supply. Prices are rounded up from base × (192 − stock) / 128. The bid is 70% of the post-sale ask rounded down, minimum 1. A stale price is declined. No passive restocking. Players replenish stock by selling, and the NPC market can issue credits for goods. This is an open money supply.

| TFG item ID | Base credits |
| --- | ---: |
| tfc:straw | 3 |
| tfc:jute_fiber | 8 |
| tfc:fire_clay | 14 |
| tfc:burlap_cloth | 48 |
| gtceu:wood_plate | 6 |
| gtceu:copper_plate | 60 |
| gtceu:bronze_plate | 90 |
| gtceu:steel_plate | 180 |
| gtceu:rubber_plate | 105 |

Missing IDs are skipped. If none exist, the market trades vanilla wheat, iron and gold. The integration uses item registry IDs and conditional recipes. It does not require GregTech power or modify TFC metalworking.

The ATM top row withdraws individual coins, second row deposits. The right-hand buttons save 100, draw 100, borrow 50 or repay in full. Use commands for precise amounts. Borrowing locks twice the principal in savings until full repayment. One loan per player. Simple interest is 1% per completed 24,000 overworld game ticks, rounded up on total interest, capped at 30%. This uses loaded server time, independent of TFC calendar settings. Savings do not pay interest. Example: save 200, borrow 100, repay 102 after two days. Keep funds for interest.

## Machines and shopkeepers

Both blocks are passive. Right-click to open a three-row vanilla container interface. Commands offer the same services remotely. Interact with an admin-spawned clerk using an empty hand. Only villagers tagged economygreg.shop are affected. To remove the nearest clerk within five blocks as an operator use /kill @e[type=minecraft:villager,tag=economygreg.shop,distance=..5,sort=nearest,limit=1].

Craft in a 3×3 grid. Fill seven slots with plates, leaving the centre and bottom middle open. Put tfc:brass_mechanisms in the centre and gtceu:wood_plate below it. Use gtceu:steel_plate for the ATM or gtceu:bronze_plate for the terminal. For Forge without TFC, substitute iron or copper ingots, redstone and a chest respectively. For quick testing use /give @s economygreg:atm or /give @s economygreg:trading_terminal.

## Development

Open the EconomyGreg folder with build.gradle in IntelliJ IDEA. Set Project SDK and Gradle JVM to JDK 17. Use the included Gradle 8.8 wrapper. First sync requires network access to Forge, Maven Central, Mojang and Gradle.

~~~powershell
.\gradlew.bat clean test build
.\gradlew.bat runClient
.\gradlew.bat deployTFG "-PtfgInstance=C:\Path\To\Your\TFG-Dev"
~~~

Close the game before deployment. Move the release JAR out of mods first. The deployment task creates economygreg-dev.jar. The light development client does not include TFG. ForgeGradle could not resolve in the packaging environment. This release used an alternate Java 17 compilation and Forge remapping path. See TESTING.md for scope.

Source in src/main/java/dev/economygreg. EconomyGreg registers commands and events. Exchange implements coins, stations and menus. Ledger handles wallet balances. EconomyData persists schema 3 at data/economygreg_accounts.dat in the world. Bank, Market and StackPlan contain the business rules. Change the quoted values in Exchange.goods for a custom economy. Run the tests after modifying the rules.
