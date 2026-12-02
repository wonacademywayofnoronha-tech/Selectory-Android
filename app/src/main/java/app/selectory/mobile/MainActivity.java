package app.selectory.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.webkit.*;

import androidx.webkit.*;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.auth.api.identity.GetSignInIntentRequest;
import com.google.android.gms.common.api.ApiException;
import org.json.JSONObject;
import java.util.Collections;

public class MainActivity extends Activity {
    private static final String SITE = "https://selectory.vercel.app";
    private WebView web;
    private LinearLayout error;
    private static final int PICK_FILE = 42;
    private ValueCallback<Uri[]> fileCallback;
    private String returnToLogin;
    private String retryUrl = SITE;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) returnToLogin = state.getString("returnToLogin");
        getWindow().setStatusBarColor(0xff321344);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ProgressBar progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);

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
        body.addView(progress, new FrameLayout.LayoutParams(-1, dp(2), Gravity.TOP));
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
        WebView.setWebContentsDebuggingEnabled(
                (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        installGooglePicker();
        web.setDownloadListener((url, agent, disposition, mime, length) -> {
            Uri uri = Uri.parse(url);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                Toast.makeText(this, "This download format is unavailable.", Toast.LENGTH_SHORT).show();
                return;
            }
            String name = URLUtil.guessFileName(url, disposition, mime).replaceAll("[^\\p{L}\\p{N}._ -]", "_");
            if (name.equals(".") || name.equals("..") || name.isEmpty()) name = "download";
            try {
                android.app.DownloadManager.Request request = new android.app.DownloadManager.Request(uri);
                request.setTitle(name).addRequestHeader("User-Agent", agent);
                request.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    request.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, name);
                }
                getSystemService(android.app.DownloadManager.class).enqueue(request);
                Toast.makeText(this, "Downloading " + name, Toast.LENGTH_SHORT).show();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Download could not start.", Toast.LENGTH_SHORT).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                                       FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                } catch (android.content.ActivityNotFoundException e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                }
                return true;
            }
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
                    Uri current = Uri.parse(view.getUrl() == null ? "" : view.getUrl());
                    String host = uri.getHost();
                    boolean auth = "https".equals(scheme) && "selectory.vercel.app".equals(current.getHost())
                            && "/career/login".equals(current.getPath())
                            && ("accounts.google.com".equals(host) || "/auth/v1/authorize".equals(uri.getPath()));
                    if (auth) returnToLogin = current.toString();
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                        if (auth) {
                            Bundle extras = new Bundle();
                            extras.putBinder("android.support.customtabs.extra.SESSION", null);
                            intent.putExtras(extras);
                            intent.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xff321344);
                            intent.putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1);
                        }
                        startActivity(intent);
                    }
                    catch (android.content.ActivityNotFoundException ex) {
                        restoreLogin();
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
    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == GOOGLE_PICKER) {
            if (result != RESULT_OK || data == null) {
                finishGoogle(null, result == RESULT_CANCELED);
            } else {
                try {
                    finishGoogle(Identity.getSignInClient(this).getSignInCredentialFromIntent(data).getGoogleIdToken(), false);
                } catch (ApiException | RuntimeException ex) { finishGoogle(null, false); }
            }
            return;
        }
        if (code == PICK_FILE && fileCallback != null) {
            Uri[] selected = WebChromeClient.FileChooserParams.parseResult(result, data);
            if (selected != null) {
                for (Uri uri : selected) {
                    if (uri == null || !"content".equals(uri.getScheme())) {
                        selected = null;
                        break;
                    }
                }
            }
            fileCallback.onReceiveValue(selected);
            fileCallback = null;
        }
    }
    @Override protected void onResume() {
        super.onResume();
        restoreLogin();
    }
    private void restoreLogin() {
        if (returnToLogin == null || web == null) return;
        String url = returnToLogin;
        returnToLogin = null;
        web.loadUrl(url);
    }
    private static final int GOOGLE_PICKER = 43;
    private JavaScriptReplyProxy googleReply;
    private String googleChallenge;

    private void finishGoogle(String token, boolean cancelled) {
        JavaScriptReplyProxy reply = googleReply;
        String challenge = googleChallenge;
        googleReply = null;
        googleChallenge = null;
        if (reply != null && !isDestroyed()) sendGoogleResult(reply, challenge, token, cancelled);
    }

    private void installGooglePicker() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return;
        WebViewCompat.addWebMessageListener(web, "SelectoryGoogle", Collections.singleton(SITE),
            (view, message, origin, mainFrame, reply) -> {
                String challenge = message.getData();
                if (!mainFrame || challenge == null || !challenge.matches("[0-9a-f]{64}")) return;
                if (googleReply != null) {
                    sendGoogleResult(reply, challenge, null, false);
                    return;
                }
                googleReply = reply;
                googleChallenge = challenge;
                try {
                    GetSignInIntentRequest request = GetSignInIntentRequest.builder()
                        .setServerClientId("770382244293-0c91dg7bv4iv7q1u6quk7omj3puhv1v4.apps.googleusercontent.com")
                        .setNonce(challenge).build();
                    Identity.getSignInClient(this).getSignInIntent(request)
                        .addOnSuccessListener(intent -> {
                            if (isFinishing() || isDestroyed()) return;
                            try {
                                startIntentSenderForResult(intent.getIntentSender(), GOOGLE_PICKER, null, 0, 0, 0);
                            } catch (Exception ex) { finishGoogle(null, false); }
                        })
                        .addOnFailureListener(ex -> finishGoogle(null, false))
                        .addOnCanceledListener(() -> finishGoogle(null, true));
                } catch (RuntimeException ex) { finishGoogle(null, false); }
            });
    }
    private void sendGoogleResult(JavaScriptReplyProxy reply, String challenge, String token, boolean cancelled) {
        try {
            reply.postMessage(new JSONObject().put("challenge",challenge).put("token",token)
                .put("cancelled",cancelled).toString());
        } catch (org.json.JSONException | RuntimeException ex) { android.util.Log.w("Selectory", "Sign-in page closed before delivery"); }
    }
    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    @Override public void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putString("returnToLogin",returnToLogin); web.saveState(out); }
    @Override public void onBackPressed() { if(web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
