package tv.cnoto.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.Uri;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String HOME = "https://cno.to/";
    private static final String PREFS = "cno_tv_settings";
    private static final String PREF_ADBLOCK = "ad_block_enabled";

    private WebView webView;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private FrameLayout root;
    private SharedPreferences prefs;

    // Conservative domain list: blocks common third-party ad and tracking hosts.
    // It deliberately does not block first-party cno.to requests or video/CDN hosts.
    private static final Set<String> BLOCKED_HOSTS = new HashSet<>(Arrays.asList(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "adservice.google.co.uk", "adnxs.com",
        " taboola.com", "taboola.com", "outbrain.com", "popads.net",
        "popcash.net", "propellerads.com", "exoclick.com", "trafficjunky.net",
        "juicyads.com", " adsterra.com", "adsterra.com", "onclickalgo.com",
        "clickadu.com", "hilltopads.com", " monetag.com", "monetag.com",
        "pushground.com", "adcash.com", "bidvertiser.com", "zedo.com",
        "revcontent.com", " mgid.com", "mgid.com"
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        enterImmersiveMode();

        root = new FrameLayout(this);
        webView = new WebView(this);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus(View.FOCUS_DOWN);
        webView.setBackgroundColor(Color.BLACK);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (android.os.Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                root.addView(customView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                webView.setVisibility(View.GONE);
                enterImmersiveMode();
            }

            @Override
            public void onHideCustomView() {
                hideCustomVideoView();
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, android.os.Message resultMsg) {
                // Prevent ad pop-ups from opening additional WebViews/windows.
                return false;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (prefs.getBoolean(PREF_ADBLOCK, true) && isAdOrTracker(request.getUrl())) {
                    return new WebResourceResponse("text/plain", "UTF-8", null);
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                Uri uri = request.getUrl();
                String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
                if (host.equals("cno.to") || host.endsWith(".cno.to")) return false;
                // Do not launch external browsers/apps from unexpected ad redirects.
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                installDpadVideoControls();
            }
        });

        root.addView(webView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        webView.loadUrl(HOME);
    }

    private boolean isAdOrTracker(Uri uri) {
        String host = uri.getHost();
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        for (String blocked : BLOCKED_HOSTS) {
            if (host.equals(blocked) || host.endsWith("." + blocked)) return true;
        }
        return false;
    }

    private void installDpadVideoControls() {
        if (webView == null) return;
        String js =
            "(function() {" +
            " if (window.__cnoTvKeysInstalled) return; window.__cnoTvKeysInstalled = true;" +
            " function getVideo() {" +
            "  var vs=[].slice.call(document.querySelectorAll('video'));" +
            "  vs=vs.filter(function(v){var r=v.getBoundingClientRect();return r.width>80&&r.height>45&&r.bottom>0&&r.right>0&&r.top<innerHeight&&r.left<innerWidth;});" +
            "  vs.sort(function(a,b){return (b.paused?0:1)-(a.paused?0:1);}); return vs[0]||null;" +
            " }" +
            " document.addEventListener('keydown',function(e){" +
            "  var v=getVideo(); if(!v) return;" +
            "  var fs=!!(document.fullscreenElement||document.webkitFullscreenElement);" +
            "  var active=document.activeElement;" +
            "  var editing=active&&(active.tagName==='INPUT'||active.tagName==='TEXTAREA'||active.isContentEditable);" +
            "  if(editing) return;" +
            "  var r=v.getBoundingClientRect(); var inPlayer=fs||active===v||(r.width>160&&r.height>90&&r.top<innerHeight&&r.bottom>0);" +
            "  if(!inPlayer) return;" +
            "  var handled=true;" +
            "  switch(e.key){" +
            "   case 'Enter': case ' ': if(v.paused) v.play().catch(function(){}); else v.pause(); break;" +
            "   case 'ArrowLeft': v.currentTime=Math.max(0,v.currentTime-10); break;" +
            "   case 'ArrowRight': v.currentTime=Math.min(v.duration||1e12,v.currentTime+10); break;" +
            "   case 'ArrowUp': v.volume=Math.min(1,v.volume+0.1); break;" +
            "   case 'ArrowDown': v.volume=Math.max(0,v.volume-0.1); break;" +
            "   default: handled=false;" +
            "  }" +
            "  if(handled){e.preventDefault();e.stopPropagation();}" +
            " },true);" +
            "})();";
        webView.evaluateJavascript(js, null);
    }

    private void controlVideo(String action) {
        if (webView == null) return;
        String js = "(function(){var a=[].slice.call(document.querySelectorAll('video'));"
            + "a=a.filter(function(v){var r=v.getBoundingClientRect();return r.width>80&&r.height>45;});"
            + "a.sort(function(x,y){return (y.paused?0:1)-(x.paused?0:1);});var v=a[0];if(!v)return;"
            + "if('" + action + "'==='toggle'){if(v.paused)v.play().catch(function(){});else v.pause();}"
            + "else if('" + action + "'==='back')v.currentTime=Math.max(0,v.currentTime-10);"
            + "else if('" + action + "'==='forward')v.currentTime=Math.min(v.duration||1e12,v.currentTime+10);"
            + "else if('" + action + "'==='volup')v.volume=Math.min(1,v.volume+0.1);"
            + "else if('" + action + "'==='voldown')v.volume=Math.max(0,v.volume-0.1);})();";
        webView.evaluateJavascript(js, null);
    }

    private void showTvOptions() {
        String[] options = {
            prefs.getBoolean(PREF_ADBLOCK, true) ? "Turn ad blocking OFF" : "Turn ad blocking ON",
            "D-pad help"
        };
        new AlertDialog.Builder(this)
            .setTitle("Cno.to TV settings")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    boolean enabled = !prefs.getBoolean(PREF_ADBLOCK, true);
                    prefs.edit().putBoolean(PREF_ADBLOCK, enabled).apply();
                    new AlertDialog.Builder(this)
                        .setMessage("Ad blocking is now " + (enabled ? "ON" : "OFF")
                            + ". Reload the page for the change to fully apply.")
                        .setPositiveButton("Reload", (d, w) -> webView.reload())
                        .setNegativeButton("OK", null).show();
                } else {
                    new AlertDialog.Builder(this)
                        .setTitle("Video remote controls")
                        .setMessage("While a video is visible or full-screen:\n\n"
                            + "Select / OK: Play or pause\n"
                            + "Left / Right: Rewind or forward 10 seconds\n"
                            + "Up / Down: Volume up or down\n"
                            + "Back: Exit full-screen video")
                        .setPositiveButton("Got it", null).show();
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void hideCustomVideoView() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        webView.setVisibility(View.VISIBLE);
        if (customViewCallback != null) customViewCallback.onCustomViewHidden();
        customViewCallback = null;
        enterImmersiveMode();
    }

    private void enterImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enterImmersiveMode();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_MENU || key == KeyEvent.KEYCODE_INFO) {
                showTvOptions();
                return true;
            }
            if (customView != null) {
                switch (key) {
                    case KeyEvent.KEYCODE_DPAD_CENTER:
                    case KeyEvent.KEYCODE_ENTER:
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                        controlVideo("toggle"); return true;
                    case KeyEvent.KEYCODE_DPAD_LEFT:
                    case KeyEvent.KEYCODE_MEDIA_REWIND:
                        controlVideo("back"); return true;
                    case KeyEvent.KEYCODE_DPAD_RIGHT:
                    case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                        controlVideo("forward"); return true;
                    case KeyEvent.KEYCODE_DPAD_UP:
                        controlVideo("volup"); return true;
                    case KeyEvent.KEYCODE_DPAD_DOWN:
                        controlVideo("voldown"); return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustomVideoView();
        } else if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
