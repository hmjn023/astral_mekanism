package dev.useminecraft.mixin;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(KeyboardHandler.class)
public interface KeyboardInput {
    @Invoker("charTyped")
    void useminecraft$type(long window, int codePoint, int modifiers);
}
