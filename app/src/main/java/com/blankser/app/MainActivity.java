package com.blankser.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String HOME_URL = "https://duckduckgo.com/";
    private static final String PREFS = "blankser";
    private static final String THEME_KEY = "theme";

    private static final String[] THEME_IDS = {
            "chrome", "firefox", "edge", "safari", "arc", "brave", "zen", "midnight"
    };
    private static final String[] THEME_NAMES = {
            "Chrome-like", "Firefox-like", "Edge-like", "Safari-like",
            "Arc-like", "Brave-like", "Zen-like", "Midnight"
    };

    // bg, toolbar, text, dim, field, accent, dark(1/0)
    private static final String[][] PALETTES = {
            {"#08090D", "#0E0F15", "#E9EBF2", "#8B91A5", "#14FFFFFF", "#7AA2FF", "1"},
            {"#120E1F", "#241A3C", "#F7F2FF", "#B3A6CD", "#1FFFFFFF", "#FF7139", "1"},
            {"#F2F8FD", "#F7FBFF", "#10263B", "#5E7690", "#CCFFFFFF", "#0078D4", "0"},
            {"#F5F5F7", "#F9F9FB", "#1D1D1F", "#6E6E73", "#D9FFFFFF", "#007AFF", "0"},
            {"#17112B", "#2A1E4B", "#FFF4FB", "#C6B6E3", "#1FFFFFFF", "#FF4F8B", "1"},
            {"#14161C", "#2B2E39", "#F4F5F7", "#A9ADBA", "#14FFFFFF", "#FB542B", "1"},
            {"#EFE9DB", "#FFFDF6", "#293024", "#737B68", "#D9FFFDF6", "#6B7A5A", "0"},
            {"#080B16", "#141B30", "#EAF1FF", "#93A2C4", "#1F78AAFF", "#00FFD5", "1"}
    };

    private Window window;
    private SharedPreferences prefs;
    private String currentTheme = "chrome";

    private LinearLayout root;
    private LinearLayout toolbar;
    private HorizontalScrollView themePanel;
    private LinearLayout themeRow;
    private ProgressBar progress;
    private EditText address;
    private TextView backButton;
    private TextView forwardButton;
    private TextView reloadButton;
    private TextView goButton;
    private TextView themeButton;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        window = getWindow();
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        currentTheme = prefs.getString(THEME_KEY, "chrome");

        setContentView(R.layout.activity_main);
        bindViews();
        setupWebView();
        setupActions();
        applyTheme();

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(HOME_URL);
        }
    }

    private void bindViews() {
        root = findViewById(R.id.root);
        toolbar = findViewById(R.id.toolbar);
        themePanel = findViewById(R.id.theme_panel);
        themeRow = findViewById(R.id.theme_row);
        progress = findViewById(R.id.progress);
        address = findViewById(R.id.address);
        backButton = findViewById(R.id.back);
        forwardButton = findViewById(R.id.forward);
        reloadButton = findViewById(R.id.reload);
        goButton = findViewById(R.id.go);
        themeButton = findViewById(R.id.theme);
        webView = findViewById(R.id.webview);
    }

    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        // Present as Chrome, not the WebView marker some sites treat as a bot.
        String ua = settings.getUserAgentString();
        settings.setUserAgentString(ua.replace("; wv", "").replace("Version/4.0 ", ""));

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setBackgroundColor(Color.parseColor(PALETTES[themeIndex(currentTheme)][0]));
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                updateAddress(url);
                progress.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progress.setVisibility(View.GONE);
                updateAddress(url);
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                updateAddress(url);
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleExternalUrl(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleExternalUrl(request.getUrl().toString());
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress < 100 ? View.VISIBLE : View.GONE);
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {
                }
            }
        });
    }

    private void setupActions() {
        backButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (webView.canGoBack()) webView.goBack();
            }
        });

        forwardButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (webView.canGoForward()) webView.goForward();
            }
        });

        reloadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                webView.reload();
            }
        });

        goButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigate();
            }
        });

        themeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean show = themePanel.getVisibility() != View.VISIBLE;
                themePanel.setVisibility(show ? View.VISIBLE : View.GONE);
                if (show) hideKeyboard();
            }
        });

        address.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_GO
                        || actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    navigate();
                    return true;
                }
                return false;
            }
        });
    }

    private void navigate() {
        String raw = address.getText().toString().trim();
        if (raw.isEmpty()) return;

        String target;
        if (raw.matches("^[a-zA-Z][a-zA-Z0-9+.-]*://.*") || raw.startsWith("about:")) {
            target = raw;
        } else if (raw.startsWith("localhost") || (raw.contains(".") && !raw.contains(" "))) {
            target = "https://" + raw;
        } else {
            target = "https://duckduckgo.com/?q=" + Uri.encode(raw);
        }

        webView.loadUrl(target);
        address.clearFocus();
        hideKeyboard();
    }

    private boolean handleExternalUrl(String url) {
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if (scheme == null || "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
        }
        return true;
    }

    private void updateAddress(String url) {
        if (url == null || url.isEmpty() || address.hasFocus()) return;
        address.setText(url);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(address.getWindowToken(), 0);
        }
    }

    private void setTheme(String id) {
        currentTheme = id;
        prefs.edit().putString(THEME_KEY, id).apply();
        applyTheme();
    }

    private void applyTheme() {
        int index = themeIndex(currentTheme);
        String[] palette = PALETTES[index];
        boolean isDark = "1".equals(palette[6]);

        int bg = Color.parseColor(palette[0]);
        int chrome = Color.parseColor(palette[1]);
        int text = Color.parseColor(palette[2]);
        int dim = Color.parseColor(palette[3]);
        int field = Color.parseColor(palette[4]);
        int accent = Color.parseColor(palette[5]);
        int border = isDark ? 0x1FFFFFFF : 0x1A000000;

        root.setBackgroundColor(bg);
        toolbar.setBackgroundColor(chrome);
        themePanel.setBackgroundColor(chrome);
        themeRow.setBackgroundColor(chrome);

        address.setTextColor(text);
        address.setHintTextColor(dim);
        address.setBackground(addressBackground(field, border));

        backButton.setTextColor(dim);
        forwardButton.setTextColor(dim);
        reloadButton.setTextColor(dim);
        goButton.setTextColor(accent);
        themeButton.setTextColor(text);

        progress.setProgressTintList(ColorStateList.valueOf(accent));

        webView.setBackgroundColor(bg);

        window.setStatusBarColor(chrome);
        window.setNavigationBarColor(bg);
        setLightSystemBars(!isDark);

        buildThemeChips();
    }

    private void setLightSystemBars(boolean darkIcons) {
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (darkIcons) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }

    private void buildThemeChips() {
        themeRow.removeAllViews();
        for (int i = 0; i < THEME_IDS.length; i++) {
            final String id = THEME_IDS[i];
            String[] p = PALETTES[i];
            boolean active = id.equals(currentTheme);

            GradientDrawable chip = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor(p[0]), Color.parseColor(p[5])}
            );
            chip.setCornerRadius(dp(8));
            chip.setStroke(dp(2), active ? Color.parseColor(p[2]) : Color.TRANSPARENT);

            View view = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(36), dp(36));
            lp.setMargins(dp(4), 0, dp(4), 0);
            view.setLayoutParams(lp);
            view.setBackground(chip);
            view.setContentDescription(THEME_NAMES[i]);
            view.setClickable(true);
            view.setFocusable(true);
            view.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTheme(id);
                    themePanel.setVisibility(View.GONE);
                }
            });
            themeRow.addView(view);
        }
    }

    private GradientDrawable addressBackground(int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(19));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int themeIndex(String id) {
        for (int i = 0; i < THEME_IDS.length; i++) {
            if (THEME_IDS[i].equals(id)) return i;
        }
        return 0;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (themePanel.getVisibility() == View.VISIBLE) {
            themePanel.setVisibility(View.GONE);
            return;
        }
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.loadUrl("about:blank");
            webView.destroy();
        }
        super.onDestroy();
    }
}
