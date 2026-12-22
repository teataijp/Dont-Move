// Geometric normal from linear depth, taking the smaller step on each axis so silhouettes stay crisp.
vec3 normalAt(sampler2D dt, vec2 uv, float d) {
    vec2 px = 1.0 / uSize;
    float l = textureLod(dt, uv - vec2(px.x, 0), 0.0).r, r = textureLod(dt, uv + vec2(px.x, 0), 0.0).r;
    float b = textureLod(dt, uv - vec2(0, px.y), 0.0).r, t = textureLod(dt, uv + vec2(0, px.y), 0.0).r;
    vec3 p = viewPos(uv, d);
    vec3 dx = abs(l - d) < abs(r - d) ? p - viewPos(uv - vec2(px.x, 0), l) : viewPos(uv + vec2(px.x, 0), r) - p;
    vec3 dy = abs(b - d) < abs(t - d) ? p - viewPos(uv - vec2(0, px.y), b) : viewPos(uv + vec2(0, px.y), t) - p;
    vec3 n = cross(dx, dy);
    float len = length(n);
    return len > 1e-12 ? n / len : vec3(0, 0, 1);
}
