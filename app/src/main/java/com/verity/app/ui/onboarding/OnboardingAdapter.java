package com.verity.app.ui.onboarding;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verity.app.databinding.ItemOnboardingPageBinding;
import java.util.List;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.PageHolder> {

    public static class OnboardingPage {
        public final String badge;
        public final String title;
        public final String description;
        @DrawableRes
        public final int iconRes;

        public OnboardingPage(String badge, String title, String description, @DrawableRes int iconRes) {
            this.badge = badge;
            this.title = title;
            this.description = description;
            this.iconRes = iconRes;
        }
    }

    private final List<OnboardingPage> pages;

    public OnboardingAdapter(List<OnboardingPage> pages) {
        this.pages = pages;
    }

    @NonNull
    @Override
    public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingPageBinding binding = ItemOnboardingPageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PageHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        OnboardingPage page = pages.get(position);
        holder.binding.tvOnboardingBadge.setText(page.badge);
        holder.binding.tvOnboardingTitle.setText(page.title);
        holder.binding.tvOnboardingDesc.setText(page.description);
        holder.binding.ivOnboardingIcon.setImageResource(page.iconRes);
    }

    @Override
    public int getItemCount() {
        return pages.size();
    }

    static class PageHolder extends RecyclerView.ViewHolder {
        final ItemOnboardingPageBinding binding;

        PageHolder(ItemOnboardingPageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
