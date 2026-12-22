#version 150
in vec3 aPos; in vec4 aCol; in vec4 aNor;
uniform mat4 uMvp; uniform mat3 uRot;
out vec4 col; out vec3 nor; out vec3 pos;
void main() { col = aCol; nor = uRot * aNor.xyz; pos = aPos; gl_Position = uMvp * vec4(aPos, 1.0); }
