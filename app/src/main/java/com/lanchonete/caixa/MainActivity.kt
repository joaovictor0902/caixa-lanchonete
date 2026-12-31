package com.lanchonete.caixa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.lanchonete.caixa.data.AppDatabase
import com.lanchonete.caixa.data.CaixaRepositoryImpl
import com.lanchonete.caixa.ui.CaixaApp
import com.lanchonete.caixa.ui.CaixaViewModel
import com.lanchonete.caixa.ui.theme.CaixaLanchoneteTheme
import com.lanchonete.caixa.update.AppUpdater

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = CaixaRepositoryImpl(db)
        val viewModel = ViewModelProvider(
            this,
            CaixaViewModel.factory(repository, AppUpdater(applicationContext))
        )[CaixaViewModel::class.java]

        setContent {
            CaixaLanchoneteTheme {
                CaixaApp(viewModel = viewModel)
            }
        }
    }
}
