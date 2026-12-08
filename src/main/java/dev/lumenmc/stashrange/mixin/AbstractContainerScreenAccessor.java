package dev.lumenmc.stashrange.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads where the window is (it moves with the recipe book) and which slot the cursor is on. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int lumenstashrange$leftPos();

    @Accessor("topPos")
    int lumenstashrange$topPos();

    @Accessor("imageWidth")
    int lumenstashrange$imageWidth();

    @Accessor("imageHeight")
    int lumenstashrange$imageHeight();

    @Accessor("hoveredSlot")
    Slot lumenstashrange$hoveredSlot();
}
