package com.solar.orientador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.solar.orientador.ui.medir.MedirScreen
import com.solar.orientador.ui.paneles.PanelesScreen
import com.solar.orientador.ui.recomendado.RecomendadoScreen
import com.solar.orientador.ui.theme.OrientadorTheme

private data class Pestana(val titulo: String, val icono: ImageVector)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val pestanas = listOf(
            Pestana("Orientar", Icons.Filled.Explore),
            Pestana("Recomendado", Icons.Filled.CalendarMonth),
            Pestana("Paneles", Icons.Filled.SolarPower),
        )
        setContent {
            OrientadorTheme {
                var actual by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            pestanas.forEachIndexed { i, p ->
                                NavigationBarItem(
                                    selected = actual == i,
                                    onClick = { actual = i },
                                    icon = { Icon(p.icono, contentDescription = null) },
                                    label = { Text(p.titulo) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    val m = Modifier.padding(padding)
                    when (actual) {
                        0 -> MedirScreen(vm, m)
                        1 -> RecomendadoScreen(vm, m)
                        else -> PanelesScreen(vm, m)
                    }
                }
            }
        }
    }
}
