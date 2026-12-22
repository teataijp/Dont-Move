#version 150
// Lays the hologram over the game on a soft dark pool that fades out before the edge of the map area.
uniform sampler2D uTex;
in vec2 uv; out vec4 o;
void main() {
    vec4 c = textureLod(uTex, uv, 0.0);
    float r = length((uv - vec2(0.5, 0.48)) * vec2(2.0, 2.05));
    float under = 0.50 * smoothstep(1.0, 0.55, r);
    o = vec4(c.rgb, c.a + under * (1.0 - c.a));
}
