package de.bene2212.holdmyitems.util;

import net.minecraft.util.MathHelper;

public final class EaseMath {

    private EaseMath() {}

    public static float easeInOutBack(float x) {
        float c1 = 1.70158F;
        float c2 = c1 * 1.525F;
        if (x < 0.5F) {
            return (float) (Math.pow(2.0F * x, 2.0D) * ((c2 + 1.0F) * 2.0F * x - c2) / 2.0D);
        }
        return (float) ((Math.pow(2.0F * x - 2.0F, 2.0D) * ((c2 + 1.0F) * (x * 2.0F - 2.0F) + c2) + 2.0D) / 2.0D);
    }

    public static float easeOutCubic(float x) {
        float inv = 1.0F - clamp(x, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    public static float easeInOutCubic(float x) {
        float t = clamp(x, 0.0F, 1.0F);
        if (t < 0.5F) {
            return 4.0F * t * t * t;
        }
        float f = -2.0F * t + 2.0F;
        return 1.0F - (f * f * f) / 2.0F;
    }

    public static float clamp(float value, float min, float max) {
        return MathHelper.clamp_float(value, min, max);
    }

    public static float wrapDegrees(float degrees) {
        return MathHelper.wrapAngleTo180_float(degrees);
    }

    public static float sin(float value) {
        return MathHelper.sin(value);
    }

    public static float cos(float value) {
        return MathHelper.cos(value);
    }

    public static float sqrt(float value) {
        return MathHelper.sqrt_float(value);
    }
}
