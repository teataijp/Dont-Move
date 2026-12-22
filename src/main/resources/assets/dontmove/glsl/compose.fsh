#version 150
#include "common.glsl"
#include "hand.glsl"
#include "coc.glsl"
uniform sampler2D uColor, uLin, uAo, uSsr, uBloom, uWide, uShafts, uAdapt, uDof;
uniform float uBloomAmt, uBright;
uniform vec4 uOn; // ao, ssr, shafts, dof
in vec2 uv; out vec4 o;

// Colour grade: indigo shadows, warm ivory highlights, slightly darker mids. Takes and returns linear light.
vec3 grade(vec3 c) {
    c = max(c, 0.0);
    float l = lum(c);
    c = max(mix(vec3(l), c, 1.12), 0.0);
    float t = smoothstep(0.0, 0.55, sqrt(l));
    c *= mix(vec3(0.80, 0.85, 1.24), vec3(1.045, 1.0, 0.93), t);
    c += vec3(0.0016, 0.0014, 0.0052) * (1.0 - t);              // lifted, never crushed blacks
    c *= mix(0.86, 1.0, smoothstep(0.0, 0.42, l));              // gentle toe
    // Shoulder on the strongest channel keeps neon hues, the overflow bleeds towards white like a real tube.
    float m = maxc(c), over = max(m - 0.68, 0.0), f = min(m, 0.68) + 0.32 * (over / (over + 0.32));
    c *= f / max(m, 1e-4);
    return mix(c, vec3(f), 0.22 * smoothstep(0.5, 3.0, over));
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
    if (uOn.x > 0.5) {
        float ao = mix(1.0, textureLod(uAo, uv, 0.0).r, world * (1.0 - glow));
        c *= mix(vec3(0.30, 0.30, 0.42), vec3(1.0), ao);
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
    c *= clamp(pow(0.20 / avg, 0.18), 0.88, 1.05) * 0.84 * uBright;
    c = toSrgb(grade(c));
    o = vec4(c, lum(c));
}
