
package com.example.inventorysolutionsm5;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "inventory.db";
    private static final int DATABASE_VERSION = 6;

    // User table
    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USERNAME = "username";
    private static final String COL_PASSWORD = "password";

    // Inventory table
    private static final String TABLE_INVENTORY = "inventory";
    private static final String COL_ITEM_ID = "item_id";
    private static final String COL_ITEM_NAME = "name";
    private static final String COL_ITEM_QTY = "quantity";
    private static final String COL_ITEM_CATEGORY = "category";

    // Inventory history table
    private static final String TABLE_HISTORY = "inventory_history";
    private static final String COL_HISTORY_ID = "history_id";
    private static final String COL_HISTORY_ITEM_ID = "item_id";
    private static final String COL_HISTORY_ITEM_NAME = "item_name";
    private static final String COL_HISTORY_ACTION = "action";
    private static final String COL_OLD_QUANTITY = "old_quantity";
    private static final String COL_NEW_QUANTITY = "new_quantity";
    private static final String COL_HISTORY_TIMESTAMP = "timestamp";

    // Low-stock threshold
    private static final int LOW_STOCK_THRESHOLD = 5;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Enable SQLite foreign key enforcement.
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USERNAME + " TEXT UNIQUE, " +
                COL_PASSWORD + " TEXT)");

        db.execSQL("CREATE TABLE " + TABLE_INVENTORY + " (" +
                COL_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_ITEM_NAME + " TEXT, " +
                COL_ITEM_QTY + " INTEGER, " +
                COL_ITEM_CATEGORY + " TEXT)");

        createHistoryTable(db);
        createIndexes(db);
    }

    // Creates the history table with a foreign key relationship.
    private void createHistoryTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_HISTORY + " (" +
                COL_HISTORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_HISTORY_ITEM_ID + " INTEGER, " +
                COL_HISTORY_ITEM_NAME + " TEXT, " +
                COL_HISTORY_ACTION + " TEXT, " +
                COL_OLD_QUANTITY + " INTEGER, " +
                COL_NEW_QUANTITY + " INTEGER, " +
                COL_HISTORY_TIMESTAMP + " TEXT DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (" + COL_HISTORY_ITEM_ID + ") REFERENCES " +
                TABLE_INVENTORY + "(" + COL_ITEM_ID + ") ON DELETE SET NULL)");
    }

    // Creates indexes for common inventory queries.
    private void createIndexes(SQLiteDatabase db) {
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_inventory_name " +
                        "ON " + TABLE_INVENTORY + " (" +
                        COL_ITEM_NAME + " COLLATE NOCASE)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_inventory_quantity " +
                        "ON " + TABLE_INVENTORY + " (" +
                        COL_ITEM_QTY + ")"
        );
    }

    // Rebuilds the history table to add the foreign key.
    private void migrateHistoryTable(SQLiteDatabase db) {

        String newTable = TABLE_HISTORY + "_new";

        db.execSQL("CREATE TABLE " + newTable + " (" +
                COL_HISTORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_HISTORY_ITEM_ID + " INTEGER, " +
                COL_HISTORY_ITEM_NAME + " TEXT, " +
                COL_HISTORY_ACTION + " TEXT, " +
                COL_OLD_QUANTITY + " INTEGER, " +
                COL_NEW_QUANTITY + " INTEGER, " +
                COL_HISTORY_TIMESTAMP + " TEXT DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (" + COL_HISTORY_ITEM_ID + ") REFERENCES " +
                TABLE_INVENTORY + "(" + COL_ITEM_ID + ") ON DELETE SET NULL)");

        // Preserve existing history records.
        // Clear item IDs that no longer exist in inventory.
        db.execSQL(
                "INSERT INTO " + newTable + " (" +
                        COL_HISTORY_ID + ", " +
                        COL_HISTORY_ITEM_ID + ", " +
                        COL_HISTORY_ITEM_NAME + ", " +
                        COL_HISTORY_ACTION + ", " +
                        COL_OLD_QUANTITY + ", " +
                        COL_NEW_QUANTITY + ", " +
                        COL_HISTORY_TIMESTAMP + ") " +
                        "SELECT " +
                        COL_HISTORY_ID + ", " +
                        "CASE WHEN EXISTS (" +
                        "SELECT 1 FROM " + TABLE_INVENTORY +
                        " WHERE " + TABLE_INVENTORY + "." + COL_ITEM_ID +
                        " = " + TABLE_HISTORY + "." + COL_HISTORY_ITEM_ID +
                        ") THEN " + COL_HISTORY_ITEM_ID + " ELSE NULL END, " +
                        COL_HISTORY_ITEM_NAME + ", " +
                        COL_HISTORY_ACTION + ", " +
                        COL_OLD_QUANTITY + ", " +
                        COL_NEW_QUANTITY + ", " +
                        COL_HISTORY_TIMESTAMP +
                        " FROM " + TABLE_HISTORY
        );

        db.execSQL("DROP TABLE " + TABLE_HISTORY);

        db.execSQL(
                "ALTER TABLE " + newTable +
                        " RENAME TO " + TABLE_HISTORY
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            createHistoryTable(db);
        }

        if (oldVersion < 4) {
            createIndexes(db);
        }

        if (oldVersion < 6) {
            migrateHistoryTable(db);
        }
    }

    // Records an inventory action in the history table.
    private boolean recordHistory(
            SQLiteDatabase db,
            int itemId,
            String itemName,
            String action,
            Integer oldQuantity,
            Integer newQuantity) {

        ContentValues values = new ContentValues();
        values.put(COL_HISTORY_ITEM_ID, itemId);
        values.put(COL_HISTORY_ITEM_NAME, itemName);
        values.put(COL_HISTORY_ACTION, action);

        if (oldQuantity == null) {
            values.putNull(COL_OLD_QUANTITY);
        } else {
            values.put(COL_OLD_QUANTITY, oldQuantity);
        }

        if (newQuantity == null) {
            values.putNull(COL_NEW_QUANTITY);
        } else {
            values.put(COL_NEW_QUANTITY, newQuantity);
        }

        return db.insert(TABLE_HISTORY, null, values) != -1;
    }

    public boolean validateUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_USERS +
                        " WHERE " + COL_USERNAME + "=? AND " +
                        COL_PASSWORD + "=?",
                new String[]{username, password})) {

            return cursor.moveToFirst();
        }
    }

    public boolean createUser(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_USERNAME, username);
        values.put(COL_PASSWORD, password);

        return db.insert(TABLE_USERS, null, values) != -1;
    }

    public boolean addItem(String name, int quantity, String category) {
        SQLiteDatabase db = this.getWritableDatabase();
        boolean success = false;

        db.beginTransaction();

        try {
            ContentValues values = new ContentValues();
            values.put(COL_ITEM_NAME, name);
            values.put(COL_ITEM_QTY, quantity);
            values.put(COL_ITEM_CATEGORY, category);

            long itemId = db.insert(TABLE_INVENTORY, null, values);

            if (itemId != -1) {
                success = recordHistory(
                        db,
                        (int) itemId,
                        name,
                        "ADDED",
                        null,
                        quantity
                );
            }

            if (success) {
                db.setTransactionSuccessful();
            }

        } finally {
            db.endTransaction();
        }

        return success;
    }

    // Checks for duplicate item names without regard to capitalization.
    public boolean itemNameExists(String name, int excludedItemId) {
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM " + TABLE_INVENTORY +
                        " WHERE " + COL_ITEM_NAME + " = ? COLLATE NOCASE" +
                        " AND " + COL_ITEM_ID + " != ?" +
                        " LIMIT 1",
                new String[]{
                        name.trim(),
                        String.valueOf(excludedItemId)
                })) {

            return cursor.moveToFirst();
        }
    }

    public ArrayList<InventoryItem> getAllItems() {
        ArrayList<InventoryItem> items = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_INVENTORY,
                null,
                null,
                null,
                null,
                null,
                null)) {

            if (cursor.moveToFirst()) {
                do {
                    int id = cursor.getInt(
                            cursor.getColumnIndexOrThrow(COL_ITEM_ID));

                    String name = cursor.getString(
                            cursor.getColumnIndexOrThrow(COL_ITEM_NAME));

                    int quantity = cursor.getInt(
                            cursor.getColumnIndexOrThrow(COL_ITEM_QTY));

                    String category = cursor.getString(
                            cursor.getColumnIndexOrThrow(COL_ITEM_CATEGORY));

                    items.add(new InventoryItem(id, name, quantity, category));

                } while (cursor.moveToNext());
            }
        }

        return items;
    }

    // Retrieves items that have reached the low-stock threshold.
    public ArrayList<InventoryItem> getLowStockItems() {
        ArrayList<InventoryItem> lowStockItems = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_INVENTORY,
                null,
                COL_ITEM_QTY + " <= ?",
                new String[]{String.valueOf(LOW_STOCK_THRESHOLD)},
                null,
                null,
                COL_ITEM_NAME + " ASC")) {

            if (cursor.moveToFirst()) {
                do {
                    int id = cursor.getInt(
                            cursor.getColumnIndexOrThrow(COL_ITEM_ID));

                    String name = cursor.getString(
                            cursor.getColumnIndexOrThrow(COL_ITEM_NAME));

                    int quantity = cursor.getInt(
                            cursor.getColumnIndexOrThrow(COL_ITEM_QTY));

                    String category = cursor.getString(
                            cursor.getColumnIndexOrThrow(COL_ITEM_CATEGORY));

                    lowStockItems.add(
                            new InventoryItem(id, name, quantity, category));

                } while (cursor.moveToNext());
            }
        }

        return lowStockItems;
    }

    public boolean deleteItem(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        boolean success = false;

        db.beginTransaction();

        try {
            String itemName = null;
            Integer oldQuantity = null;

            try (Cursor cursor = db.query(
                    TABLE_INVENTORY,
                    new String[]{COL_ITEM_NAME, COL_ITEM_QTY},
                    COL_ITEM_ID + "=?",
                    new String[]{String.valueOf(id)},
                    null,
                    null,
                    null)) {

                if (cursor.moveToFirst()) {
                    itemName = cursor.getString(0);
                    oldQuantity = cursor.getInt(1);
                }
            }

            if (itemName != null) {

                // Record deletion before removing the inventory row.
                boolean historySaved = recordHistory(
                        db,
                        id,
                        itemName,
                        "DELETED",
                        oldQuantity,
                        null
                );

                if (historySaved) {
                    int rowsDeleted = db.delete(
                            TABLE_INVENTORY,
                            COL_ITEM_ID + "=?",
                            new String[]{String.valueOf(id)}
                    );

                    success = rowsDeleted > 0;
                }
            }

            if (success) {
                db.setTransactionSuccessful();
            }

        } finally {
            db.endTransaction();
        }

        return success;
    }

    public boolean updateItem(
            int id, String name, int quantity, String category) {

        SQLiteDatabase db = this.getWritableDatabase();
        boolean success = false;

        db.beginTransaction();

        try {
            String oldName = null;
            Integer oldQuantity = null;

            try (Cursor cursor = db.query(
                    TABLE_INVENTORY,
                    new String[]{COL_ITEM_NAME, COL_ITEM_QTY},
                    COL_ITEM_ID + "=?",
                    new String[]{String.valueOf(id)},
                    null,
                    null,
                    null)) {

                if (cursor.moveToFirst()) {
                    oldName = cursor.getString(0);
                    oldQuantity = cursor.getInt(1);
                }
            }

            if (oldName != null) {
                ContentValues values = new ContentValues();
                values.put(COL_ITEM_NAME, name);
                values.put(COL_ITEM_QTY, quantity);
                values.put(COL_ITEM_CATEGORY, category);

                int rowsUpdated = db.update(
                        TABLE_INVENTORY,
                        values,
                        COL_ITEM_ID + "=?",
                        new String[]{String.valueOf(id)}
                );

                if (rowsUpdated > 0) {
                    success = recordHistory(
                            db,
                            id,
                            name,
                            "UPDATED",
                            oldQuantity,
                            quantity
                    );
                }
            }

            if (success) {
                db.setTransactionSuccessful();
            }

        } finally {
            db.endTransaction();
        }

        return success;
    }
}
