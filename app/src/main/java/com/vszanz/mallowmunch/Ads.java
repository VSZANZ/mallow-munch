package com.vszanz.mallowmunch;

import android.app.Activity;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;


import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Google AdMob for Mallow Munch.
 * The game page calls MallowAdsNative.show("rewarded" | "interstitial", id) and gets
 * window.__mallowAdDone(id, true/false) back when the ad closes.
 * Consent (UK/EU and other regions) is asked first with Google's User Messaging Platform.
 */
class Ads {
    private final Activity act;
    private final WebView web;
    private final ConsentInformation consent;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private RewardedAd rewarded;
    private InterstitialAd interstitial;

    Ads(Activity act, WebView web) {
        this.act = act;
        this.web = web;
        this.consent = UserMessagingPlatform.getConsentInformation(act);
    }

    /** Ask for consent where required, then start the ads SDK. */
    void start() {
        ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
        consent.requestConsentInfoUpdate(act, params,
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(act, formError -> {
                    if (consent.canRequestAds()) initSdk();
                }),
                requestError -> { if (consent.canRequestAds()) initSdk(); });
        if (consent.canRequestAds()) initSdk();
    }

    private void initSdk() {
        if (started.getAndSet(true)) return;
        new Thread(() -> MobileAds.initialize(act, status -> act.runOnUiThread(() -> {
            loadRewarded();
            loadInterstitial();
        }))).start();
    }

    private void loadRewarded() {
        RewardedAd.load(act, act.getString(R.string.admob_rewarded_id), new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override public void onAdLoaded(RewardedAd ad) { rewarded = ad; }
                    @Override public void onAdFailedToLoad(LoadAdError e) { rewarded = null; }
                });
    }

    private void loadInterstitial() {
        InterstitialAd.load(act, act.getString(R.string.admob_interstitial_id), new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override public void onAdLoaded(InterstitialAd ad) { interstitial = ad; }
                    @Override public void onAdFailedToLoad(LoadAdError e) { interstitial = null; }
                });
    }

    private void done(int id, boolean ok) {
        act.runOnUiThread(() -> web.evaluateJavascript(
                "window.__mallowAdDone && window.__mallowAdDone(" + id + "," + ok + ")", null));
    }

    @JavascriptInterface
    public void show(String kind, int id) {
        act.runOnUiThread(() -> {
            if ("rewarded".equals(kind)) showRewarded(id);
            else showInterstitial(id);
        });
    }

    private void showRewarded(int id) {
        RewardedAd ad = rewarded;
        if (ad == null) {             // no ad ready (offline, no fill): let the player continue
            done(id, true);
            if (started.get()) loadRewarded();
            return;
        }
        rewarded = null;
        final boolean[] earned = {false};
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { loadRewarded(); done(id, earned[0]); }
            @Override public void onAdFailedToShowFullScreenContent(AdError e) { loadRewarded(); done(id, true); }
        });
        ad.show(act, reward -> earned[0] = true);
    }

    private void showInterstitial(int id) {
        InterstitialAd ad = interstitial;
        if (ad == null) {
            done(id, true);
            if (started.get()) loadInterstitial();
            return;
        }
        interstitial = null;
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { loadInterstitial(); done(id, true); }
            @Override public void onAdFailedToShowFullScreenContent(AdError e) { loadInterstitial(); done(id, true); }
        });
        ad.show(act);
    }

    /** True when the player's region needs an "Ad privacy choices" entry in Settings. */
    @JavascriptInterface
    public boolean privacyRequired() {
        return consent.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    @JavascriptInterface
    public void privacyOptions() {
        act.runOnUiThread(() -> UserMessagingPlatform.showPrivacyOptionsForm(act, formError -> { }));
    }
}
