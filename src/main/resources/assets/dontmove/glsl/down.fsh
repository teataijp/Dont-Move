#version 150
uniform sampler2D uTex;
uniform vec2 uPx;
in vec2 uv; out vec4 o;
vec3 s(float x, float y) { return textureLod(uTex, uv + vec2(x, y) * uPx, 0.0).rgb; }
void main() {
    vec3 c = s(0, 0) * 0.125 + (s(-1, -1) + s(1, -1) + s(-1, 1) + s(1, 1)) * 0.125
           + (s(-2, 0) + s(2, 0) + s(0, -2) + s(0, 2)) * 0.0625 + (s(-2, -2) + s(2, -2) + s(-2, 2) + s(2, 2)) * 0.03125;
    o = vec4(c, 1.0);
}
