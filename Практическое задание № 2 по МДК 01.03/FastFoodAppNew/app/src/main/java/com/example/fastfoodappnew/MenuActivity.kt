package com.example.fastfoodappnew

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MenuActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: MenuAdapter
    private lateinit var tvCartSummary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        databaseHelper = DatabaseHelper(this)

        val rvMenu = findViewById<RecyclerView>(R.id.rvMenu)
        val btnGoToCart = findViewById<Button>(R.id.btnGoToCart)
        val tvUserLogin = findViewById<TextView>(R.id.tvUserLogin)

        tvCartSummary = findViewById(R.id.tvCartSummary)

        val login = intent.getStringExtra(
            LoginActivity.EXTRA_LOGIN
        ).orEmpty()

        if (login.isEmpty()) {
            tvUserLogin.visibility = View.GONE
        } else {
            tvUserLogin.text = getString(
                R.string.user_greeting,
                login
            )
        }

        adapter = MenuAdapter(
            items = emptyList(),
            onAddClick = { product ->
                CartManager.addProduct(product)

                Toast.makeText(
                    this,
                    getString(
                        R.string.toast_added_format,
                        product.name
                    ),
                    Toast.LENGTH_SHORT
                ).show()

                updateCartSummary()
            }
        )

        rvMenu.layoutManager = LinearLayoutManager(this)
        rvMenu.adapter = adapter

        // Загружаем блюда из SQLite.
        adapter.updateList(databaseHelper.getMenu())

        btnGoToCart.setOnClickListener {
            val intent = Intent(
                this,
                CartActivity::class.java
            )
            startActivity(intent)
        }

        updateCartSummary()
    }

    override fun onResume() {
        super.onResume()
        updateCartSummary()
    }

    override fun onDestroy() {
        databaseHelper.close()
        super.onDestroy()
    }

    private fun updateCartSummary() {
        val itemCount = CartManager.getItemCount()

        if (itemCount == 0) {
            tvCartSummary.text = getString(
                R.string.cart_summary_empty
            )
        } else {
            tvCartSummary.text = getString(
                R.string.cart_summary_format,
                itemCount,
                CartManager.getTotalPrice()
            )
        }
    }
}