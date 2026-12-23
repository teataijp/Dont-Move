package com.dontmove.station.deck;

/** Asterion Nova: Medical, Laboratory and Life Support, one file each, and the pieces they share. All of it is played on the main floor. */
final class NovaWards {
    static final int F = View.F;
    private NovaWards() {}
    static void build(Deck d) { NovaWardsMedical.build(d); NovaWardsLab.build(d); NovaWardsLife.build(d); }

    static void stack(View v, int x, int z, String... ids) { for (int i = 0; i < ids.length; i++) if (ids[i] != null) v.put(x, F + i, z, ids[i]); }
    /** Things on shelves behind the glass of the picture rooms; nobody gets there, so no anchors. */
    static void rows(View v, int x0, int z0, int x1, int z1, int y, String facing, String... ids) { int i = 0; for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { String s = ids[i++ % ids.length]; if (s != null) PrimeWards.soft(v, x, y, z, s.startsWith("=") ? s.substring(1) : s + "[facing=" + facing + "]"); } }
    /** Opens ceiling and roof within r of a point: glass above, a ring of light below it. The rod of whatever hangs there keeps the bar over the centre. */
    static void skylight(View v, double cx, double cz, double r, String frame) {
        v.cells((x, z) -> {
            double e = Math.hypot(x + .5 - cx, z + .5 - cz); if (e > r + 1.2) return null; int y = Frame.ceil(Frame.zone(x, z)), top = Frame.roof(Frame.zone(x, z));
            boolean bar = Math.abs(x + .5 - cx) < .6 || Math.abs(z + .5 - cz) < .6;
            if (e <= r) { for (int h = y - 1; h < top; h++) if (!v.d.sealed(x, h, z)) v.set(x, h, z, (String) null); v.set(x, top, z, bar ? "titanium" : "glass_clear"); if (bar) v.set(x, y, z, frame); }
            else { v.set(x, y, z, "strip_" + v.k + "[axis=" + (Math.abs(x + .5 - cx) > Math.abs(z + .5 - cz) ? "z" : "x") + "]"); v.set(x, y + 1, z, frame); }
            return null;
        });
    }
    /** End face of a duct that stops inside the room. */
    static void lid(View v, int x0, int x1, int z, String panel, String cornice) { for (int x = x0; x <= x1; x++) for (int y = 72; y <= 76; y++) PrimeWards.soft(v, x, y, z, y == 72 ? "strip_" + v.k + "[axis=x]" : y == 76 ? cornice : (x + y) % 3 == 0 ? "greeble" : panel); }
}
