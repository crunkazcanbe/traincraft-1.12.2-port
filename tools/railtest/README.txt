Rail test: a small separate mod (not part of the Traincraft jar) that uses the real items, tracks, trains and menus and prints
one line per check ("ok" or "BAD" with the numbers).

Build: copy the Gradle wrapper and settings.gradle of the main project here, put the Traincraft -dev jar in tclib/tc-dev.jar,
run `gradlew build`. Then put railtest-1.jar next to the Traincraft jar in the mods folder.

THE SWEEP, on a dedicated server (level-type=FLAT, no structures, no mobs). It runs as fast as the computer can and stops by itself.
  -Drailtest.plan=TRACKS   every track piece, raised and embedded, left and right, both ways of a switch, four directions:
                           a locomotive with two wagons over it and back, slowly and at 40 km/h
  -Drailtest.plan=STOCK    every locomotive and car, four directions: placed, coupled, pulled over a curve and back; then livery,
                           menu and slots, fuel and tanks, save and load, and derailed: it must lie on the ground
  -Drailtest.things=true   first every recipe, machine, menu and block, energy and pipes (plan=NONE for only this)
  -Drailtest.plan=plan.txt a list of your own, see below          -Drailtest.out=result.txt where the lines go
  -Drailtest.only=EntityLocoElectricEU07,...   only these trains  -Drailtest.trace=true   every tick
In a client, in a flat creative world: /railtest sheet draws every train in all four directions, side and end, into the folder
"sheet" and measures it (sheet.tsv); /railtest sheet menus opens every menu for real.

scripts/ (sh, python 3, ImageMagick):
  sweep.sh jar:plan:out ...            the runs above, each on a fresh world (forge-server/ holds an installed server)
  compat.sh jar forge|cleanroom set .. a start beside other mods; compat/<set>/ holds their jars
  sum.py result.txt, chk.py result.txt short lists of what is BAD
  pos.py sheet-folder                  which models do not stand over their bogies, seats outside the body, magenta, odd sizes
  picsheet.sh sheet-folder out         contact sheets of all trains; look at them

Known "BAD" lines that are not faults: "too fast for a N m curve" (the speed limit works), TURN_1X1 (a right angle in one block),
EntityTracksBuilder (stands on its brakes without fuel), EntityJukeBoxCart NO-PLAYER-SLOTS (its menu has none), collisions in plan-bump.

A plan line:  name | directions (0 south 1 west 2 north 3 east) | speeds, HUD km/h | locomotive,wagon,... | pieces
S:30 is 30 straight blocks, :R / :L is the hand of a piece, :div takes the diverging way of a switch,
ON:TYPE puts a crossing on the diagonal between two 45 degree curves, WITH:TYPE a longer diagonal piece.

Saved trains: -Drailtest.save=parked.txt parks coupled trains and saves the world; start the same world again with another
Traincraft jar and -Drailtest.load=parked.txt to find them again and drive them.
In a client, /railtest build <dir> <cars> <pieces> lays one track by command (then drive, rev, stop, wreck, info, clean).
