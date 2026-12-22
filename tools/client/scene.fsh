#version 330
// Synthetic station interior for offline tuning: analytic boxes with per-block shading, real perspective depth.
uniform mat4 uInv, uVp; uniform vec3 uCam; uniform int uKind;
in vec2 uv; out vec4 o;
struct Hit { float t; vec3 n; vec3 c; float e; };
float h(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
void box(vec3 ro, vec3 rd, vec3 a, vec3 b, vec3 c, float e, inout Hit H) {
    vec3 t0 = (a - ro) / rd, t1 = (b - ro) / rd, mn = min(t0, t1), mx = max(t0, t1);
    float n = max(max(mn.x, mn.y), mn.z), f = min(min(mx.x, mx.y), mx.z);
    if (n > f || f < 0.0) return;
    if (n < 0.02) return;
    if (n < H.t) { H.t = n; H.n = -sign(rd) * step(mn.yzx, mn.xyz) * step(mn.zxy, mn.xyz); H.c = c; H.e = e; }
}
void main() {
    vec4 fa = uInv * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
    vec3 rd = normalize(fa.xyz / fa.w), ro = uCam; Hit H; H.t = 1e9; H.e = 0.0;
    vec3 ivory = uKind == 0 ? vec3(0.80, 0.77, 0.73) : vec3(0.40, 0.46, 0.78), dark = vec3(0.10, 0.11, 0.15), neon = uKind == 0 ? vec3(0.25, 0.92, 0.95) : vec3(0.10, 0.62, 1.0);
    box(ro, rd, vec3(-30, 62, -30), vec3(30, 64, 30), ivory, 0.0, H);
    for (int i = 0; i < 2; i++) { float y = i == 0 ? 64.0 : 72.0;
        box(ro, rd, vec3(-30, y, -31), vec3(30, y + 1.0, -30), ivory, 0.0, H); }
    box(ro, rd, vec3(-30, 71, -30), vec3(30, 72, -26), ivory, 0.0, H);
    box(ro, rd, vec3(-30, 71.3, -26), vec3(30, 71.6, -25.95), neon, 1.0, H);
    box(ro, rd, vec3(-30, 82, -31), vec3(30, 84, 30), ivory * 0.9, 0.0, H);
    for (int i = -3; i <= 3; i++) {
        float x = float(i) * 8.0;
        box(ro, rd, vec3(x - 0.7, 64, -31), vec3(x + 0.7, 82, -29.4), ivory, 0.0, H);
        box(ro, rd, vec3(x - 0.15, 65, -29.4), vec3(x + 0.15, 80, -29.3), neon, 1.0, H);
        box(ro, rd, vec3(x - 1.5, 81.8, -18), vec3(x + 1.5, 82, -10), vec3(1.0, 0.93, 0.78), 1.0, H);
    }
    box(ro, rd, vec3(-31, 64, -31), vec3(-30, 82, 30), ivory, 0.0, H); box(ro, rd, vec3(30, 64, -31), vec3(31, 82, 30), ivory, 0.0, H);
    box(ro, rd, vec3(-29.99, 64, -16), vec3(-29.9, 70, -8), vec3(0.78, 0.18, 0.98), 0.75, H);
    box(ro, rd, vec3(29.9, 64, -16), vec3(29.99, 70, -8), vec3(1.0, 0.55, 0.16), 0.75, H);
    box(ro, rd, vec3(-3, 64, -15), vec3(3, 65, -9), ivory, 0.0, H); box(ro, rd, vec3(-3.02, 64.3, -8.99), vec3(3.02, 64.6, -8.98), neon, 1.0, H);
    box(ro, rd, vec3(-1, 65, -13), vec3(1, 69, -11), neon, 0.85, H);
    for (int i = -1; i <= 1; i += 2) { float x = float(i) * 9.0;
        box(ro, rd, vec3(x - 1.5, 64, -10), vec3(x + 1.5, 65.4, -7), ivory, 0.0, H);
        box(ro, rd, vec3(x - 0.4, 65.4, -8.9), vec3(x + 0.4, 68, -8.1), vec3(0.32, 0.20, 0.12), 0.0, H);
        box(ro, rd, vec3(x - 2.5, 68, -11), vec3(x + 2.5, 70.5, -6), vec3(0.20, 0.42, 0.12), 0.0, H);
        box(ro, rd, vec3(x * 1.2 - 3.0, 64, 0), vec3(x * 1.2 + 3.0, 64.9, 2), vec3(0.10, 0.38, 0.40), 0.0, H);
        box(ro, rd, vec3(x * 1.2 - 3.0, 64, 2), vec3(x * 1.2 + 3.0, 65.8, 2.8), ivory, 0.0, H); }
    // a player
    box(ro, rd, vec3(3.7, 64, -3.1), vec3(4.3, 64.75, -2.8), vec3(0.16, 0.2, 0.42), 0.0, H); box(ro, rd, vec3(3.5, 64.75, -3.1), vec3(4.5, 65.5, -2.8), vec3(0.85, 0.85, 0.88), 0.0, H);
    box(ro, rd, vec3(3.75, 65.5, -3.2), vec3(4.25, 66.0, -2.7), vec3(0.78, 0.55, 0.42), 0.0, H);
    if (H.t > 1e8) discard;
    vec3 p = ro + rd * H.t, c = H.c;
    vec3 cell = floor(p - H.n * 0.01); vec3 fr = abs(fract(p) - 0.5); fr *= 1.0 - abs(H.n);
    if (H.e < 0.5) {
        c *= 0.95 + 0.08 * h(cell) + 0.03 * (h(floor(p * 16.0)) - 0.5);
        c *= max(max(fr.x, fr.y), fr.z) > 0.485 ? 0.86 : 1.0;
        float r = length(p.xz - vec2(0, -12));
        if (H.n.y > 0.5 && p.y < 64.1 && r > 10.0 && r < 10.8) { c = neon; H.e = 1.0; }
        float l = H.n.y > 0.5 ? 1.0 : H.n.y < -0.5 ? 0.62 : abs(H.n.x) > 0.5 ? 0.72 : 0.85;
        l *= 0.62 + 0.38 * exp(-0.04 * max(0.0, p.y - 64.0));
        if (H.e < 0.5) c *= l;
    }
    o = vec4(c, 1.0);
    vec4 clip = uVp * vec4(p, 1.0); gl_FragDepth = clip.z / clip.w * 0.5 + 0.5;
}
