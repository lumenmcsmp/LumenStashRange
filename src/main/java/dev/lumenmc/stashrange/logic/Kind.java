package dev.lumenmc.stashrange.logic;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * What counts as "the same item type" for quick stack and restock. LumenBackpacks and LumenMirror make their items out of
 * vanilla ones (a backpack is a chest, a mirror an echo shard...) marked in {@code custom_data}; those are types of their
 * own, never mixed up with the base item. Read from the data alone, so neither mod is needed.
 */
public record Kind(Item item, String mark) {
    private static final String[] KEYS = {"lumenbackpacks", "lumenmirror"};

    public static Kind of(ItemStack stack) {
        return new Kind(stack.getItem(), mark(stack));
    }

    /** A backpack is never moved by this mod. */
    public static boolean isBackpack(ItemStack stack) {
        return mark(stack).equals("lumenbackpacks=backpack");
    }

    private static String mark(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        var tag = data.copyTag();
        for (String key : KEYS) if (tag.contains(key)) return key + "=" + tag.getStringOr(key, "");
        return "";
    }
}
