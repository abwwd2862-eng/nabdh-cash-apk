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
    s.setDomStorageEnabled(true); s.setDatabaseEnabled(true); android.webkit.CookieManager.getInstance().setAcceptCookie(true);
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
    wv.addJavascriptInterface(new Object() {
      @JavascriptInterface public void downloadAndInstall(String apkUrl) {
        try {
          if (apkUrl == null || (!apkUrl.startsWith("http://") && !apkUrl.startsWith("https://"))) return;
          if (!apkUrl.toLowerCase().endsWith(".apk")) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)));
            return;
          }
          android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
          java.io.File outFile = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "nabdh_update.apk");
          if (outFile.exists()) outFile.delete();
          android.app.DownloadManager.Request req = new android.app.DownloadManager.Request(Uri.parse(apkUrl));
          req.setTitle("تحديث نظام نبض للأدوية");
          req.setDescription("جاري تنزيل الإصدار الأحدث...");
          req.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          req.setDestinationUri(Uri.fromFile(outFile));
          long dlId = dm.enqueue(req);
          registerReceiver(new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, Intent i) {
              if (i.getLongExtra(android.app.DownloadManager.EXTRA_DOWNLOAD_ID, -1) == dlId) {
                try {
                  Uri apkUri = androidx.core.content.FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".provider", outFile);
                  Intent inst = new Intent(Intent.ACTION_VIEW);
                  inst.setDataAndType(apkUri, "application/vnd.android.package-archive");
                  inst.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                  startActivity(inst);
                } catch (Exception ex) {
                  startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)));
                }
              }
            }
          }, new android.content.IntentFilter(android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE), Build.VERSION.SDK_INT >= 33 ? RECEIVER_EXPORTED : 0);
        } catch (Exception e) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl))); } catch (Exception ignored) {}
        }
      }
    }, "AndroidUpdater");
    wv.setWebViewClient(new WebViewClient() {
      @Override public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
        if (failingUrl != null && !failingUrl.startsWith("file://")) {
          view.loadUrl("file:///android_asset/index.html");
        }
      }
      @Override public void onReceivedHttpError(WebView view, android.webkit.WebResourceRequest req, android.webkit.WebResourceResponse resp) {
        if (req.isForMainFrame() && resp.getStatusCode() >= 400) {
          view.loadUrl("file:///android_asset/index.html");
        }
      }
      @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
        String u = req.getUrl().toString();
        if (u.startsWith("file://")) return false;
        try {
          if (!u.startsWith("http://") && !u.startsWith("https://")) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
            return true;
          }
          if (u.startsWith("https://wa.me") || u.contains("github.com") || u.endsWith(".apk")) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
            return true;
          }
        } catch (Exception ignored) { return true; }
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
    final String liveUrl = "https://abwwd2862-eng.github.io/nabdh-cash-apk/index.html";
    wv.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
    wv.loadUrl(liveUrl);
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
