package com.tilevalley.game;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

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

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.OnUserEarnedRewardListener;
import com.google.android.gms.ads.initialization.InitializationStatus;
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    /* =========================================================================
       MONETIZATION CONFIG — replace these before publishing (see README.md)
       These are Google's official TEST ids: they show test ads, not real ones.
       The AdMob App ID is in AndroidManifest.xml (com.google.android.gms.ads.APPLICATION_ID).
       ========================================================================= */
    private static final String REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917";      // test id
    private static final String INTERSTITIAL_AD_UNIT = "ca-app-pub-3940256099942544/1033173712";  // test id

    /* In-app product ids — create these in the same order/prices in Google Play Console
       (Monetize > Products > In-app products): remove_ads (non-consumable),
       coins_500, coins_2000, coins_6000 (consumable). */
    private static final String[] PRODUCT_IDS = { "remove_ads", "coins_500", "coins_2000", "coins_6000" };

    private WebView webView;
    private static final String GAME_URL = "file:///android_asset/index.html";

    /* --- ads --- */
    private RewardedAd rewardedAd;
    private InterstitialAd interstitialAd;
    private boolean rewardEarned = false;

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

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(GAME_URL);
        }

        initAds();
        initBilling();
    }

    /* ============================ ADS ============================ */

    private void initAds() {
        MobileAds.initialize(this, new OnInitializationCompleteListener() {
            @Override
            public void onInitializationComplete(InitializationStatus initializationStatus) {
                loadRewardedAd();
                loadInterstitialAd();
            }
        });
    }

    private void loadRewardedAd() {
        RewardedAd.load(this, REWARDED_AD_UNIT, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(RewardedAd ad) {
                rewardedAd = ad;
            }

            @Override
            public void onAdFailedToLoad(LoadAdError adError) {
                rewardedAd = null;
            }
        });
    }

    private void loadInterstitialAd() {
        InterstitialAd.load(this, INTERSTITIAL_AD_UNIT, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(InterstitialAd ad) {
                interstitialAd = ad;
            }

            @Override
            public void onAdFailedToLoad(LoadAdError adError) {
                interstitialAd = null;
            }
        });
    }

    private void showRewardedAd() {
        final RewardedAd ad = rewardedAd;
        if (ad == null) {
            notifyAd("reward", false);
            loadRewardedAd();
            return;
        }
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                boolean earned = rewardEarned;
                rewardedAd = null;
                notifyAd("reward", earned);
                loadRewardedAd();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError adError) {
                rewardedAd = null;
                notifyAd("reward", false);
                loadRewardedAd();
            }
        });
        rewardEarned = false;
        ad.show(MainActivity.this, new OnUserEarnedRewardListener() {
            @Override
            public void onUserEarnedReward(RewardItem rewardItem) {
                rewardEarned = true;
            }
        });
    }

    private void showInterstitialAd() {
        final InterstitialAd ad = interstitialAd;
        if (ad == null) {
            notifyAd("interstitial", true);
            loadInterstitialAd();
            return;
        }
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                interstitialAd = null;
                notifyAd("interstitial", true);
                loadInterstitialAd();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError adError) {
                interstitialAd = null;
                notifyAd("interstitial", true);
                loadInterstitialAd();
            }
        });
        ad.show(MainActivity.this);
    }

    private void notifyAd(final String type, final boolean ok) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    webView.evaluateJavascript("window.__adResult && window.__adResult('" + type + "'," + (ok ? "true" : "false") + ");", null);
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
                if (!p.isAcknowledged()) {
                    billingClient.consumeAsync(
                            ConsumeParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(),
                            new com.android.billingclient.api.ConsumeResponseListener() {
                                @Override
                                public void onConsumeResponse(BillingResult billingResult, String purchaseToken) {
                                }
                            });
                }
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
