
package com.example.inventorysolutionsm5;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class AddItem extends AppCompatActivity {

    private EditText itemNameInput;
    private EditText itemQuantityInput;
    private EditText itemCategoryInput;
    private Button saveItemButton;

    private DatabaseHelper db;
    private int itemId = -1;

    private static final int LOW_STOCK_THRESHOLD = 5;
    private static final String CHANNEL_ID = "low_stock_channel";

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    private String pendingItemName;
    private int pendingItemQuantity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_additem);

        // Initialize UI components
        itemNameInput = findViewById(R.id.itemNameInput);
        itemQuantityInput = findViewById(R.id.itemQuantityInput);
        itemCategoryInput = findViewById(R.id.itemCategoryInput);
        saveItemButton = findViewById(R.id.saveItemButton);

        // Initialize database helper
        db = new DatabaseHelper(this);

        // Set up notification permission request
        notificationPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        isGranted -> {

                            if (isGranted) {
                                showLowStockNotification(
                                        pendingItemName,
                                        pendingItemQuantity
                                );
                            } else {
                                Toast.makeText(
                                        this,
                                        "Notification permission denied. Low-stock alert could not be displayed.",
                                        Toast.LENGTH_LONG
                                ).show();
                            }

                            finish();
                        }
                );

        // Create notification channel
        createNotificationChannel();

        // Check whether this activity was opened to edit an item
        if (getIntent().hasExtra("ITEM_ID")) {

            itemId = getIntent().getIntExtra("ITEM_ID", -1);

            itemNameInput.setText(
                    getIntent().getStringExtra("ITEM_NAME")
            );

            itemQuantityInput.setText(
                    String.valueOf(
                            getIntent().getIntExtra("ITEM_QTY", 0)
                    )
            );

            itemCategoryInput.setText(
                    getIntent().getStringExtra("ITEM_CATEGORY")
            );

            saveItemButton.setText("Update Item");
        }

        // Handle save/update button click
        saveItemButton.setOnClickListener(v -> saveItem());
    }

    // Validate and save inventory information
    private void saveItem() {

        String name = itemNameInput.getText().toString().trim();
        String qtyText = itemQuantityInput.getText().toString().trim();
        String category = itemCategoryInput.getText().toString().trim();

        // Validate item name
        if (name.isEmpty()) {
            itemNameInput.setError("Item name is required");
            itemNameInput.requestFocus();
            return;
        }

        // Validate quantity
        if (qtyText.isEmpty()) {
            itemQuantityInput.setError("Quantity is required");
            itemQuantityInput.requestFocus();
            return;
        }

        int quantity;

        try {
            quantity = Integer.parseInt(qtyText);
        } catch (NumberFormatException e) {
            itemQuantityInput.setError(
                    "Please enter a valid whole number"
            );
            itemQuantityInput.requestFocus();
            return;
        }

        // Prevent negative quantities
        if (quantity < 0) {
            itemQuantityInput.setError(
                    "Quantity cannot be negative"
            );
            itemQuantityInput.requestFocus();
            return;
        }

        // Prevent duplicate item names
        if (db.itemNameExists(name, itemId)) {

            itemNameInput.setError("This item already exists");
            itemNameInput.requestFocus();

            Toast.makeText(
                    this,
                    "An item with this name already exists.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        boolean success;

        // Add a new item or update an existing item
        if (itemId == -1) {
            success = db.addItem(name, quantity, category);
        } else {
            success = db.updateItem(
                    itemId,
                    name,
                    quantity,
                    category
            );
        }

        // Handle successful database operation
        if (success) {

            Toast.makeText(
                    this,
                    itemId == -1
                            ? "Item added successfully"
                            : "Item updated successfully",
                    Toast.LENGTH_SHORT
            ).show();

            // Check whether the item qualifies for a low-stock alert
            if (quantity <= LOW_STOCK_THRESHOLD) {
                requestLowStockNotification(name, quantity);
            } else {
                finish();
            }

        } else {

            Toast.makeText(
                    this,
                    "Unable to save item. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // Request notification permission when necessary
    private void requestLowStockNotification(String name, int quantity) {

        pendingItemName = name;
        pendingItemQuantity = quantity;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
            );

        } else {

            showLowStockNotification(name, quantity);
            finish();
        }
    }

    // Create the notification channel required by Android
    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Low Stock Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                    "Notifications for inventory items with low quantities"
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    // Display the low-stock notification
    private void showLowStockNotification(String name, int quantity) {

        NotificationManager manager =
                getSystemService(NotificationManager.class);

        String message = name + " has only " + quantity
                + " units remaining.";

        Notification notification =
                new Notification.Builder(this, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Low Stock Alert")
                        .setContentText(message)
                        .setStyle(
                                new Notification.BigTextStyle()
                                        .bigText(message)
                        )
                        .setAutoCancel(true)
                        .build();

        manager.notify(
                (int) System.currentTimeMillis(),
                notification
        );
    }
}
