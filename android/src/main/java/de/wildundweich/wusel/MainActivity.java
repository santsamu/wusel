package de.wildundweich.wusel;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.io.ByteArrayInputStream;

public class MainActivity extends Activity {
    private static final String SERVER = "server";
    private FrameLayout viewer;
    private View setup;
    private EditText address;
    private Button connect;
    private TextView help;
    private WebView web;
    private ServerAddress server;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        viewer = findViewById(R.id.viewer);
        setup = findViewById(R.id.setup);
        address = findViewById(R.id.address);
        connect = findViewById(R.id.connect);
        help = findViewById(R.id.help);
        String saved = getPreferences(MODE_PRIVATE).getString(SERVER, null);
        address.setText(saved == null ? ServerAddress.DEFAULT : saved);
        connect.setOnClickListener(v -> connect());
        address.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_GO) return false;
            connect();
            return true;
        });
        if (saved != null) {
            server = ServerAddress.parse(saved);
            if (state == null || !state.getBoolean("editing")) openViewer(server);
        }
    }

    private void connect() {
        if (!connect.isEnabled()) return;
        ServerAddress next;
        try {
            next = ServerAddress.parse(address.getText().toString());
        } catch (IllegalArgumentException e) {
            address.setError(getString(R.string.invalid_address));
            address.requestFocus();
            return;
        }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(address.getWindowToken(), 0);
        if (web != null && next.uri.equals(server.uri)) {
            showViewer();
            return;
        }
        boolean switching = server != null && !next.uri.equals(server.uri);
        if (web != null && switching) web.clearCache(true);
        disposeViewer();
        if (switching) {
            // Cookies can be shared across ports. Finish clearing the old session first.
            connect.setEnabled(false);
            address.setEnabled(false);
            WebStorage.getInstance().deleteAllData();
            CookieManager.getInstance().removeAllCookies(removed -> {
                if (isFinishing() || isDestroyed()) return;
                connect.setEnabled(true);
                address.setEnabled(true);
                saveAndOpen(next);
            });
        } else {
            saveAndOpen(next);
        }
    }

    private void saveAndOpen(ServerAddress next) {
        getPreferences(MODE_PRIVATE).edit().putString(SERVER, next.uri.toString()).apply();
        server = next;
        address.setText(next.uri.toString());
        openViewer(next);
    }

    private void openViewer(ServerAddress origin) {
        web = new WebView(this);
        viewer.addView(web);
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !origin.allows(request.getUrl().toString());
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (origin.allows(request.getUrl().toString())) return null;
                return new WebResourceResponse("text/plain", "UTF-8",
                        new ByteArrayInputStream(new byte[0]));
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    failed(view, error.getErrorCode() == ERROR_FAILED_SSL_HANDSHAKE
                            ? R.string.tls_error : R.string.connection_error);
                }
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (request.isForMainFrame()) failed(view, R.string.connection_error);
            }
        });
        showViewer();
        web.loadUrl(origin.uri.toASCIIString());
    }

    private void failed(WebView failed, int message) {
        failed.post(() -> {
            if (web != failed || isFinishing() || isDestroyed()) return;
            disposeViewer();
            showSetup(message);
        });
    }

    private void showSetup(int message) {
        viewer.setVisibility(View.GONE);
        setup.setVisibility(View.VISIBLE);
        help.setText(message);
    }

    private void showViewer() {
        setup.setVisibility(View.GONE);
        viewer.setVisibility(View.VISIBLE);
        web.requestFocus();
    }

    @Override
    public void onBackPressed() {
        if (setup.getVisibility() == View.VISIBLE) {
            finish();
        } else if (web.canGoBack()) {
            web.goBack();
        } else {
            showSetup(R.string.address_help);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("editing", setup.getVisibility() == View.VISIBLE);
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.onPause();
            CookieManager.getInstance().flush();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    private void disposeViewer() {
        if (web == null) return;
        web.stopLoading();
        viewer.removeView(web);
        web.destroy();
        web = null;
    }

    @Override
    protected void onDestroy() {
        disposeViewer();
        super.onDestroy();
    }
}
