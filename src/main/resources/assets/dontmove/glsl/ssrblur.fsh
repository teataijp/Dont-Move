#version 150
#include "common.glsl"
uniform sampler2D uTex, uLin;
uniform vec2 uStep;
in vec2 uv; out vec4 o;
void main() {
    float d = textureLod(uLin, uv, 0.0).r;
    float spread = clamp(16.0 / d, 0.5, 2.6);
    vec4 sum = vec4(0.0); float w = 0.0;
    for (int i = -4; i <= 4; i++) {
        vec2 q = uv + uStep * float(i) * spread;
        float dz = abs(textureLod(uLin, q, 0.0).r - d);
        float k = exp(-float(i * i) * 0.11 - dz * 2.0 / (0.3 + d * 0.12));
        sum += textureLod(uTex, q, 0.0) * k; w += k;
    }
    o = sum / max(w, 1e-4);
}
