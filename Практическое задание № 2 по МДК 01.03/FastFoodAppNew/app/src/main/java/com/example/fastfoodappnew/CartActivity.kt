package com.example.fastfoodappnew

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class CartActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: CartAdapter
    private lateinit var rvCart: RecyclerView
    private lateinit var tvEmptyOrder: TextView
    private lateinit var tvTotal: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        databaseHelper = DatabaseHelper(this)

        rvCart = findViewById(R.id.rvCart)
        tvEmptyOrder = findViewById(R.id.tvEmptyOrder)
        tvTotal = findViewById(R.id.tvTotal)

        val btnBack = findViewById<Button>(R.id.btnBack)
        val btnOrder = findViewById<Button>(R.id.btnOrder)

        adapter = CartAdapter(
            items = CartManager.items,
            onQuantityChanged = { cartItem, newQuantity ->
                CartManager.updateQuantity(
                    cartItem.product.id,
                    newQuantity
                )

                adapter.notifyDataSetChanged()
                updateOrderUI()
            }
        )

        rvCart.layoutManager = LinearLayoutManager(this)
        rvCart.adapter = adapter

        // Возврат в меню БЕЗ очистки корзины.
        btnBack.setOnClickListener {
            finish()
        }

        btnOrder.setOnClickListener {
            placeOrder()
        }

        updateOrderUI()
    }

    override fun onResume() {
        super.onResume()
        adapter.notifyDataSetChanged()
        updateOrderUI()
    }

    override fun onDestroy() {
        databaseHelper.close()
        super.onDestroy()
    }

    private fun updateOrderUI() {
        val isCartEmpty = CartManager.items.isEmpty()

        tvEmptyOrder.visibility = if (isCartEmpty) {
            View.VISIBLE
        } else {
            View.GONE
        }

        rvCart.visibility = if (isCartEmpty) {
            View.GONE
        } else {
            View.VISIBLE
        }

        tvTotal.text = getString(
            R.string.price_format,
            CartManager.getTotalPrice()
        )
    }

    private fun placeOrder() {
        if (CartManager.items.isEmpty()) {
            Toast.makeText(
                this,
                R.string.cart_empty,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Сохраняем сумму ДО очистки корзины.
        val totalPrice = CartManager.getTotalPrice()
        val orderItems = CartManager.getSnapshot()

        val saveSuccessful = databaseHelper.saveOrder(
            items = orderItems,
            totalPrice = totalPrice
        )

        if (!saveSuccessful) {
            Toast.makeText(
                this,
                R.string.order_error,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        Toast.makeText(
            this,
            getString(
                R.string.order_success,
                totalPrice
            ),
            Toast.LENGTH_LONG
        ).show()

        // Корзина очищается только после успешного оформления заказа.
        CartManager.clearCart()
        finish()
    }
}