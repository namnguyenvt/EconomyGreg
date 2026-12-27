# Release checks • 1.0.0-rc2

## Completed in the packaging environment

- Compiled at Java 17 language and bytecode level with Eclipse ECJ against named Minecraft 1.20.1 server classes and Forge 47.4.13 libraries. Remapped for production using Forge Auto Renaming Tool 1.0.8 and MCP 1.20.1-20230612.114412. No game binaries are distributed.
- All 26 JUnit tests passed twice, once with named classes and again against the remapped distribution JAR with corresponding remapped tests. Includes compressed NBT, migration, atomic payment failures, 100 simulated accounts over 100,000 transfer attempts, secured debt, capped interest, stock limits, stale prices, history and inventory planning.
- Checked 253 distinct field and method references under net/ and dev/ against the compiled files and runtime class libraries. No unresolved references. Validated JSON, TOML, ZIP integrity and referenced vanilla texture names.

Five additional tests cover the AUD denominations and their $188.85 total, exact decimal parsing, payment and overdraft handling, cash stack values and RC1 migration. All eleven models and English names were checked in the JAR.

## Pending in Minecraft

Start with a fresh wallet. Grant 188.85 AUD, withdraw one of each denomination, check zero, then deposit them and check 188.85. Verify the original credit balance has not changed. Check model rendering, the ATM currency switch and restart persistence.

No authenticated client or live multiplayer session was launched. The normal Gradle workflow was blocked by ForgeGradle dependency resolution. These are the remaining acceptance checks before using a permanent world.

1. Start a clean Forge profile and then TFG 0.13.21. Check logs/latest.log for registry, recipe and model errors. Check coins and both block models and recipes. Confirm the market rows correspond to accessible TFG items.
2. Run the README quick test. Try shift-click, drag, number keys, double-click, dropping and a full backpack. Verify no icon can be taken and failed transactions leave wallet and inventory unchanged. Walk out of range of an open station.
3. Start a disposable dedicated server with two survival players. Verify non-operators cannot give or take. Give A 500 credits, pay B 125, and check A 375 and B 125. Check both histories. Test negative amounts, self-payment and overdraft.
4. Open the same market twice. Buy steel with A and click a stale quote with B. Check B's balance remains unchanged if the price changed. Reopen, then buy and sell. Verify every terminal and clerk agrees on stock.
5. Save 200, borrow 100 and attempt to draw locked funds. Advance actual game ticks and check interest. Save, restart and verify accounts, loan, market and NPC. Verify shared balances after death and dimension travel. Try the same account in a different world.
6. Install on a copy of a Stage 2 world. Compare balances before and after saving, exiting and reopening. Check pack interactions, including recipes removed by local scripts, TFC stack metadata and inventory-management mods.

## Limits

World SavedData and player inventories save separately. A crash or partial backup restore can desynchronise cash and wallet. Back up the complete world consistently. The rolling 12-entry history is not a durable audit log. Creative item creation or third-party item duplication can affect supply. This candidate has no external database or anti-duplication service. Features use in-game currency only.
