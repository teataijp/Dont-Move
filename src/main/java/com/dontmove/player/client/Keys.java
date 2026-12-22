package com.dontmove.player.client;

import com.dontmove.client.InputContext.Action;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;

/**
 * Bindings. Movement, jump, crouch, sprint, attack and use keep the player's own vanilla bindings; every action Minecraft
 * does not have gets a mapping in the Don't Move category. All are rebindable in the controls screen.
 */
public final class Keys {
    private static final IKeyConflictContext STATION = new IKeyConflictContext() {
        @Override public boolean isActive() { return PlayerClient.onStation(); }
        @Override public boolean conflicts(IKeyConflictContext o) { return o == this; }
    };
    private static final EnumMap<Action, KeyMapping> OWN = new EnumMap<>(Action.class);
    static {
        // "drop" and "settings" were "throw" (G) and "host" (Q) in 1.0.0; new names, so the new keys also reach saved options.
        own(Action.THROW, "drop", GLFW.GLFW_KEY_Q); own(Action.RAGDOLL, "ragdoll", GLFW.GLFW_KEY_Z);
        own(Action.MORPH, "morph", GLFW.GLFW_KEY_V); own(Action.VENT, "vent", GLFW.GLFW_KEY_E);
        own(Action.MAP, "map", GLFW.GLFW_KEY_TAB); own(Action.HOST, "settings", GLFW.GLFW_KEY_C);
        own(Action.LISTEN, "listen", GLFW.GLFW_KEY_F); own(Action.TAIL, "tail", GLFW.GLFW_KEY_R);
        own(Action.SURRENDER, "surrender", GLFW.GLFW_KEY_H);
        own(Action.SWAP, "swap", InputConstants.UNKNOWN.getValue());
    }
    private Keys() {}

    private static void own(Action a, String name, int key) {
        OWN.put(a, new KeyMapping("key.dontmove." + name, STATION, InputConstants.Type.KEYSYM, key, "key.categories.dontmove"));
    }

    static void register(RegisterKeyMappingsEvent e) { OWN.values().forEach(e::register); }

    static void yieldVoiceKeys(int key, int scan) {
        Minecraft mc = Minecraft.getInstance();
        boolean ours = false;
        for (var e : OWN.entrySet()) ours |= e.getValue().matches(key, scan) && !(e.getKey() == Action.MORPH && com.dontmove.client.ClientState.phase == com.dontmove.core.RoundPhase.LOBBY);
        if (ours) for (KeyMapping k : mc.options.keyMappings) if (k.getName().startsWith("key.voice_chat") || k.getName().startsWith("key.voicechat") || k.getCategory().contains("voicechat")) while (k.consumeClick()) { }
    }

    public static boolean isOurs(KeyMapping k) { return k.getKeyConflictContext() == STATION; }

    static KeyMapping of(Action a) {
        Options o = Minecraft.getInstance().options;
        return switch (a) {
            case ATTACK -> o.keyAttack; case USE -> o.keyUse; case JUMP -> o.keyJump; case CROUCH -> o.keyShift; case SPRINT -> o.keySprint;
            case FORWARD -> o.keyUp; case BACK -> o.keyDown; case LEFT -> o.keyLeft; case RIGHT -> o.keyRight;
            default -> OWN.get(a);
        };
    }

    /** Short enough for a key cap. */
    static String name(Action a) {
        KeyMapping k = of(a);
        if (k.isUnbound()) return a == Action.SWAP ? "Wheel" : "Unbound";
        if (k.getKey().getType() == InputConstants.Type.MOUSE) return switch (k.getKey().getValue()) {
            case 0 -> "LMB"; case 1 -> "RMB"; case 2 -> "MMB"; default -> "M" + (k.getKey().getValue() + 1);
        };
        String s = k.getTranslatedKeyMessage().getString();
        return s.length() == 1 ? s.toUpperCase(java.util.Locale.ROOT) : s;
    }
}
