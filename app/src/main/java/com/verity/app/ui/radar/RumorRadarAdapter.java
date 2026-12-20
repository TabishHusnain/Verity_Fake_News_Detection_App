package com.verity.app.ui.radar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.verity.app.data.local.RumorRadarEntity;
import com.verity.app.databinding.ItemRumorRadarBinding;
import com.verity.app.ui.reader.SafeReaderActivity;
import java.util.ArrayList;
import java.util.List;

public class RumorRadarAdapter extends RecyclerView.Adapter<RumorRadarAdapter.RadarHolder> {

    public interface OnVerifyClickListener {
        void onVerifyNow(RumorRadarEntity item);
    }

    private final List<RumorRadarEntity> items = new ArrayList<>();
    private final OnVerifyClickListener listener;

    public RumorRadarAdapter(OnVerifyClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<RumorRadarEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RadarHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRumorRadarBinding binding = ItemRumorRadarBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RadarHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RadarHolder holder, int position) {
        RumorRadarEntity item = items.get(position);
        Context ctx = holder.binding.getRoot().getContext();

        holder.binding.tvRadarSource.setText(item.source);
        holder.binding.tvRadarDate.setText(item.publishedAt);
        holder.binding.tvRadarTitle.setText(item.title);
        holder.binding.tvRadarSummary.setText(item.summary);

        holder.binding.btnRadarVerifyNow.setOnClickListener(v -> listener.onVerifyNow(item));
        holder.binding.btnRadarOpenSource.setOnClickListener(v -> {
            if (item.url != null && !item.url.isEmpty()) {
                SafeReaderActivity.open(ctx, item.url);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RadarHolder extends RecyclerView.ViewHolder {
        final ItemRumorRadarBinding binding;

        RadarHolder(ItemRumorRadarBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
