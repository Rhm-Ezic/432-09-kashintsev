package com.example.fastfoodappnew

import android.content.ContentValues
import android.content.Context
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    private val appContext = context.applicationContext

    companion object {
        private const val DATABASE_NAME = "fastfood_delivery.db"
        private const val DATABASE_VERSION = 1
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Таблица с блюдами.
        db.execSQL(
            """
            CREATE TABLE menu_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                price INTEGER NOT NULL,
                description TEXT NOT NULL,
                image_name TEXT NOT NULL
            )
            """.trimIndent()
        )

        // Таблица с оформленными заказами.
        db.execSQL(
            """
            CREATE TABLE orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                created_at TEXT NOT NULL,
                total_price INTEGER NOT NULL
            )
            """.trimIndent()
        )

        // Таблица с позициями внутри заказов.
        db.execSQL(
            """
            CREATE TABLE order_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                order_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                product_price INTEGER NOT NULL,
                quantity INTEGER NOT NULL,
                FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        addInitialMenu(db)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS order_items")
        db.execSQL("DROP TABLE IF EXISTS orders")
        db.execSQL("DROP TABLE IF EXISTS menu_items")
        onCreate(db)
    }

    private fun addInitialMenu(db: SQLiteDatabase) {
        insertMenuItem(
            db = db,
            nameResource = R.string.product_burger_name,
            price = 299,
            descriptionResource = R.string.product_burger_description,
            imageName = "burger"
        )

        insertMenuItem(
            db = db,
            nameResource = R.string.product_cheeseburger_name,
            price = 329,
            descriptionResource = R.string.product_cheeseburger_description,
            imageName = "cheeseburger"
        )

        insertMenuItem(
            db = db,
            nameResource = R.string.product_pepperoni_name,
            price = 499,
            descriptionResource = R.string.product_pepperoni_description,
            imageName = "pepperoni"
        )

        insertMenuItem(
            db = db,
            nameResource = R.string.product_margherita_name,
            price = 449,
            descriptionResource = R.string.product_margherita_description,
            imageName = "margherita"
        )

        insertMenuItem(
            db = db,
            nameResource = R.string.product_fries_name,
            price = 149,
            descriptionResource = R.string.product_fries_description,
            imageName = "fries"
        )

        insertMenuItem(
            db = db,
            nameResource = R.string.product_cola_name,
            price = 99,
            descriptionResource = R.string.product_cola_description,
            imageName = "cola"
        )
    }

    private fun insertMenuItem(
        db: SQLiteDatabase,
        nameResource: Int,
        price: Int,
        descriptionResource: Int,
        imageName: String
    ) {
        val values = ContentValues().apply {
            put("name", appContext.getString(nameResource))
            put("price", price)
            put(
                "description",
                appContext.getString(descriptionResource)
            )
            put("image_name", imageName)
        }

        db.insert("menu_items", null, values)
    }

    fun getMenu(): List<Product> {
        val products = mutableListOf<Product>()
        val db = readableDatabase

        val cursor = db.query(
            "menu_items",
            null,
            null,
            null,
            null,
            null,
            "id ASC"
        )

        cursor.use {
            while (it.moveToNext()) {
                val product = Product(
                    id = it.getInt(
                        it.getColumnIndexOrThrow("id")
                    ),
                    name = it.getString(
                        it.getColumnIndexOrThrow("name")
                    ),
                    price = it.getInt(
                        it.getColumnIndexOrThrow("price")
                    ),
                    description = it.getString(
                        it.getColumnIndexOrThrow("description")
                    ),
                    imageName = it.getString(
                        it.getColumnIndexOrThrow("image_name")
                    )
                )

                products.add(product)
            }
        }

        return products
    }

    fun saveOrder(
        items: List<CartItem>,
        totalPrice: Int
    ): Boolean {
        if (items.isEmpty()) {
            return false
        }

        val db = writableDatabase
        db.beginTransaction()

        return try {
            val orderValues = ContentValues().apply {
                put("created_at", getCurrentDateTime())
                put("total_price", totalPrice)
            }

            val orderId = db.insert(
                "orders",
                null,
                orderValues
            )

            if (orderId == -1L) {
                false
            } else {
                var saveSuccessful = true

                for (item in items) {
                    val itemValues = ContentValues().apply {
                        put("order_id", orderId)
                        put("product_name", item.product.name)
                        put("product_price", item.product.price)
                        put("quantity", item.quantity)
                    }

                    val itemId = db.insert(
                        "order_items",
                        null,
                        itemValues
                    )

                    if (itemId == -1L) {
                        saveSuccessful = false
                        break
                    }
                }

                if (saveSuccessful) {
                    db.setTransactionSuccessful()
                }

                saveSuccessful
            }
        } catch (_: SQLException) {
            false
        } finally {
            db.endTransaction()
        }
    }

    private fun getCurrentDateTime(): String {
        val formatter = SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            Locale.US
        )

        return formatter.format(Date())
    }
}