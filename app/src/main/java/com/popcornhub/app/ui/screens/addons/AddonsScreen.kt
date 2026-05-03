package com.popcornhub.app.ui.screens.addons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.DrawerValue
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.ModalDrawer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.rememberDrawerState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.popcornhub.app.data.DataStoreManager
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.data.addon.Addon
import com.popcornhub.app.data.addon.AddonManager
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.ui.components.BackgroundWrapper
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.launch

@Composable
fun AddonsScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    
    var manifestUrl by remember { mutableStateOf("") }
    var isAdding by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var torboxApiKey by remember { mutableStateOf("") }
    var isSavingKey by remember { mutableStateOf(false) }
    
    val addons = remember { mutableStateListOf<Addon>() }
    
    // Initialize AddonManager and refresh addons list
    LaunchedEffect(Unit) {
        AddonManager.init(context)
        val loadedAddons = AddonManager.getAddons()
        println("AddonsScreen: AddonManager returned ${loadedAddons.size} addons")
        loadedAddons.forEach { println("AddonsScreen: - ${it.manifest.name}") }
        addons.clear()
        addons.addAll(loadedAddons)
        println("AddonsScreen: UI addons list now has ${addons.size} items")
        
        // Load TorBox API key
        val dataStoreManager = DataStoreManager(context)
        torboxApiKey = dataStoreManager.torboxApiKey.first()
    }
    
    fun addAddon() {
        if (manifestUrl.isBlank()) {
            errorMessage = "Please enter a manifest URL"
            return
        }
        
        // Normalize URL - ensure it ends with /manifest.json
        var normalizedUrl = manifestUrl.trim()
        if (!normalizedUrl.endsWith("/manifest.json")) {
            if (normalizedUrl.endsWith("/")) {
                normalizedUrl += "manifest.json"
            } else {
                normalizedUrl += "/manifest.json"
            }
        }
        
        isAdding = true
        errorMessage = null
        successMessage = null
        
        coroutineScope.launch {
            try {
                println("AddonsScreen: Fetching manifest from: $normalizedUrl")
                val manifest = StremioApi.getManifest(normalizedUrl)
                println("AddonsScreen: Manifest loaded - Name: ${manifest.name}, ID: ${manifest.id}")
                println("AddonsScreen: Resources: ${manifest.resources}")
                
                val added = AddonManager.addAddon(normalizedUrl, manifest)
                
                if (added) {
                    successMessage = "Addon '${manifest.name}' added successfully!"
                    manifestUrl = ""
                    addons.clear()
                    addons.addAll(AddonManager.getAddons())
                } else {
                    errorMessage = "Addon already installed"
                }
            } catch (e: Exception) {
                println("AddonsScreen: Error adding addon: ${e.message}")
                e.printStackTrace()
                val errorMsg = when {
                    e.message?.contains("HTML instead of JSON", true) == true -> "Invalid addon URL. The server returned a webpage instead of manifest data."
                    e.message?.contains("Unable to resolve host", true) == true -> "Cannot connect to server. Check the URL."
                    e.message?.contains("timeout", true) == true -> "Connection timed out. Try again."
                    e.message?.contains("404", true) == true -> "Manifest not found. Check the URL."
                    e.message?.contains("IllegalStateException", true) == true -> "Invalid JSON response from server. The addon may be down or incompatible."
                    e.message?.contains("JSON", true) == true -> "Invalid manifest format. The addon may be incompatible."
                    else -> "Failed to add addon: ${e.message}"
                }
                errorMessage = errorMsg
            } finally {
                isAdding = false
            }
        }
    }
    
    fun removeAddon(addon: Addon) {
        coroutineScope.launch {
            try {
                AddonManager.removeAddon(addon.manifestUrl)
                addons.remove(addon)
                successMessage = "Addon removed successfully"
            } catch (e: Exception) {
                errorMessage = "Failed to remove addon: ${e.message}"
            }
        }
    }
    
    fun toggleAddon(addon: Addon) {
        coroutineScope.launch {
            try {
                AddonManager.toggleAddon(addon.manifestUrl, !addon.isEnabled)
                val index = addons.indexOf(addon)
                if (index >= 0) {
                    addons[index] = addon.copy(isEnabled = !addon.isEnabled)
                }
            } catch (e: Exception) {
                errorMessage = "Failed to toggle addon: ${e.message}"
            }
        }
    }
    
    fun saveTorBoxApiKey() {
        if (torboxApiKey.isBlank()) {
            errorMessage = "Please enter an API key"
            return
        }
        isSavingKey = true
        coroutineScope.launch {
            try {
                val dataStoreManager = DataStoreManager(context)
                dataStoreManager.saveTorboxApiKey(torboxApiKey.trim())
                successMessage = "TorBox API key saved successfully"
            } catch (e: Exception) {
                errorMessage = "Failed to save API key: ${e.message}"
            } finally {
                isSavingKey = false
            }
        }
    }

    BackgroundWrapper {
        ModalDrawer(
            drawerState = drawerState,
            drawerContent = {
                // Reuse DrawerContent from HomeScreen or create a simple one
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .background(Color(0xFF0A0A0A))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Menu",
                        color = Orange,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    // Simple navigation items
                    DrawerItem("Home", navController, "home", drawerState)
                    DrawerItem("Discover", navController, "discover", drawerState)
                    DrawerItem("Search", navController, "search", drawerState)
                    DrawerItem("Library", navController, "library", drawerState)
                    DrawerItem("Addons", navController, "addons", drawerState)
                    DrawerItem("Settings", navController, "settings", drawerState)
                }
            },
            drawerBackgroundColor = Color(0xFF0A0A0A),
            gesturesEnabled = true
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header matching HomeScreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp, 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { coroutineScope.launch { drawerState.open() } }
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.popcornhub_logo),
                        contentDescription = null,
                        modifier = Modifier.size(100.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { navController.navigate("search") }
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        Text(
                            text = "Addons",
                            color = Orange,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp, bottom = 16.dp)
                        )
                    }
            
            // Add addon section
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF1E1E1E),
                    elevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Add Stremio Addon",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter the addon base URL (will auto-add /manifest.json)",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = manifestUrl,
                            onValueChange = {
                                manifestUrl = it
                                errorMessage = null
                            },
                            label = { Text("Manifest URL", color = Color.Gray) },
                            placeholder = { Text("https://example.com/addon", color = Color(0xFF666666)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                textColor = Color.White,
                                cursorColor = Orange,
                                focusedBorderColor = Orange,
                                unfocusedBorderColor = Color.Gray,
                                unfocusedLabelColor = Color.Gray
                            ),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { addAddon() },
                            enabled = !isAdding && manifestUrl.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = Orange,
                                contentColor = Color.White,
                                disabledBackgroundColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isAdding) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Addon")
                            }
                        }
                    }
                }
            }

            // Error message
            errorMessage?.let { error ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        backgroundColor = Color(0xFF3D1A1A),
                        elevation = 0.dp
                    ) {
                        Text(
                            text = error,
                            color = Color(0xFFFF6B6B),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            
            // Success message
            successMessage?.let { success ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        backgroundColor = Color(0xFF1A3D1A),
                        elevation = 0.dp
                    ) {
                        Text(
                            text = success,
                            color = Color(0xFF6BFF6B),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            
            // Installed addons
            item {
                Text(
                    text = "Installed Addons",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp, top = 16.dp, bottom = 8.dp)
                )
            }
            
            if (addons.isEmpty()) {
                println("AddonsScreen: UI showing empty state")
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No addons installed",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                println("AddonsScreen: UI showing ${addons.size} addon cards")
                items(addons) { addon ->
                    println("AddonsScreen: Rendering card for ${addon.manifest.name}")
                    InstalledAddonCard(
                        addon = addon,
                        onToggle = { toggleAddon(addon) },
                        onRemove = { removeAddon(addon) }
                    )
                }
            }
            
            // TorBox API Key section (footer)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF1E1E1E),
                    elevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "TorBox API Key",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter your TorBox API key for torrent downloads",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = torboxApiKey,
                            onValueChange = {
                                torboxApiKey = it
                                errorMessage = null
                            },
                            label = { Text("API Key", color = Color.Gray) },
                            placeholder = { Text("Enter your API key", color = Color(0xFF666666)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                textColor = Color.White,
                                cursorColor = Orange,
                                focusedBorderColor = Orange,
                                unfocusedBorderColor = Color.Gray,
                                unfocusedLabelColor = Color.Gray
                            ),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { saveTorBoxApiKey() },
                            enabled = !isSavingKey && torboxApiKey.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = Orange,
                                contentColor = Color.White,
                                disabledBackgroundColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isSavingKey) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text("Save API Key")
                            }
                        }
                    }
                }
            }
        }
        }
    }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    navController: NavController,
    route: String,
    drawerState: DrawerState
) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route ?: ""
    val isSelected = currentRoute == route
    
    val scope = rememberCoroutineScope()
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                scope.launch { drawerState.close() }
                navController.navigate(route)
            }
            .background(
                if (isSelected) Orange.copy(alpha = 0.2f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Orange else Color.White,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun InstalledAddonCard(
    addon: Addon,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = Color(0xFF1E1E1E),
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = addon.manifest.name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = addon.manifest.description ?: "No description",
                        color = Color(0xFFB3B3B3),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Version: ${addon.manifest.version}",
                        color = Color(0xFF666666),
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = addon.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Orange,
                        checkedTrackColor = Orange.copy(alpha = 0.5f),
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color.Gray.copy(alpha = 0.5f)
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show resources
                addon.manifest.resources?.let { resources ->
                    resources.forEach { resource ->
                        val resourceName = when (resource) {
                            is String -> resource
                            is com.google.gson.JsonObject -> resource.get("name")?.asString ?: "Unknown"
                            else -> "Unknown"
                        }
                        Card(
                            shape = RoundedCornerShape(4.dp),
                            backgroundColor = if (addon.isEnabled) Orange.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f),
                            elevation = 0.dp
                        ) {
                            Text(
                                text = resourceName,
                                color = if (addon.isEnabled) Orange else Color.Gray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Remove button
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = Color(0xFFFF6B6B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
