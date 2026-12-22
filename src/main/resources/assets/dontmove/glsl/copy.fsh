#version 150
uniform sampler2D uTex;
in vec2 uv; out vec4 o;
void main() { o = textureLod(uTex, uv, 0.0); }
