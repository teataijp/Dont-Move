#version 150
#include "common.glsl"
uniform sampler2D uTex, uLin;
uniform vec2 uStep;
in vec2 uv; out vec4 o;
void main() {
    float d = textureLod(uLin, uv, 0.0).r, sum = 0.0, w = 0.0;
    for (int y = -2; y <= 1; y++) for (int x = -2; x <= 1; x++) {
        vec2 q = uv + (vec2(x, y) + 0.5) * uStep;
        float k = exp(-abs(textureLod(uLin, q, 0.0).r - d) * 6.0 / (0.4 + d * 0.06)) + 1e-4;
        sum += textureLod(uTex, q, 0.0).r * k; w += k;
    }
    o = vec4(sum / w);
}
