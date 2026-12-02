package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.animation.AnimationDefinition;
import de.bene2212.holdmyitems.animation.AnimationPose;
import de.bene2212.holdmyitems.animation.AnimationStorage;
import de.bene2212.holdmyitems.animation.AnimationTrigger;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer {

    @Shadow
    @Final
    private Minecraft mc;

    @Shadow
    private ItemStack itemToRender;

    @Shadow
    private float equippedProgress;

    @Shadow
    private float prevEquippedProgress;

    @Shadow
    protected abstract void rotateArroundXAndY(float angle, float angleY);

    @Shadow
    protected abstract void setLightMapFromPlayer(AbstractClientPlayer clientPlayer);

    @Shadow
    protected abstract void rotateWithPlayerRotations(EntityPlayerSP entityplayerspIn, float partialTicks);

    @Shadow
    protected abstract void renderItemMap(AbstractClientPlayer clientPlayer, float pitch, float equipProgress, float swingProgress);

    @Shadow
    protected abstract void renderPlayerArm(AbstractClientPlayer clientPlayer, float equipProgress, float swingProgress);

    @Shadow
    public abstract void renderItem(EntityLivingBase entityIn, ItemStack heldStack, ItemCameraTransforms.TransformType transform);

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
    private void onRenderItemInFirstPerson(float partialTicks, CallbackInfo ci) {
        EntityPlayerSP player = this.mc.thePlayer;
        if (player == null) {
            return;
        }

        ItemStack stack = this.itemToRender;
        float swingProgress = player.getSwingProgress(partialTicks);

        // 1. Live Editor Preview takes top priority while editing keyframes
        AnimationDefinition activeDef = null;
        float animProgress = 0.0F;
        boolean previewing = HoldMyItemsMod.editorPreviewActive && HoldMyItemsMod.editorPreviewDef != null;

        if (previewing) {
            activeDef = HoldMyItemsMod.editorPreviewDef;
            animProgress = HoldMyItemsMod.editorPreviewProgress;
        } else if (HoldMyItemsMod.inspectActive
            && HoldMyItemsMod.activeInspectDef != null
            && HoldMyItemsConfig.enableInspectAnimation
            && !player.isUsingItem()
            && swingProgress == 0.0F) {
            // 2. CS-style Inspect triggered strictly by bound Inspect key
            if (stack != null) {
                Item item = stack.getItem();
                if (HoldMyItemsConfig.isItemDisabled(item) || HoldMyItemsConfig.isModExcluded(item)) {
                    return;
                }
            }
            activeDef = HoldMyItemsMod.activeInspectDef;
            animProgress = HoldMyItemsMod.inspectProgress;
        } else if (!HoldMyItemsConfig.vanillaAnimations && !player.isUsingItem()) {
            // 3. Optional Custom Swing / Idle Hold mode (only if user turns off Vanilla Mode in Editor/Config)
            if (stack != null) {
                Item item = stack.getItem();
                if (HoldMyItemsConfig.isItemDisabled(item) || HoldMyItemsConfig.isModExcluded(item)) {
                    return;
                }
            }
            if (swingProgress > 0.0F) {
                AnimationDefinition swingDef = AnimationStorage.findBestAnimation(AnimationTrigger.SWING, stack);
                if (swingDef != null) {
                    activeDef = swingDef;
                    animProgress = swingProgress;
                }
            } else {
                AnimationDefinition holdDef = AnimationStorage.findBestAnimation(AnimationTrigger.HOLD_IDLE, stack);
                if (holdDef != null) {
                    activeDef = holdDef;
                    float loopSec = Math.max(0.4F, holdDef.durationSeconds);
                    animProgress = ((player.ticksExisted + partialTicks) / 20.0F % loopSec) / loopSec;
                }
            }
        }

        // Default: let standard Vanilla Minecraft 1.8.9 animations render untouched!
        if (activeDef == null) {
            return;
        }

        AnimationPose pose = activeDef.sample(animProgress);
        float equipProgress = 1.0F - (this.prevEquippedProgress + (this.equippedProgress - this.prevEquippedProgress) * partialTicks);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * partialTicks;

        this.rotateArroundXAndY(pitch, yaw);
        this.setLightMapFromPlayer(player);
        this.rotateWithPlayerRotations(player, partialTicks);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();

        GlStateManager.translate(
            HoldMyItemsConfig.viewmodelXOffset,
            HoldMyItemsConfig.viewmodelYOffset,
            HoldMyItemsConfig.viewmodelZOffset
        );

        if (stack == null) {
            if (!player.isInvisible()) {
                GlStateManager.translate(pose.posX, pose.posY, pose.posZ);
                GlStateManager.rotate(pose.rotY, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(pose.rotX, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(pose.rotZ, 0.0F, 0.0F, 1.0F);
                GlStateManager.scale(pose.scale, pose.scale, pose.scale);
                this.renderPlayerArm(player, equipProgress, 0.0F);
            }
        } else if (stack.getItem() instanceof ItemMap) {
            GlStateManager.translate(pose.posX * 0.5F, pose.posY * 0.5F, pose.posZ * 0.5F);
            this.renderItemMap(player, pitch, equipProgress, swingProgress);
        } else {
            if (activeDef.showArm && !player.isInvisible()) {
                this.hmi$renderInspectArm(player, equipProgress, pose);
            }

            // Camera-space translation relative to vanilla's resting position
            GlStateManager.translate(pose.posX, pose.posY, pose.posZ);

            // Vanilla first-person item anchor (0.56, -0.52, -0.72) + equip drop
            GlStateManager.translate(0.56F, -0.52F - equipProgress * 0.6F, -0.72F);

            // Keyframed rotation in camera space centered directly on the item
            GlStateManager.rotate(pose.rotY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(pose.rotX, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(pose.rotZ, 0.0F, 0.0F, 1.0F);
            GlStateManager.scale(pose.scale, pose.scale, pose.scale);

            // Vanilla's base rotation & scale
            GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.scale(0.4F, 0.4F, 0.4F);

            this.renderItem(player, stack, ItemCameraTransforms.TransformType.FIRST_PERSON);
        }

        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        ci.cancel();
    }

    @Unique
    private void hmi$renderInspectArm(AbstractClientPlayer player, float equipProgress, AnimationPose pose) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(pose.posX * 0.85F, pose.posY * 0.85F, pose.posZ * 0.65F);
        GlStateManager.translate(0.10F, -0.14F, 0.08F);
        GlStateManager.rotate(pose.rotY * 0.25F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(pose.rotX * 0.12F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(pose.rotZ * 0.35F, 0.0F, 0.0F, 1.0F);
        this.renderPlayerArm(player, equipProgress, 0.0F);
        GlStateManager.popMatrix();
    }
}
