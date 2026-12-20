package com.verity.app.ui.reader;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.verity.app.R;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.databinding.ActivitySafeReaderBinding;
import com.verity.app.ui.main.MainActivity;

public class SafeReaderActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "extra_url";

    private ActivitySafeReaderBinding binding;
    private String currentUrl = "";

    public static void open(Context context, String url) {
        if (url == null || url.trim().isEmpty()) return;
        Intent intent = new Intent(context, SafeReaderActivity.class);
        intent.putExtra(EXTRA_URL, url.trim());
        context.startActivity(intent);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivitySafeReaderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootSafeReader, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return insets;
        });

        currentUrl = getIntent().getStringExtra(EXTRA_URL);
        if (currentUrl == null || currentUrl.isEmpty()) {
            finish();
            return;
        }

        updateTrustRibbon(currentUrl);
        setupWebView();

        binding.btnReaderBack.setOnClickListener(v -> {
            if (binding.webViewSafeReader.canGoBack()) {
                binding.webViewSafeReader.goBack();
            } else {
                finish();
            }
        });

        binding.trustRibbon.setOnClickListener(v ->
                SourceDossierBottomSheet.newInstance(currentUrl)
                        .show(getSupportFragmentManager(), "source_dossier"));

        binding.btnReaderVerifyPage.setOnClickListener(v -> {
            Intent main = new Intent(this, MainActivity.class);
            main.putExtra(MainActivity.EXTRA_INCOMING_CLAIM, currentUrl);
            main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(main);
            finish();
        });

        binding.webViewSafeReader.loadUrl(currentUrl);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings settings = binding.webViewSafeReader.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        binding.webViewSafeReader.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String target = request.getUrl() != null ? request.getUrl().toString() : "";
                if (target.startsWith("http://") || target.startsWith("https://")) {
                    currentUrl = target;
                    updateTrustRibbon(target);
                    return false;
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null) {
                    currentUrl = url;
                    updateTrustRibbon(url);
                }
            }
        });

        binding.webViewSafeReader.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (binding == null) return;
                binding.progressSafeReader.setVisibility(newProgress < 100 ? View.VISIBLE : View.INVISIBLE);
                binding.progressSafeReader.setProgress(newProgress);
            }
        });
    }

    private void updateTrustRibbon(String url) {
        String host = DomainCredibilityRegistry.extractHost(url);
        String tier = DomainCredibilityRegistry.classifyDomain(host);
        binding.tvReaderHost.setText(host.isEmpty() ? url : host);

        String trustLabel = "Neutral Domain • Tap for Dossier";
        int colorRes = R.color.verity_on_surface_variant;
        if (DomainCredibilityRegistry.TIER_HIGH.equals(tier)
                || DomainCredibilityRegistry.TIER_FACT_CHECK.equals(tier)) {
            trustLabel = "Credible Source • Tap for Dossier";
            colorRes = R.color.verdict_verified;
        } else if (DomainCredibilityRegistry.TIER_SATIRE.equals(tier)) {
            trustLabel = "Satire Site • Tap for Dossier";
            colorRes = R.color.verdict_satire;
        } else if (DomainCredibilityRegistry.TIER_LOW.equals(tier)) {
            trustLabel = "Low-Credibility Risk • Tap for Dossier";
            colorRes = R.color.verdict_false;
        }
        binding.tvReaderTrust.setText(trustLabel);
        binding.tvReaderTrust.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    @Override
    protected void onDestroy() {
        if (binding != null) {
            binding.webViewSafeReader.destroy();
        }
        super.onDestroy();
    }
}
