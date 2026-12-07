package app.stillday.planner;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public final class MainActivity extends Activity {
    static final String EVENTS_KEY = "events.v1";
    private static final String LOCAL_ORIGIN = "https://appassets.androidplatform.net/";
    private static final int BACKGROUND = Color.rgb(21, 20, 28);
    private WebView planner;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        planner = new WebView(this);
        planner.setBackgroundColor(BACKGROUND);
        WebSettings settings = planner.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        planner.addJavascriptInterface(new ScheduleStorage(getApplicationContext()), "StilldayStorage");
        planner.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                // WebView requests the bundled HTML and its embedded icon as data URLs.
                if ("data".equals(request.getUrl().getScheme())) return null;
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                    Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        });
        setContentView(planner);
        // The origin identifies the document inside WebView. The document itself comes from the APK.
        try (InputStream asset = getAssets().open("Stillday.html")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            for (int count; (count = asset.read(chunk)) != -1; ) bytes.write(chunk, 0, count);
            String document = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            planner.loadDataWithBaseURL(LOCAL_ORIGIN, document, "text/html", "UTF-8", LOCAL_ORIGIN);
        } catch (IOException missingAsset) {
            throw new IllegalStateException("Missing bundled Stillday planner", missingAsset);
        }
    }

    @Override
    public void onBackPressed() {
        if (planner.canGoBack()) planner.goBack();
        else super.onBackPressed();
    }

    static SharedPreferences schedulePreferences(Context context) {
        return context.getSharedPreferences("stillday", MODE_PRIVATE);
    }

    public static final class ScheduleStorage {
        private final Context context;
        private final SharedPreferences preferences;

        ScheduleStorage(Context context) {
            this.context = context;
            this.preferences = schedulePreferences(context);
        }

        @JavascriptInterface
        public String read() {
            return preferences.getString(EVENTS_KEY, null);
        }

        @JavascriptInterface
        public boolean write(String events) {
            boolean saved = preferences.edit().putString(EVENTS_KEY, events).commit();
            if (saved) ScheduleWidget.requestRefresh(context);
            return saved;
        }
    }
}
