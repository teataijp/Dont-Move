#version 150
uniform sampler2D uTex, uBase;
uniform vec2 uPx;
uniform float uMix;
in vec2 uv; out vec4 o;
vec3 s(float x, float y) { return textureLod(uTex, uv + vec2(x, y) * uPx, 0.0).rgb; }
void main() {
    vec3 c = s(0, 0) * 0.25 + (s(-1, 0) + s(1, 0) + s(0, -1) + s(0, 1)) * 0.125 + (s(-1, -1) + s(1, -1) + s(-1, 1) + s(1, 1)) * 0.0625;
    o = vec4(mix(textureLod(uBase, uv, 0.0).rgb, c, uMix), 1.0);
}
