package com.dontmove.client.render;

import com.dontmove.api.Services;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Other renderers. With a shader pack active every custom pass stands down; Sodium needs nothing special because only the finished frame is read. */
public final class Compat {
    private Compat() {}
    private static MethodHandle packInUse;
    private static boolean looked;

    public static boolean shaderPack() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus")) try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object it = api.getMethod("getInstance").invoke(null);
                packInUse = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(it);
            } catch (Throwable t) { Gl.disabled("Shader pack detection", t); }
        }
        if (packInUse == null) return false;
        try { return (boolean) packInUse.invoke(); } catch (Throwable t) { packInUse = null; return false; }
    }

    /** True while the local client is inside the Don't Move world. */
    public static boolean onStation() {
        var level = Minecraft.getInstance().level;
        return level != null && Services.station.isStation(level);
    }
}
