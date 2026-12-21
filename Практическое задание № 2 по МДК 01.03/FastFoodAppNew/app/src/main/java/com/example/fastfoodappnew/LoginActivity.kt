package com.example.fastfoodappnew

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LOGIN = "extra_login"
    }

    private lateinit var etLogin: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etLogin = findViewById(R.id.etLogin)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString().trim()

            when {
                login.isEmpty() || password.isEmpty() -> {
                    Toast.makeText(
                        this,
                        R.string.error_empty_fields,
                        Toast.LENGTH_SHORT
                    ).show()
                }

                password.length < 5 -> {
                    Toast.makeText(
                        this,
                        R.string.error_password_length,
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> {
                    val intent = Intent(
                        this,
                        MenuActivity::class.java
                    )

                    intent.putExtra(EXTRA_LOGIN, login)
                    startActivity(intent)
                    finish()
                }
            }
        }
    }
}