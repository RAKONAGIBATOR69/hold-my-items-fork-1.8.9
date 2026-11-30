package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import de.bene2212.holdmyitems.util.EaseMath;
import de.bene2212.holdmyitems.util.RenderHelper189;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockRedstoneRepeater;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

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
    protected abstract void transformFirstPersonItem(float equipProgress, float swingProgress);

    @Shadow
    public abstract void renderItem(EntityLivingBase entityIn, ItemStack heldStack, ItemCameraTransforms.TransformType transform);

    @Unique private float hmi$swingAngleY = 0.0F;
    @Unique private float hmi$swingAngleX = 0.0F;
    @Unique private float hmi$swingVelocityY = 0.0F;
    @Unique private float hmi$swingVelocityX = 0.0F;
    @Unique private float hmi$swingVelocityZ = 0.0F;
    @Unique private float hmi$vertVelocityYSlime = 0.0F;
    @Unique private float hmi$vertAngleYSlime = 0.0F;
    @Unique private float hmi$netherCounter = 0.0F;
    @Unique private float hmi$inWaterCounter = 0.0F;
    @Unique private float hmi$clCount = 0.0F;
    @Unique private float hmi$climbCount = 0.0F;
    @Unique private float hmi$prevAge = 0.0F;
    @Unique private boolean hmi$repPower = false;
    @Unique private boolean hmi$isAttacking = false;
    @Unique private boolean hmi$left = false;
    @Unique private final Random hmi$random = new Random();

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
    private void onRenderItemInFirstPerson(float partialTicks, CallbackInfo ci) {
        EntityPlayerSP player = this.mc.thePlayer;
        if (player == null) {
            return;
        }

        ItemStack stack = this.itemToRender;
        boolean hasItem = stack != null;

        if (!HoldMyItemsConfig.enablePunchingAnimation && !hasItem && !player.isInWater() && !player.isOnLadder()) {
            return;
        }

        if (hasItem) {
            Item item = stack.getItem();
            if (HoldMyItemsConfig.isItemDisabled(item) || HoldMyItemsConfig.isModExcluded(item)) {
                return;
            }
        }

        float equipProgress = 1.0F - (this.prevEquippedProgress + (this.equippedProgress - this.prevEquippedProgress) * partialTicks);
        float swingProgress = player.getSwingProgress(partialTicks);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * partialTicks;

        this.rotateArroundXAndY(pitch, yaw);
        this.setLightMapFromPlayer(player);
        this.rotateWithPlayerRotations(player, partialTicks);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();

        double tt = HoldMyItemsMod.deltaTime * HoldMyItemsConfig.animationSpeed;
        float dt = (float) tt;

        // Update spring physics for squishy blocks/items
        this.hmi$vertVelocityYSlime -= 0.12F * this.hmi$vertAngleYSlime * dt;
        this.hmi$vertVelocityYSlime = (float) (this.hmi$vertVelocityYSlime * Math.pow(0.82D, tt));
        this.hmi$vertAngleYSlime += this.hmi$vertVelocityYSlime * dt;
        this.hmi$vertAngleYSlime = EaseMath.clamp(this.hmi$vertAngleYSlime, -0.25F, 0.25F);

        GlStateManager.translate(
            HoldMyItemsConfig.viewmodelXOffset,
            HoldMyItemsConfig.viewmodelYOffset,
            HoldMyItemsConfig.viewmodelZOffset
        );

        float swingRot = swingProgress < 0.6F
            ? EaseMath.sin(EaseMath.clamp(swingProgress, 0.0F, 0.12506F) * 12.56F)
            : EaseMath.sin(EaseMath.clamp(swingProgress, 0.62532F, 0.75038F) * 12.56F);
        float swing = EaseMath.easeInOutBack(EaseMath.sin(swingProgress * 3.1415927F));

        if (this.mc.gameSettings.keyBindAttack.isKeyDown() && !this.hmi$isAttacking && swingProgress == 0.0F) {
            this.hmi$left = !this.hmi$left;
        }

        double speedSq = player.motionX * player.motionX + player.motionZ * player.motionZ;
        double horizontalSpeed = Math.sqrt(speedSq);

        // Swim & climb counters
        if (player.motionY > 0.0D) {
            this.hmi$climbCount += 0.1F * dt;
        } else if (player.motionY < 0.0D) {
            this.hmi$climbCount -= 0.1F * dt;
        }

        boolean isClimbing = HoldMyItemsConfig.enableClimbAndCrawlAnimation
            && player.isOnLadder()
            && !player.onGround
            && Math.abs(player.motionY) > 0.0D
            && !player.isUsingItem()
            && swingProgress == 0.0F;

        if (isClimbing) {
            this.hmi$clCount = Math.min(1.0F, this.hmi$clCount + 0.1F * dt);
            if (!RenderHelper189.isTorchLike(stack)) {
                GlStateManager.rotate(-20.0F * this.hmi$clCount, 1.0F, 0.0F, 0.0F);
            }
        } else {
            this.hmi$clCount = (float) (this.hmi$clCount * Math.pow(0.88D, tt));
        }

        if (swingProgress == 0.0F && this.hmi$clCount > 0.001F) {
            GlStateManager.translate(-player.rotationPitch / 650.0F * this.hmi$clCount, 0.0F, 0.0F);
            GlStateManager.rotate(player.rotationPitch * this.hmi$clCount, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.0F, 0.0F, player.rotationPitch / 120.0F * this.hmi$clCount);
        }

        if (HoldMyItemsConfig.enableClimbAndCrawlAnimation && player.isOnLadder() && !player.onGround && !player.isUsingItem()) {
            GlStateManager.translate(0.0D, 0.1D, -0.2D);
        }

        // Swimming animation in 1.8.9 water
        boolean isSwimming = HoldMyItemsConfig.enableSwimmingAnimation
            && player.isInWater()
            && !player.onGround
            && (horizontalSpeed > 0.05D || player.isSprinting())
            && !player.isUsingItem();

        if (isSwimming) {
            this.hmi$inWaterCounter += 0.12F * dt;
            float swimWave = EaseMath.sin(this.hmi$inWaterCounter * 1.5F);
            GlStateManager.translate(0.08F * swimWave, -0.06F + 0.04F * Math.abs(swimWave), -0.12F);
            GlStateManager.rotate(-14.0F * swimWave, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(8.0F * swimWave, 0.0F, 0.0F, 1.0F);
        } else {
            this.hmi$inWaterCounter = 0.0F;
        }

        // Climb bob
        if (player.isOnLadder() && !player.onGround && !player.isUsingItem() && swingProgress == 0.0F) {
            float s = (player.ticksExisted + partialTicks) * 0.1F;
            float h = EaseMath.cos(s * 2.0F);
            GlStateManager.rotate((RenderHelper189.isTorchLike(stack) ? 5.0F : 20.0F) * h, 1.0F, 0.0F, 0.0F);
        }

        if (!hasItem) {
            if (!player.isInvisible()) {
                if ((player.onGround || !player.isOnLadder()) && !isSwimming) {
                    GlStateManager.translate(0.0D, 0.2D * swingRot, 0.15D * swingRot);
                    GlStateManager.translate(0.1D * swing, 0.15D * swing, -0.45D * swing);
                    GlStateManager.rotate(35.0F * swing, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-30.0F * swing, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-10.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(10.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    this.renderPlayerArm(player, equipProgress, 0.0F);
                } else {
                    GlStateManager.translate(1.0D, -equipProgress * 0.3D, 0.3D);
                    GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-40.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(30.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scale(0.9F, 0.9F, 0.9F);
                    this.renderPlayerArm(player, 0.0F, 0.0F);
                }
            }
        } else if (stack.getItem() instanceof ItemMap) {
            GlStateManager.translate(0.0D, 0.1D, 0.0D);
            this.renderItemMap(player, pitch, equipProgress, swingProgress);
        } else {
            // Swing transforms for held items
            if (swingProgress > 0.0F) {
                if (RenderHelper189.isSword(stack) || RenderHelper189.isAxe(stack)) {
                    GlStateManager.translate(0.8D * swingRot, 0.3D * swingRot, -0.5D * swing);
                    GlStateManager.rotate(15.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(20.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-70.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate((RenderHelper189.isSword(stack) ? -40.0F : -30.0F) * swing, 1.0F, 0.0F, 0.0F);
                } else if (RenderHelper189.isShovel(stack)) {
                    GlStateManager.translate(0.0D, 0.15D * swingRot, -0.25D * swingRot);
                    GlStateManager.translate(0.0D, 0.0D, -0.2D * swing);
                    GlStateManager.rotate(15.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-35.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(30.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (RenderHelper189.isToolOrWeapon(stack) && stack.getItemUseAction() != EnumAction.BLOCK) {
                    GlStateManager.translate(0.1D * swingRot, 0.1D * swingRot, -0.5D * swing);
                    GlStateManager.rotate(30.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-20.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-40.0F * swing, 1.0F, 0.0F, 0.0F);
                } else {
                    GlStateManager.translate(0.1D * swingRot, 0.1D * swingRot, -0.1D * swing);
                    GlStateManager.rotate(30.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-10.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-40.0F * swing, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(10.0F * swing, 0.0F, 1.0F, 0.0F);
                }
            }

            boolean renderItemAfter = true;

            if (player.isUsingItem() && player.getItemInUseCount() > 0) {
                EnumAction action = stack.getItemUseAction();
                float useDuration = (float) stack.getMaxItemUseDuration() - ((float) player.getItemInUseCount() - partialTicks + 1.0F);

                if (action == EnumAction.EAT || action == EnumAction.DRINK) {
                    float pitchDelta = Math.min(1.0F, useDuration / 5.0F);
                    float chew = EaseMath.sin(useDuration / 2.0F * 3.14F) / 10.0F;

                    GlStateManager.translate(1.0D, 0.1D, 0.3D);
                    GlStateManager.translate(0.2D * pitchDelta, -0.7D * pitchDelta, -0.2D * pitchDelta);
                    GlStateManager.translate(0.0D, -0.2D * chew, -0.2D * chew);
                    GlStateManager.translate(0.0D, 0.1D * EaseMath.easeInOutBack(EaseMath.sin(pitchDelta * 3.14F)), 0.0D);

                    GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-40.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(30.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scale(0.9F, 0.9F, 0.9F);
                    GlStateManager.rotate(45.0F * pitchDelta, 0.0F, 1.0F, 0.0F);

                    if (!player.isInvisible()) {
                        this.renderPlayerArm(player, 0.0F, 0.0F);
                    }
                } else if (action == EnumAction.BLOCK) {
                    // 1.8.9 Sword Block / Block-hit animation with visible hand holding hilt
                    double s = Math.min(1.0D, useDuration / 4.0F);
                    float s2 = Math.min(1.0F, useDuration / 6.0F);

                    GlStateManager.translate(0.0F, -0.2F, 0.0F);
                    GlStateManager.translate(1.0F, 0.0F, 0.3F);
                    GlStateManager.translate(0.7D * s, 0.0D, -1.3D * s);
                    GlStateManager.translate(-0.2D * s2, 0.0D, 0.0D);

                    GlStateManager.rotate((float) (10.0D * Math.sin(s2 * 3.14D)), 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate((float) (70.0D * s), 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-40.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(30.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate((float) (5.0D * s), 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate((float) (-10.0D * s), 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(0.0D, 0.0D, -0.2D * s);
                    GlStateManager.scale(0.9F, 0.9F, 0.9F);

                    if (!player.isInvisible()) {
                        this.renderPlayerArm(player, 0.0F, 0.0F);
                    }
                    GlStateManager.translate(0.35D, -0.13D, -0.12D);
                    GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(10.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.translate(-0.2D, -0.04D, 0.15D);
                } else if (action == EnumAction.BOW) {
                    float f1 = Math.min(1.0F, useDuration / 20.0F);
                    float f = (f1 * f1 + f1 * 2.0F) / 3.0F;
                    if (f1 > 0.1F) {
                        float shake = EaseMath.sin((useDuration - 0.1F) * 1.3F) * (f1 - 0.1F);
                        GlStateManager.translate(0.0F, shake * 0.004F, 0.0F);
                    }
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(-0.1D, 0.0D, f1 * 0.15D);
                    if (!player.isInvisible()) {
                        this.renderPlayerArm(player, equipProgress, swingProgress);
                    }
                    GlStateManager.popMatrix();

                    GlStateManager.rotate(-75.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(15.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.8D, -equipProgress * 0.3D, -0.1D);
                } else {
                    this.transformFirstPersonItem(equipProgress, swingProgress);
                }
            } else {
                // Default held item + arm pose
                if (stack.getItemUseAction() == EnumAction.BLOCK) {
                    GlStateManager.translate(0.0D, -0.2D, 0.0D);
                }
                GlStateManager.translate(1.0D, -equipProgress * 0.3D, 0.3D);
                GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(-40.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.rotate(30.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.scale(0.9F, 0.9F, 0.9F);
                if (!player.isInvisible()) {
                    this.renderPlayerArm(player, 0.0F, 0.0F);
                }
            }

            // Attach item to rendered hand
            GlStateManager.translate(-0.3D, 0.65D, -0.1D);
            GlStateManager.rotate(-65.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(10.0F, 1.0F, 0.0F, 0.0F);

            if (RenderHelper189.isCarpet(stack)) {
                GlStateManager.translate(0.2D, -0.1D, 0.0D);
            }

            if (RenderHelper189.isBlockItem(stack)
                && stack.getItemUseAction() != EnumAction.EAT
                && !RenderHelper189.isBucket(stack)
                && !RenderHelper189.shouldSkipCustomBlockRender(stack)) {

                if (RenderHelper189.isTorchLike(stack)) {
                    float yawDelta = player.prevRotationYawHead - player.rotationYawHead;
                    float pitchDelta = player.prevRotationPitch - player.rotationPitch;
                    this.hmi$swingVelocityY += yawDelta * 0.015F * dt + swingProgress * 2.0F * dt;
                    this.hmi$swingVelocityX += pitchDelta * 0.015F * dt;
                    this.hmi$swingVelocityY -= 0.1F * this.hmi$swingAngleY * dt;
                    this.hmi$swingVelocityX -= 0.1F * this.hmi$swingAngleX * dt;
                    this.hmi$swingVelocityY = (float) (this.hmi$swingVelocityY * Math.pow(0.88D, tt));
                    this.hmi$swingVelocityX = (float) (this.hmi$swingVelocityX * Math.pow(0.88D, tt));
                    this.hmi$swingAngleY += this.hmi$swingVelocityY * dt;
                    this.hmi$swingAngleX += this.hmi$swingVelocityX * dt;

                    GlStateManager.scale(1.5F, 1.5F, 1.5F);
                    GlStateManager.rotate(-25.0F + this.hmi$swingAngleY * 0.35F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(5.0F + this.hmi$swingAngleX * 0.35F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.2D, 0.2D, 0.05D);
                } else if (RenderHelper189.isFlatPlacedBlockItem(stack)) {
                    GlStateManager.translate(0.0D, 0.0D, -0.1D);
                    GlStateManager.rotate(-5.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(15.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                } else {
                    GlStateManager.rotate(-25.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(5.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.2D, 0.2D, 0.05D);

                    if (RenderHelper189.isBanner(stack)) {
                        GlStateManager.translate(-0.2D, 0.0D, 0.0D);
                        GlStateManager.scale(1.1F, 1.1F, 1.1F);
                    } else if (stack.getItem() instanceof ItemBlock) {
                        // Render 3D block with squishy slime/plant spring and repeater pulse
                        GlStateManager.pushMatrix();
                        GlStateManager.rotate(-100.0F, 0.0F, 0.0F, 1.0F);
                        GlStateManager.rotate(10.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(20.0F, 0.0F, 1.0F, 0.0F);
                        GlStateManager.translate(0.25D, 0.1D, 0.1D);
                        GlStateManager.scale(0.32F, 0.32F, 0.32F);

                        if (RenderHelper189.isSquishyItemOrBlock(stack)) {
                            this.hmi$vertVelocityYSlime += swingProgress * 0.03F * dt;
                            if ((horizontalSpeed > 0.09D && player.onGround || isSwimming || player.isOnLadder() && !player.onGround)
                                && this.mc.gameSettings.viewBobbing) {
                                this.hmi$vertVelocityYSlime += (float) (-0.05D * horizontalSpeed * tt);
                            }
                            GlStateManager.scale(1.0F, 1.0F + this.hmi$vertAngleYSlime * -2.0F, 1.0F);
                        }

                        if (player.ticksExisted - this.hmi$prevAge >= 100.0F) {
                            this.hmi$repPower = !this.hmi$repPower;
                            this.hmi$prevAge = player.ticksExisted;
                        }

                        Block block = ((ItemBlock) stack.getItem()).getBlock();
                        IBlockState state = block.getStateFromMeta(stack.getMetadata());
                        if (block == Blocks.unpowered_repeater && this.hmi$repPower) {
                            state = Blocks.powered_repeater.getDefaultState();
                        } else if (block == Blocks.unpowered_comparator && this.hmi$repPower) {
                            state = Blocks.powered_comparator.getDefaultState();
                        }
                        if (RenderHelper189.isBed(stack)) {
                            GlStateManager.translate(0.9D, 0.0D, 0.8D);
                            GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
                        }

                        BlockRendererDispatcher dispatcher = this.mc.getBlockRendererDispatcher();
                        dispatcher.renderBlockBrightness(state, 1.0F);
                        GlStateManager.popMatrix();
                        renderItemAfter = false;
                    }
                }
            } else {
                // Non-block items & tools
                if (!RenderHelper189.isToolOrWeapon(stack) && !HoldMyItemsConfig.mb3dCompat) {
                    GlStateManager.rotate(5.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(15.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.0D, -0.05D, -0.1D);
                    GlStateManager.scale(0.7F, 0.7F, 0.7F);

                    if (RenderHelper189.isSquishyItemOrBlock(stack)) {
                        this.hmi$vertVelocityYSlime += swingProgress * 0.03F * dt;
                        if ((horizontalSpeed > 0.09D && player.onGround || isSwimming || player.isOnLadder() && !player.onGround)
                            && this.mc.gameSettings.viewBobbing) {
                            this.hmi$vertVelocityYSlime += (float) (-0.05D * horizontalSpeed * tt);
                        }
                        GlStateManager.scale(1.0F, 1.0F + this.hmi$vertAngleYSlime * -2.0F, 1.0F);
                    }
                }

                if (RenderHelper189.isToolOrWeapon(stack)) {
                    if (RenderHelper189.isSword(stack)) {
                        GlStateManager.rotate(-60.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.1D * swing, -0.1D * swing);
                    } else if (RenderHelper189.isShovel(stack)) {
                        GlStateManager.rotate(-80.0F * swingRot, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(30.0F * swing, 1.0F, 0.0F, 0.0F);
                    } else if (stack.getItemUseAction() != EnumAction.BLOCK) {
                        GlStateManager.rotate(-25.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.05D * swing, -0.05D * swing);
                    }
                }

                if (stack.getItem() == Items.nether_star) {
                    this.hmi$netherCounter += 0.9F * dt;
                    GlStateManager.translate(0.0D, 0.25D + 0.02D * EaseMath.sin(this.hmi$netherCounter * 0.1F), 0.0D);
                    GlStateManager.rotate(3.0F * EaseMath.sin(this.hmi$netherCounter * 0.2F), 1.0F, 0.0F, 0.0F);
                    float pulse = 1.0F + 0.01F * EaseMath.sin(this.hmi$netherCounter);
                    GlStateManager.scale(pulse, pulse, pulse);
                } else {
                    this.hmi$netherCounter = 0.0F;
                }

                if (HoldMyItemsConfig.mb3dCompat && RenderHelper189.isSword(stack)) {
                    GlStateManager.translate(0.0D, 0.2D, 0.0D);
                }

                if (RenderHelper189.isShovel(stack)) {
                    GlStateManager.translate(0.07D, 0.0D, 0.05D);
                    GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-15.0F, 1.0F, 0.0F, 0.0F);
                }
            }

            if (renderItemAfter) {
                RenderHelper.enableStandardItemLighting();
                this.renderItem(player, stack, ItemCameraTransforms.TransformType.FIRST_PERSON);
                RenderHelper.disableStandardItemLighting();
            }
        }

        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();

        this.hmi$isAttacking = this.mc.gameSettings.keyBindAttack.isKeyDown();
        ci.cancel();
    }
}
