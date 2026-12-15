package cn.duanju.assistant;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Sheets {
    private final Activity owner;
    private final Dialog dialog;
    private final LinearLayout stack;

    Sheets(Activity owner, String title) {
        this.owner = owner;
        dialog = new Dialog(owner);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        ScrollView scroll = new ScrollView(owner);
        scroll.setBackgroundResource(R.drawable.sheet);
        stack = new LinearLayout(owner);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setPadding(dp(22), dp(22), dp(22), dp(14));
        scroll.addView(stack);
        dialog.setContentView(scroll);
        TextView heading = text(title, 23, R.color.ink);
        heading.setTypeface(heading.getTypeface(), android.graphics.Typeface.BOLD);
        heading.setPadding(0, 0, 0, dp(12));
    }

    private int dp(int value) {
        return Math.round(value * owner.getResources().getDisplayMetrics().density);
    }

    private TextView text(String label, float size, int color) {
        TextView view = new TextView(owner);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(owner.getColor(color));
        view.setLineSpacing(dp(3), 1);
        view.setPadding(0, dp(6), 0, dp(6));
        stack.addView(view);
        return view;
    }

    void note(String message) {
        text(message, 15, R.color.secondary);
    }

    void check(String label, boolean ok, String reason) {
        text(label + "  ·  " + reason, 15, ok ? R.color.good : R.color.bad);
    }

    void add(View child) { stack.addView(child); }

    Button button(String name, Runnable action) {
        Button button = new Button(owner);
        button.setBackgroundResource(R.drawable.pill);
        button.setStateListAnimator(null);
        button.setMinHeight(dp(48));
        button.setTextSize(16);
        button.setTextColor(owner.getColor(R.color.link));
        button.setText(name);
        button.setOnClickListener(v -> {
            dialog.dismiss();
            action.run();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        stack.addView(button, params);
        return button;
    }

    void dismiss() { dialog.dismiss(); }

    void show() {
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.BOTTOM);
        window.setDimAmount(0.28f);
        button("关闭", () -> {});
        dialog.show();
        int available = owner.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(Math.min(dp(540), available - dp(20)), WindowManager.LayoutParams.WRAP_CONTENT);
        WindowManager.LayoutParams params = window.getAttributes();
        params.y = dp(12);
        window.setAttributes(params);
    }
}
