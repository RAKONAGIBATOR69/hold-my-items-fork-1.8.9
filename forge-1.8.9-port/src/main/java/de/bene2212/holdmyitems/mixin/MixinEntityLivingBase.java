package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase {

    @ModifyConstant(method = "getArmSwingAnimationEnd", constant = @Constant(intValue = 6))
    private int modifySwingDuration(int original) {
        if (HoldMyItemsConfig.vanillaAnimations || !HoldMyItemsConfig.enableCustomSwingSpeed) {
            return original;
        }
        EntityLivingBase self = (EntityLivingBase) (Object) this;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player != null && self == player) {
            return HoldMyItemsConfig.swingSpeed;
        }
        return original;
    }
}
