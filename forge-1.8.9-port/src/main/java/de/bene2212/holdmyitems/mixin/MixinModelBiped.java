package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import de.bene2212.holdmyitems.util.EaseMath;
import de.bene2212.holdmyitems.util.RenderHelper189;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBiped.class)
public abstract class MixinModelBiped {

    @Shadow
    public ModelRenderer bipedRightArm;

    @Shadow
    public ModelRenderer bipedLeftArm;

    @Shadow
    public boolean aimedBow;

    @Inject(method = "setRotationAngles", at = @At("TAIL"))
    private void onSetRotationAngles(
        float limbSwing,
        float limbSwingAmount,
        float ageInTicks,
        float netHeadYaw,
        float headPitch,
        float scaleFactor,
        Entity entityIn,
        CallbackInfo ci
    ) {
        if (!(entityIn instanceof AbstractClientPlayer)) {
            return;
        }

        AbstractClientPlayer player = (AbstractClientPlayer) entityIn;
        boolean isLocalPlayer = player == Minecraft.getMinecraft().thePlayer;

        // Third-person CS inspect pose when pressing bound Inspect key or previewing in Editor
        if (isLocalPlayer
            && HoldMyItemsConfig.enableThirdPersonInspect
            && HoldMyItemsMod.isInspectOrPreviewActive()
            && !player.isSwingInProgress
            && !player.isUsingItem()) {
            float p = EaseMath.clamp(HoldMyItemsMod.getActiveInspectProgress(), 0.0F, 1.0F);
            float lift = p < 0.20F
                ? EaseMath.easeOutCubic(p / 0.20F)
                : (p <= 0.78F ? 1.0F : 1.0F - EaseMath.easeInOutCubic((p - 0.78F) / 0.22F));
            float twist = EaseMath.sin(EaseMath.clamp(p / 0.50F, 0.0F, 1.0F) * 3.1415927F);
            this.bipedRightArm.rotateAngleX = -0.32F - 0.72F * lift;
            this.bipedRightArm.rotateAngleY = -0.45F * lift;
            this.bipedRightArm.rotateAngleZ = 0.16F * lift + 0.18F * twist;
            return;
        }

        // Standard vanilla Minecraft third-person animations by default
        if (HoldMyItemsConfig.vanillaAnimations || !HoldMyItemsConfig.enableThirdPersonAnimations) {
            return;
        }

        ItemStack held = player.getHeldItem();
        if (!player.isRiding() && limbSwingAmount < 0.08F && !this.aimedBow) {
            float breath = EaseMath.sin(ageInTicks * 0.075F);
            this.bipedRightArm.rotateAngleZ += 0.02F + 0.018F * breath;
            this.bipedLeftArm.rotateAngleZ -= 0.02F + 0.018F * breath;
        }

        if (held != null && !player.isSwingInProgress && !player.isUsingItem() && !this.aimedBow) {
            if (RenderHelper189.isBucket(held)) {
                this.bipedRightArm.rotateAngleX -= 0.22F;
                this.bipedRightArm.rotateAngleZ += 0.10F;
            } else if (RenderHelper189.isSword(held)) {
                this.bipedRightArm.rotateAngleX -= 0.16F;
                this.bipedRightArm.rotateAngleY -= 0.10F;
            }
        }
    }
}
