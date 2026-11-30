package de.bene2212.holdmyitems.util;

import com.google.common.collect.Multimap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockSlime;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockVine;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemBucketMilk;
import net.minecraft.item.ItemCarrotOnAStick;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;

import java.util.Collection;

public final class RenderHelper189 {

    private RenderHelper189() {}

    public static float getAttackDamage(ItemStack stack) {
        if (stack == null) {
            return 0.0F;
        }
        float total = 0.0F;
        Multimap<String, AttributeModifier> modifiers = stack.getAttributeModifiers();
        if (modifiers != null) {
            Collection<AttributeModifier> dmgMods = modifiers.get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName());
            if (dmgMods != null) {
                for (AttributeModifier mod : dmgMods) {
                    total += (float) mod.getAmount();
                }
            }
        }
        return total;
    }

    public static boolean isToolOrWeapon(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof ItemArmor) {
            return false;
        }
        EnumAction action = stack.getItemUseAction();
        if (action == EnumAction.EAT || action == EnumAction.DRINK) {
            return false;
        }
        return item instanceof ItemTool
            || item instanceof ItemSword
            || item instanceof ItemHoe
            || item instanceof ItemShears
            || item instanceof ItemFishingRod
            || item instanceof ItemCarrotOnAStick
            || action == EnumAction.BOW
            || action == EnumAction.BLOCK
            || getAttackDamage(stack) != 0.0F;
    }

    public static boolean isSword(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemSword;
    }

    public static boolean isAxe(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemAxe;
    }

    public static boolean isShovel(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemSpade;
    }

    public static boolean isPickaxe(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemPickaxe;
    }

    public static boolean isHoe(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemHoe;
    }

    public static boolean isBucket(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ItemBucket || item instanceof ItemBucketMilk;
    }

    public static boolean isThrowable(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.experience_bottle
            || item == Items.egg
            || item == Items.ender_eye
            || item == Items.snowball
            || item == Items.ender_pearl) {
            return true;
        }
        return item instanceof ItemPotion && ItemPotion.isSplash(stack.getMetadata());
    }

    public static boolean isBlockItem(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        return block != null && block != Blocks.air;
    }

    public static boolean isTorchLike(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block instanceof BlockTorch) {
            return true;
        }
        String name = stack.getUnlocalizedName();
        return name != null && name.toLowerCase().contains("torch");
    }

    public static boolean isFlatPlacedBlockItem(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.string || item == Items.redstone || item instanceof ItemDoor) {
            return true;
        }
        Block block = Block.getBlockFromItem(item);
        if (block == null || block == Blocks.air) {
            return false;
        }
        if (block instanceof BlockLeavesBase || block instanceof BlockBanner) {
            return false;
        }
        return block == Blocks.lever
            || block == Blocks.tripwire_hook
            || block instanceof BlockPane
            || block instanceof BlockRailBase
            || block instanceof BlockLadder
            || block instanceof BlockVine
            || block instanceof BlockRedstoneWire
            || block instanceof BlockDoor;
    }

    public static boolean isSquishyItemOrBlock(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.feather || item == Items.slime_ball) {
            return true;
        }
        Block block = Block.getBlockFromItem(item);
        if (block == null || block == Blocks.air) {
            return false;
        }
        return block instanceof BlockSlime
            || block instanceof BlockFlower
            || block instanceof BlockBush
            || block instanceof BlockSapling
            || block instanceof BlockLeavesBase
            || block instanceof BlockTallGrass;
    }

    public static boolean isBed(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemBed;
    }

    public static boolean isCarpet(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        return block instanceof BlockCarpet;
    }

    public static boolean isBanner(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        return stack.getItem() == Items.banner || Block.getBlockFromItem(stack.getItem()) instanceof BlockBanner;
    }

    public static boolean shouldSkipCustomBlockRender(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemSign;
    }
}
