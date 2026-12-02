package de.bene2212.holdmyitems.config;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import de.bene2212.holdmyitems.animation.AnimationDefinition;
import de.bene2212.holdmyitems.animation.AnimationKeyframe;
import de.bene2212.holdmyitems.animation.AnimationStorage;
import de.bene2212.holdmyitems.animation.AnimationTarget;
import de.bene2212.holdmyitems.animation.AnimationTrigger;
import de.bene2212.holdmyitems.animation.EasingType;
import de.bene2212.holdmyitems.util.EaseMath;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class GuiAnimationEditor extends GuiScreen {

    private static final int BTN_MODE = 1;
    private static final int BTN_FOLDER = 2;
    private static final int BTN_FORGE_CFG = 3;
    private static final int BTN_DONE = 4;

    private static final int BTN_NEW = 10;
    private static final int BTN_COPY = 11;
    private static final int BTN_DELETE = 12;
    private static final int BTN_RESET_ALL = 13;
    private static final int BTN_LIST_UP = 14;
    private static final int BTN_LIST_DOWN = 15;

    private static final int BTN_TAB_KEYFRAMES = 20;
    private static final int BTN_TAB_SETTINGS = 21;
    private static final int BTN_SAVE = 22;

    private static final int BTN_KF_PREV = 30;
    private static final int BTN_KF_NEXT = 31;
    private static final int BTN_KF_ADD = 32;
    private static final int BTN_KF_DEL = 33;
    private static final int BTN_KF_EASING = 34;
    private static final int BTN_KF_ZERO = 35;

    private static final int BTN_SET_TRIGGER = 40;
    private static final int BTN_SET_TARGET = 41;
    private static final int BTN_SET_ENABLED = 42;
    private static final int BTN_SET_ARM = 43;
    private static final int BTN_SET_HOLD_PEAK = 44;
    private static final int BTN_RELOAD = 45;

    private static final int BTN_PLAY = 50;
    private static final int BTN_STOP = 51;

    private final GuiScreen parentScreen;

    private int listScroll = 0;
    private int selectedAnimIdx = 0;
    private int selectedKfIdx = 0;
    private int activeTab = 0; // 0 = Keyframes, 1 = Settings

    private AnimationDefinition editingAnim;
    private String originalAnimId = "";
    private GuiTextField idField;
    private GuiTextField nameField;

    private int draggingSlider = -1; // 0..7 keyframe sliders, 8 duration, 9 peakTime, 10 timeline
    private String statusMessage = "";
    private long statusExpireMs = 0L;

    private GuiButton btnMode;
    private GuiButton btnTabKf;
    private GuiButton btnTabSet;
    private GuiButton btnPlay;

    public GuiAnimationEditor(GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        if (AnimationStorage.getAnimations().isEmpty()) {
            AnimationStorage.reloadAll();
        }
        this.clampSelectedAnim();

        if (this.mc.thePlayer != null) {
            HoldMyItemsMod.editorPreviewActive = true;
            HoldMyItemsMod.editorPreviewDef = this.editingAnim;
            HoldMyItemsMod.editorPreviewPlaying = true;
        }

        this.rebuildWidgets();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        HoldMyItemsMod.editorPreviewActive = false;
        HoldMyItemsMod.editorPreviewPlaying = false;
        HoldMyItemsMod.editorPreviewDef = null;
    }

    private void clampSelectedAnim() {
        List<AnimationDefinition> list = AnimationStorage.getAnimations();
        if (list.isEmpty()) {
            this.editingAnim = null;
            this.selectedAnimIdx = 0;
            this.selectedKfIdx = 0;
            return;
        }
        if (this.selectedAnimIdx < 0) {
            this.selectedAnimIdx = 0;
        }
        if (this.selectedAnimIdx >= list.size()) {
            this.selectedAnimIdx = list.size() - 1;
        }
        AnimationDefinition target = list.get(this.selectedAnimIdx);
        if (this.editingAnim != target) {
            this.editingAnim = target;
            this.originalAnimId = target.id;
            this.selectedKfIdx = 0;
            HoldMyItemsMod.editorPreviewDef = this.editingAnim;
        }
        if (this.editingAnim != null && !this.editingAnim.keyframes.isEmpty()) {
            this.selectedKfIdx = Math.max(0, Math.min(this.selectedKfIdx, this.editingAnim.keyframes.size() - 1));
        } else {
            this.selectedKfIdx = 0;
        }
    }

    private void rebuildWidgets() {
        this.buttonList.clear();

        // Top bar (x = 6 .. 278, y = 6 .. 22)
        String modeText = HoldMyItemsConfig.vanillaAnimations
            ? I18n.format("gui.holdmyitems.mode.vanilla")
            : I18n.format("gui.holdmyitems.mode.custom");
        this.btnMode = new GuiButton(BTN_MODE, 6, 6, 98, 16, modeText);
        this.buttonList.add(this.btnMode);
        this.buttonList.add(new GuiButton(BTN_FOLDER, 106, 6, 56, 16, I18n.format("gui.holdmyitems.folder")));
        this.buttonList.add(new GuiButton(BTN_FORGE_CFG, 164, 6, 66, 16, I18n.format("gui.holdmyitems.forge_cfg")));
        this.buttonList.add(new GuiButton(BTN_DONE, 232, 6, 46, 16, I18n.format("gui.done")));

        // Left sidebar buttons (above bottom timeline)
        int sidebarBottom = this.height - 40;
        this.buttonList.add(new GuiButton(BTN_LIST_UP, 6, 26, 51, 12, "^"));
        this.buttonList.add(new GuiButton(BTN_LIST_DOWN, 59, 26, 51, 12, "v"));

        this.buttonList.add(new GuiButton(BTN_NEW, 6, sidebarBottom - 30, 51, 14, "+ " + I18n.format("gui.holdmyitems.new")));
        this.buttonList.add(new GuiButton(BTN_COPY, 59, sidebarBottom - 30, 51, 14, I18n.format("gui.holdmyitems.copy")));
        this.buttonList.add(new GuiButton(BTN_DELETE, 6, sidebarBottom - 14, 51, 14, I18n.format("gui.holdmyitems.delete")));
        this.buttonList.add(new GuiButton(BTN_RESET_ALL, 59, sidebarBottom - 14, 51, 14, I18n.format("gui.holdmyitems.reset")));

        // Editor tabs (x = 114 .. 278)
        this.btnTabKf = new GuiButton(BTN_TAB_KEYFRAMES, 114, 26, 56, 16, I18n.format("gui.holdmyitems.tab.keyframes"));
        this.btnTabSet = new GuiButton(BTN_TAB_SETTINGS, 172, 26, 54, 16, I18n.format("gui.holdmyitems.tab.settings"));
        this.buttonList.add(this.btnTabKf);
        this.buttonList.add(this.btnTabSet);
        this.buttonList.add(new GuiButton(BTN_SAVE, 228, 26, 50, 16, I18n.format("gui.holdmyitems.save")));
        this.btnTabKf.enabled = this.activeTab != 0;
        this.btnTabSet.enabled = this.activeTab != 1;

        if (this.editingAnim != null) {
            if (this.activeTab == 0) {
                // Keyframe controls
                this.buttonList.add(new GuiButton(BTN_KF_PREV, 114, 46, 16, 14, "<"));
                this.buttonList.add(new GuiButton(BTN_KF_NEXT, 198, 46, 16, 14, ">"));
                this.buttonList.add(new GuiButton(BTN_KF_ADD, 216, 46, 30, 14, "+KF"));
                this.buttonList.add(new GuiButton(BTN_KF_DEL, 248, 46, 30, 14, "-KF"));

                AnimationKeyframe kf = this.getSelectedKeyframe();
                String easingLabel = "Ease: " + (kf != null && kf.easing != null ? kf.easing.getLabel() : "Smooth");
                this.buttonList.add(new GuiButton(BTN_KF_EASING, 114, 180, 96, 15, easingLabel));
                this.buttonList.add(new GuiButton(BTN_KF_ZERO, 212, 180, 66, 15, I18n.format("gui.holdmyitems.zero")));
            } else {
                // Settings tab
                this.idField = new GuiTextField(100, this.fontRendererObj, 154, 48, 122, 14);
                this.idField.setMaxStringLength(48);
                this.idField.setText(this.editingAnim.id);

                this.nameField = new GuiTextField(101, this.fontRendererObj, 154, 66, 122, 14);
                this.nameField.setMaxStringLength(64);
                this.nameField.setText(this.editingAnim.displayName);

                this.buttonList.add(new GuiButton(BTN_SET_TRIGGER, 114, 86, 80, 15, "Tr: " + this.editingAnim.trigger.getLabel()));
                this.buttonList.add(new GuiButton(BTN_SET_TARGET, 196, 86, 82, 15, "Tg: " + this.editingAnim.target.getLabel()));

                this.buttonList.add(new GuiButton(BTN_SET_ENABLED, 114, 105, 80, 15,
                    "On: " + (this.editingAnim.enabled ? "YES" : "NO")));
                this.buttonList.add(new GuiButton(BTN_SET_ARM, 196, 105, 82, 15,
                    "Arm: " + (this.editingAnim.showArm ? "YES" : "NO")));

                this.buttonList.add(new GuiButton(BTN_SET_HOLD_PEAK, 114, 124, 164, 15,
                    I18n.format("gui.holdmyitems.hold_peak") + ": " + (this.editingAnim.holdAtPeak ? "ON" : "OFF")));

                this.buttonList.add(new GuiButton(BTN_RELOAD, 114, 180, 164, 15, I18n.format("gui.holdmyitems.reload")));
            }
        }

        // Bottom timeline transport
        int tlY = this.height - 29;
        this.btnPlay = new GuiButton(BTN_PLAY, 6, tlY, 22, 18, HoldMyItemsMod.editorPreviewPlaying ? "||" : ">");
        this.buttonList.add(this.btnPlay);
        this.buttonList.add(new GuiButton(BTN_STOP, 30, tlY, 22, 18, "[]"));
    }

    private AnimationKeyframe getSelectedKeyframe() {
        if (this.editingAnim == null || this.editingAnim.keyframes.isEmpty()) {
            return null;
        }
        int idx = Math.max(0, Math.min(this.selectedKfIdx, this.editingAnim.keyframes.size() - 1));
        return this.editingAnim.keyframes.get(idx);
    }

    private void setStatus(String msg) {
        this.statusMessage = msg;
        this.statusExpireMs = System.currentTimeMillis() + 3000L;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button == null) {
            return;
        }
        switch (button.id) {
            case BTN_MODE:
                HoldMyItemsConfig.setVanillaAnimations(!HoldMyItemsConfig.vanillaAnimations);
                this.setStatus(HoldMyItemsConfig.vanillaAnimations ? "Mode: Vanilla + CS Key" : "Mode: Custom Hold/Swing");
                this.rebuildWidgets();
                break;

            case BTN_FOLDER:
                this.openAnimationsFolder();
                break;

            case BTN_FORGE_CFG:
                this.mc.displayGuiScreen(new HoldMyItemsGuiFactory.HoldMyItemsConfigScreen(this));
                break;

            case BTN_DONE:
                this.mc.displayGuiScreen(this.parentScreen);
                break;

            case BTN_LIST_UP:
                if (this.listScroll > 0) {
                    this.listScroll--;
                }
                break;

            case BTN_LIST_DOWN:
                this.listScroll++;
                break;

            case BTN_NEW: {
                String id = AnimationStorage.ensureUniqueId("custom_cs_anim");
                AnimationDefinition created = new AnimationDefinition(
                    id,
                    "Custom CS Anim",
                    AnimationTrigger.INSPECT_KEY,
                    AnimationTarget.ALL,
                    1.35F,
                    true,
                    0.50F,
                    false
                );
                created.addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.0F, EasingType.SMOOTH));
                created.addKeyframe(new AnimationKeyframe(0.50F, -0.22F, 0.18F, 0.12F, -180.0F, 45.0F, 15.0F, 1.0F, EasingType.SMOOTH));
                created.addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, -360.0F, 0.0F, 0.0F, 1.0F, EasingType.SMOOTH));
                AnimationStorage.saveAnimation(created);
                this.selectedAnimIdx = AnimationStorage.getAnimations().indexOf(created);
                this.editingAnim = created;
                this.originalAnimId = created.id;
                this.selectedKfIdx = 1;
                HoldMyItemsMod.editorPreviewDef = created;
                this.setStatus("Created: " + created.id + ".json");
                this.rebuildWidgets();
                break;
            }

            case BTN_COPY:
                if (this.editingAnim != null) {
                    String newId = AnimationStorage.ensureUniqueId(this.editingAnim.id + "_copy");
                    AnimationDefinition copy = this.editingAnim.copy(newId, this.editingAnim.displayName + " Copy");
                    AnimationStorage.saveAnimation(copy);
                    this.selectedAnimIdx = AnimationStorage.getAnimations().indexOf(copy);
                    this.editingAnim = copy;
                    this.originalAnimId = copy.id;
                    HoldMyItemsMod.editorPreviewDef = copy;
                    this.setStatus("Duplicated: " + copy.id + ".json");
                    this.rebuildWidgets();
                }
                break;

            case BTN_DELETE:
                if (this.editingAnim != null && AnimationStorage.getAnimations().size() > 1) {
                    String removed = this.editingAnim.id;
                    AnimationStorage.deleteAnimation(this.editingAnim);
                    this.editingAnim = null;
                    this.clampSelectedAnim();
                    this.setStatus("Deleted: " + removed + ".json");
                    this.rebuildWidgets();
                } else {
                    this.setStatus("Keep at least 1 animation");
                }
                break;

            case BTN_RESET_ALL:
                AnimationStorage.resetDefaults();
                this.editingAnim = null;
                this.selectedAnimIdx = 0;
                this.clampSelectedAnim();
                this.setStatus("Reset default CS animations");
                this.rebuildWidgets();
                break;

            case BTN_TAB_KEYFRAMES:
                this.applyTextFields();
                this.activeTab = 0;
                this.rebuildWidgets();
                break;

            case BTN_TAB_SETTINGS:
                this.activeTab = 1;
                this.rebuildWidgets();
                break;

            case BTN_SAVE:
                this.saveCurrentAnimation();
                break;

            case BTN_KF_PREV:
                if (this.editingAnim != null && !this.editingAnim.keyframes.isEmpty()) {
                    this.selectedKfIdx = (this.selectedKfIdx - 1 + this.editingAnim.keyframes.size()) % this.editingAnim.keyframes.size();
                    this.jumpPreviewToSelectedKeyframe();
                    this.rebuildWidgets();
                }
                break;

            case BTN_KF_NEXT:
                if (this.editingAnim != null && !this.editingAnim.keyframes.isEmpty()) {
                    this.selectedKfIdx = (this.selectedKfIdx + 1) % this.editingAnim.keyframes.size();
                    this.jumpPreviewToSelectedKeyframe();
                    this.rebuildWidgets();
                }
                break;

            case BTN_KF_ADD:
                if (this.editingAnim != null) {
                    float t = EaseMath.clamp(HoldMyItemsMod.editorPreviewProgress, 0.02F, 0.98F);
                    AnimationKeyframe newKf = new AnimationKeyframe(t, -0.15F, 0.12F, 0.08F, 0.0F, 30.0F, 0.0F, 1.0F, EasingType.SMOOTH);
                    AnimationKeyframe current = this.getSelectedKeyframe();
                    if (current != null) {
                        newKf = current.copy();
                        newKf.time = t;
                    }
                    this.editingAnim.keyframes.add(newKf);
                    this.editingAnim.sortKeyframes();
                    this.selectedKfIdx = this.editingAnim.keyframes.indexOf(newKf);
                    this.setStatus("Added keyframe @ " + String.format(Locale.US, "%.2f", newKf.time));
                    this.rebuildWidgets();
                }
                break;

            case BTN_KF_DEL:
                if (this.editingAnim != null && this.editingAnim.keyframes.size() > 2) {
                    this.editingAnim.keyframes.remove(this.selectedKfIdx);
                    this.selectedKfIdx = Math.max(0, Math.min(this.selectedKfIdx, this.editingAnim.keyframes.size() - 1));
                    this.setStatus("Deleted keyframe");
                    this.rebuildWidgets();
                } else {
                    this.setStatus("Need at least 2 keyframes");
                }
                break;

            case BTN_KF_EASING: {
                AnimationKeyframe kf = this.getSelectedKeyframe();
                if (kf != null) {
                    kf.easing = (kf.easing != null ? kf.easing : EasingType.SMOOTH).next();
                    this.rebuildWidgets();
                }
                break;
            }

            case BTN_KF_ZERO: {
                AnimationKeyframe kf = this.getSelectedKeyframe();
                if (kf != null) {
                    kf.posX = 0.0F;
                    kf.posY = 0.0F;
                    kf.posZ = 0.0F;
                    kf.rotX = 0.0F;
                    kf.rotY = 0.0F;
                    kf.rotZ = 0.0F;
                    kf.scale = 1.0F;
                    this.setStatus("Reset keyframe to vanilla pose");
                }
                break;
            }

            case BTN_SET_TRIGGER:
                if (this.editingAnim != null) {
                    this.editingAnim.trigger = this.editingAnim.trigger.next();
                    this.rebuildWidgets();
                }
                break;

            case BTN_SET_TARGET:
                if (this.editingAnim != null) {
                    this.editingAnim.target = this.editingAnim.target.next();
                    this.rebuildWidgets();
                }
                break;

            case BTN_SET_ENABLED:
                if (this.editingAnim != null) {
                    this.editingAnim.enabled = !this.editingAnim.enabled;
                    this.rebuildWidgets();
                }
                break;

            case BTN_SET_ARM:
                if (this.editingAnim != null) {
                    this.editingAnim.showArm = !this.editingAnim.showArm;
                    this.rebuildWidgets();
                }
                break;

            case BTN_SET_HOLD_PEAK:
                if (this.editingAnim != null) {
                    this.editingAnim.holdAtPeak = !this.editingAnim.holdAtPeak;
                    this.rebuildWidgets();
                }
                break;

            case BTN_RELOAD:
                AnimationStorage.reloadAll();
                this.editingAnim = null;
                this.clampSelectedAnim();
                this.setStatus("Reloaded animations from disk");
                this.rebuildWidgets();
                break;

            case BTN_PLAY:
                HoldMyItemsMod.editorPreviewPlaying = !HoldMyItemsMod.editorPreviewPlaying;
                this.btnPlay.displayString = HoldMyItemsMod.editorPreviewPlaying ? "||" : ">";
                break;

            case BTN_STOP:
                HoldMyItemsMod.editorPreviewPlaying = false;
                HoldMyItemsMod.editorPreviewProgress = 0.0F;
                this.btnPlay.displayString = ">";
                break;

            default:
                break;
        }
    }

    private void jumpPreviewToSelectedKeyframe() {
        AnimationKeyframe kf = this.getSelectedKeyframe();
        if (kf != null) {
            HoldMyItemsMod.editorPreviewPlaying = false;
            HoldMyItemsMod.editorPreviewProgress = kf.time;
            if (this.btnPlay != null) {
                this.btnPlay.displayString = ">";
            }
        }
    }

    private void applyTextFields() {
        if (this.editingAnim == null || this.activeTab != 1) {
            return;
        }
        if (this.idField != null && !this.idField.getText().trim().isEmpty()) {
            this.editingAnim.id = AnimationStorage.sanitizeId(this.idField.getText());
        }
        if (this.nameField != null && !this.nameField.getText().trim().isEmpty()) {
            this.editingAnim.displayName = this.nameField.getText().trim();
        }
    }

    private void saveCurrentAnimation() {
        if (this.editingAnim == null) {
            return;
        }
        this.applyTextFields();
        boolean ok = AnimationStorage.renameAndSave(this.editingAnim, this.originalAnimId, this.editingAnim.id);
        if (ok) {
            this.originalAnimId = this.editingAnim.id;
            this.selectedAnimIdx = AnimationStorage.getAnimations().indexOf(this.editingAnim);
            this.setStatus("Saved: " + this.editingAnim.id + ".json");
        } else {
            this.setStatus("Save failed!");
        }
        this.rebuildWidgets();
    }

    private void openAnimationsFolder() {
        File dir = AnimationStorage.getAnimationsDir();
        if (dir == null) {
            return;
        }
        if (!dir.exists()) {
            dir.mkdirs();
        }
        try {
            Sys.openURL("file://" + dir.getAbsolutePath());
            this.setStatus("Folder: .../config/holdmyitems/animations");
        } catch (Exception e) {
            this.setStatus(dir.getAbsolutePath());
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (this.activeTab == 1 && this.editingAnim != null) {
            if (this.idField != null && this.idField.textboxKeyTyped(typedChar, keyCode)) {
                return;
            }
            if (this.nameField != null && this.nameField.textboxKeyTyped(typedChar, keyCode)) {
                return;
            }
        }
        if (keyCode == Keyboard.KEY_SPACE && this.mc.thePlayer != null) {
            HoldMyItemsMod.editorPreviewPlaying = !HoldMyItemsMod.editorPreviewPlaying;
            if (this.btnPlay != null) {
                this.btnPlay.displayString = HoldMyItemsMod.editorPreviewPlaying ? "||" : ">";
            }
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int maxRows = this.getMaxListRows();
            int total = AnimationStorage.getAnimations().size();
            if (wheel > 0 && this.listScroll > 0) {
                this.listScroll--;
            } else if (wheel < 0 && this.listScroll + maxRows < total) {
                this.listScroll++;
            }
        }
    }

    private int getMaxListRows() {
        int listTop = 41;
        int listBottom = this.height - 74;
        return Math.max(1, (listBottom - listTop) / 14);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (this.activeTab == 1) {
            if (this.idField != null) {
                this.idField.mouseClicked(mouseX, mouseY, mouseButton);
            }
            if (this.nameField != null) {
                this.nameField.mouseClicked(mouseX, mouseY, mouseButton);
            }
        }

        if (mouseButton != 0) {
            return;
        }

        // Check animation list click (x = 6..110)
        int listTop = 41;
        int maxRows = this.getMaxListRows();
        List<AnimationDefinition> list = AnimationStorage.getAnimations();
        if (mouseX >= 6 && mouseX <= 110 && mouseY >= listTop && mouseY < listTop + maxRows * 14) {
            int row = (mouseY - listTop) / 14;
            int idx = this.listScroll + row;
            if (idx >= 0 && idx < list.size()) {
                this.selectedAnimIdx = idx;
                this.editingAnim = null;
                this.clampSelectedAnim();
                this.rebuildWidgets();
                return;
            }
        }

        // Check timeline scrub/keyframe click (x = 56..278, y = height-29..height-11)
        int tlLeft = 56;
        int tlRight = 278;
        int tlTop = this.height - 29;
        int tlBottom = this.height - 11;
        if (mouseX >= tlLeft && mouseX <= tlRight && mouseY >= tlTop && mouseY <= tlBottom && this.editingAnim != null) {
            this.draggingSlider = 10;
            this.updateTimelineFromMouse(mouseX, true);
            return;
        }

        // Check keyframe sliders (Tab 0: 8 sliders from y = 64, height 13, step 14)
        if (this.editingAnim != null && this.activeTab == 0) {
            for (int i = 0; i < 8; i++) {
                int sy = 64 + i * 14;
                if (mouseX >= 114 && mouseX <= 278 && mouseY >= sy && mouseY <= sy + 12) {
                    this.draggingSlider = i;
                    this.updateSliderFromMouse(i, mouseX);
                    return;
                }
            }
        } else if (this.editingAnim != null && this.activeTab == 1) {
            // Duration slider (y = 144) & Peak time slider (y = 160)
            if (mouseX >= 114 && mouseX <= 278 && mouseY >= 144 && mouseY <= 156) {
                this.draggingSlider = 8;
                this.updateSliderFromMouse(8, mouseX);
                return;
            }
            if (mouseX >= 114 && mouseX <= 278 && mouseY >= 160 && mouseY <= 172) {
                this.draggingSlider = 9;
                this.updateSliderFromMouse(9, mouseX);
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (this.draggingSlider == 10) {
            this.updateTimelineFromMouse(mouseX, false);
        } else if (this.draggingSlider >= 0 && this.draggingSlider <= 9) {
            this.updateSliderFromMouse(this.draggingSlider, mouseX);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (this.draggingSlider == 0 && this.editingAnim != null) {
            AnimationKeyframe sel = this.getSelectedKeyframe();
            this.editingAnim.sortKeyframes();
            if (sel != null) {
                this.selectedKfIdx = this.editingAnim.keyframes.indexOf(sel);
            }
        }
        this.draggingSlider = -1;
    }

    private void updateTimelineFromMouse(int mouseX, boolean allowKeyframePick) {
        if (this.editingAnim == null) {
            return;
        }
        int tlLeft = 58;
        int tlRight = 276;
        float t = EaseMath.clamp((float) (mouseX - tlLeft) / (float) (tlRight - tlLeft), 0.0F, 1.0F);

        if (allowKeyframePick) {
            for (int i = 0; i < this.editingAnim.keyframes.size(); i++) {
                AnimationKeyframe kf = this.editingAnim.keyframes.get(i);
                if (Math.abs(kf.time - t) < 0.035F) {
                    this.selectedKfIdx = i;
                    t = kf.time;
                    break;
                }
            }
        }

        HoldMyItemsMod.editorPreviewPlaying = false;
        HoldMyItemsMod.editorPreviewProgress = t;
        if (this.btnPlay != null) {
            this.btnPlay.displayString = ">";
        }
    }

    private void updateSliderFromMouse(int sliderIdx, int mouseX) {
        if (this.editingAnim == null) {
            return;
        }
        float norm = EaseMath.clamp((float) (mouseX - 116) / (float) (276 - 116), 0.0F, 1.0F);

        if (sliderIdx == 8) {
            this.editingAnim.durationSeconds = Math.round((0.20F + norm * 3.80F) * 20.0F) / 20.0F;
            return;
        }
        if (sliderIdx == 9) {
            this.editingAnim.peakTime = Math.round((0.05F + norm * 0.90F) * 100.0F) / 100.0F;
            return;
        }

        AnimationKeyframe kf = this.getSelectedKeyframe();
        if (kf == null) {
            return;
        }
        HoldMyItemsMod.editorPreviewPlaying = false;
        if (this.btnPlay != null) {
            this.btnPlay.displayString = ">";
        }

        switch (sliderIdx) {
            case 0:
                kf.time = Math.round(norm * 100.0F) / 100.0F;
                HoldMyItemsMod.editorPreviewProgress = kf.time;
                return;
            case 1:
                kf.posX = Math.round((-1.00F + norm * 2.00F) * 100.0F) / 100.0F;
                break;
            case 2:
                kf.posY = Math.round((-1.00F + norm * 2.00F) * 100.0F) / 100.0F;
                break;
            case 3:
                kf.posZ = Math.round((-1.00F + norm * 2.00F) * 100.0F) / 100.0F;
                break;
            case 4:
                kf.rotX = Math.round(-720.0F + norm * 1440.0F);
                break;
            case 5:
                kf.rotY = Math.round(-720.0F + norm * 1440.0F);
                break;
            case 6:
                kf.rotZ = Math.round(-720.0F + norm * 1440.0F);
                break;
            case 7:
                kf.scale = Math.round((0.25F + norm * 1.75F) * 100.0F) / 100.0F;
                break;
            default:
                break;
        }
        HoldMyItemsMod.editorPreviewProgress = kf.time;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.activeTab == 1) {
            if (this.idField != null) {
                this.idField.updateCursorCounter();
            }
            if (this.nameField != null) {
                this.nameField.updateCursorCounter();
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (this.mc.thePlayer == null) {
            this.drawDefaultBackground();
        }

        // Translucent dark-slate backing ONLY under the left editor HUD so right half shows live hand!
        drawRect(3, 3, 282, this.height - 3, 0xCC11161E);
        drawRect(4, 24, 281, 25, 0xFF2B384A);
        drawRect(111, 25, 112, this.height - 38, 0xFF2B384A);
        drawRect(4, this.height - 36, 281, this.height - 35, 0xFF2B384A);

        // Draw animation list rows (x = 6 .. 110)
        List<AnimationDefinition> list = AnimationStorage.getAnimations();
        int maxRows = this.getMaxListRows();
        if (this.listScroll > Math.max(0, list.size() - maxRows)) {
            this.listScroll = Math.max(0, list.size() - maxRows);
        }
        int listTop = 41;
        for (int row = 0; row < maxRows; row++) {
            int idx = this.listScroll + row;
            if (idx >= list.size()) {
                break;
            }
            AnimationDefinition def = list.get(idx);
            int ry = listTop + row * 14;
            boolean selected = (idx == this.selectedAnimIdx);
            boolean hovered = mouseX >= 6 && mouseX <= 110 && mouseY >= ry && mouseY < ry + 13;
            int bg = selected ? 0xFF24577A : (hovered ? 0xFF1F2B3A : 0x88161C24);
            drawRect(6, ry, 110, ry + 13, bg);

            String tag = def.trigger == AnimationTrigger.INSPECT_KEY ? "[CS] "
                : (def.trigger == AnimationTrigger.HOLD_IDLE ? "[HL] " : "[SW] ");
            String label = this.fontRendererObj.trimStringToWidth(tag + def.id, 98);
            int color = def.enabled ? (selected ? 0xFFFFFFFF : 0xFFD0DCE8) : 0xFF707C88;
            this.fontRendererObj.drawStringWithShadow(label, 9, ry + 3, color);
        }

        // Editor panel content
        if (this.editingAnim != null) {
            if (this.activeTab == 0) {
                AnimationKeyframe kf = this.getSelectedKeyframe();
                String kfTitle = "KF " + (this.selectedKfIdx + 1) + "/" + this.editingAnim.keyframes.size();
                this.drawCenteredString(this.fontRendererObj, kfTitle, 164, 49, 0xFFE6EEF6);

                if (kf != null) {
                    this.drawSlider(0, 64, "Time", kf.time, 0.00F, 1.00F, "%.2f");
                    this.drawSlider(1, 78, "Pos X", kf.posX, -1.00F, 1.00F, "%.2f");
                    this.drawSlider(2, 92, "Pos Y", kf.posY, -1.00F, 1.00F, "%.2f");
                    this.drawSlider(3, 106, "Pos Z", kf.posZ, -1.00F, 1.00F, "%.2f");
                    this.drawSlider(4, 120, "Rot X", kf.rotX, -720.0F, 720.0F, "%.0f°");
                    this.drawSlider(5, 134, "Rot Y", kf.rotY, -720.0F, 720.0F, "%.0f°");
                    this.drawSlider(6, 148, "Rot Z", kf.rotZ, -720.0F, 720.0F, "%.0f°");
                    this.drawSlider(7, 162, "Scale", kf.scale, 0.25F, 2.00F, "%.2f");
                }
            } else {
                this.fontRendererObj.drawStringWithShadow("File ID:", 115, 51, 0xFFB8C7D9);
                this.fontRendererObj.drawStringWithShadow("Title:", 115, 69, 0xFFB8C7D9);
                if (this.idField != null) {
                    this.idField.drawTextBox();
                }
                if (this.nameField != null) {
                    this.nameField.drawTextBox();
                }
                this.drawSlider(8, 144, "Duration", this.editingAnim.durationSeconds, 0.20F, 4.00F, "%.2fs");
                this.drawSlider(9, 160, "Peak t", this.editingAnim.peakTime, 0.05F, 0.95F, "%.2f");
            }
        }

        // Bottom timeline bar
        int tlLeft = 58;
        int tlRight = 276;
        int tlTop = this.height - 29;
        int tlBottom = this.height - 11;
        drawRect(tlLeft - 2, tlTop, tlRight + 2, tlBottom, 0xCC0D1218);
        drawRect(tlLeft, (tlTop + tlBottom) / 2 - 1, tlRight, (tlTop + tlBottom) / 2 + 1, 0xFF3A4B5E);

        if (this.editingAnim != null) {
            for (int i = 0; i < this.editingAnim.keyframes.size(); i++) {
                AnimationKeyframe kf = this.editingAnim.keyframes.get(i);
                int kx = tlLeft + Math.round(kf.time * (tlRight - tlLeft));
                int ky = (tlTop + tlBottom) / 2;
                int markerColor = (i == this.selectedKfIdx) ? 0xFFFFCC33 : 0xFF56B8FF;
                drawRect(kx - 2, ky - 4, kx + 2, ky + 4, markerColor);
            }
            int playheadX = tlLeft + Math.round(EaseMath.clamp(HoldMyItemsMod.editorPreviewProgress, 0.0F, 1.0F) * (tlRight - tlLeft));
            drawRect(playheadX - 1, tlTop + 1, playheadX + 1, tlBottom - 1, 0xFF44FF99);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);

        // Compact live-preview / status badge on right side top corner (leaves item view clean!)
        int badgeW = 140;
        int badgeX = Math.max(288, this.width - badgeW - 6);
        drawRect(badgeX, 6, badgeX + badgeW, 38, 0xAA0E131A);
        String tStr = String.format(Locale.US, "t=%.2f", HoldMyItemsMod.editorPreviewProgress);
        if (this.mc.thePlayer != null) {
            ItemStack held = this.mc.thePlayer.getHeldItem();
            String heldName = held != null ? held.getDisplayName() : "Empty Hand";
            this.fontRendererObj.drawStringWithShadow(
                this.fontRendererObj.trimStringToWidth("Live: " + heldName, badgeW - 8),
                badgeX + 4, 10, 0xFF7CE8A6
            );
            this.fontRendererObj.drawStringWithShadow("Preview " + tStr + " (Space)", badgeX + 4, 22, 0xFFC8D6E5);
        } else {
            this.fontRendererObj.drawStringWithShadow("Open in world for live view", badgeX + 4, 10, 0xFFE5C07B);
            this.fontRendererObj.drawStringWithShadow("Timeline " + tStr, badgeX + 4, 22, 0xFFC8D6E5);
        }

        if (!this.statusMessage.isEmpty() && System.currentTimeMillis() < this.statusExpireMs) {
            int msgW = this.fontRendererObj.getStringWidth(this.statusMessage) + 10;
            int mx = Math.max(288, this.width - msgW - 6);
            drawRect(mx, this.height - 22, mx + msgW, this.height - 6, 0xCC162432);
            this.fontRendererObj.drawStringWithShadow(this.statusMessage, mx + 5, this.height - 18, 0xFF7CE8A6);
        }
    }

    private void drawSlider(int idx, int y, String label, float value, float min, float max, String fmt) {
        int x1 = 114;
        int x2 = 278;
        float ratio = EaseMath.clamp((value - min) / (max - min), 0.0F, 1.0F);
        int fillX = x1 + Math.round(ratio * (x2 - x1));

        drawRect(x1, y, x2, y + 12, 0xCC0D1218);
        drawRect(x1, y, fillX, y + 12, this.draggingSlider == idx ? 0xFF2B88B8 : 0xFF1F5D82);
        drawRect(x1, y, x2, y + 1, 0xFF2C3A4A);

        String valStr = String.format(Locale.US, fmt, value);
        this.fontRendererObj.drawStringWithShadow(label, x1 + 4, y + 2, 0xFFDDE7F0);
        int vw = this.fontRendererObj.getStringWidth(valStr);
        this.fontRendererObj.drawStringWithShadow(valStr, x2 - vw - 4, y + 2, 0xFFFFFFFF);
    }
}
