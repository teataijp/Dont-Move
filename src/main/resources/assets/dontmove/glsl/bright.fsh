#version 150
#include "common.glsl"
uniform sampler2D uColor;
uniform vec2 uPx;
in vec2 uv; out vec4 o;
void main() {
    vec3 sum = vec3(0.0); float w = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 q = uv + (vec2(i & 1, i >> 1) * 2.0 - 1.0) * uPx;
        vec3 s = textureLod(uColor, q, 0.0).rgb;
        vec3 e = toLin(s) * glowKey(s) * 3.0;
        float k = 1.0 / (1.0 + lum(e)); // tames single bright texels
        sum += e * k; w += k;
    }
    o = vec4(sum / w, 1.0);
}
