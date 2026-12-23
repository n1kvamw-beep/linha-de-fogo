package com.n1kvamw.linhadefogo;

import android.app.Activity;
import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Abre o jogo em ecrã inteiro e passa o comando para a página (window.__pad). */
public class Principal extends Activity implements InputManager.InputDeviceListener {
    private static final String SITE = "https://linha-de-fogo-woad.vercel.app/";
    private static final String COPIA = "file:///android_asset/index.html";
    private WebView web;
    private final float[] eixos = new float[4];
    private final float[] botoes = new float[17];
    private float gatilhoE, gatilhoD, chapeuX, chapeuY;
    private final boolean[] teclas = new boolean[17];

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, int codigo, String descricao, String url) {
                if (url != null && url.startsWith(SITE)) v.loadUrl(COPIA); // sem internet: cópia incluída na app
            }
            @Override
            public void onPageFinished(WebView v, String url) { enviar(); }
        });
        setContentView(web);
        ((InputManager) getSystemService(Context.INPUT_SERVICE)).registerInputDeviceListener(this, null);
        web.loadUrl(SITE);
    }

    private void ecraInteiro() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean foco) { super.onWindowFocusChanged(foco); if (foco) ecraInteiro(); }

    @Override
    protected void onPause() { super.onPause(); web.evaluateJavascript("window.Jogo&&Jogo.pausar()", null); web.onPause(); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); enviar(); }

    @Override
    protected void onDestroy() {
        ((InputManager) getSystemService(Context.INPUT_SERVICE)).unregisterInputDeviceListener(this);
        web.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() { web.evaluateJavascript("window.Jogo&&Jogo.estado==='jogo'?(Jogo.pausar(),1):0", new android.webkit.ValueCallback<String>() {
        @Override
        public void onReceiveValue(String r) { if (!"1".equals(r)) moveTaskToBack(true); }
    }); }

    // ---- comando ----
    private static boolean eComando(int fontes) {
        return (fontes & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (fontes & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    private boolean haComando() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual() && eComando(d.getSources())) return true;
        }
        return false;
    }

    private void enviar() {
        if (web == null) return;
        if (!haComando()) { web.evaluateJavascript("window.__pad=null", null); return; }
        StringBuilder js = new StringBuilder("window.__pad={connected:true,axes:[");
        for (int i = 0; i < 4; i++) js.append(i > 0 ? "," : "").append(eixos[i]);
        js.append("],buttons:[");
        for (int i = 0; i < botoes.length; i++) {
            float v = teclas[i] ? 1f : botoes[i];
            js.append(i > 0 ? "," : "").append("{pressed:").append(v > 0.35f).append(",value:").append(v).append('}');
        }
        web.evaluateJavascript(js.append("]}").toString(), null);
    }

    private static int indice(int tecla) {
        switch (tecla) {
            case KeyEvent.KEYCODE_BUTTON_A: return 0;
            case KeyEvent.KEYCODE_BUTTON_B: return 1;
            case KeyEvent.KEYCODE_BUTTON_X: return 2;
            case KeyEvent.KEYCODE_BUTTON_Y: return 3;
            case KeyEvent.KEYCODE_BUTTON_L1: return 4;
            case KeyEvent.KEYCODE_BUTTON_R1: return 5;
            case KeyEvent.KEYCODE_BUTTON_L2: return 6;
            case KeyEvent.KEYCODE_BUTTON_R2: return 7;
            case KeyEvent.KEYCODE_BUTTON_SELECT: return 8;
            case KeyEvent.KEYCODE_BUTTON_START: return 9;
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return 10;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return 11;
            case KeyEvent.KEYCODE_DPAD_UP: return 12;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 13;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 14;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 15;
            default: return -1;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int i = indice(e.getKeyCode());
        if (i >= 0 && (eComando(e.getSource()) || (e.getDevice() != null && eComando(e.getDevice().getSources())))) {
            teclas[i] = e.getAction() == KeyEvent.ACTION_DOWN;
            enviar();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK) return super.dispatchGenericMotionEvent(e);
        eixos[0] = e.getAxisValue(MotionEvent.AXIS_X);
        eixos[1] = e.getAxisValue(MotionEvent.AXIS_Y);
        eixos[2] = e.getAxisValue(MotionEvent.AXIS_Z);
        eixos[3] = e.getAxisValue(MotionEvent.AXIS_RZ);
        gatilhoE = Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_BRAKE));
        gatilhoD = Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER), e.getAxisValue(MotionEvent.AXIS_GAS));
        chapeuX = e.getAxisValue(MotionEvent.AXIS_HAT_X);
        chapeuY = e.getAxisValue(MotionEvent.AXIS_HAT_Y);
        botoes[6] = gatilhoE;
        botoes[7] = gatilhoD;
        botoes[12] = chapeuY < -0.5f ? 1 : 0;
        botoes[13] = chapeuY > 0.5f ? 1 : 0;
        botoes[14] = chapeuX < -0.5f ? 1 : 0;
        botoes[15] = chapeuX > 0.5f ? 1 : 0;
        enviar();
        return true;
    }

    private void reiniciarComando() {
        for (int i = 0; i < 4; i++) eixos[i] = 0;
        for (int i = 0; i < botoes.length; i++) { botoes[i] = 0; teclas[i] = false; }
        enviar();
    }

    @Override public void onInputDeviceAdded(int id) { enviar(); }
    @Override public void onInputDeviceRemoved(int id) { reiniciarComando(); }
    @Override public void onInputDeviceChanged(int id) { enviar(); }
}
