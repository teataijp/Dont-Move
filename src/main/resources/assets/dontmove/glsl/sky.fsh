#version 150
#ifndef BAKED
#include "space.glsl"
#else
const vec3 SUN = vec3(-0.4414738, 0.4694716, -0.7646551);
uniform samplerCube uCube;
#endif
uniform float uTime, uPix; // seconds; angular size of a pixel
uniform float uReady;      // 0 while the backdrop is still being prepared
in vec3 ray; in vec2 uv; out vec4 o;

vec3 h33(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.xxy + p.yxx) * p.zyx); }

// One star per cell on the faces of a cube, always at least a pixel wide so nothing shimmers as the view turns.
vec3 stars(vec3 d, float n, float density, float gain) {
    vec3 a = abs(d); vec2 q; float f;
    if (a.x > a.y && a.x > a.z) { q = d.yz / a.x; f = d.x > 0.0 ? 1.0 : 2.0; }
    else if (a.y > a.z) { q = d.xz / a.y; f = d.y > 0.0 ? 3.0 : 4.0; }
    else { q = d.xy / a.z; f = d.z > 0.0 ? 5.0 : 6.0; }
    vec2 g = q * n, id = floor(g);
    vec3 h = h33(vec3(id, f * 19.0 + n)), k = h33(vec3(id.yx + 71.0, f + n));
    if (h.z > density) return vec3(0.0);
    vec2 e = (fract(g) - (0.2 + 0.6 * h.xy)) / n;
    float mag = pow(k.x, 9.0), size = max(uPix * 0.85, 0.00055 + 0.0008 * mag);
    float s = exp(-dot(e, e) / (size * size)) * min(1.0, pow(0.0011 / uPix, 1.0));
    float tw = 1.0 + (0.10 + 0.16 * k.y) * sin(uTime * (0.7 + 1.9 * k.z) + k.y * 40.0);
    vec3 tint = k.y < 0.18 ? vec3(1.0, 0.80, 0.62) : k.y < 0.42 ? vec3(0.98, 0.95, 0.90) : k.y < 0.85 ? vec3(0.72, 0.84, 1.0) : vec3(0.72, 0.66, 1.0);
    return tint * s * tw * (0.06 + 0.94 * mag) * gain;
}
void main() {
    vec3 d = normalize(ray);
#ifdef BAKED
    vec4 b = textureLod(uCube, d, 0.0); b.rgb *= b.rgb;
    b = mix(vec4(0.0026, 0.0036, 0.0125, 1.0), b, uReady);
#else
    vec4 b = backdrop(d, uPix);
#endif
    vec3 c = b.rgb;
    if (b.a > 0.01) {
        float w = uTime * 0.00035, cs = cos(w), sn = sin(w); // the field drifts as the station orbits
        vec3 r = vec3(cs * d.x + sn * d.z, d.y, cs * d.z - sn * d.x);
        c += (stars(r, 46.0, 0.34, 1.0) + stars(r, 110.0, 0.20, 0.55) + stars(r, 12.0, 0.26, 2.4)) * b.a;
        float m = max(dot(d, SUN), 0.0), a = acos(min(m, 1.0));
        c += (vec3(1.0, 0.97, 0.9) * 6.0 * smoothstep(0.0125, 0.0100, a) + vec3(1.0, 0.78, 0.55) * (0.30 * exp(-a * 42.0) + 0.05 * exp(-a * 9.0))) * b.a;
    }
    c = max(c, 0.0);
    c = pow(c, vec3(0.4545));
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    o = vec4(min(c, 1.0) + n / 255.0, 1.0);
}
