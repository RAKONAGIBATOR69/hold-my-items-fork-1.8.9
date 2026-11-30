package de.bene2212.holdmyitems.mixin;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import de.bene2212.holdmyitems.util.EaseMath;
import de.bene2212.holdmyitems.util.RenderHelper189;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;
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
    protected abstract void transformFirstPersonItem(float equipProgress, float swingProgress);

    @Shadow
    public abstract void renderItem(EntityLivingBase entityIn, ItemStack heldStack, ItemCameraTransforms.TransformType transform);

    // Torch & squishy spring physics
    @Unique private float hmi$swingAngleY = 0.0F;
    @Unique private float hmi$swingAngleX = 0.0F;
    @Unique private float hmi$swingVelocityY = 0.0F;
    @Unique private float hmi$swingVelocityX = 0.0F;
    @Unique private float hmi$vertVelocityYSlime = 0.0F;
    @Unique private float hmi$vertAngleYSlime = 0.0F;
    @Unique private float hmi$netherCounter = 0.0F;
    @Unique private float hmi$inWaterCounter = 0.0F;
    @Unique private float hmi$clCount = 0.0F;
    @Unique private float hmi$prevAge = 0.0F;
    @Unique private boolean hmi$repPower = false;
    @Unique private boolean hmi$isAttacking = false;
    @Unique private boolean hmi$left = false;

    // Universal hand micro-motion, inertia & landing physics
    @Unique private float hmi$idleTime = 0.0F;
    @Unique private float hmi$walkPhase = 0.0F;
    @Unique private float hmi$walkBlend = 0.0F;
    @Unique private float hmi$camSwayYaw = 0.0F;
    @Unique private float hmi$camSwayPitch = 0.0F;
    @Unique private float hmi$camVelYaw = 0.0F;
    @Unique private float hmi$camVelPitch = 0.0F;
    @Unique private float hmi$fallOffset = 0.0F;
    @Unique private float hmi$fallVel = 0.0F;
    @Unique private float hmi$strafeTilt = 0.0F;
    @Unique private boolean hmi$wasOnGround = true;
    @Unique private float hmi$lastYaw = 0.0F;
    @Unique private float hmi$lastPitch = 0.0F;
    @Unique private double hmi$lastMotionX = 0.0D;
    @Unique private double hmi$lastMotionZ = 0.0D;
    @Unique private boolean hmi$hasPrevFrame = false;

    // Bucket handle pendulum & internal fluid slosh physics
    @Unique private float hmi$bucketAngleX = 0.0F;
    @Unique private float hmi$bucketAngleZ = 0.0F;
    @Unique private float hmi$bucketVelX = 0.0F;
    @Unique private float hmi$bucketVelZ = 0.0F;
    @Unique private float hmi$liquidTiltX = 0.0F;
    @Unique private float hmi$liquidTiltZ = 0.0F;
    @Unique private float hmi$liquidVelX = 0.0F;
    @Unique private float hmi$liquidVelZ = 0.0F;
    @Unique private float hmi$liquidBounce = 0.0F;
    @Unique private float hmi$liquidBounceVel = 0.0F;
    @Unique private float hmi$liquidWavePhase = 0.0F;
    @Unique private final ItemStack hmi$emptyBucketShell = new ItemStack(Items.bucket);

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true)
    private void onRenderItemInFirstPerson(float partialTicks, CallbackInfo ci) {
        EntityPlayerSP player = this.mc.thePlayer;
        if (player == null) {
            return;
        }

        ItemStack stack = this.itemToRender;
        boolean hasItem = stack != null;

        if (!HoldMyItemsConfig.enablePunchingAnimation
            && !hasItem
            && !player.isInWater()
            && !player.isOnLadder()
            && !HoldMyItemsMod.inspectActive) {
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

        double realDt = Math.max(0.0005D, HoldMyItemsMod.deltaTime);
        double tt = realDt * HoldMyItemsConfig.animationSpeed;
        float dt = (float) tt;
        float secDt = (float) realDt;

        // Per-item weight determines inertia & follow-through
        float itemWeight = 0.90F;
        if (hasItem) {
            if (RenderHelper189.isBucket(stack)) {
                itemWeight = 1.35F;
            } else if (RenderHelper189.isAxe(stack)) {
                itemWeight = 1.30F;
            } else if (RenderHelper189.isPickaxe(stack)) {
                itemWeight = 1.10F;
            } else if (RenderHelper189.isSword(stack)) {
                itemWeight = 0.88F;
            } else if (RenderHelper189.isThrowable(stack) || RenderHelper189.isHoe(stack)) {
                itemWeight = 0.78F;
            }
        } else {
            itemWeight = 0.75F;
        }

        // Frame-rate independent camera turn & movement acceleration deltas
        float frameDeltaYaw = 0.0F;
        float frameDeltaPitch = 0.0F;
        double accelX = 0.0D;
        double accelZ = 0.0D;
        if (this.hmi$hasPrevFrame) {
            frameDeltaYaw = EaseMath.clamp(EaseMath.wrapDegrees(player.rotationYawHead - this.hmi$lastYaw), -10.0F, 10.0F);
            frameDeltaPitch = EaseMath.clamp(player.rotationPitch - this.hmi$lastPitch, -10.0F, 10.0F);
            accelX = player.motionX - this.hmi$lastMotionX;
            accelZ = player.motionZ - this.hmi$lastMotionZ;
        }
        this.hmi$lastYaw = player.rotationYawHead;
        this.hmi$lastPitch = player.rotationPitch;
        this.hmi$lastMotionX = player.motionX;
        this.hmi$lastMotionZ = player.motionZ;
        this.hmi$hasPrevFrame = true;

        // Alive idle micro-motion + walk bobbing
        this.hmi$idleTime += secDt;
        double speedSq = player.motionX * player.motionX + player.motionZ * player.motionZ;
        double horizontalSpeed = Math.sqrt(speedSq);
        float walkTarget = (player.onGround && !player.isInWater())
            ? EaseMath.clamp((float) (horizontalSpeed / 0.14D), 0.0F, 1.30F)
            : 0.0F;
        this.hmi$walkBlend += (walkTarget - this.hmi$walkBlend) * Math.min(1.0F, secDt * 9.0F);
        this.hmi$walkPhase += secDt * (5.5F + 6.0F * this.hmi$walkBlend);

        float strafeTarget = EaseMath.clamp(player.moveStrafing, -1.0F, 1.0F);
        this.hmi$strafeTilt += (strafeTarget - this.hmi$strafeTilt) * Math.min(1.0F, secDt * 10.0F);

        // Camera turn spring inertia (controlled & responsive)
        this.hmi$camVelYaw -= frameDeltaYaw * 0.34F * itemWeight;
        this.hmi$camVelPitch -= frameDeltaPitch * 0.30F * itemWeight;
        this.hmi$camVelYaw += (-95.0F * this.hmi$camSwayYaw - 12.5F * this.hmi$camVelYaw) * secDt;
        this.hmi$camVelPitch += (-95.0F * this.hmi$camSwayPitch - 12.5F * this.hmi$camVelPitch) * secDt;
        this.hmi$camSwayYaw = EaseMath.clamp(this.hmi$camSwayYaw + this.hmi$camVelYaw * secDt, -8.5F, 8.5F);
        this.hmi$camSwayPitch = EaseMath.clamp(this.hmi$camSwayPitch + this.hmi$camVelPitch * secDt, -7.5F, 7.5F);

        // Jump, fall & landing weight spring
        if (!this.hmi$wasOnGround && player.onGround) {
            this.hmi$fallVel -= 0.52F * itemWeight;
            this.hmi$liquidBounceVel -= 0.42F;
        }
        this.hmi$wasOnGround = player.onGround;
        float airTarget = player.onGround ? 0.0F : EaseMath.clamp((float) (-player.motionY * 0.12D), -0.07F, 0.08F);
        this.hmi$fallVel += (120.0F * (airTarget - this.hmi$fallOffset) - 14.0F * this.hmi$fallVel) * secDt;
        this.hmi$fallOffset = EaseMath.clamp(this.hmi$fallOffset + this.hmi$fallVel * secDt, -0.09F, 0.09F);

        // Squishy block/item spring physics
        this.hmi$vertVelocityYSlime -= 0.12F * this.hmi$vertAngleYSlime * dt;
        this.hmi$vertVelocityYSlime = (float) (this.hmi$vertVelocityYSlime * Math.pow(0.82D, tt));
        this.hmi$vertAngleYSlime += this.hmi$vertVelocityYSlime * dt;
        this.hmi$vertAngleYSlime = EaseMath.clamp(this.hmi$vertAngleYSlime, -0.25F, 0.25F);

        // User config offsets
        GlStateManager.translate(
            HoldMyItemsConfig.viewmodelXOffset,
            HoldMyItemsConfig.viewmodelYOffset,
            HoldMyItemsConfig.viewmodelZOffset
        );

        // Subtle global hand micro-motion, walk sway & camera inertia
        float idleBreathX = 0.005F * EaseMath.cos(this.hmi$idleTime * 1.15F);
        float idleBreathY = 0.007F * EaseMath.sin(this.hmi$idleTime * 1.75F);
        float idleWristTilt = 0.9F * EaseMath.sin(this.hmi$idleTime * 1.35F);

        float walkBobX = 0.018F * this.hmi$walkBlend * EaseMath.sin(this.hmi$walkPhase);
        float walkBobY = -0.016F * this.hmi$walkBlend * Math.abs(EaseMath.cos(this.hmi$walkPhase));
        float walkRoll = 2.0F * this.hmi$walkBlend * EaseMath.sin(this.hmi$walkPhase) + 2.4F * this.hmi$strafeTilt;

        if (!player.isUsingItem()) {
            GlStateManager.translate(
                idleBreathX + walkBobX - this.hmi$camSwayYaw * 0.0038F,
                idleBreathY + walkBobY + this.hmi$fallOffset + this.hmi$camSwayPitch * 0.0035F,
                0.0F
            );
            GlStateManager.rotate(this.hmi$camSwayYaw * 0.72F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(this.hmi$camSwayPitch * 0.65F + idleWristTilt, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(walkRoll, 0.0F, 0.0F, 1.0F);
        }

        float swingRot = swingProgress < 0.6F
            ? EaseMath.sin(EaseMath.clamp(swingProgress, 0.0F, 0.12506F) * 12.56F)
            : EaseMath.sin(EaseMath.clamp(swingProgress, 0.62532F, 0.75038F) * 12.56F);
        float swing = EaseMath.easeInOutBack(EaseMath.sin(swingProgress * 3.1415927F));

        if (this.mc.gameSettings.keyBindAttack.isKeyDown() && !this.hmi$isAttacking && swingProgress == 0.0F) {
            this.hmi$left = !this.hmi$left;
        }

        // Sleek CS-style inspect / spin curves
        float inspectP = HoldMyItemsMod.inspectActive && !player.isUsingItem() && swingProgress == 0.0F
            ? EaseMath.clamp(HoldMyItemsMod.inspectProgress, 0.0F, 1.0F)
            : 0.0F;
        float inspectLift = 0.0F;
        float inspectSpin = 0.0F;
        float inspectFlick = 0.0F;
        float inspectHoldTilt = 0.0F;
        if (inspectP > 0.0F) {
            if (inspectP < 0.18F) {
                inspectLift = EaseMath.easeOutCubic(inspectP / 0.18F);
            } else if (inspectP <= 0.78F) {
                inspectLift = 1.0F;
            } else {
                inspectLift = 1.0F - EaseMath.easeInOutCubic((inspectP - 0.78F) / 0.22F);
            }

            float spinPhase = EaseMath.clamp(inspectP / 0.45F, 0.0F, 1.0F);
            inspectSpin = EaseMath.easeOutCubic(spinPhase);
            inspectFlick = EaseMath.sin(spinPhase * 3.1415927F);

            if (inspectP > 0.34F && inspectP < 0.56F) {
                inspectHoldTilt = EaseMath.easeInOutCubic((inspectP - 0.34F) / 0.22F);
            } else if (inspectP >= 0.56F && inspectP < 0.76F) {
                inspectHoldTilt = 1.0F;
            } else if (inspectP >= 0.76F) {
                inspectHoldTilt = 1.0F - EaseMath.easeInOutCubic((inspectP - 0.76F) / 0.24F);
            }
        }

        // Climb & swim states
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

        if (player.isOnLadder() && !player.onGround && !player.isUsingItem() && swingProgress == 0.0F) {
            float s = (player.ticksExisted + partialTicks) * 0.1F;
            float h = EaseMath.cos(s * 2.0F);
            GlStateManager.rotate((RenderHelper189.isTorchLike(stack) ? 5.0F : 20.0F) * h, 1.0F, 0.0F, 0.0F);
        }

        if (!hasItem) {
            if (!player.isInvisible()) {
                if ((player.onGround || !player.isOnLadder()) && !isSwimming) {
                    if (inspectP > 0.0F) {
                        GlStateManager.translate(-0.16F * inspectLift, 0.14F * inspectLift, -0.12F * inspectLift);
                        GlStateManager.rotate(20.0F * inspectLift, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(16.0F * inspectFlick, 0.0F, 0.0F, 1.0F);
                    }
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
            boolean isBucket = RenderHelper189.isBucket(stack);
            boolean isSword = RenderHelper189.isSword(stack);
            boolean isAxe = RenderHelper189.isAxe(stack);
            boolean isPickaxe = RenderHelper189.isPickaxe(stack);
            boolean isShovel = RenderHelper189.isShovel(stack);
            boolean isHoe = RenderHelper189.isHoe(stack);
            boolean isThrowable = RenderHelper189.isThrowable(stack);
            boolean isTool = RenderHelper189.isToolOrWeapon(stack);

            // Distinct realistic swing arcs per tool/item class
            if (swingProgress > 0.0F) {
                if (isSword) {
                    float dir = this.hmi$left ? 1.0F : -1.0F;
                    GlStateManager.translate(0.72D * swingRot, 0.26D * swingRot, -0.48D * swing);
                    GlStateManager.rotate(14.0F * swingRot * dir, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(20.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-64.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-40.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (isAxe) {
                    GlStateManager.translate(0.82D * swingRot, 0.30D * swingRot, -0.44D * swing);
                    GlStateManager.rotate(12.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(24.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-72.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-34.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (isPickaxe) {
                    GlStateManager.translate(0.16D * swingRot, 0.18D * swingRot, -0.52D * swing);
                    GlStateManager.rotate(-8.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(28.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-22.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-44.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (isShovel) {
                    GlStateManager.translate(0.08D * swingRot, 0.14D * swingRot, -0.35D * swing);
                    GlStateManager.rotate(12.0F * swingRot, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-38.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (isBucket) {
                    GlStateManager.translate(0.04D * swingRot, 0.04D * swingRot, -0.20D * swing);
                    GlStateManager.rotate(-16.0F * swing, 1.0F, 0.0F, 0.0F);
                } else if (isTool && stack.getItemUseAction() != EnumAction.BLOCK) {
                    GlStateManager.translate(0.1D * swingRot, 0.1D * swingRot, -0.46D * swing);
                    GlStateManager.rotate(28.0F * swingRot, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(-18.0F * swingRot, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(-38.0F * swing, 1.0F, 0.0F, 0.0F);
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
                // Grounded, realistic arm posture per item type (hand always keeps grip!)
                if (isSword) {
                    GlStateManager.translate(-0.03D, -0.12D, -0.04D);
                    GlStateManager.rotate(4.0F, 0.0F, 1.0F, 0.0F);
                } else if (isAxe) {
                    GlStateManager.translate(0.03D, -0.04D, 0.02D);
                    GlStateManager.rotate(6.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-6.0F, 0.0F, 0.0F, 1.0F);
                } else if (isPickaxe) {
                    GlStateManager.translate(-0.02D, 0.03D, -0.03D);
                    GlStateManager.rotate(-4.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(6.0F, 1.0F, 0.0F, 0.0F);
                } else if (isShovel) {
                    GlStateManager.translate(0.02D, -0.02D, -0.02D);
                } else if (isBucket) {
                    // Lift carrying arm clearly into lower-right view so bucket body & liquid show!
                    GlStateManager.translate(-0.18D, 0.26D, -0.18D);
                    GlStateManager.rotate(8.0F, 0.0F, 1.0F, 0.0F);
                } else if (isThrowable) {
                    GlStateManager.translate(-0.02D, 0.02D, -0.03D);
                } else if (stack.getItemUseAction() == EnumAction.BLOCK) {
                    GlStateManager.translate(0.0D, -0.2D, 0.0D);
                }

                if (inspectP > 0.0F) {
                    float breath = EaseMath.sin(inspectP * 6.2831855F * 1.5F);
                    GlStateManager.translate(
                        -0.20F * inspectLift,
                        0.12F * inspectLift + 0.010F * breath * inspectLift,
                        -0.14F * inspectLift
                    );
                    GlStateManager.rotate(16.0F * inspectLift, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(-10.0F * inspectLift, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(12.0F * inspectFlick, 0.0F, 0.0F, 1.0F);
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

            if (isBucket) {
                // Convert world horizontal acceleration into local player forward/side impulses
                float yawRad = player.rotationYaw * 0.017453292F;
                float sinYaw = EaseMath.sin(yawRad);
                float cosYaw = EaseMath.cos(yawRad);
                float localForwardAccel = (float) (-accelX * sinYaw + accelZ * cosYaw);
                float localRightAccel = (float) (accelX * cosYaw + accelZ * sinYaw);

                // 1) Suspended handle pendulum spring-damper
                float swingImpulse = swingProgress > 0.0F ? 14.0F * swing * secDt : 0.0F;
                float targetPendulumX = EaseMath.clamp(
                    -pitch * 0.36F - (float) (horizontalSpeed * 18.0D) + this.hmi$fallOffset * 70.0F,
                    -26.0F,
                    26.0F
                );
                float targetPendulumZ = EaseMath.clamp(this.hmi$strafeTilt * 8.0F, -14.0F, 14.0F);

                this.hmi$bucketVelX += (frameDeltaPitch * 1.2F + localForwardAccel * 340.0F + swingImpulse);
                this.hmi$bucketVelZ += (-frameDeltaYaw * 1.4F + localRightAccel * 340.0F);
                this.hmi$bucketVelX += (58.0F * (targetPendulumX - this.hmi$bucketAngleX) - 7.5F * this.hmi$bucketVelX) * secDt;
                this.hmi$bucketVelZ += (58.0F * (targetPendulumZ - this.hmi$bucketAngleZ) - 7.5F * this.hmi$bucketVelZ) * secDt;
                this.hmi$bucketAngleX = EaseMath.clamp(this.hmi$bucketAngleX + this.hmi$bucketVelX * secDt, -34.0F, 34.0F);
                this.hmi$bucketAngleZ = EaseMath.clamp(this.hmi$bucketAngleZ + this.hmi$bucketVelZ * secDt, -34.0F, 34.0F);

                // 2) Internal fluid slosh spring-damper (lava is heavier/more viscous than water/milk)
                boolean isLava = stack.getItem() == Items.lava_bucket;
                float sloshStiffness = isLava ? 34.0F : 64.0F;
                float sloshDamping = isLava ? 6.8F : 4.2F;
                float sloshDrive = isLava ? 0.65F : 1.0F;

                this.hmi$liquidVelX += (-this.hmi$bucketVelX * 0.012F - localForwardAccel * 18.0F) * sloshDrive;
                this.hmi$liquidVelZ += (-this.hmi$bucketVelZ * 0.012F - localRightAccel * 18.0F) * sloshDrive;
                this.hmi$liquidVelX += (-sloshStiffness * this.hmi$liquidTiltX - sloshDamping * this.hmi$liquidVelX) * secDt;
                this.hmi$liquidVelZ += (-sloshStiffness * this.hmi$liquidTiltZ - sloshDamping * this.hmi$liquidVelZ) * secDt;
                this.hmi$liquidTiltX = EaseMath.clamp(this.hmi$liquidTiltX + this.hmi$liquidVelX * secDt, -0.42F, 0.42F);
                this.hmi$liquidTiltZ = EaseMath.clamp(this.hmi$liquidTiltZ + this.hmi$liquidVelZ * secDt, -0.42F, 0.42F);

                this.hmi$liquidBounceVel += (float) (-player.motionY * 0.09D * sloshDrive);
                this.hmi$liquidBounceVel += (-75.0F * this.hmi$liquidBounce - 6.5F * this.hmi$liquidBounceVel) * secDt;
                this.hmi$liquidBounce = EaseMath.clamp(this.hmi$liquidBounce + this.hmi$liquidBounceVel * secDt, -0.055F, 0.055F);
                this.hmi$liquidWavePhase += secDt * (isLava ? 3.2F : 6.4F);

                // Align to upright camera space (same proven 3-axis chain as 3D blocks)
                GlStateManager.rotate(-25.0F, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(5.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(-25.0F, 0.0F, 0.0F, 1.0F);

                // Position handle grip right in the hand fingers, angled slightly so top & sloshing liquid are visible
                GlStateManager.translate(0.14D, 0.10D, 0.08D);
                GlStateManager.rotate(18.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(-16.0F, 0.0F, 1.0F, 0.0F);

                if (inspectP > 0.0F) {
                    GlStateManager.rotate(20.0F * inspectHoldTilt, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(24.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                }

                // Pendulum swing around the handle grip pivot (top of 0.58-scaled bucket is +0.254 above center)
                GlStateManager.rotate(this.hmi$bucketAngleX, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(this.hmi$bucketAngleZ, 0.0F, 0.0F, 1.0F);
                GlStateManager.translate(0.0D, -0.23D, 0.0D);

                RenderHelper.enableStandardItemLighting();
                this.renderItem(player, this.hmi$emptyBucketShell, ItemCameraTransforms.TransformType.FIRST_PERSON);
                RenderHelper.disableStandardItemLighting();

                if (stack.getItem() != Items.bucket) {
                    this.hmi$renderBucketLiquid(
                        stack,
                        this.hmi$liquidTiltX,
                        this.hmi$liquidTiltZ,
                        this.hmi$liquidBounce,
                        this.hmi$liquidWavePhase
                    );
                }
                renderItemAfter = false;
            } else if (RenderHelper189.isBlockItem(stack)
                && stack.getItemUseAction() != EnumAction.EAT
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
                    if (inspectP > 0.0F) {
                        GlStateManager.rotate(22.0F * inspectHoldTilt, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(18.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                    }
                } else if (RenderHelper189.isFlatPlacedBlockItem(stack)) {
                    GlStateManager.translate(0.0D, 0.0D, -0.1D);
                    GlStateManager.rotate(-5.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(15.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    if (inspectP > 0.0F) {
                        GlStateManager.rotate(26.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                    }
                } else {
                    GlStateManager.rotate(-25.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(5.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.2D, 0.2D, 0.05D);

                    if (RenderHelper189.isBanner(stack)) {
                        GlStateManager.translate(-0.2D, 0.0D, 0.0D);
                        GlStateManager.scale(1.1F, 1.1F, 1.1F);
                    } else if (stack.getItem() instanceof ItemBlock) {
                        GlStateManager.pushMatrix();
                        GlStateManager.rotate(-100.0F, 0.0F, 0.0F, 1.0F);
                        GlStateManager.rotate(10.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(20.0F, 0.0F, 1.0F, 0.0F);
                        GlStateManager.translate(0.25D, 0.1D, 0.1D);
                        GlStateManager.scale(0.32F, 0.32F, 0.32F);

                        if (inspectP > 0.0F) {
                            GlStateManager.rotate(32.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                            GlStateManager.rotate(14.0F * inspectHoldTilt, 1.0F, 0.0F, 0.0F);
                        }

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
                // Non-block items & realistic tool grips
                if (!isTool && !HoldMyItemsConfig.mb3dCompat) {
                    GlStateManager.rotate(5.0F, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(15.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.rotate(75.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.translate(0.0D, -0.05D, -0.1D);
                    GlStateManager.scale(0.7F, 0.7F, 0.7F);

                    if (isThrowable) {
                        GlStateManager.translate(0.02D, 0.04D, -0.04D);
                    }

                    if (inspectP > 0.0F) {
                        // Sleek wrist-turn inspection for food/pearls/items
                        GlStateManager.rotate(32.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(-14.0F * inspectHoldTilt, 1.0F, 0.0F, 0.0F);
                    }

                    if (RenderHelper189.isSquishyItemOrBlock(stack)) {
                        this.hmi$vertVelocityYSlime += swingProgress * 0.03F * dt;
                        if ((horizontalSpeed > 0.09D && player.onGround || isSwimming || player.isOnLadder() && !player.onGround)
                            && this.mc.gameSettings.viewBobbing) {
                            this.hmi$vertVelocityYSlime += (float) (-0.05D * horizontalSpeed * tt);
                        }
                        GlStateManager.scale(1.0F, 1.0F + this.hmi$vertAngleYSlime * -2.0F, 1.0F);
                    }
                }

                if (isTool) {
                    if (isSword) {
                        // Natural upright duelist grip aligned with palm
                        GlStateManager.rotate(6.0F, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(-6.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(-58.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.08D * swing, -0.08D * swing);
                    } else if (isAxe) {
                        // Heavy axe held naturally in fist with slight outward blade cant
                        GlStateManager.translate(0.02D, -0.02D, 0.02D);
                        GlStateManager.rotate(8.0F, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(-8.0F, 0.0F, 0.0F, 1.0F);
                        GlStateManager.rotate(-66.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.05D * swing, -0.10D * swing);
                    } else if (isPickaxe) {
                        // Mining grip: head angled slightly forward
                        GlStateManager.rotate(-6.0F, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(10.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(-52.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.06D * swing, -0.08D * swing);
                    } else if (isShovel) {
                        // Upright spade grip (no sideways 90-degree flip!)
                        GlStateManager.rotate(-12.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(4.0F, 0.0F, 0.0F, 1.0F);
                        GlStateManager.rotate(-42.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.05D * swing, -0.06D * swing);
                    } else if (isHoe) {
                        GlStateManager.rotate(8.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(-6.0F, 0.0F, 0.0F, 1.0F);
                        GlStateManager.rotate(-34.0F * swing, 1.0F, 0.0F, 0.0F);
                    } else if (stack.getItemUseAction() != EnumAction.BLOCK) {
                        GlStateManager.rotate(-25.0F * swing, 1.0F, 0.0F, 0.0F);
                        GlStateManager.translate(0.0D, 0.05D * swing, -0.05D * swing);
                    }

                    // Clean CS-style knife/tool spin right in the hand grip plane
                    if (inspectP > 0.0F) {
                        int spins = Math.max(1, HoldMyItemsConfig.inspectSpins);
                        GlStateManager.rotate(360.0F * spins * inspectSpin, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(38.0F * inspectHoldTilt, 0.0F, 1.0F, 0.0F);
                        GlStateManager.rotate(-14.0F * inspectHoldTilt, 0.0F, 0.0F, 1.0F);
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

                if (HoldMyItemsConfig.mb3dCompat && isSword) {
                    GlStateManager.translate(0.0D, 0.2D, 0.0D);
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

    @Unique
    private void hmi$renderBucketLiquid(
        ItemStack stack,
        float tiltX,
        float tiltZ,
        float bounceY,
        float wavePhase
    ) {
        Item item = stack.getItem();
        String spriteName;
        float r;
        float g;
        float b;
        float a;
        boolean emissive = false;

        if (item == Items.water_bucket) {
            spriteName = "minecraft:blocks/water_still";
            r = 0.22F;
            g = 0.50F;
            b = 1.00F;
            a = 0.88F;
        } else if (item == Items.lava_bucket) {
            spriteName = "minecraft:blocks/lava_still";
            r = 1.00F;
            g = 1.00F;
            b = 1.00F;
            a = 1.00F;
            emissive = true;
        } else if (item == Items.milk_bucket) {
            spriteName = "minecraft:blocks/snow";
            r = 0.99F;
            g = 0.97F;
            b = 0.91F;
            a = 1.00F;
        } else {
            return;
        }

        TextureAtlasSprite sprite = this.mc.getTextureMapBlocks().getAtlasSprite(spriteName);
        if (sprite == null) {
            return;
        }

        float uMin = sprite.getInterpolatedU(4.0D);
        float uMax = sprite.getInterpolatedU(12.0D);
        float vMin = sprite.getInterpolatedV(4.0D);
        float vMax = sprite.getInterpolatedV(12.0D);

        // Match bucket.json firstperson display scale (0.58) and centered model space [0..1]
        GlStateManager.pushMatrix();
        GlStateManager.scale(0.58F, 0.58F, 0.58F);
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        float prevLmapX = OpenGlHelper.lastBrightnessX;
        float prevLmapY = OpenGlHelper.lastBrightnessY;
        if (emissive) {
            GlStateManager.disableLighting();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        }

        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);

        float minX = 4.02F / 16.0F;
        float maxX = 11.98F / 16.0F;
        float minZ = 4.02F / 16.0F;
        float maxZ = 11.98F / 16.0F;
        float bottomY = 2.05F / 16.0F;
        float baseY = 9.0F / 16.0F + bounceY;
        float minLiquidY = 2.4F / 16.0F;
        float maxLiquidY = 10.75F / 16.0F;

        float halfSpan = 0.24875F;
        float wave = 0.011F * EaseMath.sin(wavePhase);

        float y00 = EaseMath.clamp(baseY - halfSpan * tiltX - halfSpan * tiltZ + wave, minLiquidY, maxLiquidY);
        float y10 = EaseMath.clamp(baseY + halfSpan * tiltX - halfSpan * tiltZ - wave, minLiquidY, maxLiquidY);
        float y11 = EaseMath.clamp(baseY + halfSpan * tiltX + halfSpan * tiltZ + wave, minLiquidY, maxLiquidY);
        float y01 = EaseMath.clamp(baseY - halfSpan * tiltX + halfSpan * tiltZ - wave, minLiquidY, maxLiquidY);

        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);

        // Top sloshing surface
        wr.pos(minX, y00, minZ).tex(uMin, vMin).color(r, g, b, a).endVertex();
        wr.pos(minX, y01, maxZ).tex(uMin, vMax).color(r, g, b, a).endVertex();
        wr.pos(maxX, y11, maxZ).tex(uMax, vMax).color(r, g, b, a).endVertex();
        wr.pos(maxX, y10, minZ).tex(uMax, vMin).color(r, g, b, a).endVertex();

        // Side fluid volume skirts against the inner bucket walls
        float sr = r * 0.86F;
        float sg = g * 0.86F;
        float sb = b * 0.86F;

        wr.pos(minX, bottomY, minZ).tex(uMin, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, bottomY, minZ).tex(uMax, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, y10, minZ).tex(uMax, vMin).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, y00, minZ).tex(uMin, vMin).color(sr, sg, sb, a).endVertex();

        wr.pos(maxX, bottomY, maxZ).tex(uMin, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, bottomY, maxZ).tex(uMax, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, y01, maxZ).tex(uMax, vMin).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, y11, maxZ).tex(uMin, vMin).color(sr, sg, sb, a).endVertex();

        wr.pos(minX, bottomY, maxZ).tex(uMin, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, bottomY, minZ).tex(uMax, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, y00, minZ).tex(uMax, vMin).color(sr, sg, sb, a).endVertex();
        wr.pos(minX, y01, maxZ).tex(uMin, vMin).color(sr, sg, sb, a).endVertex();

        wr.pos(maxX, bottomY, minZ).tex(uMin, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, bottomY, maxZ).tex(uMax, vMax).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, y11, maxZ).tex(uMax, vMin).color(sr, sg, sb, a).endVertex();
        wr.pos(maxX, y10, minZ).tex(uMin, vMin).color(sr, sg, sb, a).endVertex();

        tessellator.draw();

        if (emissive) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, prevLmapX, prevLmapY);
            GlStateManager.enableLighting();
        }
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }
}
