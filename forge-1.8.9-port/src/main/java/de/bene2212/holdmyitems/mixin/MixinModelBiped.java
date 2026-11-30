package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import de.bene2212.holdmyitems.util.EaseMath;
import de.bene2212.holdmyitems.util.RenderHelper189;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBiped.class)
public abstract class MixinModelBiped {

    @Shadow
    public ModelRenderer bipedHead;

    @Shadow
    public ModelRenderer bipedHeadwear;

    @Shadow
    public ModelRenderer bipedBody;

    @Shadow
    public ModelRenderer bipedRightArm;

    @Shadow
    public ModelRenderer bipedLeftArm;

    @Shadow
    public ModelRenderer bipedRightLeg;

    @Shadow
    public ModelRenderer bipedLeftLeg;

    @Shadow
    public boolean isSneak;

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
        if (!HoldMyItemsConfig.enableThirdPersonAnimations || !(entityIn instanceof AbstractClientPlayer)) {
            return;
        }

        AbstractClientPlayer player = (AbstractClientPlayer) entityIn;
        ItemStack held = player.getHeldItem();
        boolean isLocalPlayer = player == Minecraft.getMinecraft().thePlayer;

        // Subtle idle breathing on arms when standing still
        if (!player.isRiding() && limbSwingAmount < 0.08F && !this.aimedBow) {
            float breath = EaseMath.sin(ageInTicks * 0.075F);
            this.bipedRightArm.rotateAngleZ += 0.025F + 0.022F * breath;
            this.bipedLeftArm.rotateAngleZ -= 0.025F + 0.022F * breath;
            this.bipedRightArm.rotateAngleX += 0.018F * EaseMath.cos(ageInTicks * 0.06F);
            this.bipedLeftArm.rotateAngleX -= 0.018F * EaseMath.cos(ageInTicks * 0.06F);
        }

        // Dynamic sprint forward lean & arm pump
        if (player.isSprinting() && !this.isSneak && !player.isRiding() && !player.isInWater()) {
            float sprintLean = 0.14F * EaseMath.clamp(limbSwingAmount, 0.0F, 1.0F);
            this.bipedBody.rotateAngleX += sprintLean;
            this.bipedHead.rotateAngleX -= sprintLean * 0.55F;
            ModelBase.copyModelAngles(this.bipedHead, this.bipedHeadwear);
            this.bipedLeftArm.rotateAngleX *= 1.15F;
        }

        // Third-person swimming animation in water
        if (HoldMyItemsConfig.enableSwimmingAnimation && player.isInWater() && !player.onGround && !player.isRiding()) {
            float swimCycle = ageInTicks * 0.24F;
            float stroke = EaseMath.sin(swimCycle);
            float counterStroke = EaseMath.cos(swimCycle);
            if (!player.isSwingInProgress && !player.isUsingItem()) {
                this.bipedRightArm.rotateAngleX = -1.65F + 0.55F * stroke;
                this.bipedRightArm.rotateAngleZ = 0.28F + 0.22F * counterStroke;
            }
            this.bipedLeftArm.rotateAngleX = -1.65F - 0.55F * stroke;
            this.bipedLeftArm.rotateAngleZ = -0.28F - 0.22F * counterStroke;
            this.bipedRightLeg.rotateAngleX = 0.45F * stroke;
            this.bipedLeftLeg.rotateAngleX = -0.45F * stroke;
            return;
        }

        // Sword blocking pose in third person
        if (player.isUsingItem() && held != null && held.getItemUseAction() == EnumAction.BLOCK) {
            this.bipedRightArm.rotateAngleX = -0.92F;
            this.bipedRightArm.rotateAngleY = -0.52F;
            this.bipedRightArm.rotateAngleZ = 0.12F;
            return;
        }

        // Third-person inspect animation when pressing F
        if (isLocalPlayer && HoldMyItemsMod.inspectActive && !player.isSwingInProgress && !player.isUsingItem()) {
            float p = EaseMath.clamp(HoldMyItemsMod.inspectProgress, 0.0F, 1.0F);
            float lift = p < 0.20F
                ? EaseMath.easeOutCubic(p / 0.20F)
                : (p <= 0.78F ? 1.0F : 1.0F - EaseMath.easeInOutCubic((p - 0.78F) / 0.22F));
            float flick = EaseMath.sin(EaseMath.clamp(p / 0.48F, 0.0F, 1.0F) * 3.1415927F);
            this.bipedRightArm.rotateAngleX = -0.35F - 0.75F * lift;
            this.bipedRightArm.rotateAngleY = -0.42F * lift;
            this.bipedRightArm.rotateAngleZ = 0.18F * lift + 0.24F * flick;
            return;
        }

        // Item-specific third-person carry poses
        if (held != null && !player.isSwingInProgress && !player.isUsingItem() && !this.aimedBow) {
            float walkBlend = EaseMath.clamp(limbSwingAmount, 0.0F, 1.0F);
            float walkWave = EaseMath.cos(limbSwing * 0.6662F + 3.1415927F) * walkBlend;

            if (RenderHelper189.isTorchLike(held)) {
                float torchSway = EaseMath.sin(ageInTicks * 0.09F) * 0.03F;
                this.bipedRightArm.rotateAngleX = -0.95F + walkWave * 0.14F;
                this.bipedRightArm.rotateAngleY = -0.10F;
                this.bipedRightArm.rotateAngleZ = 0.06F + torchSway;
            } else if (RenderHelper189.isBucket(held)) {
                // Arm slightly extended & carrying bucket by top handle
                this.bipedRightArm.rotateAngleX = -0.44F + walkWave * 0.16F;
                this.bipedRightArm.rotateAngleY = -0.06F;
                this.bipedRightArm.rotateAngleZ = 0.16F;
            } else if (RenderHelper189.isSword(held)) {
                // Combat ready carry stance
                this.bipedRightArm.rotateAngleX = -0.36F + walkWave * 0.34F;
                this.bipedRightArm.rotateAngleY = -0.14F;
                this.bipedRightArm.rotateAngleZ = 0.08F;
            } else if (RenderHelper189.isAxe(held)) {
                // Heavier lowered carry
                this.bipedRightArm.rotateAngleX = -0.28F + walkWave * 0.32F;
                this.bipedRightArm.rotateAngleY = -0.08F;
                this.bipedRightArm.rotateAngleZ = 0.15F;
            } else if (RenderHelper189.isPickaxe(held) || RenderHelper189.isShovel(held) || RenderHelper189.isHoe(held)) {
                this.bipedRightArm.rotateAngleX = -0.34F + walkWave * 0.34F;
                this.bipedRightArm.rotateAngleY = -0.06F;
                this.bipedRightArm.rotateAngleZ = 0.09F;
            }
        }
    }
}
