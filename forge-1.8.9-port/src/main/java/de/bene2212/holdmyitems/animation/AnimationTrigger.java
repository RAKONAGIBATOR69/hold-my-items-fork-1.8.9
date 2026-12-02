package de.bene2212.holdmyitems.animation;

public enum AnimationTrigger {
    INSPECT_KEY("Inspect Key"),
    HOLD_IDLE("Idle Hold"),
    SWING("Swing");

    private final String label;

    AnimationTrigger(String label) {
        this.label = label;
    }

    public String getLabel() {
        return this.label;
    }

    public AnimationTrigger next() {
        AnimationTrigger[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }
}
