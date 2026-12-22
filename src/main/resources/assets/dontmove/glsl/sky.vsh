#version 150
uniform mat4 uInv; // screen position (x, y, 1) to world direction
out vec3 ray; out vec2 uv;
void main() {
    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    uv = p;
    ray = mat3(uInv) * vec3(p * 2.0 - 1.0, 1.0);
    gl_Position = vec4(p * 2.0 - 1.0, 1.0, 1.0);
}
