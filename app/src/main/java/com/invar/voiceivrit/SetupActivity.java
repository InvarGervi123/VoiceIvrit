package com.invar.voiceivrit;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.graphics.Typeface;

public class SetupActivity extends Activity {
    private LinearLayout root;
    private TextView micStatus;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        root.setPadding(Ui.dp(this,24),Ui.dp(this,46),Ui.dp(this,24),Ui.dp(this,28));
        root.setBackgroundColor(Ui.BG); scroll.addView(root);
        setContentView(scroll);
        TextView title=Ui.text(this,"VoiceIvrit",32,Ui.WHITE); title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        title.setGravity(Gravity.RIGHT); add(title,0);
        add(Ui.text(this,"מקלדת קולית בעברית • מקומית",17,Ui.PALE),7);
        add(Ui.text(this,"הכתבה בזמן אמת ישירות לכל שדה טקסט. שתיקה אינה עוצרת את ההקלטה; לחיצה נוספת על המיקרופון מסיימת אותה.",15,Ui.MUTED),16);
        micStatus=Ui.text(this,"",15,Ui.PALE); add(micStatus,20);
        action("1. אישור שימוש במיקרופון",() -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10);
        });
        action("2. הפעלת המקלדת בהגדרות",() -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        action("3. בחירת VoiceIvrit כמקלדת",() -> ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        add(Ui.text(this,"בדיקת הקלדה",17,Ui.WHITE),28);
        EditText demo=new EditText(this); demo.setHint("לחצו כאן ואז על המיקרופון במקלדת");
        demo.setTextColor(Ui.WHITE); demo.setHintTextColor(Ui.MUTED); demo.setTextSize(17);
        demo.setGravity(Gravity.TOP|Gravity.RIGHT); demo.setMinLines(3);
        demo.setPadding(Ui.dp(this,14),Ui.dp(this,14),Ui.dp(this,14),Ui.dp(this,14));
        demo.setBackground(Ui.shape(this,Ui.PANEL,16)); add(demo,12);
        Switch h=new Switch(this); h.setText("שמירת תמלולים במכשיר (לבחירה)");
        h.setTextColor(Ui.WHITE); h.setChecked(History.enabled(this));
        h.setOnCheckedChangeListener((b,c)->History.enable(this,c)); add(h,24);
        action("הצגת היסטוריית תמלולים",this::showHistory);
        action("מחיקת היסטוריה",()->new AlertDialog.Builder(this).setMessage("למחוק את כל התמלולים השמורים?")
            .setNegativeButton("ביטול",null).setPositiveButton("מחיקה",(d,w)->{
                Toast.makeText(this,History.clear(this)?"ההיסטוריה נמחקה":"המחיקה נכשלה",Toast.LENGTH_SHORT).show();
            }).show());
        add(Ui.text(this,"התמלול מבוסס על Zipformer2 של Yakov Kolani ו־ivrit.ai (CC BY 4.0), באמצעות sherpa-onnx. אין הרשאת אינטרנט. אודיו גולמי אינו נשמר. גרסה 0.1.0 לניסוי.",13,Ui.MUTED),24);
        root.setFocusableInTouchMode(true); root.requestFocus(); updatePermission();
    }
    private void add(android.view.View v,int margin) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=Ui.dp(this,margin); root.addView(v,p);
    }
    private void action(String s,Runnable r) {
        TextView t=Ui.button(this,s,Ui.PANEL,16,r); t.setMinHeight(Ui.dp(this,54)); add(t,9);
    }
    private void updatePermission() {
        if (micStatus!=null) micStatus.setText(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"מיקרופון: מאושר":"מיקרופון: נדרשת הרשאה");
    }
    @Override protected void onResume() { super.onResume();updatePermission(); }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);updatePermission();}
    private void showHistory() {
        String raw=History.read(this); String display=raw.isEmpty()?"אין תמלולים שמורים":raw;
        ScrollView s=new ScrollView(this); TextView t=Ui.text(this,display,16,Ui.WHITE);
        t.setPadding(Ui.dp(this,20),Ui.dp(this,12),Ui.dp(this,20),Ui.dp(this,12)); t.setTextIsSelectable(true); s.addView(t);
        new AlertDialog.Builder(this).setTitle("היסטוריית תמלולים").setView(s)
            .setNegativeButton("סגירה",null).setPositiveButton("העתקה",(d,w)->{
                ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("VoiceIvrit",raw));
            }).show();
    }
}
