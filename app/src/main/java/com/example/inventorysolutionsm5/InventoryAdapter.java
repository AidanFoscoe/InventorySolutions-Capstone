
package com.example.inventorysolutionsm5;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.InventoryViewHolder> {

    private final Context context;
    private final List<InventoryItem> itemList;
    private final DatabaseHelper db;

    private static final int LOW_STOCK_THRESHOLD = 5;

    public InventoryAdapter(Context context, List<InventoryItem> itemList) {
        this.context = context;
        this.itemList = itemList;
        this.db = new DatabaseHelper(context);
    }

    @NonNull
    @Override
    public InventoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_inventory, parent, false);

        return new InventoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InventoryViewHolder holder, int position) {

        InventoryItem item = itemList.get(position);

        holder.itemName.setText(item.getName());

        // Display a low-stock indicator when quantity is five or fewer.
        if (item.getQuantity() <= LOW_STOCK_THRESHOLD) {
            holder.itemQuantity.setText(
                    "Qty: " + item.getQuantity() + " - LOW STOCK"
            );
        } else {
            holder.itemQuantity.setText(
                    "Qty: " + item.getQuantity()
            );
        }

        holder.itemCategory.setText(
                "Category: " + item.getCategory()
        );

        holder.itemView.setOnClickListener(v -> {
            Toast.makeText(
                    context,
                    "Inventory card clicked",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // EDIT BUTTON
        holder.editButton.setOnClickListener(v -> {

            int adapterPosition = holder.getBindingAdapterPosition();

            if (adapterPosition == RecyclerView.NO_POSITION) {
                return;
            }

            InventoryItem selectedItem = itemList.get(adapterPosition);

            Intent intent = new Intent(context, AddItem.class);

            intent.putExtra("ITEM_ID", selectedItem.getId());
            intent.putExtra("ITEM_NAME", selectedItem.getName());
            intent.putExtra("ITEM_QTY", selectedItem.getQuantity());
            intent.putExtra("ITEM_CATEGORY", selectedItem.getCategory());

            context.startActivity(intent);
        });

        // DELETE BUTTON
        holder.deleteButton.setOnClickListener(v -> {

            int adapterPosition = holder.getBindingAdapterPosition();

            if (adapterPosition == RecyclerView.NO_POSITION) {
                return;
            }

            InventoryItem selectedItem = itemList.get(adapterPosition);

            boolean success = db.deleteItem(selectedItem.getId());

            if (success) {

                itemList.remove(adapterPosition);
                notifyItemRemoved(adapterPosition);

                Toast.makeText(
                        context,
                        "Item deleted successfully",
                        Toast.LENGTH_SHORT
                ).show();

            } else {

                Toast.makeText(
                        context,
                        "Unable to delete item",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    // VIEW HOLDER
    static class InventoryViewHolder extends RecyclerView.ViewHolder {

        TextView itemName, itemQuantity, itemCategory;
        ImageButton editButton, deleteButton;

        public InventoryViewHolder(@NonNull View itemView) {
            super(itemView);

            itemName = itemView.findViewById(R.id.textItemName);
            itemQuantity = itemView.findViewById(R.id.textItemQuantity);
            itemCategory = itemView.findViewById(R.id.textItemCategory);

            editButton = itemView.findViewById(R.id.buttonEdit);
            deleteButton = itemView.findViewById(R.id.buttonDelete);

            editButton.setClickable(true);
            editButton.setFocusable(true);
            editButton.setEnabled(true);

            deleteButton.setClickable(true);
            deleteButton.setFocusable(true);
            deleteButton.setEnabled(true);
        }
    }
}
