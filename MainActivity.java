package id.ijunkratontani.bukukas;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.*;

public class MainActivity extends Activity {
    WebView web;
    static final int SAVE_FILE = 21, OPEN_FILE = 22;
    String pendingBackup = "";
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setAllowContentAccess(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    class Bridge {
        @JavascriptInterface public void saveBackup(String data) {
            pendingBackup = data;
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "backup-buku-kas-ikt.json");
                startActivityForResult(i, SAVE_FILE);
            });
        }
        @JavascriptInterface public void restoreBackup() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                startActivityForResult(i, OPEN_FILE);
            });
        }
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (req == SAVE_FILE) {
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(pendingBackup.getBytes("UTF-8"));
                }
                web.evaluateJavascript("alert('Backup berhasil disimpan.');", null);
            } else if (req == OPEN_FILE) {
                StringBuilder s = new StringBuilder();
                try (InputStream in = getContentResolver().openInputStream(uri);
                     BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
                    String line; while ((line = r.readLine()) != null) s.append(line);
                }
                String encoded = android.util.Base64.encodeToString(s.toString().getBytes("UTF-8"), android.util.Base64.NO_WRAP);
                web.evaluateJavascript("window.importBackupBase64('" + encoded + "')", null);
            }
        } catch (Exception e) {
            web.evaluateJavascript("alert('Gagal memproses file: " + e.getMessage().replace("'", "") + "')", null);
        }
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
