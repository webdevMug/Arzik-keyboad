package com.arzik.board;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class Settings extends Activity {
    LinearLayout box;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        button("1. Enable Arzik-board", () -> startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button("2. Choose Arzik-board", () -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        option("autocap", "Auto-capitalization", false);
        option("caps", "Double-tap Shift for Caps Lock", true);
        option("vibrate", "Vibrate on key press", true);
        option("sound", "Sound on key press", false);
        option("ctrla", "Disable Ctrl-A (use Ctrl-Alt-A)", false);
        EditText test = new EditText(this);
        test.setHint("Test typing here");
        box.addView(test);
        ScrollView s = new ScrollView(this);
        s.addView(box);
        setContentView(s);
    }
    void button(String text, Runnable r) {
        Button v = new Button(this);
        v.setText(text);
        v.setOnClickListener(x -> r.run());
        box.addView(v);
    }
    void option(String key, String text, boolean def) {
        SharedPreferences p = getSharedPreferences("arzik", MODE_PRIVATE);
        Switch s = new Switch(this);
        s.setText(text);
        s.setChecked(p.getBoolean(key, def));
        s.setOnCheckedChangeListener((x, on) -> p.edit().putBoolean(key, on).apply());
        box.addView(s);
    }
}
