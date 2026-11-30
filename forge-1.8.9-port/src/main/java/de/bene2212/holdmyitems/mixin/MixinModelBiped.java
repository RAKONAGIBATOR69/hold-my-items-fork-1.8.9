package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.util.RenderHelper189;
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
        if (entityIn instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer) entityIn;
            ItemStack held = player.getHeldItem();
            if (held != null && RenderHelper189.isTorchLike(held) && !player.isSwingInProgress && !player.isUsingItem()) {
                // Raise arm forward subtly when holding a torch in 3rd person (similar to lantern pose)
                this.bipedRightArm.rotateAngleX = (float) Math.toRadians(-55.0F);
                this.bipedRightArm.rotateAngleY = 0.0F;
                this.bipedRightArm.rotateAngleZ = 0.0F;
            }
        }
    }
}
