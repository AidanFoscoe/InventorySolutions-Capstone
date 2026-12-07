package com.example.inventorysolutionsm5;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Locale;

public class InventoryActivity extends AppCompatActivity {

    private RecyclerView inventoryRecyclerView;
    private InventoryAdapter adapter;
    private ArrayList<InventoryItem> inventoryList;

    private Button addItemButton;
    private EditText searchEditText;
    private Spinner stockFilterSpinner;

    private DatabaseHelper db;

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final String[] stockFilters = {
            "All Items",
            "Low Stock",
            "In Stock"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        // Initialize database helper
        db = new DatabaseHelper(this);

        // Bind views
        inventoryRecyclerView = findViewById(R.id.recyclerView);
        addItemButton = findViewById(R.id.buttonAddItem);
        searchEditText = findViewById(R.id.editTextSearch);
        stockFilterSpinner = findViewById(R.id.spinnerStockFilter);

        // Initialize inventory list and adapter
        inventoryList = new ArrayList<>();
        adapter = new InventoryAdapter(this, inventoryList);

        // Configure RecyclerView
        inventoryRecyclerView.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        inventoryRecyclerView.setAdapter(adapter);

        // Configure stock filter options
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                stockFilters
        );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        stockFilterSpinner.setAdapter(spinnerAdapter);

        // Search as the user types
        searchEditText.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Apply selected stock filter
        stockFilterSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {
                        applyFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );

        // Handle Add Item button
        addItemButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    InventoryActivity.this,
                    AddItem.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyFilters();
    }

    /**
     * Searches inventory by item name or category
     * and applies the selected stock filter.
     */
    private void applyFilters() {

        // Retrieve the latest inventory records from SQLite
        ArrayList<InventoryItem> allItems = db.getAllItems();

        // Read search text
        String searchText = searchEditText.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Read selected stock filter
        String selectedFilter =
                stockFilterSpinner.getSelectedItem() != null
                        ? stockFilterSpinner.getSelectedItem().toString()
                        : "All Items";

        // Clear currently displayed items
        inventoryList.clear();

        // Check every inventory item
        for (InventoryItem item : allItems) {

            String itemName = item.getName() != null
                    ? item.getName().toLowerCase(Locale.ROOT)
                    : "";

            String itemCategory = item.getCategory() != null
                    ? item.getCategory().toLowerCase(Locale.ROOT)
                    : "";

            // Match item name or category
            boolean matchesSearch =
                    itemName.contains(searchText)
                            || itemCategory.contains(searchText);

            // Match selected stock filter
            boolean matchesStock = true;

            if (selectedFilter.equals("Low Stock")) {
                matchesStock =
                        item.getQuantity() <= LOW_STOCK_THRESHOLD;

            } else if (selectedFilter.equals("In Stock")) {
                matchesStock =
                        item.getQuantity() > LOW_STOCK_THRESHOLD;
            }

            // Display items matching both conditions
            if (matchesSearch && matchesStock) {
                inventoryList.add(item);
            }
        }

        // Refresh RecyclerView
        adapter.notifyDataSetChanged();
    }
}