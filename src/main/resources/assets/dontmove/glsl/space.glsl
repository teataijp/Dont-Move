// Asterion's surroundings. Directions are world space: north -Z, east +X, up +Y.
const vec3 SUN = vec3(-0.4414738, 0.4694716, -0.7646551);       // bearing 330, elevation 28
const vec3 PLANET = vec3(-0.4100625, 0.2419219, 0.8793818); // bearing 205, elevation 14
const float PLANET_R = 0.3584;                            // sin of a 21 degree angular radius

float h13(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float vn(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h13(i), h13(i + vec3(1,0,0)), f.x), mix(h13(i + vec3(0,1,0)), h13(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(h13(i + vec3(0,0,1)), h13(i + vec3(1,0,1)), f.x), mix(h13(i + vec3(0,1,1)), h13(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float fbm(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 5; i++) { s += a * vn(p); p = p * 2.03 + 17.7; a *= 0.5; } return s; }

vec3 nebula(vec3 d) {
    vec3 q = d * 1.6 + vec3(fbm(d * 2.1), fbm(d * 2.1 + 9.0), fbm(d * 2.1 + 21.0)) * 1.1;
    float band = exp(-pow(dot(d, normalize(vec3(0.42, 0.83, -0.36))), 2.0) * 7.0);
    float a = smoothstep(0.42, 0.85, fbm(q * 1.4)) * (0.25 + band), b = smoothstep(0.48, 0.9, fbm(q * 1.9 + 40.0)) * (0.15 + band);
    return vec3(0.0026, 0.0036, 0.0125) + vec3(0.021, 0.008, 0.050) * a + vec3(0.004, 0.018, 0.042) * b + vec3(0.007, 0.0065, 0.014) * band * fbm(d * 7.0);
}

// Ring brightness and opacity by radius in planet radii.
vec2 ring(float r) {
    if (r < 1.32 || r > 2.35) return vec2(0.0);
    float n = vn(vec3(r * 46.0, 3.0, 0.5)) * 0.6 + vn(vec3(r * 150.0, 8.0, 0.5)) * 0.4;
    float a = smoothstep(1.32, 1.42, r) * smoothstep(2.35, 2.24, r) * (0.42 + 0.58 * n);
    a *= 1.0 - 0.86 * smoothstep(0.035, 0.012, abs(r - 1.93));           // the big gap
    a *= 1.0 - 0.5 * smoothstep(0.012, 0.004, abs(r - 1.62));
    return vec2(0.55 + 0.6 * n, a);
}
float sphere(vec3 o, vec3 d, float r) { float b = dot(o, d), c = dot(o, o) - r * r, h = b * b - c; return h < 0.0 ? -1.0 : -b - sqrt(h); }

// Returns colour and coverage.
vec4 planet(vec3 d, float px) {
    vec3 o = -PLANET, tilt = normalize(vec3(0.34, 0.93, -0.20));
    vec3 col = vec3(0.0); float cov = 0.0;
    float t = sphere(o, d, PLANET_R), b = dot(o, d), miss = sqrt(max(dot(o, o) - b * b, 0.0));
    float disc = b < 0.0 ? smoothstep(PLANET_R + px, PLANET_R - px, miss) : 0.0;
    if (disc > 0.0) {
        if (t < 0.0) t = -b;
        vec3 n = normalize(o + d * t);
        float lat = dot(n, tilt);
        vec3 e = normalize(cross(tilt, vec3(0.0, 0.0, 1.0))), g = cross(tilt, e);
        vec3 sp = vec3(dot(n, e), lat, dot(n, g));
        float warp = fbm(sp * vec3(3.0, 9.0, 3.0)) - 0.5, wisps = fbm(vec3(sp.x * 5.0, lat * 34.0 + warp * 5.0, sp.z * 5.0));
        float y = lat * 8.0 + warp * 1.1;
        vec3 c = mix(vec3(0.80, 0.49, 0.30), vec3(0.97, 0.80, 0.60), 0.5 + 0.5 * sin(y * 2.3));
        c = mix(c, vec3(0.86, 0.62, 0.62), smoothstep(0.2, 0.9, sin(y * 1.31 + 1.7)) * 0.65);
        c = mix(c, vec3(0.55, 0.36, 0.42), smoothstep(0.55, 1.0, sin(y * 3.7 + 0.4)) * 0.45);
        c *= 0.78 + 0.44 * wisps;
        c = mix(c, vec3(0.60, 0.52, 0.70), smoothstep(0.62, 0.95, abs(lat)) * 0.8);
        float storm = length((sp - normalize(vec3(-0.25, -0.33, -0.9))) * vec3(1.0, 2.1, 1.0));
        c = mix(c, vec3(0.93, 0.50, 0.33), smoothstep(0.17, 0.05, storm) * 0.75);
        float l = dot(n, SUN), day = smoothstep(-0.10, 0.85, l);
        // Ring shadow.
        float dn = dot(SUN, tilt), rt = -dot(n * PLANET_R, tilt) / dn;
        if (rt > 0.0) day *= 1.0 - 0.72 * ring(length(n * PLANET_R + SUN * rt) / PLANET_R).y;
        c *= day * vec3(1.0, 0.95, 0.87) * 0.86 + vec3(0.010, 0.012, 0.034);
        float rim = pow(1.0 - max(dot(n, -d), 0.0), 3.0);
        c += vec3(0.32, 0.42, 0.95) * rim * smoothstep(-0.25, 0.6, l) * 0.42;
        col = c; cov = disc;
    }
    // Thin atmosphere halo just outside the limb.
    if (b < 0.0) {
        float h = max(miss - PLANET_R, 0.0) / PLANET_R;
        vec3 side = normalize(o - d * b);
        col += vec3(0.20, 0.28, 0.75) * exp(-h * 38.0) * (1.0 - disc) * smoothstep(-0.3, 0.8, dot(side, SUN)) * 0.35;
    }
    float den = dot(d, tilt), rt = -dot(o, tilt) / den;
    if (rt > 0.0 && (cov <= 0.0 || rt < t)) {
        vec3 p = o + d * rt; float rr = length(p) / PLANET_R;
        vec2 r = ring(rr);
        if (r.y > 0.0) {
            float lit = 1.0, bs = dot(p, SUN);
            if (bs < 0.0) lit = mix(0.05, 1.0, smoothstep(PLANET_R * 0.97, PLANET_R * 1.03, sqrt(max(dot(p, p) - bs * bs, 0.0))));
            vec3 c = mix(vec3(0.66, 0.42, 0.62), vec3(0.98, 0.78, 0.66), smoothstep(1.4, 2.15, rr)) * r.x * r.x * lit * 0.66;
            col = mix(col, c, r.y); cov = max(cov, r.y);
        }
    }
    return vec4(col, cov);
}

vec4 moon(vec3 d, vec3 c, float r, vec3 tint, float px) {
    float b = dot(-c, d), miss = sqrt(max(1.0 - b * b, 0.0));
    if (b > 0.0 || miss > r + px) return vec4(0.0);
    float t = sphere(-c, d, r); if (t < 0.0) t = -b;
    vec3 n = normalize(-c + d * t);
    float rough = fbm(n * 5.0 + c * 9.0), cr = 1.0;
    for (int i = 0; i < 9; i++) {
        vec3 q = normalize(vec3(h13(vec3(i, 1, c.x)), h13(vec3(i, 2, c.x)), h13(vec3(i, 3, c.x))) - 0.5 - c * 0.4);
        float e = length(n - q) / (0.10 + 0.22 * h13(vec3(i, 4, c.x)));
        cr *= 1.0 - 0.30 * smoothstep(1.0, 0.75, e) + 0.20 * smoothstep(0.16, 0.0, abs(e - 1.0));
    }
    float day = smoothstep(-0.04, 0.75, dot(n, SUN));
    vec3 col = tint * (0.55 + 0.7 * rough) * cr * day * 0.80 + tint * 0.012;
    return vec4(col, smoothstep(r + px, r - px, miss));
}

// Everything that does not move. Alpha is how much open space (stars) shows through.
vec4 backdrop(vec3 d, float px) {
    vec3 c = nebula(d); float open = 1.0;
    vec4 m[3];
    m[0] = moon(d, normalize(vec3(-0.6795, 0.5592, 0.4748)), 0.058, vec3(0.80, 0.79, 0.86), px);
    m[1] = moon(d, normalize(vec3(0.5567, 0.5000, 0.6634)), 0.026, vec3(0.86, 0.62, 0.52), px);
    m[2] = moon(d, normalize(vec3(0.8365, 0.5, -0.2241)), 0.085, vec3(0.62, 0.70, 0.86), px);
    for (int i = 0; i < 3; i++) { c = mix(c, m[i].rgb, m[i].a); open *= 1.0 - m[i].a; }
    vec4 p = planet(d, px);
    c = c * (1.0 - p.a) + p.rgb * (p.a > 0.0 ? 1.0 : 0.0) * max(p.a, 0.0) + (p.a > 0.0 ? vec3(0.0) : p.rgb);
    return vec4(c, open * (1.0 - p.a));
}
