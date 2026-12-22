#version 150
#include "common.glsl"
#include "normal.glsl"
uniform sampler2D uLin;
in vec2 uv; out vec4 o;
#ifndef TAPS
#define TAPS 10
#endif
const float RADIUS = 1.35;
void main() {
    vec2 uv0 = snap(uv);
    float d = textureLod(uLin, uv0, 0.0).r;
    if (d > 180.0) { o = vec4(1.0); return; }
    vec3 p = viewPos(uv0, d), n = normalAt(uLin, uv0, d);
    p += n * (0.01 + d * 0.0012);
    float a = ign(floor(gl_FragCoord.xy)) * 6.2831853, occ = 0.0;
    float rad = min(RADIUS / (d * uTan.y) * 0.5, 0.22);
    vec2 asp = vec2(uTan.y / uTan.x, 1.0);
    for (int i = 0; i < TAPS; i++) {
        float f = (float(i) + 0.5) / float(TAPS), th = a + float(i) * 2.39996323;
        vec2 q = uv0 + vec2(cos(th), sin(th)) * rad * f * asp;
        if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) continue;
        vec3 v = viewPos(q, textureLod(uLin, q, 0.0).r) - p;
        float l2 = dot(v, v);
        float c = max(dot(v, n) / sqrt(l2 + 1e-5) - 0.12, 0.0);
        occ += c * clamp(1.0 - l2 / (RADIUS * RADIUS), 0.0, 1.0);
    }
    float ao = clamp(1.0 - occ * 4.2 / float(TAPS), 0.0, 1.0);
    o = vec4(mix(ao, 1.0, smoothstep(90.0, 180.0, d)));
}
