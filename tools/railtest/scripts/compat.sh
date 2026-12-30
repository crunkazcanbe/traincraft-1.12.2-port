#!/bin/bash
# compat.sh jar forge|cleanroom set...: a dedicated server with Traincraft and the mods of compat/<set>, all recipes and machines tested inside
R="$(dirname "$(realpath "$0")")"; jar=$1; kind=$2; shift 2
if [ $kind = forge ]; then S=$R/forge-compat; [ -d $S ] || { mkdir $S; cp -r $R/forge-server/libraries $R/forge-server/*.jar $S/; }; J="${JAVA8:-java} -Xmx4G"; L=forge-1.12.2-14.23.5.2860.jar
else S=$R/cleanroom-server; J="${JAVA25:-java} -Xmx4G"; L=cleanroom-0.5.14-alpha.jar; fi
cd $S; echo eula=true > eula.txt
printf "online-mode=false\nlevel-type=FLAT\nspawn-monsters=false\nspawn-animals=false\nspawn-npcs=false\ngenerate-structures=false\nserver-port=25873\nmax-tick-time=-1\nlevel-name=world\nserver-ip=127.0.0.1\n" > server.properties
for set in "$@"; do
  rm -rf mods world config crash-reports; mkdir mods; cp $R/jars/$jar.jar mods/Traincraft.jar; cp $R/railtest/build/libs/railtest-1.jar mods/; [ $set = none ] || cp $R/compat/$set/*.jar mods/; [ -d $R/compat/$set/config ] && cp -r $R/compat/$set/config .; o=compat-$jar-$kind-$set; rm -f $R/out/$o.txt
  timeout 400 $J -Drailtest.things=true -Drailtest.plan=${PLAN:-NONE} -Drailtest.out=$R/out/$o.txt -Dfml.queryResult=confirm -jar $L nogui > $R/out/$o.log 2>&1
  echo "$o exit $? $(tail -1 $R/out/$o.txt 2>/dev/null | cut -c1-40) bad=$(grep -c '^BAD' $R/out/$o.txt 2>/dev/null) $(ls crash-reports 2>/dev/null | wc -l) crash"; cp crash-reports/*.txt $R/out/$o.crash 2>/dev/null
done
