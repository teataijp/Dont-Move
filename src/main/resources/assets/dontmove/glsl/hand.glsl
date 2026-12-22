// 1 where the first person hand covers the world. The hand is drawn after a depth clear, so both depths differ there.
uniform sampler2D uRawDepth;
uniform vec2 uProjZ;
uniform float uHand;
float handAt(vec2 uv, float world) {
    if (uHand < 0.5) return 0.0;
    float d = textureLod(uRawDepth, uv, 0.0).r;
    if (d >= 0.9999999) return 0.0;
    float l = uProjZ.y / (d * 2.0 - 1.0 + uProjZ.x);
    return abs(l - world) > 0.02 + world * 0.01 ? 1.0 : 0.0;
}
