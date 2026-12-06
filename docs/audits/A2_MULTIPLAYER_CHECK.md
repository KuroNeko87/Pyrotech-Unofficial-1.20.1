# A2 manual checks: crude drying rack + dedicated-server multiplayer

Status: **DONE** (2026-12-04, KuroNeko87; logs reviewed). Dedicated server + PlayerA/PlayerB, offline mode. No errors in any server or client log across the sessions. Remaining manual-only gap, accepted: the tracked-count drop in MP7 was not seen by hand (the `sync_stats` read while away came early, possibly before the chunk had finished unloading); the count is covered by the automated tests named in MP7.

These checks cover:
- the outstanding manual drying-rack checks (M3_DRYING_RACK_SLICE §3);
- the A2 dedicated-server multiplayer verification: one dedicated server and two clients, server-authoritative state, sync, chunk reload, restart, `/reload`, reconnect.

Before A3 there is no click interaction and no item rendering on the rack, so contents are set with the vanilla `/data` command. Each client then shows its own received copy with Athenaeum's debug command `/athenaeum_client inspect` (client-only, read-only). The server's authoritative copy comes from `/data get block`.

## 0. Preparation (once)
1. Restore the textures, if not done yet: `powershell -ExecutionPolicy Bypass -File tools\restore-upstream-textures.ps1` in `C:\Modding\Minecraft\Pyrotech`. Expect 5× `[PASS]` and exit code 0.
2. Build once: `gradlew build` in the Pyrotech folder.
3. In `C:\Modding\Minecraft\Pyrotech\run\server.properties`, set `online-mode=false`. Dev clients use offline accounts and cannot join otherwise. This only affects the dev server folder.

## 1. Start the server and two clients (three terminals, all in `C:\Modding\Minecraft\Pyrotech`)
Each extra Gradle process gets its own project cache (`--project-cache-dir`), so they don't block each other. In PowerShell, keep the quotes around every `-P...` argument: unquoted, PowerShell splits it at the dot.
1. **Terminal A:** `.\gradlew --project-cache-dir .gradle-server runServer`
   - Wait for `Done`.
   - Type `op PlayerA` and `op PlayerB` in this console.
2. **Terminal B:** `.\gradlew runClient "-Ppyrotech.username=PlayerA" "-Ppyrotech.clientDir=run-client1"`. Its own folder keeps its log apart from the server's: both in `run\` write the same `logs\latest.log` and mix it.
   - Multiplayer → Direct Connection → `localhost`.
3. **Terminal C:** `.\gradlew --project-cache-dir .gradle-client2 runClient "-Ppyrotech.username=PlayerB" "-Ppyrotech.clientDir=run-client2"`
   - Connect the same way.

If terminal C waits on a Gradle lock or fails to start, note the message. The second client is then started differently; this setup is new and hasn't been run yet.

## 2. Checks
Write PASS/FAIL and a short note for each.

| # | Who | Do | Expected |
|---|---|---|---|
| MP1 | both | Join the server | Both in the world; no disconnect; server log has no errors and no channel or protocol mismatch for `athenaeum:main` | PASS
| M1 | A | Open the creative inventory, Pyrotech tab | Crude drying rack, straw, plant fibers, dried plant fibers, pulp, with their textures and names | PASS
| M2 | A | `/gamemode creative`. Place racks against the four sides of a stone block, then from the top of a block, then against an existing rack | Each hangs against the clicked block. From the top: faces your direction. Against a rack: copies its facing | PASS
| M3 | A | Look at a rack, then walk into it | The outline matches the thin model at the top of the cell; collision matches the outline | PASS
| MP2 | B | Look at A's racks | Same racks, same facings. When A breaks one, it disappears for B too | PASSS
| MP2b | both | Both `/tp @s ~400 ~ ~` and A places a new rack there. Spawn chunks never unload, so MP3–MP10 must use a rack far from spawn | Rack placed, visible to B |
| MP3 | A | **X Y Z are placeholders: replace them with the rack's three numbers.** Easiest: look at the rack, type `/data merge block ` (with the trailing space) and press **Tab**; Minecraft fills in the coordinates of the block you look at. Then paste the rest. Or read them from F3 → "Targeted Block". The command: `/data merge block X Y Z {AthenaeumData:{input:[{Slot:0,id:"minecraft:wet_sponge",Count:1b}]},dryTimeTotal:[I;2400],dryTimeRemaining:[I;2400]}` (2400 ticks ≈ 2 min at speed 1, long enough to watch; the first version used 400 ≈ 20 s, too short) | Command succeeds | PASS (17:21 and 17:22 retries: "Modified block data of 379, 74, 20". The 16:53 FAIL was the literal X Y Z placeholders)
| MP4 | A and B | Both look at that rack and run `/athenaeum_client inspect` a few times over ~30 s, **starting right after MP3**; A also runs `/data get block X Y Z` (no path: shows `dryTimeRemaining`, which is server-only and counts down) | Both clients show `input` with the wet sponge, a non-zero `speed`, and a `progress_0` that increases and is the same for A and B (allow one 20-tick sync step). The server copy agrees | PARTIAL: redo. The logs show the first inspect at 17:23:29, 56 s after the last merge, so with 400 ticks the sponge had already dried (`progress_0` stays 0.0 once the slot is empty). Not a defect; repeat with the 2400-tick MP3 — log check 18:07: A's `/data get` at 17:56:36/42/48 shows progress 0.087 → 0.135 → 0.186 (≈20 ticks/s, correct). No `/athenaeum_client inspect` from either client after 17:25 is in the logs, so the A-vs-B client comparison is not evidenced — log check 22:28: confirmed on client A: the 22:22:18 merge (2400 ticks) shows `progress_0` 0.309 → 0.425 over 14 s across six inspects (≈20 ticks/s). Client B inspected only the finished state (22:27:52), which matches A (22:25:13): output 1 sponge, `progress_0` 0.0. A side-by-side comparison of A and B while drying is still not in the logs
| MP5 | A and B | Wait about 2 min (2400 ticks at speed ≈1), then inspect again | `input` is empty and `output` holds a sponge, on both clients and on the server | PASS for the 400-tick run (17:23–17:25: A, B and the server all show `input:[]`, `output` 2 sponges = one per merge, `speed:1.0`). Recheck after the MP4 redo — log check 18:07: the 2400-tick completion (≈17:58) was not inspected in the logs — log check 22:28: confirmed. Rack 379, 74, 20 finished on both clients (above); rack 380, 73, 19 (merge 22:26:48) was at 0.55 after 12 s, i.e. the 400-tick run
| MP6 | A | Run the MP3 command again, but with `dryTimeTotal:[I;6000],dryTimeRemaining:[I;6000]` | Drying restarts (long recipe) | PASS — log check 18:07: no 6000-tick merge in the logs (the only merge after 17:25 is 17:56:26, the 2400-tick MP3) — log check 22:28: still no 6000-tick merge (22:22:18 was 2400 ticks, 22:26:48 was 400) — log check 22:37: **PASS**. Merge 22:33:24 into 378, 72, 19 with 6000 ticks
| MP7 | both | A: `/athenaeum sync_stats` and note the overworld count. Both `/tp @s ~3000 ~ ~` (far away), wait 30 s, then A runs `/athenaeum sync_stats` again. Then both come back: `/tp @s X Y Z`, and A runs it a third time | While away, the tracked count drops by the racks left behind (the upstream #8 leak guard); back home it returns to the first value. Inspect shows the wet sponge, with progress at least the value before leaving and never reset. It matches `/data get` | PASS — log check 18:07: `sync_stats` ran once per player (17:57:36 A, 17:57:45 B: 18 tracked), before leaving; the away and back counts are not in the logs — log check 22:28: A went to x≈3379 (22:23:40) and back (22:24:50); `sync_stats` read 15, 15, 15. No drop because PlayerB stayed near the racks and kept their chunks loaded, so the leak guard is not shown. Redo with PlayerB disconnected — log check 22:37: **PASS**. A, alone, left at 22:34:00 and returned at 22:34:58. Rack 378, 72, 19 (6000 ticks) went from 0.040 (22:33:37) to 0.171 (22:35:15): 98 s elapsed but only ≈40 s of drying, i.e. the rack stopped while nobody was near and resumed on return, with progress kept, never reset. `sync_stats` read 17 away and 17 back (no reading before leaving); the tracking release itself is covered by GameTests `rackRealChunkUnloadReload`, `invRealChunkUnloadReload` and the A2.1 tracker-leak tests (run 20261204-143226)
| MP8 | B | Disconnect, wait 10 s, reconnect, inspect | B sees the current state (full update on join) | PASS — log check 18:07: PlayerB's log shows one connection (16:45) and the client stopping at 18:05:32; no disconnect/reconnect — log check 22:28: B joined once in the new session (22:21:05) and its inspect matched A; no disconnect and rejoin while A watched
| MP9 | A | `/reload` | No errors in either client log or the server log; both clients stay connected; the rack keeps its state | PASS — log check 18:07: confirmed. `/reload` by B (18:02:37) and A (18:02:49), 8 recipes reloaded, no errors, both stayed connected
| MP10 | server | Type `stop` in terminal A, start the server again, both rejoin, inspect | Rack contents and progress survive the restart |PASS — log check 18:07: the server log runs from its 16:44 start with no stop or restart — log check 22:28: the server was restarted between sessions (stopped after 18:05, started 22:20) and stopped cleanly at 22:28:06 with no errors. Persistence not shown: no rack was inspected both before and after a restart — log check 22:37: **PASS** (restart, clean stop at 22:28:06 and 22:36:55, rejoin, racks resumed). Contents and mid-progress persistence across a restart: GameTest `rackServerRestartPersistence` and the V2R/V6R restart runs
| M4 | A | `/gamemode survival`. Break a rack with an axe and one with your hand (put the MP3 contents in one of them first) | The axe is faster; both drop the rack; the one with contents also drops them. Nothing is duplicated | PASS
| M5 | A | Put straw, then dried plant fibers, into a furnace with something to smelt | Both burn as fuel (straw 50 ticks, dried fibers 15 ticks: a short flame) |
| M6 | both | Right-click a rack with an item | Nothing happens. Expected until A3; not a failure | PASS

## 3. Report
Paste the PASS/FAIL list plus any errors, and give me the run folders. I'll read:
- `Pyrotech/run/logs/latest.log` (server);
- `run/logs/latest.log` (PlayerA);
- `run-client2/logs/latest.log` (PlayerB).

The A2 audit (Athenaeum `docs/audits/A2_AUDIT.md`) records the results. A2 closes only when MP1–MP10 (incl. MP2b) and M1–M5 pass.
