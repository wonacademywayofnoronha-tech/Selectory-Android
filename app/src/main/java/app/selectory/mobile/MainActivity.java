package app.selectory.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.webkit.*;

public class MainActivity extends Activity {
    private static final String SITE = "https://selectory.vercel.app";
    private WebView web;
    private LinearLayout error;
    private String retryUrl = SITE;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff321344);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ProgressBar progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        root.addView(progress,-1,dp(3));
        FrameLayout body = new FrameLayout(this);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        web = new WebView(this);
        body.addView(web);
        error = new LinearLayout(this);
        error.setBackgroundColor(0xfffaf7fc);
        error.setOrientation(LinearLayout.VERTICAL);
        error.setGravity(Gravity.CENTER);
        TextView message = new TextView(this);
        message.setText("Selectory couldn’t load this page.");
        error.addView(message);
        Button retry = new Button(this);
        retry.setText("Try again");
        retry.setOnClickListener(v -> web.loadUrl(retryUrl));
        error.addView(retry);
        body.addView(error);
        error.setVisibility(View.GONE);
        setContentView(root);
        WebSettings settings = web.getSettings();
        // Honor the site's responsive viewport and retain the Android mobile user agent.
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(false);
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view,int value) {
                progress.setProgress(value);
                progress.setVisibility(value==100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!request.isForMainFrame()) return false;
                String scheme = uri.getScheme();
                if ("https".equals(scheme) && "selectory.vercel.app".equalsIgnoreCase(uri.getHost())) return false;
                if ("https".equals(scheme) || "mailto".equals(scheme) || "tel".equals(scheme)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW,uri)); }
                    catch (android.content.ActivityNotFoundException ex) {
                        Toast.makeText(MainActivity.this,"No app available for this link",Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon) {
                error.setVisibility(View.GONE);
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError problem) {
                if(request.isForMainFrame()) {
                    retryUrl = request.getUrl().toString();
                    error.setVisibility(View.VISIBLE);
                }
            }
        });
        if(state==null || web.restoreState(state)==null) web.loadUrl(SITE+"/");
    }
    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    @Override public void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }
    @Override public void onBackPressed() { if(web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
