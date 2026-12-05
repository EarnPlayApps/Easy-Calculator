package com.earnplayapps.easycalculator;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Rational;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import com.google.android.gms.ads.*;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.gms.ads.rewarded.*;
import com.google.android.ump.*;

public class MainActivity extends Activity {
 private static final String TAG="EasyCalculatorAds";
 private static final String B=BuildConfig.DEBUG?"ca-app-pub-3940256099942544/9214589741":"ca-app-pub-9940728659432865/2663696435";
 private static final String I=BuildConfig.DEBUG?"ca-app-pub-3940256099942544/1033173712":"ca-app-pub-9940728659432865/4188531092";
 private static final String R=BuildConfig.DEBUG?"ca-app-pub-3940256099942544/5224354917":"ca-app-pub-9940728659432865/2875449427";
 private LinearLayout root; private WebView w; private AdView banner; private InterstitialAd inter; private RewardedAd reward; private ConsentInformation consent;
 private long lastInter; private boolean ads; private boolean landscapeMode=false; private boolean bannerVisibleBeforePip; private boolean bannerLoading; private boolean bannerFallbackNext; private boolean bannerUsingFallback; private boolean interLoading; private boolean rewardLoading; private boolean consentRetryScheduled;
 private final Handler handler=new Handler(Looper.getMainLooper());
 @Override protected void onCreate(Bundle b){super.onCreate(b);ui();handler.postDelayed(()->{if(!isFinishing()&&!isDestroyed())safeConsent();},800);}
 private void ui(){
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER_HORIZONTAL);root.setBackgroundColor(Color.rgb(245,247,251));
  root.setOnApplyWindowInsetsListener((v,insets)->{int top,bottom;if(Build.VERSION.SDK_INT>=30){Insets bars=insets.getInsets(WindowInsets.Type.systemBars());top=bars.top;bottom=bars.bottom;}else{top=insets.getSystemWindowInsetTop();bottom=insets.getSystemWindowInsetBottom();}v.setPadding(0,top,0,bottom);return insets;});
  w=new WebView(this);WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setAllowContentAccess(false);s.setLoadWithOverviewMode(false);s.setUseWideViewPort(false);s.setBuiltInZoomControls(false);s.setDisplayZoomControls(false);s.setSupportZoom(false);w.setVerticalScrollBarEnabled(false);w.setHorizontalScrollBarEnabled(false);
  w.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String u){v.setVisibility(View.VISIBLE);}});w.setWebChromeClient(new WebChromeClient());w.addJavascriptInterface(new Bridge(),"Android");root.addView(w,new LinearLayout.LayoutParams(-1,0,1));
  banner=new AdView(this);banner.setAdUnitId(B);banner.setAdSize(AdSize.BANNER);banner.setBackgroundColor(Color.WHITE);banner.setAdListener(new AdListener(){@Override public void onAdLoaded(){bannerLoading=false;bannerFallbackNext=false;banner.setVisibility(View.VISIBLE);if(root!=null){root.requestLayout();root.invalidate();}Log.d(TAG,"Bottom banner loaded. unit="+B+" size="+banner.getAdSize()+" response="+banner.getResponseInfo());}@Override public void onAdFailedToLoad(LoadAdError e){bannerLoading=false;banner.setVisibility(View.GONE);Log.e(TAG,"Bottom banner failed code="+e.getCode()+" domain="+e.getDomain()+" message="+e.getMessage()+" response="+banner.getResponseInfo());if(!bannerUsingFallback){bannerFallbackNext=true;Log.w(TAG,"Retrying bottom banner with standard 320x50 fallback size");handler.postDelayed(()->loadBanner(),1500);}else{bannerFallbackNext=false;Log.w(TAG,"Standard banner fallback failed; retry adaptive banner in 30 seconds");handler.postDelayed(()->loadBanner(),30000);}}});banner.setVisibility(View.GONE);root.addView(banner,new LinearLayout.LayoutParams(-1,dp(50)));
  setContentView(root);root.requestApplyInsets();root.post(()->{if(ads)loadBanner();});w.loadUrl("file:///android_asset/index.html");
 }
 private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}private AdSize getAdaptiveBannerSize(){try{DisplayMetrics m=getResources().getDisplayMetrics();int availablePx=root!=null?root.getWidth()-root.getPaddingLeft()-root.getPaddingRight():0;int widthDp=Math.max(1,Math.round((availablePx>0?availablePx:m.widthPixels)/m.density));AdSize size=AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this,widthDp);Log.d(TAG,"Adaptive bottom banner width="+widthDp+"dp size="+size);return size;}catch(Exception e){Log.e(TAG,"Banner size error "+e);return AdSize.BANNER;}}
 private void safeConsent(){try{consent();}catch(Exception e){Log.e(TAG,"Consent exception "+e);adsIfAllowed();}}
 private void scheduleConsentRetry(){if(consentRetryScheduled||ads||isFinishing()||isDestroyed())return;consentRetryScheduled=true;handler.postDelayed(()->{consentRetryScheduled=false;if(!ads&&!isFinishing()&&!isDestroyed())safeConsent();},30000);}
 private void consent(){consent=UserMessagingPlatform.getConsentInformation(this);consent.requestConsentInfoUpdate(this,new ConsentRequestParameters.Builder().build(),()->{try{UserMessagingPlatform.loadAndShowConsentFormIfRequired(this,e->{if(e!=null)Log.e(TAG,"Consent form error "+e);privacy();adsIfAllowed();});}catch(Exception e){Log.e(TAG,"Consent form exception "+e);privacy();adsIfAllowed();}},e->{Log.e(TAG,"Consent update error "+e);privacy();adsIfAllowed();});}
 private void adsIfAllowed(){boolean allowed=consent!=null&&consent.canRequestAds();Log.d(TAG,"canRequestAds="+allowed);if(allowed)ads();else scheduleConsentRetry();}
 private void privacy(){if(w==null||consent==null)return;try{boolean r=consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;w.evaluateJavascript("(function(){var b=document.getElementById('privacyBtn');if(b)b.style.display="+(r?"'inline-block'":"'none")+"})()",null);}catch(Exception e){Log.e(TAG,"Privacy UI error "+e);}}
 private void ads(){if(ads||consent==null||!consent.canRequestAds()||isFinishing()||isDestroyed())return;ads=true;try{MobileAds.initialize(this,s->{Log.d(TAG,"Mobile Ads initialized");if(isFinishing()||isDestroyed())return;loadBanner();loadInter();loadReward();});}catch(Exception e){Log.e(TAG,"Mobile Ads init error "+e);ads=false;}}
 private void loadBanner(){if(!ads||banner==null||bannerLoading||isFinishing()||isDestroyed()||(Build.VERSION.SDK_INT>=26&&isInPictureInPictureMode()))return;if(root==null||root.getWidth()<=root.getPaddingLeft()+root.getPaddingRight()){handler.postDelayed(()->loadBanner(),500);return;}try{bannerLoading=true;bannerUsingFallback=bannerFallbackNext;AdSize size=bannerUsingFallback?AdSize.BANNER:getAdaptiveBannerSize();int bannerHeight=size.getHeight();if(bannerHeight<=0){size=AdSize.BANNER;bannerHeight=50;bannerUsingFallback=true;bannerFallbackNext=true;Log.w(TAG,"Adaptive size invalid; using standard banner fallback");}banner.setAdSize(size);LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)banner.getLayoutParams();lp.height=dp(bannerHeight);lp.width=LinearLayout.LayoutParams.MATCH_PARENT;banner.setLayoutParams(lp);banner.setVisibility(View.GONE);Log.d(TAG,"Requesting bottom banner unit="+B+" size="+banner.getAdSize()+" fallback="+bannerUsingFallback+" rootWidth="+root.getWidth());banner.loadAd(new AdRequest.Builder().build());}catch(Exception e){Log.e(TAG,"Banner load exception "+e);bannerLoading=false;banner.setVisibility(View.GONE);bannerFallbackNext=true;handler.postDelayed(()->loadBanner(),30000);}}
 private void loadInter(){if(!ads||inter!=null||interLoading||isFinishing()||isDestroyed())return;interLoading=true;try{InterstitialAd.load(this,I,new AdRequest.Builder().build(),new InterstitialAdLoadCallback(){@Override public void onAdLoaded(InterstitialAd a){interLoading=false;inter=a;Log.d(TAG,"Interstitial loaded");a.setFullScreenContentCallback(new FullScreenContentCallback(){@Override public void onAdDismissedFullScreenContent(){inter=null;loadInter();}@Override public void onAdFailedToShowFullScreenContent(AdError e){Log.e(TAG,"Interstitial show failed "+e);inter=null;loadInter();}});}@Override public void onAdFailedToLoad(LoadAdError e){Log.e(TAG,"Interstitial failed code="+e.getCode()+" domain="+e.getDomain()+" message="+e.getMessage());interLoading=false;inter=null;handler.postDelayed(()->loadInter(),30000);}});}catch(Exception e){Log.e(TAG,"Interstitial exception "+e);interLoading=false;inter=null;}}
 private void loadReward(){if(!ads||reward!=null||rewardLoading||isFinishing()||isDestroyed())return;rewardLoading=true;try{RewardedAd.load(this,R,new AdRequest.Builder().build(),new RewardedAdLoadCallback(){@Override public void onAdLoaded(RewardedAd a){rewardLoading=false;reward=a;Log.d(TAG,"Rewarded loaded");}@Override public void onAdFailedToLoad(LoadAdError e){Log.e(TAG,"Rewarded failed code="+e.getCode()+" domain="+e.getDomain()+" message="+e.getMessage());rewardLoading=false;reward=null;handler.postDelayed(()->loadReward(),30000);}});}catch(Exception e){Log.e(TAG,"Rewarded exception "+e);rewardLoading=false;reward=null;}}
 private void showReward(){if(reward==null){android.widget.Toast.makeText(this,"Rewarded sedang disediakan.",android.widget.Toast.LENGTH_SHORT).show();loadReward();return;}RewardedAd a=reward;reward=null;a.setFullScreenContentCallback(new FullScreenContentCallback(){@Override public void onAdDismissedFullScreenContent(){loadReward();}@Override public void onAdFailedToShowFullScreenContent(AdError e){Log.e(TAG,"Rewarded show failed "+e);loadReward();}});try{a.show(this,x->android.widget.Toast.makeText(this,"Reward diterima: 1",android.widget.Toast.LENGTH_SHORT).show());}catch(Exception e){Log.e(TAG,"Rewarded show exception "+e);loadReward();}}
 private void showInter(){if(inter==null||SystemClock.elapsedRealtime()-lastInter<300000)return;lastInter=SystemClock.elapsedRealtime();InterstitialAd a=inter;inter=null;try{a.show(this);}catch(Exception e){Log.e(TAG,"Interstitial show exception "+e);loadInter();}}
 private void showPrivacy(){if(consent!=null&&consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED)try{UserMessagingPlatform.showPrivacyOptionsForm(this,e->{if(e!=null)Log.e(TAG,"Privacy options error "+e);privacy();adsIfAllowed();});}catch(Exception e){Log.e(TAG,"Privacy options exception "+e);}}
 @Override public void onBackPressed(){
  if(w==null){super.onBackPressed();return;}
  try{w.evaluateJavascript("(function(){return window.handleAndroidBack&&window.handleAndroidBack()===true})()",value->{if(!"true".equals(value))MainActivity.super.onBackPressed();});}
  catch(Exception e){Log.e(TAG,"Back navigation error",e);super.onBackPressed();}
 }
 @Override protected void onResume(){super.onResume();if(consent!=null&&consent.canRequestAds()&&!ads)ads();if(banner!=null)try{banner.resume();if(ads&&consent!=null&&consent.canRequestAds()&&!bannerLoading&&banner.getVisibility()!=View.VISIBLE)loadBanner();}catch(Exception e){Log.e(TAG,"Banner resume error "+e);}}
 @Override public void onPictureInPictureModeChanged(boolean inPip,Configuration configuration){super.onPictureInPictureModeChanged(inPip,configuration);if(w!=null){w.evaluateJavascript("document.documentElement.classList.toggle('pipMode',"+inPip+");",null);}if(banner!=null){if(inPip){bannerVisibleBeforePip=banner.getVisibility()==View.VISIBLE;banner.setVisibility(View.GONE);}else{banner.setVisibility(View.VISIBLE);if(ads&&!bannerLoading)loadBanner();}}}
 @Override protected void onPause(){if(banner!=null)try{banner.pause();}catch(Exception e){Log.e(TAG,"Banner pause error "+e);}super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(banner!=null){try{banner.destroy();}catch(Exception ignored){}banner=null;}if(w!=null){try{w.destroy();}catch(Exception ignored){}w=null;}super.onDestroy();}
 public class Bridge{
  @JavascriptInterface public void toggleOrientation(){runOnUiThread(()->{try{landscapeMode=!landscapeMode;setRequestedOrientation(landscapeMode?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE:android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);android.widget.Toast.makeText(MainActivity.this,landscapeMode?"Paparan landskap":"Paparan potret",android.widget.Toast.LENGTH_SHORT).show();}catch(Exception e){landscapeMode=!landscapeMode;Log.e(TAG,"Orientation change failed",e);android.widget.Toast.makeText(MainActivity.this,"Tidak dapat menukar orientasi skrin",android.widget.Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void copyText(String value){runOnUiThread(()->{try{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(android.content.ClipData.newPlainText("Smart Calculator",value==null?"":value));android.widget.Toast.makeText(MainActivity.this,"Jawapan disalin",android.widget.Toast.LENGTH_SHORT).show();}catch(Exception e){Log.e(TAG,"Copy result failed",e);android.widget.Toast.makeText(MainActivity.this,"Tidak dapat menyalin jawapan",android.widget.Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void showRewardedAd(){runOnUiThread(()->showReward());}
  @JavascriptInterface public void enterPictureInPicture(){runOnUiThread(()->{try{if(Build.VERSION.SDK_INT>=26){PictureInPictureParams params=new PictureInPictureParams.Builder().setAspectRatio(new Rational(9,16)).build();enterPictureInPictureMode(params);}else{android.widget.Toast.makeText(MainActivity.this,"Floating mini-window memerlukan Android 8.0 atau lebih baharu.",android.widget.Toast.LENGTH_LONG).show();}}catch(Exception e){Log.e(TAG,"PiP minimize error "+e);android.widget.Toast.makeText(MainActivity.this,"Tidak dapat membuka mini-window pada peranti ini.",android.widget.Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void minimizeApp(){runOnUiThread(()->{try{moveTaskToBack(true);}catch(Exception e){Log.e(TAG,"Minimize error "+e);}});}
  @JavascriptInterface public void onNaturalTransition(){runOnUiThread(()->showInter());}
  @JavascriptInterface public void showPrivacyOptions(){runOnUiThread(()->showPrivacy());}
  @JavascriptInterface public boolean isPrivacyOptionsRequired(){return consent!=null&&consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;}
 }
}
