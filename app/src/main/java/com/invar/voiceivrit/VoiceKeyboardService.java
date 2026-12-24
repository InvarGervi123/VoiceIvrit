package com.invar.voiceivrit;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class VoiceKeyboardService extends InputMethodService {
    private final Handler main=new Handler(Looper.getMainLooper());
    private DictationEngine engine;
    private DictationEngine.Session session;
    private LinearLayout root,keys;
    private TextView mic,status;
    private boolean hebrew=true, symbols=false, upper=false;
    private boolean secure=false, historyAllowed=false, stopping=false, composing=false;
    private long generation=0;
    private String prefix="", currentPartial="", errorMessage="";
    private InputConnection target;
    @Override public void onCreate(){super.onCreate(); engine=new DictationEngine(this);}
    @Override public View onCreateInputView() {
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setBackgroundColor(Ui.BG); root.setPadding(Ui.dp(this,5),Ui.dp(this,7),Ui.dp(this,5),Ui.dp(this,7));
        LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView swap=Ui.button(this,"⌨",Ui.KEY,24,this::picker); swap.setContentDescription("החלפת מקלדת");
        bar.addView(swap,new LinearLayout.LayoutParams(Ui.dp(this,50),Ui.dp(this,56)));
        LinearLayout centre=new LinearLayout(this);centre.setGravity(Gravity.CENTER);centre.setOrientation(LinearLayout.VERTICAL);
        status=Ui.text(this,"הכתבה מקומית בעברית",13,Ui.MUTED);status.setGravity(Gravity.CENTER);status.setMaxLines(2);
        centre.addView(status); bar.addView(centre,new LinearLayout.LayoutParams(0,-2,1));
        mic=Ui.button(this,"🎙 התחלה",Ui.PURPLE,17,this::toggle);
        mic.setContentDescription("התחלת הכתבה קולית");
        bar.addView(mic,new LinearLayout.LayoutParams(Ui.dp(this,130),Ui.dp(this,56)));
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        keys=new LinearLayout(this);keys.setOrientation(LinearLayout.VERTICAL); root.addView(keys);
        renderKeys(); refresh("הכתבה מקומית בעברית");
        return root;
    }
    private LinearLayout row(){ LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER); keys.addView(row); return row; }
    private TextView key(LinearLayout row,String label,float weight,int fill,Runnable action) {
        TextView v=Ui.button(this,label,fill,21,action);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,47),weight); p.setMargins(Ui.dp(this,2),Ui.dp(this,3),Ui.dp(this,2),0);
        row.addView(v,p); return v;
    }
    private void renderKeys(){
        if(keys==null)return;
        keys.removeAllViews();
        String[] layouts=symbols?new String[]{"1234567890","@#$%&*-+()","!?;:\"'=/"}:
            hebrew?new String[]{"קראטוןםפ","שדגכעיחלךף","זסבהנמצתץ"}:
            new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};
        for(int rowIndex=0;rowIndex<layouts.length;rowIndex++){
            LinearLayout r=row();
            if(rowIndex==2 && !hebrew && !symbols) key(r,"⇧",1.2f,Ui.PANEL,()->{upper=!upper;renderKeys();});
            for(int i=0;i<layouts[rowIndex].length();i++){
                String ch=layouts[rowIndex].substring(i,i+1);
                if(upper&&!hebrew&&!symbols)ch=ch.toUpperCase(java.util.Locale.ROOT);
                final String value=ch;
                key(r,value,1,Ui.KEY,()->{write(value);if(upper&&!symbols){upper=false;renderKeys();}});
            }
            if(rowIndex==2) {TextView del=key(r,"⌫",1.3f,Ui.PANEL,this::delete);del.setContentDescription("מחיקה");}
        }
        LinearLayout last=row();
        key(last,symbols?"אבג":"123",1.3f,Ui.PANEL,()->{symbols=!symbols;renderKeys();});
        key(last,hebrew?"EN":"עב",1.15f,Ui.PANEL,()->{hebrew=!hebrew;symbols=false;upper=false;renderKeys();});
        key(last,",",0.85f,Ui.KEY,()->write(","));
        key(last,hebrew?"רווח":"space",4.0f,Ui.KEY,()->write(" "));
        key(last,".",0.8f,Ui.KEY,()->write("."));
        key(last,"↵",1.3f,Ui.PURPLE,this::enter).setContentDescription("שורה חדשה או פעולה");
    }
    @Override public void onStartInput(EditorInfo info,boolean restarting){
        super.onStartInput(info,restarting); cancelSession();
        int cls=info.inputType & InputType.TYPE_MASK_CLASS;
        int variation=info.inputType & InputType.TYPE_MASK_VARIATION;
        secure=cls==InputType.TYPE_CLASS_TEXT && (variation==InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) ||
                cls==InputType.TYPE_CLASS_NUMBER && variation==InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        historyAllowed=!secure && ((info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0);
        refresh(secure?"הכתבה חסומה בשדה סיסמה":"הכתבה מקומית בעברית");
    }
    @Override public void onStartInputView(EditorInfo info,boolean restarting){
        super.onStartInputView(info,restarting);
        refresh(secure?"הכתבה חסומה בשדה סיסמה":"הכתבה מקומית בעברית");
    }
    @Override public void onFinishInputView(boolean finishingInput){cancelSession();super.onFinishInputView(finishingInput);}
    @Override public void onFinishInput(){cancelSession();super.onFinishInput();}
    @Override public void onDestroy(){cancelSession();engine.close();super.onDestroy();}
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    private void refresh(String message){
        if(status!=null) status.setText(message);
        if(mic==null)return;
        boolean listening=session!=null;
        mic.setEnabled(!secure && !stopping);
        mic.setAlpha(secure||stopping?0.55f:1f);
        mic.setText(stopping?"מסיים…":listening?"■ סיום":"🎙 התחלה");
        mic.setContentDescription(listening?"סיום הכתבה קולית":"התחלת הכתבה קולית");
        mic.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
            Ui.shape(this,listening?Ui.RED:Ui.PURPLE,12),null));
    }
    private void toggle(){
        if(secure||stopping)return;
        if(session!=null){stopping=true;session.stop(false);refresh("מעבד את המילים האחרונות…");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) {
            refresh("נדרש אישור מיקרופון בהגדרות");
            startActivity(new Intent(this,SetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return;
        }
        target=getCurrentInputConnection();
        if(target==null){refresh("אין שדה טקסט פעיל");return;}
        composing=false;currentPartial="";errorMessage="";prefix=initialPrefix(target);
        final long id=++generation;
        session=engine.start(new DictationEngine.Listener(){
            public void ready(){main.post(()->{if(valid(id)&&!stopping)refresh("מקשיב • לחצו לסיום");});}
            public void partial(String text){main.post(()->{if(valid(id))applyPartial(text);});}
            public void segment(String text){main.post(()->{if(valid(id))commitSegment(text);});}
            public void error(String message){main.post(()->{if(valid(id)){finishComposition();errorMessage=message;refresh(message);}});}
            public void finished(){main.post(()->{if(valid(id)){finishComposition();session=null;stopping=false;target=null;refresh(errorMessage.isEmpty()?"הכתבה מקומית בעברית":errorMessage);}});}
        });
        refresh("טוען את מודל העברית…");
    }
    private boolean valid(long id){return generation==id && session!=null && target!=null;}
    static String initialPrefix(InputConnection t){
        try{
            CharSequence before=t.getTextBeforeCursor(1,0);
            if(before==null || before.length()==0)return "";
            char ch=before.charAt(before.length()-1);
            return Character.isWhitespace(ch) || ch=='(' || ch=='[' || ch=='"' ? "" : " ";
        }catch(Exception ex){return "";}
    }
    private void applyPartial(String text){
        if(text.equals(currentPartial))return;
        if(text.isEmpty() && !composing)return;
        String value=text.isEmpty()?"":prefix+text;
        if(target.setComposingText(value,1)){composing=!value.isEmpty();currentPartial=text;}
        else { cancelSession();refresh("שדה זה אינו תומך בהכתבה"); }
    }
    private void commitSegment(String text){
        if(text.isEmpty())return;
        if(target.commitText(prefix+text,1)){
            if(historyAllowed)History.append(this,text);
            prefix=" ";composing=false;currentPartial="";
        }else{cancelSession();refresh("לא ניתן להזין את הטקסט");}
    }
    private void finishComposition(){
        if(composing&&target!=null){
            target.finishComposingText();
            if(historyAllowed&&!currentPartial.isEmpty())History.append(this,currentPartial);
        }
        composing=false;currentPartial="";
    }
    private void cancelSession(){
        if(session!=null){generation++;session.stop(true);finishComposition();}
        session=null;target=null;composing=false;currentPartial="";stopping=false;
    }
    private void stopForTyping(){if(session!=null){cancelSession();refresh("הכתבה מקומית בעברית");}}
    private void write(String s){stopForTyping();InputConnection ic=getCurrentInputConnection();if(ic!=null)ic.commitText(s,1);}
    private void delete(){stopForTyping();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)ic.commitText("",1);
        else if(!ic.deleteSurroundingTextInCodePoints(1,0))ic.deleteSurroundingText(1,0);
    }
    private void enter(){stopForTyping();InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        EditorInfo info=getCurrentInputEditorInfo();
        if(info!=null&&(info.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)==0){
            int action=info.imeOptions&EditorInfo.IME_MASK_ACTION;
            if(action!=EditorInfo.IME_ACTION_NONE&&action!=EditorInfo.IME_ACTION_UNSPECIFIED){ic.performEditorAction(action);return;}
        }
        ic.commitText("\n",1);
    }
    private void picker(){stopForTyping();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();}
    @Override public void onUpdateSelection(int oldStart,int oldEnd,int newStart,int newEnd,int candidatesStart,int candidatesEnd){
        super.onUpdateSelection(oldStart,oldEnd,newStart,newEnd,candidatesStart,candidatesEnd);
        if(session!=null&&composing&&candidatesEnd>=0&&(newStart!=candidatesEnd||newEnd!=candidatesEnd)){
            cancelSession();refresh("ההכתבה נעצרה עקב שינוי הסמן");
        }
    }
}
