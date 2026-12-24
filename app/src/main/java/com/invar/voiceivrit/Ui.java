package com.invar.voiceivrit;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.TextView;

final class Ui {
    static final int BG = Color.rgb(16,16,20), PANEL = Color.rgb(34,32,43),
        KEY = Color.rgb(45,42,55), PURPLE = Color.rgb(126,79,233),
        PALE = Color.rgb(213,200,255), MUTED = Color.rgb(174,170,185),
        WHITE = Color.rgb(248,246,255), RED = Color.rgb(190,48,70);
    static int dp(Context c, float v) { return Math.round(v*c.getResources().getDisplayMetrics().density); }
    static GradientDrawable shape(Context c, int fill, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(fill); d.setCornerRadius(dp(c,radius)); return d;
    }
    static TextView text(Context c, String value, int size, int color) {
        TextView t = new TextView(c); t.setText(value); t.setTextSize(size); t.setTextColor(color); return t;
    }
    static TextView button(Context c, String label, int fill, int size, Runnable action) {
        TextView v = text(c,label,size,WHITE);
        v.setGravity(Gravity.CENTER); v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(c,fill,12),null));
        v.setClickable(true); v.setFocusable(true); v.setOnClickListener(w -> action.run());
        return v;
    }
}
