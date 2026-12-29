package dev.useminecraft.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MouseHandler.class)
public interface MouseInput {
    @Invoker("onMove")
    void useminecraft$move(long window, double x, double y);

    @Invoker("onPress")
    void useminecraft$button(long window, int button, int action, int modifiers);
}
