#version 150
#include "common.glsl"
#include "coc.glsl"
#include "hand.glsl"
uniform sampler2D uLin, uColor;
in vec2 uv; out vec4 o;
#ifndef TAPS
#define TAPS 22
#endif
void main() {
    float d = textureLod(uLin, uv, 0.0).r, c = coc(d);
    vec3 sum = toLin(textureLod(uColor, uv, 0.0).rgb); float w = 1.0;
    float a = ign(floor(gl_FragCoord.xy)) * 6.2831853;
    vec2 asp = vec2(uSize.y / uSize.x, 1.0);
    for (int i = 0; i < TAPS; i++) {
        float r = sqrt((float(i) + 0.5) / float(TAPS)), th = a + float(i) * 2.39996323;
        vec2 q = uv + vec2(cos(th), sin(th)) * asp * r * c * 0.011;
        float qd = textureLod(uLin, q, 0.0).r;
        float k = qd < d - 0.5 ? coc(qd) : 1.0; // sharp foreground must not smear outwards, nor the hand
        k *= 1.0 - handAt(q, qd);
        vec3 s = textureLod(uColor, q, 0.0).rgb;
        sum += toLin(s) * (1.0 + 2.0 * glowKey(s)) * k; w += k;
    }
    o = vec4(sum / w, c);
}
