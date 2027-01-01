package com.example.androidmodernlab.case10

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.androidmodernlab.databinding.ItemCase10ProductBinding

class PagingProductAdapter :
    PagingDataAdapter<PagingProduct, PagingProductAdapter.ProductViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemCase10ProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        getItem(position)?.let(holder::bind)
    }

    class ProductViewHolder(
        private val binding: ItemCase10ProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(product: PagingProduct) {
            binding.productTitle.text = product.title
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<PagingProduct>() {
            override fun areItemsTheSame(oldItem: PagingProduct, newItem: PagingProduct) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: PagingProduct, newItem: PagingProduct) =
                oldItem == newItem
        }
    }
}
