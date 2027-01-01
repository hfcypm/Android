package com.example.androidmodernlab.case01;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidmodernlab.databinding.ItemCase01ProductBinding;

import java.util.List;

/** RecyclerView example: inflate once in onCreateViewHolder, bind data in onBindViewHolder. */
final class Case01ProductAdapter extends RecyclerView.Adapter<Case01ProductAdapter.ProductViewHolder> {
    private final List<String> products;

    Case01ProductAdapter(List<String> products) {
        this.products = products;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCase01ProductBinding itemBinding = ItemCase01ProductBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ProductViewHolder(itemBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        holder.binding.productName.setText(products.get(position));
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static final class ProductViewHolder extends RecyclerView.ViewHolder {
        private final ItemCase01ProductBinding binding;

        ProductViewHolder(ItemCase01ProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
