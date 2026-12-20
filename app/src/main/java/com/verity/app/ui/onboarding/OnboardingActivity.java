package com.verity.app.ui.onboarding;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;
import com.verity.app.R;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.databinding.ActivityOnboardingBinding;
import com.verity.app.ui.auth.AuthActivity;
import java.util.Arrays;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {

    private ActivityOnboardingBinding binding;
    private View[] dots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootOnboarding, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int pad = Math.round(24 * getResources().getDisplayMetrics().density);
            v.setPadding(pad + sys.left, pad + sys.top, pad + sys.right, pad + sys.bottom);
            return insets;
        });

        List<OnboardingAdapter.OnboardingPage> pages = Arrays.asList(
                new OnboardingAdapter.OnboardingPage(
                        "MODULE 1 • ADVERSARIAL REASONING",
                        "Pro vs. Con Fact-Checking",
                        "Every claim is debated by Pro and Con evidence agents and calibrated by an objective Judge—with clickable sentence citations.",
                        R.drawable.ic_scanner
                ),
                new OnboardingAdapter.OnboardingPage(
                        "MODULE 2 • ZERO-FRICTION GUARDIAN",
                        "Chat Guardian & Quick Tile",
                        "Verify suspicious WhatsApp forwards or highlighted text from anywhere using the floating Chat Guardian or Quick Settings tile.",
                        R.drawable.ic_verity_shield
                ),
                new OnboardingAdapter.OnboardingPage(
                        "MODULE 3 • COGNITIVE DEFENSE",
                        "60-Second Pre-Bunk Trainer",
                        "Build immunity against outrage bait, cherry-picked statistics, and cheapfakes in our rapid-fire daily media literacy challenge.",
                        R.drawable.ic_prebunk
                )
        );

        OnboardingAdapter adapter = new OnboardingAdapter(pages);
        binding.viewPagerOnboarding.setAdapter(adapter);
        setupDots(pages.size());
        updateDots(0);

        binding.viewPagerOnboarding.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateDots(position);
                binding.btnNextOnboarding.setText(position == pages.size() - 1 ? "Get Started" : "Next");
            }
        });

        binding.btnSkip.setOnClickListener(v -> completeOnboarding());
        binding.btnNextOnboarding.setOnClickListener(v -> {
            int pos = binding.viewPagerOnboarding.getCurrentItem();
            if (pos < pages.size() - 1) {
                binding.viewPagerOnboarding.setCurrentItem(pos + 1, true);
            } else {
                completeOnboarding();
            }
        });
    }

    private void setupDots(int count) {
        dots = new View[count];
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(8 * dp), Math.round(8 * dp));
            lp.setMargins(Math.round(5 * dp), 0, Math.round(5 * dp), 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(R.drawable.bg_pill);
            dots[i] = dot;
            binding.dotsIndicator.addView(dot);
        }
    }

    private void updateDots(int selected) {
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < dots.length; i++) {
            boolean isSel = (i == selected);
            int targetWidth = Math.round((isSel ? 24 : 8) * dp);
            View dot = dots[i];
            ValueAnimator anim = ValueAnimator.ofInt(dot.getLayoutParams().width, targetWidth);
            anim.setDuration(200);
            anim.addUpdateListener(a -> {
                dot.getLayoutParams().width = (int) a.getAnimatedValue();
                dot.requestLayout();
            });
            anim.start();
            dot.setBackgroundTintList(ContextCompat.getColorStateList(
                    this, isSel ? R.color.verity_primary : R.color.verity_outline));
        }
    }

    private void completeOnboarding() {
        new AppPrefsManager(this).setOnboardingDone(true);
        startActivity(new Intent(this, AuthActivity.class));
        finish();
    }
}
