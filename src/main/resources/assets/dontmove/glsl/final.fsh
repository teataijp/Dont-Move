#version 150
#include "common.glsl"
uniform sampler2D uTex, uLin; // uTex: rgb graded, a luma
uniform vec4 uAmt; // grain, aberration, vignette, flare
uniform vec3 uSun; // xy screen position, z strength; the depth buffer decides whether it is behind something
uniform float uAa;
in vec2 uv; out vec4 o;

vec3 aa(vec2 p) {
    vec2 px = 1.0 / uSize;
    vec4 m = textureLod(uTex, p, 0.0);
    if (uAa < 0.5) return m.rgb;
    float nw = textureLod(uTex, p + vec2(-1, -1) * px, 0.0).a, ne = textureLod(uTex, p + vec2(1, -1) * px, 0.0).a;
    float sw = textureLod(uTex, p + vec2(-1, 1) * px, 0.0).a, se = textureLod(uTex, p + vec2(1, 1) * px, 0.0).a;
    float lo = min(m.a, min(min(nw, ne), min(sw, se))), hi = max(m.a, max(max(nw, ne), max(sw, se)));
    if (hi - lo < max(0.045, hi * 0.13)) return m.rgb;
    vec2 dir = vec2(-((nw + ne) - (sw + se)), (nw + sw) - (ne + se));
    float red = max((nw + ne + sw + se) * 0.03125, 0.0078125);
    dir = clamp(dir / (min(abs(dir.x), abs(dir.y)) + red), -8.0, 8.0) * px;
    vec4 a = 0.5 * (textureLod(uTex, p - dir / 6.0, 0.0) + textureLod(uTex, p + dir / 6.0, 0.0));
    vec4 b = a * 0.5 + 0.25 * (textureLod(uTex, p - dir * 0.5, 0.0) + textureLod(uTex, p + dir * 0.5, 0.0));
    return b.a < lo || b.a > hi ? a.rgb : b.rgb;
}
void main() {
    vec2 c = uv - 0.5;
    float r2 = dot(c, c) * 2.0; // 1 in the corners
    vec3 col = aa(uv);
    float ab = uAmt.y * smoothstep(0.22, 1.0, r2);
    if (ab > 0.001) {
        vec2 off = c * ab * 0.0024;
        col.r = textureLod(uTex, uv + off, 0.0).r;
        col.b = textureLod(uTex, uv - off, 0.0).b;
    }
    if (uAmt.w * uSun.z > 0.001) {
        // Restrained flare from the visible star only: a thin horizontal streak and two faint ghosts.
        float asp = uSize.x / uSize.y, open = 0.0; vec2 s = uSun.xy - 0.5;
        for (int i = 0; i < 5; i++) open += step(SKY, textureLod(uLin, uSun.xy + vec2(i - 2, (i & 1) * 2 - 1) * 0.0022, 0.0).r) * 0.2;
        float f = uAmt.w * uSun.z * open;
        vec2 e = (uv - uSun.xy) * vec2(asp, 1.0);
        col += vec3(0.45, 0.6, 1.0) * f * 0.16 * exp(-abs(e.y) * 190.0) * exp(-abs(e.x) * 3.4);
        for (int i = 0; i < 2; i++) {
            float g = i == 0 ? -0.42 : -0.95, rad = i == 0 ? 0.045 : 0.085;
            float q = length((c - s * g) * vec2(asp, 1.0)) / rad;
            col += (i == 0 ? vec3(0.35, 0.75, 1.0) : vec3(0.65, 0.45, 1.0)) * f * 0.035 * smoothstep(1.0, 0.75, q) * (0.55 + 0.45 * smoothstep(0.4, 1.0, q));
        }
    }
    col *= 1.0 - uAmt.z * smoothstep(0.18, 1.25, r2);
    float l = lum(col), t = floor(uTime * 24.0);
    vec2 cell = floor(gl_FragCoord.xy / max(1.0, floor(uSize.y / 900.0)));
    float n = hash12(cell + vec2(t * 17.13, t * 41.7)) + hash12(cell + vec2(t * 7.77 + 91.0, t * 3.3)) - 1.0;
    col += n * uAmt.x * mix(0.034, 0.008, smoothstep(0.02, 0.6, l));
    o = vec4(clamp(col, 0.0, 1.0), 1.0);
}
