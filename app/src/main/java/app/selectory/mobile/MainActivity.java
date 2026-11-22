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
    private final Button[] tabs = new Button[4];
    private final String[] routes = {"/", "/career", "/tools", "/brainfind"};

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
        LinearLayout nav = new LinearLayout(this);
        nav.setBackgroundColor(0xfffaf7fc);
        String[] labels = {"Home","Exams","Tools","Guides"};
        for (int i=0;i<labels.length;i++) {
            final String url = SITE + routes[i];
            Button tab = new Button(this,null,android.R.attr.borderlessButtonStyle);
            tab.setText(labels[i]);
            tab.setAllCaps(false);
            tab.setOnClickListener(v -> web.loadUrl(url));
            tabs[i] = tab;
            nav.addView(tab,new LinearLayout.LayoutParams(0,dp(56),1));
        }
        root.addView(nav);
        setContentView(root);
        WebSettings settings = web.getSettings();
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
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload) {
                String path = Uri.parse(url).getPath();
                for(int i=0;i<tabs.length;i++) {
                    boolean selected = routes[i].equals(path) || (i>0 && path!=null && path.startsWith(routes[i]+"/"));
                    tabs[i].setSelected(selected);
                    tabs[i].setTextColor(selected ? 0xff8920a3 : 0xff51495b);
                }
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
