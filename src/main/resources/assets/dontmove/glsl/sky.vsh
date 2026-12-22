#version 150
uniform mat4 uInv; // inverse of projection * world rotation
out vec3 ray; out vec2 uv;
void main() {
    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    uv = p;
    vec4 a = uInv * vec4(p * 2.0 - 1.0, -1.0, 1.0), b = uInv * vec4(p * 2.0 - 1.0, 1.0, 1.0);
    ray = b.xyz / b.w - a.xyz / a.w;
    gl_Position = vec4(p * 2.0 - 1.0, 1.0, 1.0);
}
