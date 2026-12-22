package com.dontmove.player;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** No client can start here, so check statically that every player mixin still fits its target: methods, shadows and handler signatures. */
public final class MixinTargetsTest {
    static ClassNode read(String internal) throws Exception {
        try (InputStream in = MixinTargetsTest.class.getClassLoader().getResourceAsStream(internal + ".class")) {
            if (in == null) throw new AssertionError("missing class " + internal);
            ClassNode n = new ClassNode(); new ClassReader(in).accept(n, ClassReader.SKIP_CODE); return n;
        }
    }

    static List<AnnotationNode> notes(List<AnnotationNode> a, List<AnnotationNode> b) { List<AnnotationNode> o = new ArrayList<>(); if (a != null) o.addAll(a); if (b != null) o.addAll(b); return o; }
    static Object value(AnnotationNode a, String key) { for (int i = 0; a.values != null && i < a.values.size(); i += 2) if (a.values.get(i).equals(key)) return a.values.get(i + 1); return null; }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        String json = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/dontmove.player.mixins.json"));
        int checked = 0;
        var names = java.util.regex.Pattern.compile("\"(\\w+Mixin)\"").matcher(json);
        while (names.find()) {
            ClassNode mix = read("com/dontmove/player/mixin/" + names.group(1));
            ClassNode target = null;
            for (AnnotationNode a : notes(mix.visibleAnnotations, mix.invisibleAnnotations)) if (a.desc.endsWith("/Mixin;")) target = read(((List<Type>) value(a, "value")).get(0).getInternalName());
            for (FieldNode f : mix.fields) for (AnnotationNode a : notes(f.visibleAnnotations, f.invisibleAnnotations)) if (a.desc.endsWith("/Shadow;")) {
                ClassNode t = target; StaminaTest.check(t.fields.stream().anyMatch(x -> x.name.equals(f.name) && x.desc.equals(f.desc)), mix.name + " shadow " + f.name); checked++;
            }
            for (MethodNode m : mix.methods) for (AnnotationNode a : notes(m.visibleAnnotations, m.invisibleAnnotations)) {
                ClassNode t = target;
                if (a.desc.endsWith("/Shadow;")) { StaminaTest.check(t.methods.stream().anyMatch(x -> x.name.equals(m.name) && x.desc.equals(m.desc)), mix.name + " shadow " + m.name); checked++; }
                if (!a.desc.endsWith("/Inject;")) continue;
                String want = ((List<String>) value(a, "method")).get(0), name = want.contains("(") ? want.substring(0, want.indexOf('(')) : want;
                List<MethodNode> hits = t.methods.stream().filter(x -> want.contains("(") ? (x.name + x.desc).equals(want) : x.name.equals(name)).toList();
                StaminaTest.check(hits.size() == 1, mix.name + " target " + want + " matched " + hits.size());
                Type ret = Type.getReturnType(hits.get(0).desc);
                String params = hits.get(0).desc.substring(1, hits.get(0).desc.indexOf(')'));
                String cb = ret == Type.VOID_TYPE ? "CallbackInfo;" : "CallbackInfoReturnable;";
                StaminaTest.check(m.desc.startsWith("(" + params) || m.desc.startsWith("(Lorg/spongepowered"), mix.name + "." + m.name + " parameters " + m.desc);
                StaminaTest.check(m.desc.endsWith(cb + ")V"), mix.name + "." + m.name + " callback " + m.desc);
                checked++;
            }
        }
        StaminaTest.check(checked >= 25, "looked at " + checked + " bindings");
    }
}
