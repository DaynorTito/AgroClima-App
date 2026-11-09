package com.example.agroclima.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.agroclima.demo.CollectionsDemo
import com.example.agroclima.ui.theme.AgroClimaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Activity 1 demo: prints the Kotlin Collections results to Logcat.
        // Filter Logcat by tag "AgroClimaCollections" to see all output.
        CollectionsDemo.run { Log.d("AgroClimaCollections", it) }

        enableEdgeToEdge()
        setContent {
            AgroClimaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    var context = LocalContext.current
    Column (
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Hello $name!")

        Button (
            onClick = {
                context.startActivity(
                    Intent(context, MainListActivity::class.java)
                )
            }
        ) {
            Text("Open plant list")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AgroClimaTheme {
        Greeting("Android")
    }
}