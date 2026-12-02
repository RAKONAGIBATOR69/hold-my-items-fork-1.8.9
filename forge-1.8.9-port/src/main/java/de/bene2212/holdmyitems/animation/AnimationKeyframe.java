package de.bene2212.holdmyitems.animation;

import de.bene2212.holdmyitems.util.EaseMath;

public class AnimationKeyframe implements Comparable<AnimationKeyframe> {

    public float time;
    public float posX;
    public float posY;
    public float posZ;
    public float rotX;
    public float rotY;
    public float rotZ;
    public float scale = 1.0F;
    public EasingType easing = EasingType.SMOOTH;

    public AnimationKeyframe() {
    }

    public AnimationKeyframe(
        float time,
        float posX,
        float posY,
        float posZ,
        float rotX,
        float rotY,
        float rotZ,
        float scale,
        EasingType easing
    ) {
        this.time = EaseMath.clamp(time, 0.0F, 1.0F);
        this.posX = posX;
        this.posY = posY;
        this.posZ = posZ;
        this.rotX = rotX;
        this.rotY = rotY;
        this.rotZ = rotZ;
        this.scale = scale;
        this.easing = easing != null ? easing : EasingType.SMOOTH;
    }

    public AnimationKeyframe copy() {
        return new AnimationKeyframe(
            this.time,
            this.posX,
            this.posY,
            this.posZ,
            this.rotX,
            this.rotY,
            this.rotZ,
            this.scale,
            this.easing
        );
    }

    public AnimationPose toPose() {
        return new AnimationPose(
            this.posX,
            this.posY,
            this.posZ,
            this.rotX,
            this.rotY,
            this.rotZ,
            this.scale <= 0.05F ? 1.0F : this.scale
        );
    }

    @Override
    public int compareTo(AnimationKeyframe other) {
        return Float.compare(this.time, other.time);
    }
}
