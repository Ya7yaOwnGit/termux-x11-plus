package com.termux.x11;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Map;

/** Floating, edge-mounted controls for touch-first X11 sessions. */
final class EdgeControlsView {
    private static final int BG = Color.rgb(35, 43, 58);
    private static final int SURFACE = Color.rgb(46, 56, 74);
    private static final int PRIMARY = Color.rgb(136, 192, 208);
    private static final int TEXT = Color.rgb(236, 239, 244);
    private static final int MUTED = Color.rgb(180, 190, 205);
    private static final int ACTIVE = Color.rgb(94, 129, 172);

    private final MainActivity activity;
    private final FrameLayout root;
    private final LinearLayout shell;
    private final LinearLayout panel;
    private final LinearLayout content;
    private final ScrollView scroll;
    private final TextView handle;
    private final Map<String, Boolean> modifiers = new LinkedHashMap<>();
    private float downRawY;
    private float startTranslationY;

    static void attach(MainActivity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content instanceof FrameLayout)
            new EdgeControlsView(activity, (FrameLayout) content);
    }

    private EdgeControlsView(MainActivity activity, FrameLayout root) {
        this.activity = activity;
        this.root = root;
        modifiers.put("CTRL", false);
        modifiers.put("ALT", false);
        modifiers.put("SHIFT", false);
        modifiers.put("SUPER", false);

        shell = new LinearLayout(activity);
        shell.setGravity(Gravity.CENTER_VERTICAL);
        shell.setOrientation(LinearLayout.HORIZONTAL);

        panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        panel.setBackground(roundRect(BG, 24));
        panel.setElevation(dp(12));
        panel.setVisibility(View.GONE);
        panel.setLayoutParams(new LinearLayout.LayoutParams(dp(236), ViewGroup.LayoutParams.WRAP_CONTENT));

        buildPanel();

        handle = new TextView(activity);
        handle.setText("‹");
        handle.setTextSize(25);
        handle.setTypeface(Typeface.DEFAULT_BOLD);
        handle.setTextColor(TEXT);
        handle.setGravity(Gravity.CENTER);
        handle.setBackground(roundRect(ACTIVE, 18));
        handle.setElevation(dp(14));
        handle.setContentDescription("Open X11 controls");
        handle.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(76)));
        handle.setOnClickListener(v -> {
            boolean opening = panel.getVisibility() != View.VISIBLE;
            panel.setVisibility(opening ? View.VISIBLE : View.GONE);
            handle.setText(opening ? "›" : "‹");
            handle.setContentDescription(opening ? "Close X11 controls" : "Open X11 controls");
        });
        handle.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downRawY = event.getRawY();
                startTranslationY = shell.getTranslationY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float next = startTranslationY + event.getRawY() - downRawY;
                float limit = Math.max(0, (root.getHeight() - shell.getHeight()) / 2f);
                shell.setTranslationY(Math.max(-limit, Math.min(limit, next)));
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (Math.abs(event.getRawY() - downRawY) < dp(8)) v.performClick();
                return true;
            }
            return true;
        });

        shell.addView(panel);
        shell.addView(handle);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        lp.rightMargin = dp(2);
        root.addView(shell, lp);
    }

    private void buildPanel() {
        TextView heading = new TextView(activity);
        heading.setText("X11 controls");
        heading.setTextColor(TEXT);
        heading.setTextSize(17);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setPadding(dp(4), dp(2), dp(4), dp(10));
        content.addView(heading);

        TextView hint = new TextView(activity);
        hint.setText("Sticky modifiers · tap again to release");
        hint.setTextColor(MUTED);
        hint.setTextSize(11);
        hint.setPadding(dp(4), 0, dp(4), dp(10));
        panel.addView(hint);

        LinearLayout mods = row();
        for (String name : modifiers.keySet()) {
            TextView key = keyButton(name, true);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(42), 1);
            p.setMargins(dp(2), 0, dp(2), dp(4));
            mods.addView(key, p);
        }
        panel.addView(mods);

        String[][] keys = {
                {"ESC", "TAB", "⌫"},
                {"↑", "←", "↓", "→"},
                {"ENTER", "PGUP", "PGDN"}
        };
        for (String[] group : keys) {
            LinearLayout line = row();
            for (String label : group) {
                TextView key = keyButton(label, false);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(42), 1);
                p.setMargins(dp(2), dp(2), dp(2), dp(2));
                line.addView(key, p);
            }
            panel.addView(line);
        }

        LinearLayout actions = row();
        addAction(actions, "⌨", "Keyboard", () -> activity.toggleKeyboardVisibility());
        addAction(actions, "◉", "Mouse", () -> activity.toggleMouseAuxButtons());
        panel.addView(actions);

        LinearLayout footer = row();
        addAction(footer, "⚙", "Settings", () ->
                activity.startActivity(new android.content.Intent(activity, LoriePreferences.class)
                        .setAction(android.content.Intent.ACTION_MAIN)));
        addAction(footer, "×", "Exit", activity::finish);
        panel.addView(footer);
    }

    private TextView keyButton(String label, boolean modifier) {
        TextView button = new TextView(activity);
        button.setText(label);
        button.setTextColor(TEXT);
        button.setTextSize(modifier ? 11 : 13);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundRect(SURFACE, 14));
        button.setClickable(true);
        button.setFocusable(true);
        button.setOnClickListener(v -> {
            if (modifier) {
                boolean active = !Boolean.TRUE.equals(modifiers.get(label));
                modifiers.put(label, active);
                button.setBackground(roundRect(active ? ACTIVE : SURFACE, 14));
                button.setTextColor(active ? Color.WHITE : TEXT);
            } else {
                sendKey(keyCode(label));
            }
        });
        return button;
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
                refreshModifier(name);
            }
        }
    }

    private void refreshModifier(String name) {
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            if (child instanceof LinearLayout) {
                LinearLayout line = (LinearLayout) child;
                for (int j = 0; j < line.getChildCount(); j++) {
                    View item = line.getChildAt(j);
                    if (item instanceof TextView && name.contentEquals(((TextView) item).getText())) {
                        item.setBackground(roundRect(SURFACE, 14));
                        ((TextView) item).setTextColor(TEXT);
                    }
                }
            }
        }
    }

    private void addAction(LinearLayout line, String icon, String title, Runnable action) {
        TextView button = new TextView(activity);
        button.setText(icon + "\n" + title);
        button.setTextColor(TEXT);
        button.setTextSize(11);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundRect(SURFACE, 14));
        button.setPadding(dp(4), dp(8), dp(4), dp(8));
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(54), 1);
        p.setMargins(dp(2), dp(5), dp(2), 0);
        line.addView(button, p);
    }

    private LinearLayout row() {
        LinearLayout line = new LinearLayout(activity);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER);
        return line;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(float value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
