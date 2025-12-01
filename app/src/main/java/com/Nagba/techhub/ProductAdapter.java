package com.Nagba.techhub;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    public interface OnItemActionListener {
        void onDeleteClick(Product product);
        void onBuyClick(Product product);
    }

    private List<Product> productList;
    private OnItemActionListener listener;
    private boolean isOwner;

    public ProductAdapter(List<Product> productList, OnItemActionListener listener, boolean isOwner) {
        this.productList = productList;
        this.listener = listener;
        this.isOwner = isOwner;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        final Product product = productList.get(position);

        holder.nameTextView.setText(product.getName());

        // Price Formatting in PHP with comma separator (e.g., ₱24,999.00)
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.getDefault());
        String formattedPrice = currencyFormat.format(product.getPrice()).replace(currencyFormat.getCurrency().getSymbol(), "").trim();
        holder.priceTextView.setText("₱" + formattedPrice);

        int quantity = product.getQuantity();

        // Stock indication and Buy button logic
        if (quantity <= 0) {
            holder.quantityTextView.setText("OUT OF STOCK");
            holder.quantityTextView.setTextColor(Color.RED);
            holder.buyButton.setEnabled(false);
            holder.buyButton.setBackgroundColor(Color.parseColor("#CCCCCC"));
        } else {
            holder.quantityTextView.setText("Qty: " + quantity);
            holder.quantityTextView.setTextColor(Color.DKGRAY);
            holder.buyButton.setEnabled(true);
            holder.buyButton.setBackgroundColor(Color.parseColor("#4CAF50"));
        }

        // Role-based UI logic
        if (isOwner) {
            holder.deleteButton.setVisibility(View.VISIBLE);
            holder.buyButton.setVisibility(View.GONE);
            holder.deleteButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(product);
                }
            });
        } else {
            holder.deleteButton.setVisibility(View.GONE);
            holder.buyButton.setVisibility(View.VISIBLE);
            holder.buyButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBuyClick(product);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public void setProducts(List<Product> newProducts, boolean isOwner) {
        this.productList = newProducts;
        this.isOwner = isOwner;
        notifyDataSetChanged();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        public TextView nameTextView;
        public TextView priceTextView;
        public TextView quantityTextView;
        public ImageButton deleteButton;
        public Button buyButton;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.product_name);
            priceTextView = itemView.findViewById(R.id.product_price);
            quantityTextView = itemView.findViewById(R.id.product_quantity);
            deleteButton = itemView.findViewById(R.id.delete_button);
            buyButton = itemView.findViewById(R.id.buy_button);
        }
    }
}