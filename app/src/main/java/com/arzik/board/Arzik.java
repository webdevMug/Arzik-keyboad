package com.arzik.board;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

public class Arzik extends InputMethodService {
    static final String[] ABC = {
        "Esc Tab Home End Del ← ↑ ↓ →",
        "q w e r t y u i o p",
        "a s d f g h j k l",
        "⇧ z x c v b n m ⌫",
        "?123 Ctrl Alt , space . ⏎"};
    static final String[] SYM = {
        "Esc Tab Home End Del ← ↑ ↓ →",
        "1 2 3 4 5 6 7 8 9 0",
        "! @ # $ % ^ & * ( )",
        "{ } [ ] < > = + - _",
        "` ~ | \\ / ? : ; ' \"",
        "ABC Ctrl Alt , space . ⌫ ⏎"};
    LinearLayout board;
    boolean sym, shift, caps, ctrl, alt;
    long lastShift;
    final Handler handler = new Handler(Looper.getMainLooper());
    Runnable repeat;

    boolean pref(String k, boolean d) { return getSharedPreferences("arzik", MODE_PRIVATE).getBoolean(k, d); }

    @Override public View onCreateInputView() {
        board = new LinearLayout(this);
        board.setOrientation(LinearLayout.VERTICAL);
        board.setBackgroundColor(Color.rgb(30, 30, 30));
        draw();
        return board;
    }
    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        stopRepeat();
        sym = shift = caps = ctrl = alt = false;
        autoCap();
        draw();
    }
    @Override public void onFinishInputView(boolean done) { stopRepeat(); super.onFinishInputView(done); }
    @Override public boolean onEvaluateFullscreenMode() { return false; }

    void draw() {
        stopRepeat();
        board.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (String line : sym ? SYM : ABC) {
            LinearLayout row = new LinearLayout(this);
            for (String k : line.split(" ")) {
                TextView v = new TextView(this);
                boolean letter = k.length() == 1 && Character.isLetter(k.charAt(0));
                v.setText(letter && (shift || caps) ? k.toUpperCase() : k.equals("space") ? "␣" : k.equals("⇧") && caps ? "⇪" : k);
                v.setTextColor(Color.WHITE);
                v.setTextSize(k.length() > 1 ? 13 : 19);
                v.setGravity(Gravity.CENTER);
                boolean on = (k.equals("Ctrl") && ctrl) || (k.equals("Alt") && alt) || (k.equals("⇧") && (shift || caps));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(on ? Color.rgb(0, 137, 123) : Color.rgb(66, 66, 66));
                bg.setCornerRadius(6 * dp);
                v.setBackground(bg);
                v.setOnTouchListener((view, e) -> touch(view, e, k));
                float w = k.equals("space") ? 3 : k.equals("⇧") || k.equals("⌫") ? 1.4f : 1;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (48 * dp), w);
                lp.setMargins((int) (2 * dp), (int) (3 * dp), (int) (2 * dp), (int) (3 * dp));
                row.addView(v, lp);
            }
            board.addView(row);
        }
    }
    boolean touch(View v, MotionEvent e, String k) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            v.setAlpha(0.5f);
            if (pref("vibrate", true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (pref("sound", false)) ((AudioManager) getSystemService(AUDIO_SERVICE)).playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 1f);
            if ("⌫ ← ↑ ↓ → Del".contains(k)) {
                press(k);
                repeat = new Runnable() { public void run() { press(k); handler.postDelayed(this, 60); } };
                handler.postDelayed(repeat, 400);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            v.setAlpha(1f);
            stopRepeat();
            if (a == MotionEvent.ACTION_UP && !"⌫ ← ↑ ↓ → Del".contains(k)) press(k);
        }
        return true;
    }
    void stopRepeat() { if (repeat != null) handler.removeCallbacks(repeat); repeat = null; }

    void press(String k) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (k) {
            case "?123": sym = true; draw(); return;
            case "ABC": sym = false; draw(); return;
            case "Ctrl": ctrl = !ctrl; draw(); return;
            case "Alt": alt = !alt; draw(); return;
            case "⇧":
                long now = SystemClock.uptimeMillis();
                if (caps) caps = shift = false;
                else if (pref("caps", true) && shift && now - lastShift < 400) caps = true;
                else shift = !shift;
                lastShift = now; draw(); return;
            case "Esc": key(KeyEvent.KEYCODE_ESCAPE); break;
            case "Tab": key(KeyEvent.KEYCODE_TAB); break;
            case "Home": key(KeyEvent.KEYCODE_MOVE_HOME); break;
            case "End": key(KeyEvent.KEYCODE_MOVE_END); break;
            case "Del": key(KeyEvent.KEYCODE_FORWARD_DEL); break;
            case "←": key(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case "↑": key(KeyEvent.KEYCODE_DPAD_UP); break;
            case "↓": key(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case "→": key(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case "⌫": key(KeyEvent.KEYCODE_DEL); break;
            case "⏎": if (ctrl || alt || shift) key(KeyEvent.KEYCODE_ENTER); else sendKeyChar('\n'); break;
            default:
                char c = k.equals("space") ? ' ' : k.charAt(0);
                if (ctrl || alt) {
                    KeyEvent[] ev = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(new char[]{c});
                    if (ev != null) {
                        int code = 0;
                        for (KeyEvent x : ev) if (x.getAction() == KeyEvent.ACTION_DOWN) code = x.getKeyCode();
                        if (!(code == KeyEvent.KEYCODE_A && ctrl && !alt && pref("ctrla", false))) {
                            if (code == KeyEvent.KEYCODE_A && ctrl && alt && pref("ctrla", false)) alt = false;
                            key(code);
                        }
                    }
                } else ic.commitText(String.valueOf(shift || caps ? Character.toUpperCase(c) : c), 1);
        }
        boolean redraw = shift || ctrl || alt;
        boolean arrow = "← ↑ ↓ →".contains(k);
        if (!arrow) { shift = ctrl = alt = false; autoCap(); }
        if (!arrow && (redraw || shift)) draw();
    }
    void key(int code) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        int meta = 0;
        if (shift) meta |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        if (ctrl) meta |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        if (alt) meta |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
        long t = SystemClock.uptimeMillis();
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
            ic.sendKeyEvent(new KeyEvent(t, t, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                    KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE));
    }
    void autoCap() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo i = getCurrentInputEditorInfo();
        if (pref("autocap", false) && ic != null && i != null && !caps) shift = ic.getCursorCapsMode(i.inputType) != 0;
    }
}
