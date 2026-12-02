package de.bene2212.holdmyitems.animation;

public final class AnimationPose {

    public float posX;
    public float posY;
    public float posZ;
    public float rotX;
    public float rotY;
    public float rotZ;
    public float scale;

    public AnimationPose() {
        this(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
    }

    public AnimationPose(
        float posX,
        float posY,
        float posZ,
        float rotX,
        float rotY,
        float rotZ,
        float scale
    ) {
        this.posX = posX;
        this.posY = posY;
        this.posZ = posZ;
        this.rotX = rotX;
        this.rotY = rotY;
        this.rotZ = rotZ;
        this.scale = scale;
    }

    public static AnimationPose lerp(AnimationPose a, AnimationPose b, float t) {
        return new AnimationPose(
            a.posX + (b.posX - a.posX) * t,
            a.posY + (b.posY - a.posY) * t,
            a.posZ + (b.posZ - a.posZ) * t,
            a.rotX + (b.rotX - a.rotX) * t,
            a.rotY + (b.rotY - a.rotY) * t,
            a.rotZ + (b.rotZ - a.rotZ) * t,
            a.scale + (b.scale - a.scale) * t
        );
    }
}
