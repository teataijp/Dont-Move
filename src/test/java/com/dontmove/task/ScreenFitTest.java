package com.dontmove.task;

import com.dontmove.task.TaskScreens.Capture;
import com.dontmove.task.TaskScreens.Capture.Mark;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.PrintWriter;
import java.io.Writer;
import java.util.*;

/** No lettering on any workstation leaves its display or runs into other lettering or a picture, in vanilla font widths. */
public final class ScreenFitTest {
    /** b seen in a's plane: centre x, y, half width, half height, or null when it lies in another plane. */
    static float[] in(Mark a, Mark b) {
        Matrix4f m = new Matrix4f(a.at()).invert().mul(b.at());
        Vector3f c = m.transformPosition(new Vector3f(b.x(), b.y(), 0)), r = m.transformDirection(new Vector3f(1, 0, 0)), u = m.transformDirection(new Vector3f(0, 1, 0));
        if (Math.abs(c.z) > .7 || Math.abs(r.z) > .05 || Math.abs(u.z) > .05) return null;
        return new float[]{c.x, c.y, Math.abs(r.x) * b.hw() + Math.abs(u.x) * b.hh(), Math.abs(r.y) * b.hw() + Math.abs(u.y) * b.hh()};
    }

    public static void main(String[] args) throws Exception {
        TaskScreens.out = new PrintWriter(Writer.nullWriter());
        List<String> bad = new ArrayList<>();
        int[] n = new int[1];
        TaskScreens.watch = (name, d) -> {
            for (Mark s : d.screens) for (Mark t : d.texts) {
                float[] q = in(s, t);
                if (q == null || Math.abs(q[0]) > s.hw() + 2 && Math.abs(q[1]) > s.hh()) continue;
                n[0]++;
                if (Math.abs(q[0]) + q[2] > s.hw() - .3 || Math.abs(q[1]) + q[3] > s.hh() - .1) bad.add(name + ": \"" + t.what() + "\" leaves its display");
            }
            for (int i = 0; i < d.texts.size(); i++) {
                Mark t = d.texts.get(i);
                if (t.hh() * 2 < .7) bad.add(name + ": \"" + t.what() + "\" is too small to read, " + t.hh() * 2);
                List<Mark> others = new ArrayList<>(d.texts.subList(0, i)); others.addAll(d.icons);
                for (Mark o : others) {
                    float[] q = in(t, o);
                    if (q == null) continue;
                    n[0]++;
                    float ox = t.hw() + q[2] - Math.abs(q[0]), oy = t.hh() + q[3] - Math.abs(q[1]);
                    // A number standing inside its badge is meant to be there.
                    boolean badge = o.what().startsWith("icon") && Math.abs(q[0]) + t.hw() <= q[2] / .86 + .1 && Math.abs(q[1]) + t.hh() <= q[3] / .86 + .1;
                    if (ox > .05 && oy > .05 && !badge) bad.add(name + ": \"" + t.what() + "\" runs into " + o.what());
                }
            }
        };
        TaskScreens.all();
        if (!bad.isEmpty()) throw new AssertionError(bad.size() + " lettering problems:\n" + String.join("\n", bad));
        if (n[0] < 500) throw new AssertionError("only " + n[0] + " comparisons");
    }
}
