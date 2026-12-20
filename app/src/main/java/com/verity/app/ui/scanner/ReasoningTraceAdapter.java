package com.verity.app.ui.scanner;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.verity.app.R;
import com.verity.app.databinding.ItemReasoningStepBinding;
import com.verity.app.domain.model.ReasoningStep;
import com.verity.app.ui.reader.SafeReaderActivity;
import java.util.ArrayList;
import java.util.List;

public class ReasoningTraceAdapter extends RecyclerView.Adapter<ReasoningTraceAdapter.StepHolder> {

    private final List<ReasoningStep> items = new ArrayList<>();
    private int highlightedPosition = -1;

    public void submitList(List<ReasoningStep> steps) {
        items.clear();
        if (steps != null) items.addAll(steps);
        highlightedPosition = -1;
        notifyDataSetChanged();
    }

    public int findPositionByCitationIndex(int citationIndex) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getCitationIndex() == citationIndex) {
                return i;
            }
        }
        return citationIndex > 0 && citationIndex - 1 < items.size() ? citationIndex - 1 : 0;
    }

    public void flashHighlightAt(int position) {
        if (position < 0 || position >= items.size()) return;
        highlightedPosition = position;
        notifyItemChanged(position);
    }

    @NonNull
    @Override
    public StepHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemReasoningStepBinding binding = ItemReasoningStepBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new StepHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull StepHolder holder, int position) {
        ReasoningStep step = items.get(position);
        Context ctx = holder.binding.getRoot().getContext();

        holder.binding.tvTraceBadge.setText("[" + step.getCitationIndex() + "] " + step.getStepType());
        holder.binding.tvTraceTrust.setText(step.getTrustLevel() != null ? "Trust: " + step.getTrustLevel() : "");
        holder.binding.tvTraceTitle.setText(step.getTitle());
        holder.binding.tvTraceDetail.setText(step.getDetail());
        holder.binding.tvTraceParagraph.setText(step.getSupportingParagraph());

        String srcText = step.getSourceName() != null ? step.getSourceName() : "";
        if (step.getSourceUrl() != null && !step.getSourceUrl().isEmpty()) {
            srcText += " • " + step.getSourceUrl();
            holder.binding.tvTraceSource.setOnClickListener(v -> SafeReaderActivity.open(ctx, step.getSourceUrl()));
        } else {
            holder.binding.tvTraceSource.setOnClickListener(null);
        }
        holder.binding.tvTraceSource.setText(srcText);

        int defaultStroke = ContextCompat.getColor(ctx, R.color.verity_outline_variant);
        int highlightStroke = ContextCompat.getColor(ctx, R.color.verity_secondary);
        float dp = ctx.getResources().getDisplayMetrics().density;

        if (position == highlightedPosition) {
            holder.binding.cardTraceStep.setStrokeWidth(Math.round(3 * dp));
            ValueAnimator flash = ValueAnimator.ofObject(new ArgbEvaluator(), highlightStroke, defaultStroke);
            flash.setDuration(1400);
            flash.addUpdateListener(a -> {
                holder.binding.cardTraceStep.setStrokeColor((int) a.getAnimatedValue());
            });
            flash.start();
            highlightedPosition = -1;
        } else {
            holder.binding.cardTraceStep.setStrokeWidth(Math.round(1 * dp));
            holder.binding.cardTraceStep.setStrokeColor(defaultStroke);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class StepHolder extends RecyclerView.ViewHolder {
        final ItemReasoningStepBinding binding;

        StepHolder(ItemReasoningStepBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
