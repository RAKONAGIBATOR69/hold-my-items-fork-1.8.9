package de.bene2212.holdmyitems.animation;

import de.bene2212.holdmyitems.util.RenderHelper189;
import net.minecraft.item.ItemStack;

public enum AnimationTarget {
    ALL("All Items", 1),
    EMPTY_HAND("Empty Hand", 10),
    SWORD("Sword", 10),
    AXE("Axe", 10),
    PICKAXE("Pickaxe", 10),
    SHOVEL("Shovel", 10),
    HOE("Hoe", 10),
    BUCKET("Bucket", 10),
    BLOCK("Block", 5),
    ITEM("Generic Item", 3);

    private final String label;
    private final int specificity;

    AnimationTarget(String label, int specificity) {
        this.label = label;
        this.specificity = specificity;
    }

    public String getLabel() {
        return this.label;
    }

    public int getSpecificity() {
        return this.specificity;
    }

    public AnimationTarget next() {
        AnimationTarget[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public boolean matches(ItemStack stack) {
        if (this == ALL) {
            return stack != null;
        }
        if (this == EMPTY_HAND) {
            return stack == null;
        }
        if (stack == null) {
            return false;
        }
        switch (this) {
            case SWORD:
                return RenderHelper189.isSword(stack);
            case AXE:
                return RenderHelper189.isAxe(stack);
            case PICKAXE:
                return RenderHelper189.isPickaxe(stack);
            case SHOVEL:
                return RenderHelper189.isShovel(stack);
            case HOE:
                return RenderHelper189.isHoe(stack);
            case BUCKET:
                return RenderHelper189.isBucket(stack);
            case BLOCK:
                return RenderHelper189.isBlockItem(stack);
            case ITEM:
                return !RenderHelper189.isBlockItem(stack) && !RenderHelper189.isBucket(stack);
            default:
                return false;
        }
    }
}
