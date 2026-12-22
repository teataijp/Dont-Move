#version 150
uniform float uBlink, uFade, uSunlit;
uniform vec3 uFill;
in vec4 col; in vec3 nor; in vec3 pos; out vec4 o;
const vec3 SUN = vec3(-0.4414738, 0.4694716, -0.7646551), PLANET = vec3(-0.4100625, 0.2419219, 0.8793818);
void main() {
    vec3 n = normalize(nor), c = col.rgb * col.rgb;
    float l = max(dot(n, SUN), 0.0), b = max(dot(n, PLANET) * 0.5 + 0.5, 0.0);
    vec3 lit = c * (vec3(1.0, 0.94, 0.84) * l * 0.95 * uSunlit + vec3(0.20, 0.13, 0.12) * b * 0.45 * uSunlit + uFill);
    // Emission 0..0.5 steady, above 0.5 blinking navigation lights.
    float e = col.a <= 0.502 ? col.a * 2.0 : (col.a - 0.5) * 2.0 * uBlink;
    vec3 r = lit * (1.0 - e) + c * e * 1.25;
    o = vec4(pow(clamp(r, 0.0, 1.0), vec3(0.4545)), uFade);
}
