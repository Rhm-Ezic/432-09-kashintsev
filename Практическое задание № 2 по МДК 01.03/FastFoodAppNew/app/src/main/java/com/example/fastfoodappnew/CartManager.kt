package com.example.fastfoodappnew

data class CartItem(
    val product: Product,
    var quantity: Int
)

object CartManager {

    private val _items = mutableListOf<CartItem>()

    val items: List<CartItem>
        get() = _items

    fun addProduct(product: Product) {
        val existingItem = _items.find {
            it.product.id == product.id
        }

        if (existingItem != null) {
            existingItem.quantity += 1
        } else {
            _items.add(
                CartItem(
                    product = product,
                    quantity = 1
                )
            )
        }
    }

    fun updateQuantity(productId: Int, newQuantity: Int) {
        if (newQuantity <= 0) {
            _items.removeAll {
                it.product.id == productId
            }
            return
        }

        val item = _items.find {
            it.product.id == productId
        }

        if (item != null) {
            item.quantity = newQuantity
        }
    }

    fun clearCart() {
        _items.clear()
    }

    fun getTotalPrice(): Int {
        return _items.sumOf {
            it.product.price * it.quantity
        }
    }

    fun getItemCount(): Int {
        return _items.sumOf {
            it.quantity
        }
    }

    // Копия нужна для безопасного сохранения заказа в базу данных.
    fun getSnapshot(): List<CartItem> {
        return _items.map {
            it.copy()
        }
    }
}