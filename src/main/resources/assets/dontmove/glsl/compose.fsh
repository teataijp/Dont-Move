#version 150
#include "common.glsl"
#include "normal.glsl"
#include "hand.glsl"
#include "coc.glsl"
uniform sampler2D uColor, uLin, uAo, uSsr, uBloom, uWide, uShafts, uAdapt, uDof;
uniform float uBloomAmt, uBright;
uniform vec4 uOn; // ao, ssr, shafts, dof
uniform vec3 uUp;                     // world up in camera space
uniform int uShadowN, uLightN;
uniform vec4 uShadow[48];             // foot point + strength, half long axis + half width
uniform vec4 uLight[16];              // position + radius, colour
in vec2 uv; out vec4 o;

// Colour grade: indigo shadows, warm ivory highlights, slightly darker mids. Takes and returns linear light.
vec3 grade(vec3 c) {
    c = max(c, 0.0);
    float l = lum(c);
    c = max(mix(vec3(l), c, 1.24), 0.0);
    float t = smoothstep(0.0, 0.55, sqrt(l));
    c *= mix(vec3(0.80, 0.85, 1.24), vec3(1.06, 1.0, 0.92), t);
    c += vec3(0.0016, 0.0014, 0.0052) * (1.0 - t);              // lifted, never crushed blacks
    c *= mix(0.86, 1.0, smoothstep(0.0, 0.42, l));              // gentle toe
    // Shoulder on the strongest channel keeps neon hues, the overflow bleeds towards white like a real tube.
    float m = maxc(c), over = max(m - 0.68, 0.0), f = min(m, 0.68) + 0.32 * (over / (over + 0.32));
    c *= f / max(m, 1e-4);
    return mix(c, vec3(f), 0.22 * smoothstep(0.5, 3.0, over));
}
// Soft ellipses under feet and loose objects: dark at the contact, wider and fainter the further the caster is off the ground.
float shadowAt(vec3 p) {
    float open = 1.0;
    for (int i = 0; i < uShadowN; i++) {
        vec4 a = uShadow[i * 2], b = uShadow[i * 2 + 1];
        vec3 v = p - a.xyz;
        float h = dot(v, uUp);
        if (h > 0.10 || h < -2.6) continue;
        v -= uUp * h;
        float l2 = dot(b.xyz, b.xyz), along = dot(v, b.xyz) / l2, far = max(-h, 0.0), wide = 1.0 + far * 0.45;
        vec3 side = v - b.xyz * along;
        float q = (along * along + dot(side, side) / (b.w * b.w)) / (wide * wide);
        if (q > 6.0) continue;
        float up = 1.0 - far / 2.6;
        open *= 1.0 - a.w * up * up * (0.60 * exp(-q * 0.85) + 0.22 * exp(-q * 5.0)) * smoothstep(0.10, 0.03, h);
    }
    return open;
}
vec3 lightAt(vec3 p, vec3 n, float flat_) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < uLightN; i++) {
        vec4 a = uLight[i * 2];
        vec3 v = a.xyz - p;
        float d2 = dot(v, v), k = max(1.0 - d2 / (a.w * a.w), 0.0);
        sum += uLight[i * 2 + 1].rgb * k * k / (1.0 + d2 * 0.35) * mix(max(dot(n, v) / sqrt(d2 + 1e-4) * 0.85 + 0.15, 0.0), 0.35, flat_);
    }
    return sum;
}
void main() {
    vec3 s = textureLod(uColor, uv, 0.0).rgb;
    float d = textureLod(uLin, uv, 0.0).r, hand = handAt(uv, d), world = 1.0 - hand;
    vec3 c = toLin(s);
    if (uOn.w > 0.5 && world > 0.5) {
        float k = smoothstep(0.02, 0.22, coc(d));
        if (k > 0.0) c = mix(c, textureLod(uDof, uv, 0.0).rgb, k);
    }
    float glow = glowKey(s);
    float ao = uOn.x > 0.5 ? textureLod(uAo, uv, 0.0).r : 1.0;
    if (uShadowN > 0 && d < 60.0) ao *= shadowAt(viewPos(uv, d));
    c *= mix(vec3(0.30, 0.30, 0.42), vec3(1.0), mix(1.0, ao, world * (1.0 - glow)));
    if (uLightN > 0 && d < 60.0) {
        vec3 l = world > 0.5 ? lightAt(viewPos(uv, d), normalAt(uLin, uv, d), 0.0) : lightAt(vec3(0.0, 0.0, -0.6), vec3(0.0, 0.0, 1.0), 1.0);
        c += (c * 5.0 + 0.015) * l * (1.0 - glow);
    }
    if (uOn.y > 0.5) {
        vec4 r = textureLod(uSsr, uv, 0.0) * world;
        c = c * (1.0 - r.a * 0.72) + r.rgb;
    }
    c *= 1.0 + 0.55 * glow;
    vec3 wide = textureLod(uWide, uv, 0.0).rgb;
    if (d < SKY) c += wide * 0.16 * (1.0 - exp(-d * 0.018)) * world; // light hanging in the air, distance dependent
    if (uOn.z > 0.5) c += vec3(1.0, 0.93, 0.82) * textureLod(uShafts, uv, 0.0).r * mix(0.35, 1.0, world);
    c += textureLod(uBloom, uv, 0.0).rgb * uBloomAmt;
    float avg = clamp(texelFetch(uAdapt, ivec2(0), 0).r, 0.02, 0.7);
    c *= clamp(pow(0.20 / avg, 0.18), 0.88, 1.05) * 1.10 * uBright;
    c = toSrgb(grade(c));
    o = vec4(c, lum(c));
}
