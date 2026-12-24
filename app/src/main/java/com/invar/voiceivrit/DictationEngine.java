package com.invar.voiceivrit;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import com.k2fsa.sherpa.onnx.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class DictationEngine {
    static final int RATE=16000, BLOCK=1600;
    interface Listener {
        void ready();
        void partial(String text);
        void segment(String text);
        void error(String message);
        void finished();
    }
    static final class Session {
        final AtomicBoolean stop=new AtomicBoolean(false);
        final AtomicBoolean discard=new AtomicBoolean(false);
        void stop(boolean cancel) { if(cancel) discard.set(true); stop.set(true); }
    }
    private final Context context;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private OnlineRecognizer recognizer;
    DictationEngine(Context context) { this.context=context.getApplicationContext(); }
    Session start(Listener cb) {
        Session s=new Session(); worker.execute(()->run(s,cb)); return s;
    }
    private OnlineRecognizer createRecognizer() {
        OnlineTransducerModelConfig transducer=new OnlineTransducerModelConfig();
        transducer.setEncoder("model/encoder.int8.onnx");
        transducer.setDecoder("model/decoder.int8.onnx");
        transducer.setJoiner("model/joiner.int8.onnx");
        OnlineModelConfig model=new OnlineModelConfig();
        model.setTransducer(transducer);
        model.setTokens("model/tokens.txt");
        model.setModelType("zipformer2");
        model.setNumThreads(4);
        model.setProvider("cpu");
        OnlineRecognizerConfig config=new OnlineRecognizerConfig();
        config.setModelConfig(model);
        config.getFeatConfig().setSampleRate(RATE);
        config.getFeatConfig().setFeatureDim(80);
        config.setDecodingMethod("greedy_search");
        config.setEnableEndpoint(true);
        return new OnlineRecognizer(context.getAssets(),config);
    }
    private void drain(OnlineStream stream) {
        while (recognizer.isReady(stream)) recognizer.decode(stream);
    }
    private void run(Session s,Listener cb) {
        OnlineStream stream=null;
        AudioRecord record=null;
        try {
            if(s.stop.get()) return;
            if(recognizer==null) recognizer=createRecognizer();
            if(s.stop.get()) return;
            stream=recognizer.createStream("");
            int min=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0) throw new IllegalStateException("המיקרופון לא תומך בהקלטה");
            record=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,BLOCK*8));
            if(record.getState()!=AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("לא ניתן לפתוח את המיקרופון");
            if(s.stop.get()) return;
            record.startRecording();
            if(record.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException("ההקלטה לא התחילה");
            cb.ready();
            short[] pcm=new short[BLOCK];
            String previous="";
            while(!s.stop.get()) {
                int len=record.read(pcm,0,pcm.length);
                if(len<0) {
                    if(s.stop.get()) break;
                    throw new IllegalStateException("המיקרופון הפסיק לעבוד");
                }
                if(len==0) continue;
                float[] samples=new float[len];
                for(int i=0;i<len;i++) samples[i]=pcm[i]/32768.0f;
                stream.acceptWaveform(samples,RATE);
                drain(stream);
                String text=recognizer.getResult(stream).getText().trim();
                if(!text.equals(previous)) { cb.partial(text); previous=text; }
                // An endpoint finalizes a segment, never the recording itself.
                if(recognizer.isEndpoint(stream)) {
                    if(!text.isEmpty()) cb.segment(text);
                    recognizer.reset(stream);
                    previous="";
                }
            }
            record.stop(); record.release(); record=null;
            if(!s.discard.get()) {
                // Right context for the last streaming chunk; no new microphone data.
                stream.acceptWaveform(new float[(int)(RATE*1.6f)],RATE);
                stream.inputFinished();
                drain(stream);
                String finalText=recognizer.getResult(stream).getText().trim();
                if(!finalText.isEmpty()) cb.segment(finalText);
            }
        } catch (Exception | LinkageError ex) {
            if(!s.discard.get()) cb.error("לא ניתן לתמלל: "+(ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage()));
        } finally {
            if(record!=null) {
                try { if(record.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING) record.stop(); } catch(Exception ignored) {}
                record.release();
            }
            if(stream!=null) stream.release();
            cb.finished();
        }
    }
    void close() {
        worker.execute(()->{if(recognizer!=null) { recognizer.release(); recognizer=null; }});
        worker.shutdown();
    }
}
