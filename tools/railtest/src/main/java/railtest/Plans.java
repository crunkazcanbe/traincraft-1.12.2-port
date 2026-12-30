package railtest;

import java.util.*;

import train.common.api.*;
import train.common.items.ItemTCRail;
import train.common.library.*;

/** Every track piece and every train, as plan lines. */
class Plans {
    static final String TRAIN = "EntityLocoDieselBapGP7,EntityFreightHopperUS,EntityFreightHopperUS";

    static List<String> tracks() {
        List<String> l = new ArrayList<>();
        for (ItemTCRail.TrackTypes t : ItemTCRail.TrackTypes.values()) {
            String n = t.name();
            if (n.startsWith("EMBEDDED_")) n = n.substring(9);
            if (n.matches("(.*_)?(LEFT|RIGHT)_.*")) continue;   // what the item turns into once it is laid
            boolean emb = t.name().startsWith("EMBEDDED_"); String e = t.name();
            List<String> p = new ArrayList<>();
            if (n.contains("DIAGONAL_STRAIGHT")) p.add("SUPER_LARGE_45DEGREE_TURN:R" + (n.startsWith("SMALL") && !emb ? "" : ">WITH:" + e));
            else if (n.equals("FOUR_WAYS_CROSSING") || n.equals("DIAGONAL_TWO_WAYS_CROSSING") || n.equals("DIAMOND_CROSSING") || n.equals("DOUBLE_DIAMOND_CROSSING")) {
                if (!n.equals("DIAGONAL_TWO_WAYS_CROSSING")) p.add(e + ":R");
                if (n.equals("DIAMOND_CROSSING")) p.add(e + ":L");
                p.add("SUPER_LARGE_45DEGREE_TURN:R>ON:" + e); p.add("SUPER_LARGE_45DEGREE_TURN:L>ON:" + e);
            } else if (n.contains("SWITCH")) for (String s : new String[]{":R", ":L", ":R:div", ":L:div"}) p.add(e + s);
            else if (n.contains("TURN") || n.contains("CURVE")) { p.add(e + ":R"); p.add(e + ":L"); }
            else if (n.contains("CROSSING") && !n.contains("ROAD")) { p.add(e); p.add(e + ":R:across"); }
            else p.add(e);
            for (String q : p) {
                String[] a = q.split(">");
                l.add(q.replace("SUPER_LARGE_45DEGREE_TURN", "diag").replace("EMBEDDED_", "e_") + " | 0123 | 12,40 | " + TRAIN + " | S:28 " + (a.length > 1 ? a[1] + " " : "") + a[0] + " S:28");
            }
        }
        return l;
    }

    static List<String> stock() {
        List<String> l = new ArrayList<>();
        String only = System.getProperty("railtest.only", "");
        for (EnumTrains t : EnumTrains.values()) {
            String c = t.getEntityClass().getSimpleName();
            if (!only.isEmpty() && !Arrays.asList(only.split(",")).contains(c)) continue;
            boolean loco = Locomotive.class.isAssignableFrom(t.getEntityClass());
            l.add(c + " | 0123 | 25 | " + (loco ? c + ",EntityFreightHopperUS" : "EntityLocoDieselBapGP7," + c + ",EntityFreightHopperUS") + " | S:34 CHECK:" + (loco ? 0 : 1) + " VERY_LARGE_TURN:R S:34");
        }
        return l;
    }
}
