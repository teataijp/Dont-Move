#version 150
#include "common.glsl"
uniform sampler2D uLin, uColor;
uniform vec3 uSun; // xy screen position, z visibility weight
in vec2 uv; out vec4 o;
#ifndef STEPS
#define STEPS 24
#endif
void main() {
    vec2 dir = uSun.xy - uv;
    float asp = uTan.x / uTan.y, near = length(dir * vec2(asp, 1.0));
    float j = ign(floor(gl_FragCoord.xy)), s = 0.0, w = 0.0;
    vec2 span = dir * min(1.0, 0.85 / max(near, 1e-3));
    for (int i = 0; i < STEPS; i++) {
        float f = (float(i) + j) / float(STEPS), k = 1.0 - f * 0.55;
        vec2 q = uv + span * f;
        w += k;
        if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) continue;
        float open = step(SKY, textureLod(uLin, q, 0.0).r);
        s += open * k * exp(-length((uSun.xy - q) * vec2(asp, 1.0)) * 2.6);
    }
    o = vec4(vec3(s / w * uSun.z), 1.0);
}
