#version 150
uniform sampler2D uNow, uPrev;
uniform float uRate; // 1 on the first frame
out vec4 o;
void main() {
    float n = texelFetch(uNow, ivec2(0), 0).r, p = texelFetch(uPrev, ivec2(0), 0).r;
    if (!(n > 0.0)) n = 0.2;
    if (!(p > 0.0)) p = n;
    o = vec4(mix(p, n, uRate), 0.0, 0.0, 1.0);
}
