package de.bene2212.holdmyitems.animation;

import de.bene2212.holdmyitems.util.EaseMath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnimationDefinition {

    public String id = "custom_animation";
    public String displayName = "Custom Animation";
    public boolean enabled = true;
    public AnimationTrigger trigger = AnimationTrigger.INSPECT_KEY;
    public AnimationTarget target = AnimationTarget.ALL;
    public float durationSeconds = 1.40F;
    public boolean holdAtPeak = true;
    public float peakTime = 0.52F;
    public boolean showArm = false;
    public List<AnimationKeyframe> keyframes = new ArrayList<AnimationKeyframe>();

    public AnimationDefinition() {
    }

    public AnimationDefinition(
        String id,
        String displayName,
        AnimationTrigger trigger,
        AnimationTarget target,
        float durationSeconds,
        boolean holdAtPeak,
        float peakTime,
        boolean showArm
    ) {
        this.id = id;
        this.displayName = displayName;
        this.trigger = trigger;
        this.target = target;
        this.durationSeconds = durationSeconds;
        this.holdAtPeak = holdAtPeak;
        this.peakTime = peakTime;
        this.showArm = showArm;
    }

    public AnimationDefinition addKeyframe(AnimationKeyframe kf) {
        this.keyframes.add(kf);
        return this;
    }

    public void sortKeyframes() {
        if (this.keyframes == null) {
            this.keyframes = new ArrayList<AnimationKeyframe>();
        }
        Collections.sort(this.keyframes);
    }

    public void sanitize() {
        if (this.id == null || this.id.trim().isEmpty()) {
            this.id = "custom_animation";
        }
        if (this.displayName == null || this.displayName.trim().isEmpty()) {
            this.displayName = this.id;
        }
        if (this.trigger == null) {
            this.trigger = AnimationTrigger.INSPECT_KEY;
        }
        if (this.target == null) {
            this.target = AnimationTarget.ALL;
        }
        this.durationSeconds = EaseMath.clamp(this.durationSeconds, 0.20F, 5.00F);
        this.peakTime = EaseMath.clamp(this.peakTime, 0.05F, 0.95F);
        if (this.keyframes == null) {
            this.keyframes = new ArrayList<AnimationKeyframe>();
        }
        for (AnimationKeyframe kf : this.keyframes) {
            kf.time = EaseMath.clamp(kf.time, 0.0F, 1.0F);
            if (kf.scale <= 0.05F) {
                kf.scale = 1.0F;
            }
            if (kf.easing == null) {
                kf.easing = EasingType.SMOOTH;
            }
        }
        if (this.keyframes.isEmpty()) {
            this.keyframes.add(new AnimationKeyframe(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, EasingType.SMOOTH));
            this.keyframes.add(new AnimationKeyframe(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, EasingType.SMOOTH));
        }
        this.sortKeyframes();
    }

    public AnimationDefinition copy(String newId, String newDisplayName) {
        AnimationDefinition clone = new AnimationDefinition(
            newId,
            newDisplayName,
            this.trigger,
            this.target,
            this.durationSeconds,
            this.holdAtPeak,
            this.peakTime,
            this.showArm
        );
        clone.enabled = this.enabled;
        for (AnimationKeyframe kf : this.keyframes) {
            clone.keyframes.add(kf.copy());
        }
        clone.sanitize();
        return clone;
    }

    public AnimationPose sample(float progress) {
        if (this.keyframes == null || this.keyframes.isEmpty()) {
            return new AnimationPose();
        }
        float p = EaseMath.clamp(progress, 0.0F, 1.0F);
        int count = this.keyframes.size();
        if (count == 1) {
            return this.keyframes.get(0).toPose();
        }

        AnimationKeyframe first = this.keyframes.get(0);
        if (p <= first.time) {
            return first.toPose();
        }

        AnimationKeyframe last = this.keyframes.get(count - 1);
        if (p >= last.time) {
            return last.toPose();
        }

        for (int i = 0; i < count - 1; i++) {
            AnimationKeyframe a = this.keyframes.get(i);
            AnimationKeyframe b = this.keyframes.get(i + 1);
            if (p >= a.time && p <= b.time) {
                float span = b.time - a.time;
                if (span <= 0.0001F) {
                    return b.toPose();
                }
                float localT = (p - a.time) / span;
                EasingType curve = a.easing != null ? a.easing : EasingType.SMOOTH;
                float eased = curve.apply(localT);
                return AnimationPose.lerp(a.toPose(), b.toPose(), eased);
            }
        }
        return last.toPose();
    }
}
