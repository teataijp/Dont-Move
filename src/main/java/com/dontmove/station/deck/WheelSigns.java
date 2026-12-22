package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Room lettering over every arch and digital clocks, on walls at any 15 degree bearing. */
final class WheelSigns {
    private WheelSigns() {}
    /** rot counts 15 degree steps clockwise from north for the direction the face looks. */
    private static void put(Deck d, double r, double bearing, int y, double look, String id) {
        double a = Math.toRadians(bearing); int x = (int) Math.round(Math.sin(a) * r), z = (int) Math.round(-Math.cos(a) * r);
        for (int i = 0; i < 6; i++) {
            Spec s = d.get(x, y, z);
            if (s == null || s.def == null || s.def.decal) { d.set(x, y, z, id.replace("rot=", "rot=" + Math.floorMod(Math.round(look / 15), 24))); return; }
            r += (look == bearing ? .5 : look == bearing + 180 ? -.5 : 0);
            if (look != bearing && look != bearing + 180) bearing += Math.sin(Math.toRadians(look - bearing)) > 0 ? .8 : -.8;
            a = Math.toRadians(bearing); x = (int) Math.round(Math.sin(a) * r); z = (int) Math.round(-Math.cos(a) * r);
        }
        d.problems.add("no space for " + id + " at bearing " + bearing);
    }
    static void build(Deck d) {
        for (int w = 0; w < 12; w++) {
            double b = w * 30; int next = (w + 1) % 12;
            put(d, w == 6 ? 23 : 22.8, b, w == 6 ? 71 : 69, b + 180, "room_sign[rot=,room=" + (w + 1) + "]");
            put(d, 32.2, b, w == 5 || w == 8 ? 69 : 70, b, "room_sign[rot=,room=0]");
            put(d, 43, b + 12.7, 70, b + 15 - 90, "room_sign[rot=,room=" + (next + 1) + "]");
            put(d, 43, b + 17.3, 70, b + 15 + 90, "room_sign[rot=,room=" + (w + 1) + "]");
            put(d, 32.2, b - 9.5, 68, b, "wall_clock[rot=]");
        }
        for (int b = 45; b < 360; b += 90) put(d, 28.8, b, 75, b + 180, "wall_clock[rot=]");
    }
}
