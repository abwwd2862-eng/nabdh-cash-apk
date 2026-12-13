package com.nabdh.cash;
import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
public class MainActivity extends AppCompatActivity {
  private WebView wv;
  private ValueCallback<Uri[]> fileCallback;
  private static final int FILE_REQ_CODE = 1001;
  @Override protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (Build.VERSION.SDK_INT >= 33) {
      ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 101);
    } else {
      ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 101);
    }
    wv = new WebView(this);
    WebSettings s = wv.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    wv.addJavascriptInterface(new Object() {
      @JavascriptInterface public void show(String title, String body) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
          nm.createNotificationChannel(new NotificationChannel("nabdh_pro_max", "إشعارات صيدلية نبض", NotificationManager.IMPORTANCE_HIGH));
        }
        Notification n = new NotificationCompat.Builder(MainActivity.this, "nabdh_pro_max")
          .setSmallIcon(android.R.drawable.ic_dialog_info)
          .setContentTitle(title).setContentText(body).setAutoCancel(true).build();
        nm.notify((int) System.currentTimeMillis(), n);
      }
    }, "AndroidNotify");
    wv.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
        String u = req.getUrl().toString();
        if (u.startsWith("https://wa.me") || u.startsWith("whatsapp:") || u.contains("github.com")) {
          startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
          return true;
        }
        return false;
      }
    });
    wv.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(PermissionRequest request) {
        runOnUiThread(() -> request.grant(request.getResources()));
      }
      @Override public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> cb, FileChooserParams params) {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        fileCallback = cb;
        Intent intent = params.createIntent();
        try { startActivityForResult(intent, FILE_REQ_CODE); } catch (Exception e) { fileCallback = null; return false; }
        return true;
      }
    });
    wv.loadUrl("file:///android_asset/index.html");
    setContentView(wv);
  }
  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == FILE_REQ_CODE && fileCallback != null) {
      Uri[] results = WebChromeClient.FileChooserParams.parseResult(res, data);
      fileCallback.onReceiveValue(results);
      fileCallback = null;
    }
  }
  @Override public void onBackPressed() {
    if (wv != null && wv.canGoBack()) wv.goBack(); else super.onBackPressed();
  }
}
