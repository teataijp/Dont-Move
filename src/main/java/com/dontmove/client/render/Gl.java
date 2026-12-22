package com.dontmove.client.render;

import com.dontmove.DontMove;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Small raw GL 3.2 core layer. Everything drawn through it is bracketed by {@link State}, which reads the driver's actual
 * state and puts it back, so Minecraft's cached GlStateManager values stay truthful.
 */
public final class Gl {
    private Gl() {}

    /** Full snapshot of the state this package touches. */
    public static final class State implements AutoCloseable {
        private static final int UNITS = 10;
        private static final int[] CAPS = {GL11C.GL_BLEND, GL11C.GL_DEPTH_TEST, GL11C.GL_CULL_FACE, GL11C.GL_SCISSOR_TEST, GL11C.GL_STENCIL_TEST, GL11C.GL_COLOR_LOGIC_OP, GL11C.GL_POLYGON_OFFSET_FILL, 0x884F /* seamless cube */};
        private final int draw = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING), read = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
        private final int program = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM), vao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING), vbo = GL11C.glGetInteger(GL15C.GL_ARRAY_BUFFER_BINDING);
        private final int unpack = GL11C.glGetInteger(GL21C.GL_PIXEL_UNPACK_BUFFER_BINDING), active = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE);
        private final int depthFunc = GL11C.glGetInteger(GL11C.GL_DEPTH_FUNC), cullFace = GL11C.glGetInteger(GL11C.GL_CULL_FACE_MODE);
        private final int srcRgb = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_RGB), dstRgb = GL11C.glGetInteger(GL14C.GL_BLEND_DST_RGB), srcA = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_ALPHA), dstA = GL11C.glGetInteger(GL14C.GL_BLEND_DST_ALPHA);
        private final int eqRgb = GL11C.glGetInteger(GL20C.GL_BLEND_EQUATION_RGB), eqA = GL11C.glGetInteger(GL20C.GL_BLEND_EQUATION_ALPHA);
        private final boolean depthMask = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK);
        private final int[] viewport = new int[4], mask = new int[4], polygon = new int[2];
        private final float[] clear = new float[4];
        private final int[] tex = new int[UNITS], samplers = new int[UNITS];
        private final boolean[] caps = new boolean[CAPS.length];
        private final boolean hasSamplers = GL.getCapabilities().OpenGL33;

        public State() {
            GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, viewport);
            GL11C.glGetIntegerv(GL11C.GL_COLOR_WRITEMASK, mask); GL11C.glGetFloatv(GL11C.GL_COLOR_CLEAR_VALUE, clear);
            GL11C.glGetIntegerv(GL11C.GL_POLYGON_MODE, polygon);
            for (int i = 0; i < CAPS.length; i++) caps[i] = GL11C.glIsEnabled(CAPS[i]);
            for (int i = 0; i < UNITS; i++) {
                GL13C.glActiveTexture(GL13C.GL_TEXTURE0 + i);
                tex[i] = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
                if (hasSamplers && (samplers[i] = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING)) != 0) GL33C.glBindSampler(i, 0);
            }
            GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, 0);
            for (int c : CAPS) GL11C.glDisable(c);
            GL11C.glColorMask(true, true, true, true);
            GL11C.glDepthMask(false);
            GL11C.glPolygonMode(GL11C.GL_FRONT_AND_BACK, GL11C.GL_FILL);
            GL20C.glBlendEquationSeparate(GL14C.GL_FUNC_ADD, GL14C.GL_FUNC_ADD);
        }

        public int drawFbo() { return draw; }
        public int viewW() { return viewport[2]; }
        public int viewH() { return viewport[3]; }

        @Override public void close() {
            for (int i = 0; i < UNITS; i++) {
                GL13C.glActiveTexture(GL13C.GL_TEXTURE0 + i);
                GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, tex[i]);
                if (samplers[i] != 0) GL33C.glBindSampler(i, samplers[i]);
            }
            GL13C.glActiveTexture(active);
            for (int i = 0; i < CAPS.length; i++) if (caps[i]) GL11C.glEnable(CAPS[i]); else GL11C.glDisable(CAPS[i]);
            GL11C.glPolygonMode(GL11C.GL_FRONT_AND_BACK, polygon[0] == 0 ? GL11C.GL_FILL : polygon[0]);
            GL20C.glBlendEquationSeparate(eqRgb, eqA);
            GL14C.glBlendFuncSeparate(srcRgb, dstRgb, srcA, dstA);
            GL11C.glDepthFunc(depthFunc); GL11C.glDepthMask(depthMask); GL11C.glCullFace(cullFace);
            GL11C.glColorMask(mask[0] != 0, mask[1] != 0, mask[2] != 0, mask[3] != 0);
            GL11C.glClearColor(clear[0], clear[1], clear[2], clear[3]);
            GL30C.glBindVertexArray(vao);
            GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo);
            GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, unpack);
            GL20C.glUseProgram(program);
            GL30C.glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, draw); GL30C.glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read);
            GL11C.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    // ---- programs

    private static final Pattern INCLUDE = Pattern.compile("#include \"([^\"]+)\"");

    static String source(String name, String... defines) {
        String s = text(name);
        for (Matcher m; (m = INCLUDE.matcher(s)).find(); ) s = s.substring(0, m.start()) + text(m.group(1)) + s.substring(m.end());
        int nl = s.indexOf('\n') + 1; // #version must stay first
        StringBuilder b = new StringBuilder(s.length() + 64).append(s, 0, nl);
        for (String d : defines) b.append("#define ").append(d).append('\n');
        return b.append(s, nl, s.length()).toString();
    }

    private static String text(String name) {
        try (InputStream in = Gl.class.getResourceAsStream("/assets/dontmove/glsl/" + name)) {
            if (in == null) throw new IllegalStateException("missing shader " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r", "");
        } catch (IOException e) { throw new IllegalStateException("unreadable shader " + name, e); }
    }

    public static final class Program {
        public final int id;
        private final String name;
        private final Map<String, Integer> uniforms = new HashMap<>();
        private int unit;

        public Program(String vertex, String fragment, String... defines) {
            name = fragment;
            int v = compile(GL20C.GL_VERTEX_SHADER, vertex), f = 0, p = 0;
            try {
                f = compile(GL20C.GL_FRAGMENT_SHADER, fragment, defines);
                p = GL20C.glCreateProgram();
                GL20C.glAttachShader(p, v); GL20C.glAttachShader(p, f);
                GL20C.glBindAttribLocation(p, 0, "aPos"); GL20C.glBindAttribLocation(p, 1, "aCol"); GL20C.glBindAttribLocation(p, 2, "aNor");
                GL30C.glBindFragDataLocation(p, 0, "o");
                GL20C.glLinkProgram(p);
                if (GL20C.glGetProgrami(p, GL20C.GL_LINK_STATUS) == 0) {
                    String log = GL20C.glGetProgramInfoLog(p, 2000); GL20C.glDeleteProgram(p);
                    throw new IllegalStateException("link " + fragment + ": " + log.trim());
                }
                id = p;
            } finally { GL20C.glDeleteShader(v); if (f != 0) GL20C.glDeleteShader(f); }
        }

        private static int compile(int type, String file, String... defines) {
            int s = GL20C.glCreateShader(type);
            GL20C.glShaderSource(s, source(file, defines)); GL20C.glCompileShader(s);
            if (GL20C.glGetShaderi(s, GL20C.GL_COMPILE_STATUS) == 0) {
                String log = GL20C.glGetShaderInfoLog(s, 2000); GL20C.glDeleteShader(s);
                throw new IllegalStateException("compile " + file + ": " + log.trim());
            }
            return s;
        }

        private int at(String n) {
            Integer l = uniforms.get(n);
            if (l == null) uniforms.put(n, l = GL20C.glGetUniformLocation(id, n));
            return l;
        }

        public Program use() { GL20C.glUseProgram(id); unit = 0; return this; }
        /** Binds a 2D texture to the next unit. */
        public Program tex(String n, int texture) { return tex(n, GL11C.GL_TEXTURE_2D, texture); }
        public Program tex(String n, int target, int texture) {
            int l = at(n);
            if (l < 0) return this;
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0 + unit); GL11C.glBindTexture(target, texture); GL20C.glUniform1i(l, unit++);
            return this;
        }
        public Program set(String n, int a) { int l = at(n); if (l >= 0) GL20C.glUniform1i(l, a); return this; }
        public Program set(String n, float a) { int l = at(n); if (l >= 0) GL20C.glUniform1f(l, a); return this; }
        public Program set(String n, float a, float b) { int l = at(n); if (l >= 0) GL20C.glUniform2f(l, a, b); return this; }
        public Program set(String n, float a, float b, float c) { int l = at(n); if (l >= 0) GL20C.glUniform3f(l, a, b, c); return this; }
        public Program set(String n, float a, float b, float c, float d) { int l = at(n); if (l >= 0) GL20C.glUniform4f(l, a, b, c, d); return this; }
        private static final float[] M16 = new float[16], M9 = new float[9];
        public Program set(String n, Matrix4f m) { int l = at(n); if (l >= 0) GL20C.glUniformMatrix4fv(l, false, m.get(M16)); return this; }
        public Program set(String n, Matrix3f m) { int l = at(n); if (l >= 0) GL20C.glUniformMatrix3fv(l, false, m.get(M9)); return this; }
        /** Whole vec4 array. */
        public Program set(String n, float[] vec4s) { int l = at(n); if (l >= 0) GL20C.glUniform4fv(l, vec4s); return this; }
        public void delete() { GL20C.glDeleteProgram(id); }
        @Override public String toString() { return name; }
    }

    // ---- render targets

    public static final class Target {
        public final int w, h, tex, fbo, depth;

        public Target(int w, int h, int format, boolean linear, boolean withDepth) {
            this.w = Math.max(1, w); this.h = Math.max(1, h);
            tex = GL11C.glGenTextures(); fbo = GL30C.glGenFramebuffers(); depth = withDepth ? GL30C.glGenRenderbuffers() : 0;
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0); GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, tex);
            boolean f = format != GL11C.GL_RGBA8 && format != GL30C.GL_R8;
            int layout = format == GL30C.GL_R8 || format == GL30C.GL_R16F || format == GL30C.GL_R32F ? GL11C.GL_RED : GL11C.GL_RGBA;
            GL11C.glTexImage2D(GL11C.GL_TEXTURE_2D, 0, format, this.w, this.h, 0, layout, f ? GL11C.GL_FLOAT : GL11C.GL_UNSIGNED_BYTE, 0L);
            int filter = linear ? GL11C.GL_LINEAR : GL11C.GL_NEAREST;
            GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, filter); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, filter);
            GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_S, 0x812F); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_T, 0x812F);
            GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, 0x813D /* MAX_LEVEL */, 0);
            GL30C.glBindFramebuffer(GL30C.GL_FRAMEBUFFER, fbo);
            GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, tex, 0);
            if (withDepth) {
                GL30C.glBindRenderbuffer(GL30C.GL_RENDERBUFFER, depth);
                GL30C.glRenderbufferStorage(GL30C.GL_RENDERBUFFER, GL14C.GL_DEPTH_COMPONENT24, this.w, this.h);
                GL30C.glFramebufferRenderbuffer(GL30C.GL_FRAMEBUFFER, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_RENDERBUFFER, depth);
                GL30C.glBindRenderbuffer(GL30C.GL_RENDERBUFFER, 0);
            }
            int status = GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER);
            if (status != GL30C.GL_FRAMEBUFFER_COMPLETE) { delete(); throw new IllegalStateException("framebuffer 0x" + Integer.toHexString(status) + " for format 0x" + Integer.toHexString(format)); }
            GL11C.glClearColor(0, 0, 0, 0); GL11C.glClear(GL11C.GL_COLOR_BUFFER_BIT);
        }

        public void bind() { GL30C.glBindFramebuffer(GL30C.GL_FRAMEBUFFER, fbo); GL11C.glViewport(0, 0, w, h); }
        public void delete() { GL30C.glDeleteFramebuffers(fbo); GL11C.glDeleteTextures(tex); if (depth != 0) GL30C.glDeleteRenderbuffers(depth); }
    }

    // ---- geometry

    private static int emptyVao;

    /** Runs the bound program over the bound target. */
    public static void fullscreen() {
        if (emptyVao == 0) emptyVao = GL30C.glGenVertexArrays();
        GL30C.glBindVertexArray(emptyVao);
        GL11C.glDrawArrays(GL11C.GL_TRIANGLES, 0, 3);
    }

    /** Immutable triangle mesh on the GPU, layout from {@link Mesh}. */
    public static final class Vbo {
        private final int vao = GL30C.glGenVertexArrays(), vbo = GL15C.glGenBuffers();
        public final int vertices;

        public Vbo(Mesh m) {
            vertices = m.vertices();
            GL30C.glBindVertexArray(vao); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo);
            GL15C.glBufferData(GL15C.GL_ARRAY_BUFFER, m.trimmed(), GL15C.GL_STATIC_DRAW);
            GL20C.glEnableVertexAttribArray(0); GL20C.glVertexAttribPointer(0, 3, GL11C.GL_FLOAT, false, 20, 0);
            GL20C.glEnableVertexAttribArray(1); GL20C.glVertexAttribPointer(1, 4, GL11C.GL_UNSIGNED_BYTE, true, 20, 12);
            GL20C.glEnableVertexAttribArray(2); GL20C.glVertexAttribPointer(2, 4, GL11C.GL_BYTE, true, 20, 16);
        }

        public void draw() { draw(0, vertices); }
        public void draw(int first, int count) { if (count > 0) { GL30C.glBindVertexArray(vao); GL11C.glDrawArrays(GL11C.GL_TRIANGLES, first, count); } }
        public void delete() { GL30C.glDeleteVertexArrays(vao); GL15C.glDeleteBuffers(vbo); }
    }

    // ---- failure handling

    /** Clears stale errors so {@link #check} only reports ours. */
    static void drain() { for (int i = 0; i < 16 && GL11C.glGetError() != 0; i++) ; }
    static void check(String what) { int e = GL11C.glGetError(); if (e != 0) throw new IllegalStateException(what + ": GL error 0x" + Integer.toHexString(e)); }
    static void disabled(String effect, Throwable t) { DontMove.LOG.warn("{} disabled on this machine, continuing without it: {}", effect, String.valueOf(t)); }
}
