package com.example.androidmodernlab.case17
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
class Case17Activity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent {
  MaterialTheme { Surface(Modifier.fillMaxSize()) { AdaptiveCatalogScreen() } }
 } }
}
private data class AdaptiveProduct(val id: String, val title: String)
@Composable fun AdaptiveCatalogScreen() {
 val products = remember { (1..20).map { AdaptiveProduct("product-$it", "Adaptive product $it") } }
 var selectedId by rememberSaveable { mutableStateOf(products.first().id) }
 var compactDetail by rememberSaveable { mutableStateOf(false) }
 val selected = products.firstOrNull { it.id == selectedId } ?: products.first()
 BoxWithConstraints(Modifier.fillMaxSize()) {
  if (maxWidth >= 600.dp) {
   Row(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f)) { items(products, key = { it.id }) { product ->
     Button(onClick = { selectedId = product.id }, modifier = Modifier.fillMaxWidth().padding(4.dp)) { Text(product.title) }
    } }
    Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
     Text("List-detail layout", style = MaterialTheme.typography.headlineSmall)
     Text("Selected: ${selected.title}")
    }
   }
  } else if (compactDetail) {
   Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Button(onClick = { compactDetail = false }) { Text("Back to list") }
    Text(selected.title, style = MaterialTheme.typography.headlineSmall)
    Text("Stable ID: ${selected.id}")
   }
  } else {
   Column(Modifier.fillMaxSize()) {
    Text("Compact product list", Modifier.padding(16.dp))
    LazyColumn { items(products, key = { it.id }) { product ->
     Button(onClick = { selectedId = product.id; compactDetail = true }, modifier = Modifier.fillMaxWidth().padding(4.dp)) { Text(product.title) }
    } }
   }
  }
 }
}
