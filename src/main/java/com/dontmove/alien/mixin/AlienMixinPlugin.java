package com.dontmove.alien.mixin;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** The invokers reach package-private Stalker helpers, which the module system only allows once the class itself is public. */
public final class AlienMixinPlugin implements IMixinConfigPlugin {
    @Override public void postApply(String targetName, ClassNode target, String mixinName, IMixinInfo info) {
        if (mixinName.endsWith("Access")) target.access |= Opcodes.ACC_PUBLIC;
    }
    @Override public void preApply(String targetName, ClassNode target, String mixinName, IMixinInfo info) {}
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetName, String mixinName) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
}
