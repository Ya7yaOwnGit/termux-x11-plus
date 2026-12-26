package com.termux.x11;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.LinkedHashMap;
import java.util.Map;

/** Material 3 Expressive floating controls for the Termux:X11 Plus edition. */
final class EdgeControlsView {
    private final MainActivity activity;
    private final FrameLayout root;
    private final LinearLayout shell, content;
    private final MaterialCardView panel;
    private final ScrollView scroll;
    private final MaterialButton handle;
    private final View scrim;
    private final Palette colors;
    private final Map<String, Boolean> modifiers = new LinkedHashMap<>();
    private final Map<String, MaterialButton> modifierViews = new LinkedHashMap<>();
    private float downRawY, startTranslationY;
    private boolean expanded;

    static void attach(MainActivity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content instanceof FrameLayout) new EdgeControlsView(activity, (FrameLayout) content);
    }

    private EdgeControlsView(MainActivity activity, FrameLayout root) {
        this.activity = activity;
        this.root = root;
        colors = Palette.from(activity);
        modifiers.put("CTRL", false);
        modifiers.put("ALT", false);
        modifiers.put("SHIFT", false);
        modifiers.put("SUPER", false);

        scrim = new View(activity);
        scrim.setBackgroundColor(Color.TRANSPARENT);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> closePanel());
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        shell = new LinearLayout(activity);
        shell.setGravity(Gravity.CENTER_VERTICAL);
        shell.setOrientation(LinearLayout.HORIZONTAL);
        shell.setClipChildren(false);
        shell.setClipToPadding(false);

        panel = new MaterialCardView(activity);
        panel.setRadius(dp(28));
        panel.setCardBackgroundColor(colors.surface);
        panel.setCardElevation(dp(12));
        panel.setUseCompatPadding(false);
        panel.setPreventCornerOverlap(true);
        panel.setVisibility(View.GONE);
        panel.setLayoutParams(new LinearLayout.LayoutParams(dp(248), ViewGroup.LayoutParams.WRAP_CONTENT));

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(12));
        scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        panel.addView(scroll, new MaterialCardView.LayoutParams(-1, dp(440)));
        buildPanel();
        root.post(() -> {
            int available = Math.max(dp(180), root.getHeight() - dp(32));
            ViewGroup.LayoutParams params = scroll.getLayoutParams();
            params.height = Math.min(dp(500), available);
            scroll.setLayoutParams(params);
        });

        handle = new MaterialButton(activity);
        handle.setText("‹");
        handle.setTextSize(26);
        handle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        handle.setTextColor(colors.onPrimary);
        handle.setBackgroundTintList(ColorStateList.valueOf(colors.primary));
        handle.setRippleColor(ColorStateList.valueOf(withAlpha(colors.onPrimary, 46)));
        handle.setCornerRadius(dp(22));
        handle.setInsetTop(0);
        handle.setInsetBottom(0);
        handle.setInsetLeft(0);
        handle.setInsetRight(0);
        handle.setMinWidth(0);
        handle.setMinHeight(dp(72));
        handle.setPadding(dp(3), 0, dp(3), 0);
        handle.setElevation(dp(14));
        handle.setAllCaps(false);
        handle.setContentDescription("Open X11 Plus controls");
        handle.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(72)));
        handle.setOnClickListener(v -> { if (expanded) closePanel(); else openPanel(); });
        handle.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downRawY = event.getRawY();
                    startTranslationY = shell.getTranslationY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float next = startTranslationY + event.getRawY() - downRawY;
                    float limit = Math.max(0, (root.getHeight() - shell.getHeight()) / 2f);
                    shell.setTranslationY(Math.max(-limit, Math.min(limit, next)));
                    return true;
                case MotionEvent.ACTION_UP:
                    if (Math.abs(event.getRawY() - downRawY) < dp(8)) v.performClick();
                    else v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    return true;
                default: return true;
            }
        });

        shell.addView(panel);
        shell.addView(handle);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        lp.rightMargin = dp(2);
        root.addView(shell, lp);
    }

    private void buildPanel() {
        TextView title = text("Quick controls", 19, colors.onSurface, true);
        title.setPadding(dp(3), 0, dp(3), dp(2));
        content.addView(title);
        TextView subtitle = text("Shortcuts for your X11 session", 12, colors.secondaryText, false);
        subtitle.setPadding(dp(3), 0, dp(3), dp(12));
        content.addView(subtitle);

        sectionLabel("MODIFIERS");
        LinearLayout mods = row();
        for (String name : modifiers.keySet()) {
            MaterialButton key = keyButton(name, true);
            modifierViews.put(name, key);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), 1);
            p.setMargins(dp(2), 0, dp(2), dp(4));
            mods.addView(key, p);
        }
        content.addView(mods);

        sectionLabel("NAVIGATION");
        addKeyRow(new String[]{"ESC", "TAB", "⌫"});
        addKeyRow(new String[]{"↑", "←", "↓", "→"});
        addKeyRow(new String[]{"ENTER", "PGUP", "PGDN"});

        sectionLabel("SESSION");
        LinearLayout actions = row();
        addAction(actions, "⌨", "Keyboard", "Toggle on-screen keyboard", activity::toggleKeyboardVisibility);
        addAction(actions, "◉", "Mouse", "Show or hide mouse buttons", activity::toggleMouseAuxButtons);
        content.addView(actions);

        LinearLayout footer = row();
        addAction(footer, "⚙", "Settings", "Open X11 settings", () ->
                activity.startActivity(new android.content.Intent(activity, LoriePreferences.class)
                        .setAction(android.content.Intent.ACTION_MAIN)));
        addAction(footer, "×", "Exit", "Close Termux:X11", activity::finish);
        content.addView(footer);
    }

    private void sectionLabel(String value) {
        TextView label = text(value, 10, colors.secondaryText, true);
        label.setLetterSpacing(0.10f);
        label.setPadding(dp(3), dp(10), dp(3), dp(6));
        content.addView(label);
    }

    private void addKeyRow(String[] labels) {
        LinearLayout line = row();
        for (String label : labels) {
            MaterialButton key = keyButton(label, false);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), 1);
            p.setMargins(dp(2), dp(2), dp(2), dp(2));
            line.addView(key, p);
        }
        content.addView(line);
    }

    private MaterialButton keyButton(String label, boolean modifier) {
        MaterialButton button = new MaterialButton(activity);
        button.setText(label);
        button.setTextSize(modifier ? 10 : 13);
        button.setTextColor(colors.onSurface);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(0);
        button.setMinHeight(dp(46));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setInsetLeft(0);
        button.setInsetRight(0);
        button.setCornerRadius(dp(modifier ? 15 : 17));
        button.setBackgroundTintList(ColorStateList.valueOf(colors.keySurface));
        button.setRippleColor(ColorStateList.valueOf(withAlpha(colors.primary, 64)));
        button.setClickable(true);
        button.setFocusable(true);
        button.setContentDescription(label + (modifier ? " modifier" : " key"));
        button.setCheckable(modifier);
        button.setOnClickListener(v -> {
            if (modifier) {
                modifiers.put(label, !Boolean.TRUE.equals(modifiers.get(label)));
                updateModifier(label);
            } else sendKey(keyCode(label));
        });
        return button;
    }

    private void addAction(LinearLayout line, String glyph, String title, String description, Runnable action) {
        MaterialButton item = new MaterialButton(activity);
        item.setText(glyph + "\n" + title);
        item.setTextSize(12);
        item.setTextColor(colors.onSurface);
        item.setAllCaps(false);
        item.setGravity(Gravity.CENTER);
        item.setMinWidth(0);
        item.setMinHeight(dp(66));
        item.setInsetTop(0);
        item.setInsetBottom(0);
        item.setInsetLeft(0);
        item.setInsetRight(0);
        item.setCornerRadius(dp(18));
        item.setBackgroundTintList(ColorStateList.valueOf(colors.keySurface));
        item.setRippleColor(ColorStateList.valueOf(withAlpha(colors.primary, 64)));
        item.setContentDescription(description);
        item.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(66), 1);
        p.setMargins(dp(2), dp(3), dp(2), 0);
        line.addView(item, p);
    }

    private void openPanel() {
        if (expanded) return;
        expanded = true;
        scrim.setVisibility(View.VISIBLE);
        panel.setVisibility(View.VISIBLE);
        panel.setAlpha(0f);
        panel.setScaleX(0.88f);
        panel.setScaleY(0.88f);
        panel.setTranslationX(dp(14));
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(0f)
                .setDuration(280).setInterpolator(new OvershootInterpolator(0.72f)).start();
        handle.animate().rotation(180f).setDuration(220)
                .setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f)).start();
        handle.setContentDescription("Close X11 Plus controls");
    }

    private void closePanel() {
        if (!expanded) return;
        expanded = false;
        panel.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).translationX(dp(10))
                .setDuration(170).setInterpolator(new PathInterpolator(0.4f, 0f, 1f, 1f))
                .withEndAction(() -> {
                    if (!expanded) {
                        panel.setVisibility(View.GONE);
                        panel.setTranslationX(0f);
                    }
                }).start();
        handle.animate().rotation(0f).setDuration(200)
                .setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f)).start();
        handle.setContentDescription("Open X11 Plus controls");
        scrim.setVisibility(View.GONE);
    }

    private void updateModifier(String name) {
        MaterialButton view = modifierViews.get(name);
        boolean active = Boolean.TRUE.equals(modifiers.get(name));
        if (view != null) {
            view.setChecked(active);
            view.setText((active ? "✓ " : "") + name);
            view.setBackgroundTintList(ColorStateList.valueOf(active ? colors.selected : colors.keySurface));
            view.setTextColor(active ? colors.onPrimary : colors.onSurface);
            view.animate().scaleX(active ? 1.035f : 1f).scaleY(active ? 1.035f : 1f)
                    .setDuration(170).setInterpolator(new OvershootInterpolator(1.1f)).start();
            view.setCornerRadius(dp(active ? 22 : 15));
        }
    }

    private int keyCode(String label) {
        switch (label) {
            case "ESC": return KeyEvent.KEYCODE_ESCAPE;
            case "TAB": return KeyEvent.KEYCODE_TAB;
            case "⌫": return KeyEvent.KEYCODE_DEL;
            case "↑": return KeyEvent.KEYCODE_DPAD_UP;
            case "←": return KeyEvent.KEYCODE_DPAD_LEFT;
            case "↓": return KeyEvent.KEYCODE_DPAD_DOWN;
            case "→": return KeyEvent.KEYCODE_DPAD_RIGHT;
            case "ENTER": return KeyEvent.KEYCODE_ENTER;
            case "PGUP": return KeyEvent.KEYCODE_PAGE_UP;
            case "PGDN": return KeyEvent.KEYCODE_PAGE_DOWN;
            default: return KeyEvent.KEYCODE_UNKNOWN;
        }
    }

    private void sendKey(int code) {
        if (code == KeyEvent.KEYCODE_UNKNOWN) return;
        int meta = 0;
        if (Boolean.TRUE.equals(modifiers.get("CTRL"))) meta |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        if (Boolean.TRUE.equals(modifiers.get("ALT"))) meta |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
        if (Boolean.TRUE.equals(modifiers.get("SHIFT"))) meta |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        if (Boolean.TRUE.equals(modifiers.get("SUPER"))) meta |= KeyEvent.META_META_ON | KeyEvent.META_META_LEFT_ON;
        long now = SystemClock.uptimeMillis();
        activity.handleKey(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, meta));
        activity.handleKey(new KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, code, 0, meta));
        for (String name : modifiers.keySet()) {
            if (Boolean.TRUE.equals(modifiers.get(name))) {
                modifiers.put(name, false);
                updateModifier(name);
            }
        }
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout line = new LinearLayout(activity);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER);
        return line;
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int dp(float value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class Palette {
        final int primary, onPrimary, surface, keySurface, onSurface, secondaryText, selected;
        Palette(int primary, int onPrimary, int surface, int keySurface,
                int onSurface, int secondaryText, int selected) {
            this.primary = primary; this.onPrimary = onPrimary; this.surface = surface;
            this.keySurface = keySurface; this.onSurface = onSurface;
            this.secondaryText = secondaryText; this.selected = selected;
        }
        static Palette from(MainActivity activity) {
            int primary = Color.rgb(136, 192, 208);
            int onPrimary = Color.rgb(46, 52, 64);
            int surface = Color.rgb(46, 52, 64);
            int keySurface = Color.rgb(59, 66, 82);
            int onSurface = Color.rgb(236, 239, 244);
            int secondary = Color.rgb(216, 222, 233);
            int selected = Color.rgb(94, 129, 172);
            if (Build.VERSION.SDK_INT >= 31) {
                Resources system = Resources.getSystem();
                primary = systemColor(system, "system_accent1_200", primary);
                onPrimary = systemColor(system, "system_accent1_900", onPrimary);
                surface = systemColor(system, "system_neutral1_900", surface);
                keySurface = systemColor(system, "system_neutral1_800", keySurface);
                onSurface = systemColor(system, "system_neutral1_100", onSurface);
                secondary = systemColor(system, "system_neutral2_300", secondary);
                selected = systemColor(system, "system_accent1_700", selected);
            }
            return new Palette(primary, onPrimary, surface, keySurface, onSurface, secondary, selected);
        }
        private static int systemColor(Resources r, String name, int fallback) {
            try {
                int id = r.getIdentifier(name, "color", "android");
                return id == 0 ? fallback : r.getColor(id);
            } catch (RuntimeException ignored) { return fallback; }
        }
    }
}
