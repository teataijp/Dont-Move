#version 150
// Hologram surface. kind: 0 floor, 1 furniture, 2 wall, 3 upper walkway, 4 outline.
uniform float uTime, uOpen;
in vec4 col; in vec3 nor; in vec3 pos; in float kind; out vec4 o;
void main() {
    vec3 c = col.rgb; float a;
    float top = max(nor.y, 0.0), side = 1.0 - abs(nor.y);
    float shade = 0.72 + 0.28 * dot(nor, normalize(vec3(0.35, 0.75, 0.55)));
    if (kind < 0.5) {
        vec2 g = abs(fract(pos.xz / 5.0) - 0.5) * 5.0, w = fwidth(pos.xz) * 1.2;
        float line = max(smoothstep(w.x, 0.0, abs(g.x - 2.5)), smoothstep(w.y, 0.0, abs(g.y - 2.5)));
        a = 0.44 + 0.16 * line; c = mix(c * 0.42, c, 0.25 + 0.4 * line);
    } else if (kind < 1.5) { a = 0.46; c *= mix(0.62, 0.95, top); }
    else if (kind < 2.5) { a = mix(0.44, 0.90, top); c = mix(c * 0.62, mix(c, vec3(1.0), 0.42), top); }
    else if (kind < 3.5) { a = 0.16; c = mix(c, vec3(1.0), 0.3); }
    else { a = 0.95; c = mix(c, vec3(1.0), 0.18); }
    c *= shade;
    float sweep = exp(-pow(fract(length(pos.xz) / 90.0 - uTime * 0.09) * 9.0, 2.0)); // slow radial refresh pulse
    a += 0.07 * sweep;
    a *= smoothstep(0.0, 1.0, uOpen);
    o = vec4(c * a, a);
}
