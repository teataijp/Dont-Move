#version 150
#include "common.glsl"
#include "normal.glsl"
#include "hand.glsl"
uniform sampler2D uLin, uColor, uSoft;
uniform vec3 uUp; // world up in camera space
in vec2 uv; out vec4 o;
#ifndef STEPS
#define STEPS 24
#endif
// Screen edge falloff.
float edge(vec2 q) { vec2 e = smoothstep(vec2(0.0), vec2(0.09, 0.06), q) * smoothstep(vec2(0.0), vec2(0.09, 0.06), 1.0 - q); return e.x * e.y; }
void main() {
    o = vec4(0.0);
    vec2 uv0 = snap(uv);
    float d = textureLod(uLin, uv0, 0.0).r;
    if (d > 110.0 || handAt(uv0, d) > 0.5) return;
    vec3 p = viewPos(uv0, d), n = normalAt(uLin, uv0, d), v = normalize(p);
    float up = dot(n, uUp);
    // Material heuristic: floors are polished, walls are satin; foliage, wood and fabric tones are matte.
    vec3 s = textureLod(uColor, uv0, 0.0).rgb;
    float green = smoothstep(0.03, 0.14, s.g - max(s.r, s.b)), wood = smoothstep(0.08, 0.2, s.r - s.b) * (1.0 - smoothstep(0.45, 0.7, lum(s)));
    float gloss = mix(0.16, 1.0, smoothstep(0.9, 0.985, up)) * (1.0 - 0.9 * max(green, wood));
    if (up < -0.5) gloss *= 0.25;
    float ndv = clamp(-dot(n, v), 0.0, 1.0);
    float fres = 0.09 + 0.62 * pow(1.0 - ndv, 3.2);
    float k = gloss * fres * (1.0 - smoothstep(70.0, 110.0, d));
    if (k < 0.012) return;
    vec3 r = reflect(v, n);
    // Fallback probe: the softened frame where a room-sized mirror ray would land.
    vec3 land = p + r * 9.0;
    vec2 fq = land.z < -0.2 ? project(land) : vec2(uv0.x, 1.0 - uv0.y);
    fq = clamp(fq, vec2(0.04), vec2(0.96));
    vec3 col = toLin(textureLod(uSoft, fq, 0.0).rgb) * 0.75;
    float dist = 9.0;
#if STEPS > 0
    if (r.z < 0.6) {
        float j = ign(floor(gl_FragCoord.xy)), t = 0.0, prev = 0.0, reach = min(42.0, 9.0 + d * 1.6);
        bool hit = false; vec2 q = uv0;
        for (int i = 1; i <= STEPS; i++) {
            float f = (float(i) - 1.0 + j) / float(STEPS);
            prev = t; t = 0.06 + d * 0.004 + reach * f * f;
            vec3 h = p + n * 0.02 + r * t;
            if (h.z > -0.06) break;
            q = project(h);
            if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) break;
            float z = textureLod(uLin, q, 0.0).r, gap = -h.z - z;
            if (gap > 0.0 && gap < max((t - prev) * 1.6, 0.35) && z < SKY) { hit = true; break; }
        }
        if (hit) {
            float a = prev, b = t;
            for (int i = 0; i < 5; i++) {
                float m = (a + b) * 0.5; vec3 h = p + n * 0.02 + r * m; q = project(h);
                if (-h.z > textureLod(uLin, q, 0.0).r) b = m; else a = m;
            }
            float c = edge(q) * (1.0 - handAt(q, textureLod(uLin, q, 0.0).r));
            vec3 hs = textureLod(uColor, q, 0.0).rgb;
            col = mix(col, toLin(hs) * (1.0 + 1.6 * glowKey(hs)), c);
            dist = mix(9.0, b, c);
        } else if (t > 0.0) {
            // Ray left through a window or missed: use whatever is behind it if that is open space.
            float z = textureLod(uLin, clamp(q, 0.0, 1.0), 0.0).r;
            if (z > SKY) col = mix(col, toLin(textureLod(uColor, clamp(q, 0.0, 1.0), 0.0).rgb), edge(clamp(q, 0.0, 1.0)));
        }
    }
#endif
    o = vec4(min(col, 4.0) * k, k);
    // alpha carries strength, blur radius is derived from depth in the filter
}
