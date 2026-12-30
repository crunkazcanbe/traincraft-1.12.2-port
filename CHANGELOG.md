# Changelog

## 4.5.14-1.12.2 - 2026-12-30

**This version was checked as a whole, not only where a bug was reported.** A test program now goes through every train, every piece of track, every recipe and every menu, and it is in the repository (`tools/railtest`) so it can run before each release. It found a lot more than the four open reports.

**The reports**
- **Fixed (#52): crash at startup with Redstone Flux.** Our jar carried old 1.7.10 copies of the energy classes, and Redstone Flux refuses to start next to those. They are gone, together with old copies of the NEI, ComputerCraft and OpenComputers classes. Generators, electric locomotives and the energy track now use Forge's own energy system, which other 1.12.2 power mods understand.
- **Fixed (#53): crash at startup with Railcraft.** The recipes for our extra tracks asked for Railcraft items by their old names. If a part is switched off in Railcraft's config, only that recipe is missing now. The same tracks lost their settings when a world was loaded, and some crashed the game when clicked without Railcraft: both fixed.
- **Fixed (#54): the PKP EU07 stood with its middle on the rear bogie.** 52 models bring their own position, turn and size, and the game never asked for it. 24 more locomotives stood in the wrong place: Class 44 (sideways), DH643, GM6C, U18B, U23B, Dash 8-40 (all four), Krauss-Maffei, RSD-15, CF7 (both), C415 (two), Beep, SW1, SW1200, SW1500, Alco S-2, Skookum, the two ILM electrics and the GE 25-ton. For the same reason the U18B, the U23B, the Dash 8-40s, the BNSF gondola and the D&RGW caboose were drawn upside down, and the EU07 and the Skookum tender faced backwards.
- **Fixed (#55): the Lava Tank Car had no texture.** Liveries numbered above 15 were ignored. That also hid 51 extra liveries on 13 trains (GP7, CF7, U18B, E7A, BR coaches and more). You can pick them with the paintbrush.

**Also found and fixed: trains**
- The body of the EMD F7A was invisible, only its bogies were drawn.
- Opening the menu of the UK Tanker or the UK Shunting Tender crashed the game. They had a tank of size 0; now 36 and 5 buckets.
- The Heavyweight Baggage car disappeared when the world was loaded again.
- Eight tank cars lost the items in their slots when the world was loaded again.
- Derailed flat cars fell through the ground, out of the world.
- Coaches with a separate front bogie were placed across the track in two of the four directions.
- Coupling cars that stood too close together threw them apart at over 100 km/h, often into a wreck. They now ease apart.
- Some tail cars shook behind the locomotive until they jumped off the track.
- A slow bump into a parked car, running north or south, could make the train disappear (listed as open in 4.5.13).
- Trains, tank cars, tenders and the diesel generator now take fluids from tanks and pipes of other mods, which never worked on 1.12.2. Fuel cans of other mods are given back empty instead of being swallowed. A running diesel also takes fuel from the tank car coupled to it; it never did.

**Also found and fixed: track and recipes**
- The embedded 29x29 turn could not be placed at all.
- The 29x29 left turn facing west threw trains off sideways. Pieces you have already laid are repaired when the world loads.
- At walking pace a train could throw a switch over under itself, and then run straight on or hop sideways.
- In worlds with nothing at 0, 0, 0 (the End, void worlds) long track pieces could not be placed properly, and breaking one could remove the block at 0, 0, 0.
- The three ballast slopes gave gravel slopes, Flint and Steel in the train workbench did not work, and the paintable driver jacket could not be crafted.

**What was checked**
- All 502 locomotives and cars, in all four directions: placed, coupled, pulled around a curve and back; then livery, menu, slots, fuel and tank, saving and loading, and derailed on the ground. Every one was drawn and measured, and I looked at the pictures.
- Every track piece that can be placed, raised and embedded, left and right, in all four directions: a locomotive with two wagons over it and back, slowly and at 40 km/h.
- All 666 recipes, all machines, and every menu, opened in the game.
- A server on regular Forge and on Cleanroom with Redstone Flux, CoFH Core, Thermal Expansion, Railcraft 12.1.0-beta-8, IC2, BuildCraft, Immersive Engineering and JEI, one at a time and all together. The game itself was started with all of them on regular Forge, and a world was played with all of them except Thermal Expansion on both.
- Trains parked with 4.5.13 were found and driven with this version.

**Not checked or still open**
- Play over a network with several people, and trains longer than three vehicles.
- Cleanroom with Thermal Expansion: the CodeChickenLib it needs (3.2.3.358) does not start on Java 25, which has nothing to do with Traincraft.
- Backing slowly (6 km/h) out of the side of a Very Large Switch, a car can still hop half a block sideways for a moment. It stays on the track.
- The 1x1 turn is a right angle in one block; long cars swing around it. A medium turn or switch still derails a train above about 33 km/h, on purpose.
- The train control blocks for ComputerCraft and OpenComputers have never worked in the 1.12.2 port and still do not.
- 18 trains have no recipe, the same as in 1.7.10. They are in the creative menu.

Existing worlds and trains keep working; nothing needs to be placed again. One thing can look different: trains that were drawn in the wrong place now stand where they belong, and the EU07 faces the other way.

Thanks to everyone who reported these.

## 4.5.13-1.12.2 - 2026-12-26

**Trains stay together and facing forward on every kind of track.** The front bogie of a locomotive is a separate, invisible entity with its own copy of the movement code. That copy had no curved slopes, diagonals or diamond crossings, so on those pieces the bogie stood still while the locomotive drove past it. The body and the bogie now share one piece of code that follows the line of the track.

- **Fixed (#51): 45-degree turns.** Locomotives turned round and stopped where the turn meets the diagonal. All four sizes, left and right, embedded too.
- **Fixed (#49): curved slopes.** Locomotives turned round and pulled away from their train, going up and down. Slow cars could also turn end for end on a curve when they rocked back a little.
- **Fixed (#46): derailing at low speed on the 32x32 turn (and other large turns).** Cars bumped into the collision boxes of the track they were running on, which counted as "hit an obstruction". Only blocks that are not track count as an obstacle on curves now. The speed limits for curves have not changed.
- **Fixed (#42): the diagonal side of the Medium 45 Degree Switch.** Trains stopped dead at the end of the switch when a diagonal track followed.
- **Fixed (#44): the other crossings.** Diamond, double diamond, diagonal and four-way crossings had the same bogie problem. The 90-degree crossing was already fixed in 4.5.10.
- **Fixed (#50): derailed trains floated above the ground.** They now rest on it, upright or on their side.
- **Fixed (#48): passengers sat half a block to the side in the GS4 coaches**, partly outside the car. The MILW and Rheingold coaches and the GWR brake van had the same fault.
- **Fixed (#47): dyeing a train used two dyes instead of one.**
- **Changed (#34): the Rerailing Frogs put a locomotive back the way it was lying** on a crossing, a curve or a diagonal, instead of along the direction the piece was placed in.
- **Should fix a crash at startup with Railcraft** when another mod registers its own "diesel" fluid. This one was not tested with Railcraft again; please tell me if you still see it.

**Still open:** a train that bumps very slowly (about 15 km/h) into a parked wagon can, in rare cases, get a broken position and disappear. Older versions have this too.

Existing worlds and trains keep working; nothing needs to be placed again.

Thanks to @happyburger23 for the very careful reports!

## 4.5.10-1.12.2 - 2026-12-16

- **Fixed (#41): train paint (livery) was lost after rejoining.** The server saved the livery, but the client never read it back when you joined again, so every train showed its default paint. The saved colour is used now.
- **Fixed (#43): steam and diesel locomotive heat was reset after rejoining.** The saved heat was loaded and then overwritten by a synced value that was still 0. Heat now survives leaving and rejoining (a locomotive that is still rolling when you leave is not kept rolling).
- **Fixed (#42): the Medium 45 Degree Switch (3x5) used the 90-degree switch model.** It now has its own 45-degree models (left and right, set and unset, embedded too), and they line up with its 3x5 footprint.
- **Fixed (#44): locomotives misbehaved on 90-degree crossings.** The front bogie was moved with collision on the crossing, dropped onto the crossing rail, lost speed and dragged the locomotive (wrong facing, lost front hitbox, couplings pulled apart). Locomotives now cross level and facing forward.
- **Fixed (#45): locomotives did not tilt on slopes.** The slope angle was sent in radians but used as degrees. Locomotives now lean with the track under them, measured over their wheelbase, so the tilt eases in at the foot and the crest of a slope instead of snapping.

Thanks to @happyburger23 and @NightScale5755 for the reports!

## 4.5.8-1.12.2 - 2026-12-09

- **Fixed (#33): locomotive sounds didn't play** (horn on H, idle and running sounds). The sound list pointed at `minecraft:sounds/...` instead of Traincraft's own files, and the sound events were never registered, so the server's "play this sound" message reached your game as an unknown sound. All 175 Traincraft sounds are registered now.
- **Fixed (#40): buffer stops counted as solid walls** (torches, levers and buttons stuck to them). The same went for signals, switch stands, poles, wig-wags and lanterns.
- **Fixed (#37): 45-degree turns and curved slopes were drawn half a block off, towards a corner.** They now start on the block you placed them on and line up with the track a train actually follows.
- **Fixed (#38): curved slopes had no embankment under them.** It's drawn again, using the texture of the block under the track (like the dynamic straight slopes).
- **Fixed (#39): embedded slopes, turns and switches were drawn with sleepers.** They use the embedded (road) look now, like the embedded straights.
- **Fixed (#35): cars on slopes were drawn floating above the track.** They now sit on the rails on straight and curved slopes.
- **Fixed: running cars rocked up and down** at the front and back on flat track (a tiny height wobble was being read as a hill).
- **Fixed (#36): cars in coupling mode derailed when they bumped together at low speed.** A car you are coupling only derails from a real slam (about 35 km/h with the default settings, set by `CollisionKmh` x 2.3 in the config).
- **Fixed (#34, part): trains derailed ("hit an obstruction") when leaving a 90-degree crossing at more than about 20 km/h.** Trains now cross at any speed the track allows.

Thanks to @happyburger23 for all eight reports and the screenshots!

## 4.5.7-1.12.2 - 2026-12-05

- **Fixed (#32): crash on startup with regular Forge** ("NoClassDefFoundError: train/common/api/Tender" / "signer information does not match"). A few compatibility helper classes were placed inside Forge's own `net.minecraftforge` packages. Regular Forge is signed and refuses outside classes in its packages, so the mod crashed while loading. They now live in Traincraft's own package. (Cleanroom doesn't check signatures, which is why it didn't show up in testing.)
- The version shown in the mod list now matches the release (it still said 4.5.5).

Thanks to @happyburger23 for the crash report!

## 4.5.6-1.12.2 - 2026-12-04

- **Fixed (#19):** shift-clicking an **empty inventory slot** while a tender's GUI was open crashed the game ("itemstack is null"). The same mistake was in 10 train/cart menus, and all of them are fixed: tenders, freight cars, tank cars, the Forney, the track builder, the rotative digger, the work cart, zeppelins, the train workbench and the workbench cart.

Thanks to @NightScale5755 for tracking down the exact steps!

## 4.5.5-1.12.2 - 2026-12-02

Bug fixes from player reports. Every fix was checked in game, with before and after screenshots. An automated test also built every assembly table recipe (492 recipes, tiers I to III): 0 worked before, 492 work now.

- **#30 Assembly tables (all three tiers)**:
  - **Crash when taking a crafted train** (the bamboo flatcar crash): after crafting, the table looked up how many of each part to use up. For recipe slots that need nothing it read an empty entry and crashed. Every assembly table recipe hit this. The table now uses up the parts of the recipe that actually matched.
  - **Cherepanov not offered**: the table needs an *Iron* Firebox. The Steel Firebox looks almost the same, and the slot highlight turned green for any part that *some* recipe uses in that slot, so a wrong part looked right. The highlight now compares your parts with the recipe they are closest to: right parts are green, a wrong part (or too few of it) is red. The steel parts are now named "Steel Boiler" and "Steel Firebox" in English.
  - **Some trains could never be crafted**: many recipes use exactly the same parts (15 tier I steam locos share one set). Only the first 8 fit in the output slots, so over 30 trains (GWR 72xx, C41, Metro 3000, BR Mk3/Mk4 coaches and more) never showed up. When more than 8 trains match, arrows next to "Output:" now page through them.
  - The table handed out the recipe's own item stack, so after one craft that recipe could show nothing until a restart. It now hands out a copy. Empty slots also count as empty in every case.
- **#31 Distillation tower did nothing**: the tower asks "how much fluid is in a diesel canister?". In 1.7.10 the canisters were listed in Forge's fluid container registry, which no longer exists in 1.12, so the answer was always "none" and nothing was ever distilled. The canisters now carry 1.12's fluid capability (1 canister = 1000 mB). Now:
  - oil sands, petroleum, sugar cane, leaves and wheat make diesel; a diesel canister makes refined fuel; plastic (or the empty canister) comes out of the byproduct slot. Copper ore and ballast are still refused.
  - empty canisters in the top-right slot fill with diesel or refined fuel from the tower's tank.
  - diesel/refined fuel canisters also fuel diesel locos and tanks again.
  - A whole stack of diesel canisters no longer turns into a single empty canister after one distil. The tower waits if the byproduct slot holds a different item, instead of growing the wrong item. An empty fuel slot no longer risks a crash.

#19 (water into tenders crash) is still open, waiting for a crash report. Filling a tender with a water bucket works in testing.

## 4.5.4-1.12.2 - 2026-12-01

Bug fixes from player reports. Every fix was checked in game, with before and after screenshots.

- **#29 Train Workbench wouldn't open**: right-clicking played the arm swing but no GUI appeared. When no recipe matched, the workbench's crafting check returned `null`, and 1.12 inventories don't accept `null`, so opening the container crashed on the server. It now returns an empty stack. Recipe matching also treats 1.12's empty slots as empty, so workbench recipes craft again (tested with the guide book recipe).
- **#28 Guide book text was white**: the book's page-turn arrows set the GL colour directly, bypassing Minecraft's colour cache. The page text that followed was then drawn white instead of black. All Traincraft GUIs now set colours through `GlStateManager`. The "Format error:" in front of the page number is fixed as well.
- **#26 Track acted as a wall/support block**: track blocks reported solid faces, so torches, redstone torches, levers, buttons and redstone could be placed on them, and fences and walls connected to them. Track now has no solid faces, like vanilla rails and 1.7.10.
- **#25 Seating**:
  - Drivers sat on the cab roof, and on many locos behind the loco: the cab offset was applied in the wrong direction.
  - 38 models had lost their original cab position.
  - A slope term built from a noisy pitch value bounced the rider up and down.
  - Now the driver sits in the cab, in line with the way the model is drawn. Tested on the Mogul (steam), EMD F7 (diesel) and BR 185 (electric), and the rider's height stayed constant while driving.
- **#24 FPS drop near big curves**: track models (OBJ) were sent to the GPU face by face every frame. They're now compiled once into display lists. With six 29x29 curves in view, FPS went from 58 to the 120 FPS cap in the test world. Big pieces (curves, switches, slopes) are also drawn even when their first block is off screen. Before, a 29x29 curve could disappear with a train running on it.
- **#23 Fluid gauges didn't fill**: steam locos never sent their fluid type to the client, and tank cars looked the fluid up by the wrong name. The tooltip text was right, but the gauge stayed empty. Both gauges now fill as you add water or fuel.
- **#27 Wagons twitching on curves and switches**: wagons took their direction from each tick's movement on the server, which jumped 10-20 degrees from tick to tick on curves. On top of that, they snapped to the rail's direction at the start and end of every curve and switch. On curves, wagons now face along the curve at their actual position. Snapping to the rail only happens on straight track. Movement through curves also picks the curve direction by the direction of travel, so a wagon never steps off the curve for a tick.
- **Locos flipping round after placing**: a newly placed loco could show backwards or sideways for a moment before turning round. It's now hidden for those first few ticks until the server's real heading arrives.
- **Wrecks**: rolling stock can no longer "collide" with itself (or with a duplicate copy of itself after a crash/reload) and derail.

#19 (water into tenders crash) is still open, waiting for a crash report.

## 4.5.3-1.12.2 - 2026-11-29

Bug fixes from player reports:

- **#14 Health loss while riding**: the rider's seat used a pitch value that had a stray distance term added, so on curves/headings it could swing to near 90 degrees and push the rider below the world for one tick (`outOfWorld` void damage). The pitch is now the real slope angle, and the seat's slope lift is capped at 45 degrees.
- **#21 Locomotive faces backwards**: on straight track laid in the opposite direction to the way the train faces, the "snap to the rail" step turned the train 180 degrees. It now keeps the train's own facing.
- **#22 45-degree turns drawn sideways**: the 45-degree turn models were drawn a quarter turn off. The rotation table is fixed for every shape that uses it (45-degree turns, parallel curves, curved slopes) and checked in all four directions.

## 4.5.2-1.12.2 - 2026-11-29

Bug-fix release from player reports — thank you for the detailed screenshots and the 1.7.10 comparisons!

- **Rolling stock and locomotives no longer sink into the track** (#11): every wagon and loco was drawn too low (wheels inside the rails). Heights were re-tuned in game, side by side with the 1.7.10 Community Edition — wagons and locos now sit with their wheels on the rails. This also fixes the blue Conrail "Hopper Wagon (US)" from the report.
- **Switches now work in every direction** (#13): powered switches only ever worked for one facing (the code read the block's metadata, which 1.12 always reports as 0). Every facing and both left/right variants now send trains down the branch when powered, and straight through when not — tested in game with switches facing east and north, powered and unpowered.
- **11x11 90° switches draw their own model** (#20): they showed the smaller 6x6 switch model and loose pieces. They now use the large switch model, lined up with the track they actually lay, and trains coming in from the curved end reset them properly.
- **Trains turn smoothly through curves** (#10): the body used to snap in 90° steps per track piece. It now follows the real direction of travel, like in 1.7.10, while staying exactly in line with the rails on straight track (no more slightly crooked wagons), and freshly placed trains start out facing the right way.

All notable changes to this port. Versions match the upstream Traincraft version plus a
port suffix (`-alphaN` for the early test builds).

## v4.5.1-1.12.2

### Fixed
- **Water wheels facing south or east didn't animate** (#18) - the spin was only applied for two of the four
  directions. All four turn now.
- **Snowy gravel slopes used the plain gravel texture** (#15) - 1x6, 1x12 and 1x18 snowy slopes now use snowy gravel.
- **Dynamic slopes were always TC ballast** (#15/#16) - they now take the texture of the block under the slope's
  first block.
- **Parallel curves rendered at 90 degrees to the placement** (#17) - they now run the way you placed them.
- **Curved slopes rendered at 90 degrees to the placement** (#16) - same fix as the parallel curves. (Their missing
  slope supports are still being worked on.)
- **Riders losing health in moving trains** (#14) - while seated in a Traincraft train you can no longer take
  suffocation, fall or cramming damage (the seat sits low and the body bobs on curves/slopes, which set those off).
  Any other damage a rider takes is written to the log once with its cause, so if it still happens the log says why.

## v4.5.0-1.12.2

### Added
- **Derailments and train wrecks.** Trains can now come off the rails:
  - **Curves taken too fast** - sideways acceleration (speed squared / curve radius) against each car's limit; tank
    cars slosh and go first, locomotives sit lower and hold on longest. From ~85% of the limit the wheels screech and
    throw sparks and the driver gets a warning with the safe speed for that curve.
  - **Running off the end of the track** (or a gap / a missing rail) while moving.
  - **Collisions** between trains that aren't coupled (rear-end, head-on, ploughing into a wreck), and **hitting
    something solid** (a buffer stop, a wall) hard.
  - How bad depends on speed: **derailed** (wheels in the ballast, still upright), **turned over** (lying on its side)
    or **destroyed** (a burning write-off). A derailed car uncouples, so the rest of the train keeps coming and piles
    into it; fast wrecks drag their neighbours off too.
  - A wreck slides and ploughs to a stop, tearing up soft blocks and hitting anything in the way. Riders are thrown
    out and hurt (the riding Resistance no longer saves them). Freight on its side spills its cargo; tank cars split and
    their load runs out onto the ground; anything carrying fuel or flammable liquid catches fire and can explode; a
    steam locomotive on its side with its fire in bursts its boiler.
  - Explosions and fire no longer make a train vanish into an item: a big blast knocks it off the rails or over.
- **Recovery tools:** *Rerailing Frogs* put a derailed (upright) car back on the nearest track (it picks a spot where
  the front bogie is on the rails too); a *Breakdown Crane* stands a car on its side back up, or cuts a destroyed one
  up for scrap. Both take a few seconds and need you to stay close.
- **`derailments` config section**: on/off, curve limit (g), warning threshold, collision / impact / off-track speeds,
  block damage, explosions (and whether they break blocks), fire, cargo spill, rider damage, and whether a destroyed
  train still drops its item.

## v4.4.5-1.12.2

### Fixed
- **Train GUIs and the driving HUD showed zeros** (reported in issue #14): fuel, water, heat, state, maximum speed,
  carts / mass pulled and the other train values were only ever kept on the server, so every GUI and HUD read the
  defaults (a full diesel showed "Fuel: 0 mB" and "Maximum Speed: 0.0"). They're now really synced: a value goes to the
  players near the train as soon as it changes, plus a full refresh every 2 seconds for anyone who just arrived.
  Tested: an SD40-2 with 20000 mB of diesel shows Fuel 20000 mB, Maximum Speed 105 km/h and its state, and the HUD's
  fuel / heat / speed gauges move.
- **The parking brake shown in the GUI could be the wrong way round**: it now follows the train's real brake.

## v4.4.4-1.12.2

### Fixed
- **Steam tender GUIs crashed the game** (issue #8) and **"Ticking player" crash** (issue #12): several inventories
  (tenders, tank cars, work carts, the track builder, zeppelins, the rotative digger, the open-hearth furnace)
  handed Minecraft `null` for an empty slot, which 1.12.2 can't take. They now give `ItemStack.EMPTY` at the
  inventory boundary everywhere. Tested: a placed Small Tender's GUI opens and ticks with no errors.
- **Steam locomotives couldn't be filled with water from their GUI** (issue #9): the water slot now uses Forge's
  own container handling, so a water bucket (or any mod's water container) empties into the boiler and the empty
  container comes back in a cargo slot. Tested: a bucket in the slot -> 1000 mB in the boiler, empty bucket returned.
- **Blocks lost their data on world reload** (issue #5): buffer stops all faced west and lanterns turned black.
  37 tile entities saved their data but never sent it to the client when a chunk loads; they all do now (facings,
  colours, signal / switch-stand states, speed signs, containers...). Tested: buffers and lanterns keep their facing
  and colour after quitting and reloading.
- **Windmill and Water Wheel weren't directional** (issue #7): placement now sets the way they face. The water wheel
  still turns to face water beside it, but keeps the way you placed it when there's none (it used to reset).
  The water wheel also stopped re-sending itself to every player every tick (now only when it changes / once a second).

## v4.4.3-1.12.2

### Added
- **Per-train-type dimension rules** (issue #6): new `dimensions` config section with `SteamDims`, `DieselDims`,
  `ElectricDims` and a `…Whitelist` true/false for each. Default = blacklist (that type won't start in the listed
  dimension IDs); whitelist = that type only works there. Empty lists keep the old behaviour. A locomotive that isn't
  allowed in its dimension keeps its engine off and tells the driver why. See the README for an example.

## v4.4.2-1.12.2

Fixes for the four reported bugs (#1–#4): curve track models, locomotive placement direction, long-straight hitbox,
track-stake double click.

## v4.4.1-1.12.2

First non-alpha release. **Same code as alpha2**: it has been played and tested since then
(driving, fuel, coupling, hauling cargo, tracks, signals), so the "experimental" label is gone.
The README now has a short "Driving a locomotive" guide and an up-to-date known-issues list.

## v4.4.1-1.12.2-alpha2

The port was missing **75 classes** from 1.7.10-CE. No textures were missing — 1.12.2 ships
*more* than 1.7.10 — it was dropped **code**, usually with the assets already sitting in the
jar unused.

### Fixed — track rendering (~53 track types)
- Every **diagonal straight** and every **embedded straight** rendered as *nothing*. New
  `ModelDiagonalStraightTCTrack`, recovered from 1.7.10-CE.
- **45° turns** and **parallel curves** were drawn with the wrong model — a 3x4 45° curve used
  the 3x3 **90°** model, so the rails did not line up with the track.
- **Curved slopes** were drawn as straight slopes.
- Long / very-long straights now tile correctly (a run lays a node every 3 blocks).
- `EMBEDDED_*` track now binds `track_embedded.png`.

### Fixed — six blocks that were never instantiated
`signal`, `kSignal`, `signalSpanish`, `autoSwitchStand`, `overheadWire`, `overheadWireDouble`
were declared but never created, so there were no signals and no catenary in the game at all.
Enabling them exposed and fixed:
- `TilekSignal` / `TilesignalSpanish` were never registered → *"is missing a mapping!"* on
  every world save, losing state.
- `RenderSignal`'s texture binds were commented out, so signals drew with the block atlas
  still bound.
- 10 TESR blockstates drew a stretched cube under the real renderer ("broken aspect ratio").
- `BlockSignal.onBlockPlacedByOld` overrode nothing, so signals never got a facing; and the
  cart-detection box used the old ForgeDirection numbering, shrinking it to 1 block.

### Fixed — coupling persistence
Couplings did not survive a world reload: the cart **id** was saved but the live reference was
not, and nothing rebuilt it. Consists came back looking coupled, pulling nothing, and drifting
together. This also revived the **load physics** — "Carts pulled" / "Mass pulled" no longer
read 0, so weight affects speed, acceleration and braking again.

### Fixed — other
- The **paintbrush** did nothing at all; its tooltip promised a menu that did not exist. New
  colour menu + packets.
- Restored the **second creative tab** for rolling stock (~500 trains were buried among ~1600
  items).
- Diesel locos showed **"Fuel: 0"** with a full tank (the GUI read the solid-fuel counter).
- An unset colour produced filenames like `c62_front_-1.png`; now falls back to Black.
- Per-tick debug tracing moved behind a flag — it was **63%** of the log.
- Session metadata directories are excluded from the built jar.

### Known gaps
Not yet ported from 1.7.10: the destination/sign overlay system, the 40ft/53ft shipping
containers (work-in-progress upstream as well), and recipe-book search. Electric locomotives
need an external RF energy source above or below the track — that is upstream behaviour, not a
port regression.

## v4.4.1-1.12.2-alpha
First public alpha of the port.
