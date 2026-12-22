#version 150
uniform sampler2D uDepth;
uniform vec2 uProjZ; // P22, P32
in vec2 uv; out vec4 o;
void main() {
    float d = texelFetch(uDepth, ivec2(gl_FragCoord.xy), 0).r;
    o = vec4(d >= 0.9999999 ? 10000.0 : min(uProjZ.y / (d * 2.0 - 1.0 + uProjZ.x), 8999.0), 0.0, 0.0, 1.0);
}
