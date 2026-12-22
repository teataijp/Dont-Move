// Shared helpers. Camera space here is the space right before a pure perspective projection (view bob already applied).
uniform vec2 uTan;      // tan of half fov, x and y
uniform vec2 uSize;     // full resolution
uniform float uTime;    // seconds, wrapped
const float SKY = 9000.0;

float lum(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float maxc(vec3 c) { return max(c.r, max(c.g, c.b)); }
float minc(vec3 c) { return min(c.r, min(c.g, c.b)); }
vec3 toLin(vec3 c) { return c * (c * (c * 0.305306011 + 0.682171111) + 0.012522878); }
vec3 toSrgb(vec3 c) { return max(1.055 * pow(max(c, 0.0), vec3(0.416666667)) - 0.055, 0.0); }
vec3 viewPos(vec2 uv, float d) { return vec3((uv * 2.0 - 1.0) * uTan * d, -d); }
vec2 project(vec3 p) { return p.xy / (-p.z * uTan) * 0.5 + 0.5; }
// Centre of the full resolution texel under a reduced resolution pixel, so depth and position always agree.
vec2 snap(vec2 uv) { return (floor(uv * uSize - 0.25) + 0.5) / uSize; }
float ign(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }
float hash12(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
// Light energy a pixel emits beyond what the 8 bit frame can hold. Saturated neon and near-white lamps qualify, lit ivory does not.
float glowKey(vec3 s) {
    float m = maxc(s), sat = m > 0.001 ? (m - minc(s)) / m : 0.0;
    float neon = smoothstep(0.76, 0.99, m) * smoothstep(0.42, 0.78, sat);
    float lamp = smoothstep(0.955, 1.0, lum(s)) * 0.8 + smoothstep(0.985, 1.0, m) * smoothstep(0.86, 0.97, lum(s)) * 0.35;
    return clamp(neon + lamp, 0.0, 1.0);
}
