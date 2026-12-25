package app.spoilershield;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int TITLE = 24, HEADING = 18, BODY = 16;

    private LinearLayout column;
    private TextView status;
    private Button openSettings;
    private Switch active;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(24), dp(24), dp(24), dp(48));

        text("Spoiler Shield", TITLE, 0);
        status = text("", BODY, 8);
        openSettings = new Button(this);
        openSettings.setText("Open accessibility settings");
        openSettings.setAllCaps(false);
        openSettings.setTextSize(BODY);
        openSettings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(openSettings, 16);

        active = toggle("Hide spoilers", Prefs.ACTIVE, Prefs.active(this), 24);
        toggle("Hide posts next to a match", Prefs.NEIGHBOURS, Prefs.neighbours(this), 8);

        text("Test", HEADING, 32);
        text("This line gets covered: Doomsday", BODY, 8);

        text("Spoiler words", HEADING, 32);
        text("One word or phrase per line. Changes save as you type.", BODY, 8);
        EditText words = new EditText(this);
        words.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        words.setTextSize(BODY);
        words.setText(Prefs.words(this));
        words.setSaveEnabled(false);
        words.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                Prefs.get(MainActivity.this).edit().putString(Prefs.WORDS, s.toString()).apply();
            }
        });
        add(words, 8);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
        // Stops the keyboard from opening on launch.
        column.setFocusableInTouchMode(true);
        column.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean enabled = serviceEnabled();
        status.setText(enabled ? "Accessibility access is on."
                : "Turn on Spoiler Shield in accessibility settings to start.");
        openSettings.setVisibility(enabled ? View.GONE : View.VISIBLE);
        active.setChecked(Prefs.active(this));
    }

    private boolean serviceEnabled() {
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) return false;
        ComponentName own = new ComponentName(this, ShieldService.class);
        for (String entry : list.split(":")) {
            if (own.equals(ComponentName.unflattenFromString(entry))) return true;
        }
        return false;
    }

    private Switch toggle(String label, String key, boolean on, int top) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(BODY);
        s.setMinHeight(dp(48));
        s.setChecked(on);
        s.setOnCheckedChangeListener((v, checked) -> Prefs.get(this).edit().putBoolean(key, checked).apply());
        add(s, top);
        return s;
    }

    private TextView text(String value, int size, int top) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        add(t, top);
        return t;
    }

    private void add(View view, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(top);
        column.addView(view, lp);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
