package com.tilevalley.meisam;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.Menu;
import android.view.MenuItem;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.app.AlertDialog;
import android.content.DialogInterface;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import com.appodeal.ads.Appodeal;
import com.appodeal.ads.initializing.ApdInitializationCallback;
import com.appodeal.ads.initializing.ApdInitializationError;
import com.appodeal.ads.InterstitialCallbacks;
import com.appodeal.ads.RewardedVideoCallbacks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    // Appodeal application key. Its dashboard app must use bundle ID com.tilevalley.meisam.
    private static final String APPODEAL_APP_KEY = "34186eeba03dde67e8e9d6256725937bf7a2debcd7fc8609";

    /* Appodeal test ads: 100% fill so the rewarded/interstitial flow can be verified.
       Set to false for the production release. */
    private static final boolean TEST_ADS_ENABLED = true;

    /* In-app product ids — create these in the same order/prices in Google Play Console
       (Monetize > Products > In-app products): remove_ads (non-consumable),
       coins_500, coins_2000, coins_6000 (consumable). */
    private static final String[] PRODUCT_IDS = { "remove_ads", "coins_500", "coins_2000", "coins_6000" };

    private WebView webView;
    private static final String GAME_URL = "file:///android_asset/index.html";

    /* --- ads --- */
    private boolean rewardEarned = false;
    private boolean rewardedRequestPending = false;
    private boolean interstitialRequestPending = false;
    /* Retry the rewarded load a few times: the first load after install often
       fails while networks activate, and autocache alone may give up. */
    private final Handler retryHandler = new Handler(Looper.getMainLooper());
    private int rewardedRetryCount = 0;
    private boolean adsMenuAdded = false;

    /* --- billing --- */
    private BillingClient billingClient;
    private final Map<String, ProductDetails> productDetails = new HashMap<>();
    private String pendingProductId = null;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.setBackgroundColor(0xFF03231B);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setLongClickable(false);
        webView.setHapticFeedbackEnabled(false);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return true;
            }
        });

        webView.addJavascriptInterface(new AdBridge(), "AndroidAds");

        setContentView(webView);
        hideSystemBars();

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(GAME_URL);
        }

        initAds();
        initBilling();

        // Make sure the overflow menu (Appodeal Test) is created.
        invalidateOptionsMenu();
    }

    /* Immersive fullscreen on Android 11+ (required from targetSdk 35 / Android 15). */
    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getDecorView().getWindowInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    /* ============================ APPODEAL ADS ============================ */

    private void initAds() {
        final int adTypes = Appodeal.INTERSTITIAL | Appodeal.REWARDED_VIDEO;

        if (TEST_ADS_ENABLED) {
            Appodeal.setTesting(true);
            Appodeal.setLogLevel(com.appodeal.ads.utils.Log.LogLevel.verbose);
        }

        Appodeal.setRewardedVideoCallbacks(new RewardedVideoCallbacks() {
            @Override public void onRewardedVideoLoaded(boolean isPrecache) {
                rewardedRetryCount = 0;
                debugToast("Ad debug: rewarded loaded (precache=" + isPrecache + ")");
            }
            @Override public void onRewardedVideoFailedToLoad() {
                debugToast("Ad debug: rewarded failed to load");
                // Retry with manual cache a few times before giving up, so a
                // slow first fill (network activation) does not look like
                // "never loads". Does not notify JS while retries remain.
                if (rewardedRetryCount < 5) {
                    rewardedRetryCount++;
                    final int attempt = rewardedRetryCount;
                    retryHandler.postDelayed(new Runnable() {
                        @Override public void run() {
                            try {
                                Appodeal.cache(MainActivity.this, Appodeal.REWARDED_VIDEO);
                            } catch (Exception e) {
                                Log.w("TVAds", "rewarded retry cache failed", e);
                            }
                            Log.d("TVAds", "rewarded retry attempt " + attempt);
                        }
                    }, 3000);
                    return;
                }
                if (rewardedRequestPending) {
                    rewardedRequestPending = false;
                    notifyAd("reward", false);
                }
            }
            @Override public void onRewardedVideoShown() { }
            @Override public void onRewardedVideoShowFailed() {
                debugToast("Ad debug: rewarded show failed");
                rewardedRequestPending = false;
                notifyAd("reward", false);
            }
            @Override public void onRewardedVideoClicked() { }
            @Override public void onRewardedVideoFinished(double amount, String currency) {
                rewardEarned = true;
            }
            @Override public void onRewardedVideoClosed(boolean finished) {
                if (rewardedRequestPending) {
                    rewardedRequestPending = false;
                    notifyAd("reward", finished && rewardEarned);
                }
                rewardEarned = false;
            }
            @Override public void onRewardedVideoExpired() { }
        });

        Appodeal.setInterstitialCallbacks(new InterstitialCallbacks() {
            @Override public void onInterstitialLoaded(boolean isPrecache) { }
            @Override public void onInterstitialFailedToLoad() { }
            @Override public void onInterstitialShown() { }
            @Override public void onInterstitialShowFailed() {
                if (interstitialRequestPending) {
                    interstitialRequestPending = false;
                    notifyAd("interstitial", true);
                }
            }
            @Override public void onInterstitialClicked() { }
            @Override public void onInterstitialClosed() {
                if (interstitialRequestPending) {
                    interstitialRequestPending = false;
                    notifyAd("interstitial", true);
                }
            }
            @Override public void onInterstitialExpired() { }
        });

        Appodeal.initialize(this, APPODEAL_APP_KEY, adTypes, new ApdInitializationCallback() {
            @Override
            public void onInitializationFinished(List<ApdInitializationError> errors) {
                StringBuilder sb = new StringBuilder();
                if (errors == null || errors.isEmpty()) {
                    sb.append("OK");
                } else {
                    sb.append(errors.size()).append(" errors:");
                    for (ApdInitializationError e : errors) {
                        sb.append("\n\n- ").append(e.getClass().getSimpleName());
                        // Full cause chain: this is where the real reason lives
                        // (network error, HTTP code, timeout, GMS missing, ...).
                        Throwable cause = e.getCause();
                        int depth = 0;
                        while (cause != null && depth < 6) {
                            sb.append("\n  cause: ").append(cause.getClass().getSimpleName());
                            String msg = cause.getMessage();
                            if (msg != null && !msg.isEmpty()) {
                                sb.append(": ").append(msg);
                            }
                            cause = cause.getCause();
                            depth++;
                        }
                        String desc = null;
                        try {
                            java.lang.reflect.Method m = e.getClass().getMethod("getDescription");
                            Object v = m.invoke(e);
                            if (v != null) desc = v.toString();
                        } catch (Exception ignored) { }
                        if (desc != null && !desc.isEmpty()) {
                            sb.append("\n  desc: ").append(desc);
                        }
                    }
                }
                String detail = sb.toString();
                boolean initRv;
                boolean loadedRv;
                try {
                    initRv = Appodeal.isInitialized(Appodeal.REWARDED_VIDEO);
                    loadedRv = Appodeal.isLoaded(Appodeal.REWARDED_VIDEO);
                } catch (Exception e) {
                    initRv = false;
                    loadedRv = false;
                }
                final String fullText = "init " + detail
                        + "\n\nrewarded initialized=" + initRv + " loaded=" + loadedRv
                        + "\nendpoint=" + safeEndpoint();
                Log.e("TVAds", "FULL INIT RESULT:\n" + fullText);
                debugToast("Ad debug: init done (see dialog)");
                showDebugDialog(fullText);
                // Manual cache kick: harmless if autocache already loading,
                // guarantees a load attempt even if the first one was missed.
                try {
                    Appodeal.cache(MainActivity.this, Appodeal.REWARDED_VIDEO);
                } catch (Exception ignored) { }
            }
        });
    }

    private String safeEndpoint() {
        try { return Appodeal.getEndpoint(); } catch (Exception e) { return "?"; }
    }

    /* TEMPORARY diagnostics: big scrollable dialog so the full SDK error
       (including nested causes) is readable on the phone screen. */
    private void showDebugDialog(final String text) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
                    tv.setText(text);
                    tv.setTextSize(13);
                    tv.setPadding(48, 32, 48, 32);
                    android.widget.ScrollView scroll = new android.widget.ScrollView(MainActivity.this);
                    scroll.addView(tv);
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Ad debug")
                            .setView(scroll)
                            .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { d.dismiss(); }
                            })
                            .setNeutralButton("Test Activity", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    try {
                                        Appodeal.startTestActivity(MainActivity.this);
                                    } catch (Exception e) {
                                        debugToast("Ad debug: test activity failed: " + e);
                                    }
                                }
                            })
                            .show();
                } catch (Exception ignored) { }
            }
        });
    }

    /* TEMPORARY diagnostics: shows Appodeal init / load results on screen. */
    private void debugToast(final String msg) {
        Log.d("TVAds", msg);
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try { Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show(); } catch (Exception ignored) { }
            }
        });
    }

    /* Overflow-menu entry (⋮) that opens Appodeal's built-in Test Activity,
       which shows each integrated network's test ad and integration status.
       Diagnostics only — remove before the production release if unwanted. */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (TEST_ADS_ENABLED) {
            menu.add(0, 1, 0, "Appodeal Test");
            adsMenuAdded = true;
        }
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            try {
                Appodeal.startTestActivity(this);
            } catch (Exception e) {
                debugToast("Ad debug: test activity failed: " + e);
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showRewardedAd() {
        if (!Appodeal.isLoaded(Appodeal.REWARDED_VIDEO)) {
            debugToast("Ad debug: rewarded not loaded yet");
            notifyAd("reward", false);
            return;
        }
        rewardEarned = false;
        rewardedRequestPending = true;
        boolean shown = Appodeal.show(this, Appodeal.REWARDED_VIDEO);
        if (!shown && rewardedRequestPending) {
            rewardedRequestPending = false;
            notifyAd("reward", false);
        }
    }

    private void showInterstitialAd() {
        if (!Appodeal.isLoaded(Appodeal.INTERSTITIAL)) {
            // Never block the game flow when no interstitial is available.
            notifyAd("interstitial", true);
            return;
        }
        interstitialRequestPending = true;
        boolean shown = Appodeal.show(this, Appodeal.INTERSTITIAL);
        if (!shown && interstitialRequestPending) {
            interstitialRequestPending = false;
            notifyAd("interstitial", true);
        }
    }

    private void notifyAd(final String type, final boolean ok) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    webView.evaluateJavascript(
                            "window.__adResult && window.__adResult('" + type + "'," + (ok ? "true" : "false") + ");",
                            null
                    );
                }
            }
        });
    }

    /* ============================ BILLING ============================ */

    private void initBilling() {
        billingClient = BillingClient.newBuilder(this)
                .setListener(new PurchasesUpdatedListener() {
                    @Override
                    public void onPurchasesUpdated(BillingResult billingResult, List<Purchase> purchases) {
                        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                            handlePurchases(purchases);
                        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) {
                            notifyPurchase(pendingProductId, false);
                        } else if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                            notifyPurchase(pendingProductId, false);
                        }
                    }
                })
                .enablePendingPurchases()
                .build();

        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    queryProducts();
                    queryOwnedPurchases();
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                // The next buy() call will retry the connection.
            }
        });
    }

    private void queryProducts() {
        List<QueryProductDetailsParams.Product> products = new ArrayList<>();
        for (String id : PRODUCT_IDS) {
            products.add(QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build());
        }
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(products)
                .build();
        billingClient.queryProductDetailsAsync(params, new com.android.billingclient.api.ProductDetailsResponseListener() {
            @Override
            public void onProductDetailsResponse(BillingResult billingResult, List<ProductDetails> details) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && details != null) {
                    for (ProductDetails d : details) {
                        productDetails.put(d.getProductId(), d);
                    }
                }
            }
        });
    }

    private void queryOwnedPurchases() {
        billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                new com.android.billingclient.api.PurchasesResponseListener() {
                    @Override
                    public void onQueryPurchasesResponse(BillingResult billingResult, List<Purchase> purchases) {
                        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                            for (Purchase p : purchases) {
                                if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED && p.getProducts().contains("remove_ads")) {
                                    notifyPurchase("remove_ads", true);
                                }
                            }
                        }
                    }
                });
    }

    private void handlePurchases(List<Purchase> purchases) {
        for (Purchase p : purchases) {
            if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) {
                continue;
            }
            List<String> ids = p.getProducts();
            String productId = ids.isEmpty() ? null : ids.get(0);
            if (productId == null) {
                continue;
            }
            if ("remove_ads".equals(productId)) {
                if (!p.isAcknowledged()) {
                    billingClient.acknowledgePurchase(
                            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(),
                            new com.android.billingclient.api.AcknowledgePurchaseResponseListener() {
                                @Override
                                public void onAcknowledgePurchaseResponse(BillingResult billingResult) {
                                }
                            });
                }
                notifyPurchase(productId, true);
            } else {
                // Consumable coin packs: grant, then consume so the pack can be bought again.
                notifyPurchase(productId, true);
                billingClient.consumeAsync(
                        ConsumeParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(),
                        new com.android.billingclient.api.ConsumeResponseListener() {
                            @Override
                            public void onConsumeResponse(BillingResult billingResult, String purchaseToken) {
                            }
                        });
            }
        }
        pendingProductId = null;
    }

    private void launchPurchase(final String productId) {
        if (billingClient == null || !billingClient.isReady()) {
            initBilling();
            notifyPurchase(productId, false);
            return;
        }
        ProductDetails pd = productDetails.get(productId);
        if (pd == null) {
            queryProducts();
            notifyPurchase(productId, false);
            return;
        }
        BillingFlowParams flow = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(pd)
                                .build()))
                .build();
        billingClient.launchBillingFlow(MainActivity.this, flow);
    }

    private void notifyPurchase(final String productId, final boolean ok) {
        if (productId == null) {
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    webView.evaluateJavascript("window.__purchaseResult && window.__purchaseResult('" + productId + "'," + (ok ? "true" : "false") + ");", null);
                }
            }
        });
    }

    /* ============================ JS BRIDGE ============================ */

    private class AdBridge {

        @JavascriptInterface
        public void showRewarded() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showRewardedAd();
                }
            });
        }

        @JavascriptInterface
        public void showInterstitial() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showInterstitialAd();
                }
            });
        }

        @JavascriptInterface
        public void buy(final String productId) {
            pendingProductId = productId;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    launchPurchase(productId);
                }
            });
        }
    }

    /* ============================ LIFECYCLE ============================ */

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.resumeTimers();
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        if (billingClient != null) {
            billingClient.endConnection();
            billingClient = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
