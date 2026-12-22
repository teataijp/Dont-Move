package com.dontmove.lobby;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** One player as captured by the photobooth. Coordinates are relative to the stage centre, x across and z toward the camera. */
public record Figure(UUID id, String name, float x, float y, float z, float bodyYaw, float headYaw, float pitch, int pose, boolean crouch, boolean lying) {
    public static final String[] POSES = {"Natural", "Wave", "Cheer", "Flex", "Point", "Salute", "T-pose", "Zombie"};

    void write(FriendlyByteBuf b) {
        b.writeUUID(id); b.writeUtf(name, 16); b.writeFloat(x); b.writeFloat(y); b.writeFloat(z);
        b.writeFloat(bodyYaw); b.writeFloat(headYaw); b.writeFloat(pitch); b.writeByte(pose); b.writeBoolean(crouch); b.writeBoolean(lying);
    }
    static Figure read(FriendlyByteBuf b) {
        return new Figure(b.readUUID(), b.readUtf(16), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte(), b.readBoolean(), b.readBoolean());
    }

    /** Arm angles {right x, right z, left x, left z} in radians for a photo pose; null means leave them alone. */
    public static float[] arms(int pose) {
        return switch (pose) {
            case 1 -> new float[]{-2.7f, .35f, 0, -.1f};
            case 2 -> new float[]{-2.8f, .4f, -2.8f, -.4f};
            case 3 -> new float[]{-1.9f, 1.1f, -1.9f, -1.1f};
            case 4 -> new float[]{-1.5f, -.1f, .2f, -.15f};
            case 5 -> new float[]{-2.25f, -.45f, 0, -.05f};
            case 6 -> new float[]{0, 1.55f, 0, -1.55f};
            case 7 -> new float[]{-1.5f, .1f, -1.5f, -.1f};
            default -> null;
        };
    }
}
