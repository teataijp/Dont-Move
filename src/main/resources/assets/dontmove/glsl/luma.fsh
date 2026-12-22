#version 150
#include "common.glsl"
uniform sampler2D uSoft;
in vec2 uv; out vec4 o;
// Centre-weighted log average of the softened frame, in one 1x1 target.
void main() {
    float s = 0.0, w = 0.0;
    for (int y = 0; y < 14; y++) for (int x = 0; x < 20; x++) {
        vec2 q = (vec2(x, y) + 0.5) / vec2(20.0, 14.0);
        float k = 1.0 - 0.6 * length(q - 0.5);
        s += log(lum(toLin(textureLod(uSoft, q, 0.0).rgb)) + 0.004) * k; w += k;
    }
    o = vec4(exp(s / w), 0.0, 0.0, 1.0);
}
