package com.duration.alarm;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    public static final int BG = Color.rgb(22, 24, 25);
    public static final int SURFACE = Color.rgb(238, 236, 229);
    public static final int PANEL = Color.rgb(214, 211, 202);
    public static final int PANEL_DARK = Color.rgb(57, 62, 64);
    public static final int TEXT = Color.rgb(247, 247, 242);
    public static final int INK = Color.rgb(36, 38, 39);
    public static final int MUTED = Color.rgb(159, 164, 160);
    public static final int SAGE = Color.rgb(154, 172, 158);
    public static final int CLAY = Color.rgb(190, 158, 148);
    public static final int BLUE = Color.rgb(148, 163, 176);

    private Ui() {
    }

    public static LinearLayout root(Context context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        return root;
    }

    public static GradientDrawable panel(Context context) {
        return rounded(context, PANEL_DARK, 22, Color.argb(42, 255, 255, 255));
    }

    public static GradientDrawable lightPanel(Context context) {
        return rounded(context, PANEL, 22, Color.argb(38, 0, 0, 0));
    }

    public static GradientDrawable rounded(Context context, int color, int radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(1, strokeColor);
        return drawable;
    }

    public static TextView label(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(MUTED);
        view.setTextSize(13);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    public static TextView bigTime(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(TEXT);
        view.setTextSize(64);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setIncludeFontPadding(false);
        view.setPadding(0, dp(context, 10), 0, dp(context, 24));
        return view;
    }

    public static Button primaryButton(Context context, String text) {
        Button button = new Button(context);
        button.setText(text);
        button.setTextColor(INK);
        button.setTextSize(18);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(rounded(context, SAGE, 18, Color.argb(40, 0, 0, 0)));
        return button;
    }

    public static Button secondaryButton(Context context, String text) {
        Button button = new Button(context);
        button.setText(text);
        button.setTextColor(TEXT);
        button.setTextSize(17);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(rounded(context, PANEL_DARK, 18, Color.argb(42, 255, 255, 255)));
        return button;
    }

    public static LinearLayout.LayoutParams matchWrap(int height) {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
