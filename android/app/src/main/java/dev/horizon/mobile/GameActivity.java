package dev.horizon.mobile;

import android.app.NativeActivity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.TextView;

public final class GameActivity extends NativeActivity {
    @Override
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        FrameLayout content = findViewById(android.R.id.content);
        FrameLayout controls = new FrameLayout(this);
        content.addView(controls, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        addKey(controls, "W", KeyEvent.KEYCODE_W, Gravity.BOTTOM | Gravity.LEFT, 72, 142);
        addKey(controls, "A", KeyEvent.KEYCODE_A, Gravity.BOTTOM | Gravity.LEFT, 8, 78);
        addKey(controls, "S", KeyEvent.KEYCODE_S, Gravity.BOTTOM | Gravity.LEFT, 72, 78);
        addKey(controls, "D", KeyEvent.KEYCODE_D, Gravity.BOTTOM | Gravity.LEFT, 136, 78);
        addKey(controls, "Jump", KeyEvent.KEYCODE_SPACE, Gravity.BOTTOM | Gravity.RIGHT, 16, 86);
        addKey(controls, "Sneak", KeyEvent.KEYCODE_SHIFT_LEFT, Gravity.BOTTOM | Gravity.RIGHT, 112, 22);
        addKey(controls, "Inv", KeyEvent.KEYCODE_E, Gravity.BOTTOM | Gravity.RIGHT, 112, 150);
        addKey(controls, "Esc", KeyEvent.KEYCODE_ESCAPE, Gravity.TOP | Gravity.RIGHT, 16, 18);
    }

    private void addKey(FrameLayout parent, String label, int keyCode, int gravity,
                        int rightOrLeftDp, int bottomOrTopDp) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(label.length() > 2 ? 13 : 17);
        button.setGravity(Gravity.CENTER);
        button.setClickable(true);
        button.setBackground(background());
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(62), dp(62), gravity);
        boolean onRight = (gravity & Gravity.RIGHT) == Gravity.RIGHT;
        boolean onBottom = (gravity & Gravity.BOTTOM) == Gravity.BOTTOM;
        if (onRight) params.rightMargin = dp(rightOrLeftDp);
        else params.leftMargin = dp(rightOrLeftDp);
        if (onBottom) params.bottomMargin = dp(bottomOrTopDp);
        else params.topMargin = dp(bottomOrTopDp);
        parent.addView(button, params);
        button.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                view.setAlpha(1.0f);
                sendKey(keyCode, KeyEvent.ACTION_DOWN);
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                view.setAlpha(0.68f);
                sendKey(keyCode, KeyEvent.ACTION_UP);
            }
            return true;
        });
        button.setAlpha(0.68f);
    }

    private GradientDrawable background() {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(38, 31, 57));
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(1), Color.rgb(196, 181, 253));
        return shape;
    }

    private void sendKey(int keyCode, int action) {
        long now = android.os.SystemClock.uptimeMillis();
        dispatchKeyEvent(new KeyEvent(now, now, action, keyCode, 0));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
