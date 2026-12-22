#version 150
#include "space.glsl"
uniform int uFace;
uniform float uRes;
in vec2 uv; out vec4 o;
void main() {
    vec2 q = uv * 2.0 - 1.0; vec3 d;
    if (uFace == 0) d = vec3(1.0, -q.y, -q.x); else if (uFace == 1) d = vec3(-1.0, -q.y, q.x);
    else if (uFace == 2) d = vec3(q.x, 1.0, q.y); else if (uFace == 3) d = vec3(q.x, -1.0, -q.y);
    else if (uFace == 4) d = vec3(q.x, -q.y, 1.0); else d = vec3(-q.x, -q.y, -1.0);
    vec4 b = backdrop(normalize(d), 1.2 / uRes);
    float n = h13(vec3(gl_FragCoord.xy, float(uFace) * 7.0)) - 0.5;
    o = vec4(sqrt(clamp(b.rgb, 0.0, 1.0)) + n / 255.0, b.a);
}
