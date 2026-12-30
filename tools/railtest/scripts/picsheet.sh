#!/bin/bash
# picsheet.sh out/sheet-X-stock outdir: contact sheets of every train, side view, forward = right
D=$(realpath $1); O=$(realpath -m $2); mkdir -p $O; rm -f $O/trains-*.jpg; T=$(mktemp -d); cd $D/stock
for f in *.png; do n=${f%.png}; n=${n#Entity}; echo "-label '${n%_*}' '$f'"; done | split -l 84 - $T/p
i=1; for p in $T/p*; do eval magick montage -font DejaVu-Sans -pointsize 11 $(tr '\n' ' ' < $p) -crop 600x216+240+72 +repage -resize 50% -tile 7x -geometry +3+3 -quality 88 $O/trains-$(printf %02d $i).jpg; i=$((i+1)); done; rm -rf $T
ls $O
