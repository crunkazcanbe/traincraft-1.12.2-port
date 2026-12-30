#!/bin/bash
# sweep.sh jar:plan:out[:modset] ...: plan = TRACKS, STOCK, NONE or a plan file; modset = folder in compat/ with more mods.  OPTS="-Drailtest..." for options
R="$(dirname "$(realpath "$0")")"; 
for S in $R/forge-server2 $R/forge-server; do exec 8>$S.lock; flock -n 8 && break; done   # two sweeps at a time, each its own server
[ -d $S ] || { mkdir $S; cp -r $R/forge-server/libraries $R/forge-server/*.jar $S/; }; [ $S = $R/forge-server ] && PORT=25872; cd $S; echo eula=true > eula.txt; P=${PORT:-25871}
printf "online-mode=false\nlevel-type=FLAT\nspawn-monsters=false\nspawn-animals=false\nspawn-npcs=false\ngenerate-structures=false\nserver-port=$P\nmax-tick-time=-1\nlevel-name=world\nserver-ip=127.0.0.1\n" > server.properties
for j in "$@"; do IFS=: read jar plan out set <<<"$j"
  rm -rf mods/* world config; mkdir -p mods; cp $R/jars/$jar.jar mods/Traincraft.jar; cp $R/railtest/build/libs/railtest-1.jar mods/; [ -n "$set" ] && cp $R/compat/$set/*.jar mods/
  [ -f "$R/$plan.txt" ] && plan=$R/$plan.txt; rm -f $R/out/$out.txt
  timeout ${T:-1100} ${JAVA8:-java} -Xmx4G $OPTS -Drailtest.plan=$plan -Drailtest.out=$R/out/$out.txt -jar forge-1.12.2-14.23.5.2860.jar nogui > $R/out/$out.log 2>&1
  echo "$out exit $? $(grep -c '^ok' $R/out/$out.txt) ok $(grep -c '^BAD' $R/out/$out.txt) bad $(tail -1 $R/out/$out.txt | cut -c1-80)"
done
