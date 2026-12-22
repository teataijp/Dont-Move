uniform vec3 uFocus; // distance, sharp half range, strength
float coc(float d) { return clamp(abs(1.0 / max(d, 0.05) - 1.0 / uFocus.x) * uFocus.x - uFocus.y, 0.0, 1.0) * uFocus.z; }
