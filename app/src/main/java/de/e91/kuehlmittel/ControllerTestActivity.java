package de.e91.kuehlmittel;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Shows every key press and knob turn with its raw code, so a car controller (e.g. BMW CCC/iDrive) can be
 * worked out: if its buttons do not operate the settings, the user opens this screen, uses the controller,
 * and reports which codes appear. Those codes can then be mapped in {@link MainActivity#dispatchKeyEvent}.
 */
public class ControllerTestActivity extends Activity {
    private TextView log;
    private ScrollView scroll;
    private final StringBuilder sb = new StringBuilder();
    private int count;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0C0E12);
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 14, getResources().getDisplayMetrics());
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(T.t("Controller test", "Controller-Test"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText(T.t("Use your car controller (turn and press). Every input shows its code below. "
                        + "Note which codes appear for turn left/right and press, and tell the developer.",
                "Bediene deinen Auto-Controller (drehen und drücken). Jede Eingabe erscheint unten mit ihrem Code. "
                        + "Merk dir die Codes für Drehen links/rechts und Drücken und gib sie dem Entwickler."));
        hint.setTextColor(0xFFBBBBBB);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        hint.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(hint);

        Button close = new Button(this);
        close.setText(T.t("Close", "Schließen"));
        close.setOnClickListener(v -> finish());
        root.addView(close);

        log = new TextView(this);
        log.setTextColor(0xFF7CFC7C);
        log.setTypeface(Typeface.MONOSPACE);
        log.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        log.setText(T.t("Waiting for input …\n", "Warte auf Eingabe …\n"));
        scroll = new ScrollView(this);
        scroll.addView(log);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        root.addView(scroll, lp);

        setContentView(root);
    }

    private void add(String line) {
        count++;
        sb.append(count).append(".  ").append(line).append('\n');
        log.setText(sb);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private static String src(int source) {
        StringBuilder s = new StringBuilder();
        if ((source & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) s.append("dpad ");
        if ((source & InputDevice.SOURCE_ROTARY_ENCODER) == InputDevice.SOURCE_ROTARY_ENCODER) s.append("rotary ");
        if ((source & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) s.append("joystick ");
        if ((source & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) s.append("gamepad ");
        if ((source & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD) s.append("keyboard ");
        return s.length() == 0 ? "?" : s.toString().trim();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        String action = e.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" : e.getAction() == KeyEvent.ACTION_UP ? "UP" : "MULTI";
        add("KEY " + action + "  code=" + e.getKeyCode() + " (" + KeyEvent.keyCodeToString(e.getKeyCode()) + ")"
                + "  scan=" + e.getScanCode() + "  src=" + src(e.getSource()));
        // Let BACK through so the screen can be left even with only a controller.
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
        return true;
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        float scroll = e.getAxisValue(MotionEvent.AXIS_SCROLL);
        float vscroll = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
        float hscroll = e.getAxisValue(MotionEvent.AXIS_HSCROLL);
        if (scroll != 0 || vscroll != 0 || hscroll != 0) {
            add("MOTION scroll=" + scroll + " vscroll=" + vscroll + " hscroll=" + hscroll + "  src=" + src(e.getSource()));
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }
}
