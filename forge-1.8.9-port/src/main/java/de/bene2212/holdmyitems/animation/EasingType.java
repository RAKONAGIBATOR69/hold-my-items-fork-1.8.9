package de.bene2212.holdmyitems.animation;

import de.bene2212.holdmyitems.util.EaseMath;

public enum EasingType {
    SMOOTH("Smooth"),
    LINEAR("Linear"),
    EASE_OUT("Ease Out"),
    OVERSHOOT("Overshoot");

    private final String label;

    EasingType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return this.label;
    }

    public EasingType next() {
        EasingType[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public float apply(float t) {
        float x = EaseMath.clamp(t, 0.0F, 1.0F);
        switch (this) {
            case LINEAR:
                return x;
            case EASE_OUT:
                return EaseMath.easeOutCubic(x);
            case OVERSHOOT:
                return EaseMath.easeInOutBack(x);
            case SMOOTH:
            default:
                return EaseMath.easeInOutCubic(x);
        }
    }
}
