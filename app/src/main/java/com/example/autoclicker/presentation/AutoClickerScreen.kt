package com.example.autoclicker.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable


@Composable
fun AutoClickerScreen(viewModel: AutoClickViewModel) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(Screen.AutoClicker) }

    var isClicking by remember { mutableStateOf(false) }


    Scaffold(
        topBar = { TopAppBarView() },
        bottomBar = {
            Box(modifier = Modifier
                .height(85.dp)
            ) { // Set desired height here
                NavigationBar {
                    Screen.entries.forEach { screenItem ->
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = when (screenItem) {
                                        Screen.AutoClicker -> Icons.Default.Home
                                        Screen.Script -> Icons.Default.Edit
                                        Screen.Settings -> Icons.Default.Settings
                                    },
                                    contentDescription = screenItem.name
                                )
                            },
                            label = { Text(screenItem.name) },
                            selected = currentScreen == screenItem,
                            onClick = { currentScreen = screenItem }
                        )
                    }
                }
            }
        }

    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (currentScreen) {
                Screen.AutoClicker -> {
                    AutoClickerMainContent(
                        context = context,
                        isClicking = isClicking,
                        onStartClicking = {

                            isClicking = true
                            viewModel.toggleClicking(context)
                        },
                        onStopClicking = {
                            isClicking = false
                            Toast.makeText(context, "Clicking stopped", Toast.LENGTH_SHORT).show()
                            viewModel.toggleClicking(context)
                        },
                        onGrantPermission = {
                            openAccessibilitySettings(context)
                        }
                    )
                }

                Screen.Script -> ScriptScreen()
                Screen.Settings -> SettingsScreen()
            }
        }
    }
}



fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(intent)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarView() {
    SmallTopAppBar(
        title = {
            Text("Auto Clicker")
        },
        actions = {
            IconButton(onClick = { /* TODO: Handle icon 1 action */ }) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
            }
            IconButton(onClick = { /* TODO: Handle icon 2 action */ }) {
                Icon(Icons.Default.Notifications, contentDescription = "Edit", tint = Color.White)
            }
            IconButton(onClick = { /* TODO: Handle icon 3 action */ }) {
                Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White)
            }
            IconButton(onClick = { /* TODO: Handle icon 4 action */ }) {
                Icon(Icons.Default.Star,
                    contentDescription = "Home",
                    tint = Color.Yellow)
            }
        },
        colors = TopAppBarDefaults.smallTopAppBarColors(
            containerColor = Color(0xFF4CAF50),
            titleContentColor = Color.White
        )
    )
}
@Composable
fun AutoClickerMainContent(
    context: Context,
    isClicking: Boolean,
    onStartClicking: () -> Unit,
    onStopClicking: () -> Unit,
    onGrantPermission: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Gray) // Set your desired background color here
            .padding(16.dp) // Optional padding
    ) {
        val scrollState = rememberScrollState()


        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (!Settings.canDrawOverlays(context)) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + context.packageName)
                        )
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else {
                        if (isClicking) onStopClicking() else onStartClicking()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.size(260.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50),
                    contentColor = Color.White
                )
            ) {
                Text(if (isClicking) "Stop" else "Start", fontSize = 80.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(onClick = { onGrantPermission() }) {
                Text("Grant Accessibility Permission")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                Box(
                    modifier = Modifier
                        .height(70.dp)
                        .width(380.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.LightGray)
                ) {
                    SingleRow(
                        onTutorialClick = { },
                        onPermissionsClick = { },
                        onFaqClick = { }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                Box(
                    modifier = Modifier
                        .height(150.dp)
                        .width(380.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.LightGray)
                ) {
                    DoubleRow(
                        onCustomizationClick = {},
                        onIconSkinsClick = { },
                        onCpsTestClick = {},
                        onTimerStartClick = {},
                        onAutoStartClick = {},
                        onMyClickingJourneyClick = {}
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                PremiumSettings()
            }
            Spacer(modifier = Modifier.height(24.dp))

            Row {
                AntiDetection()
            }
            Spacer(modifier = Modifier.height(24.dp))

            Row {
                UpgradeToMembershipCard()
            }
        }

    }
}

@Composable
fun SingleRow(
    onTutorialClick: () -> Unit,
    onPermissionsClick: () -> Unit,
    onFaqClick: () -> Unit
) {
    val items = listOf(
        Triple(Icons.Default.AccountBox, "Tutorial", onTutorialClick),
        Triple(Icons.Default.Settings, "Permissions", onPermissionsClick),
        Triple(Icons.Default.Info, "FAQ", onFaqClick)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(Color.LightGray),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (icon, label, onClick) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .wrapContentSize()
            ) {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(24.dp),
                        tint = Color.Black
                    )
                }
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun DoubleRow(
    onCustomizationClick: () -> Unit,
    onIconSkinsClick: () -> Unit,
    onCpsTestClick: () -> Unit,
    onTimerStartClick: () -> Unit,
    onAutoStartClick: () -> Unit,
    onMyClickingJourneyClick: () -> Unit
) {
    val items = listOf(
        Triple(Icons.Default.AccountBox, "Customization", onCustomizationClick),
        Triple(Icons.Default.Settings, "Icon Skins", onIconSkinsClick),
        Triple(Icons.Default.Info, "CPS Test", onCpsTestClick),
        Triple(Icons.Default.AccountBox, "Timer Start", onTimerStartClick),
        Triple(Icons.Default.Settings, "Auto Start", onAutoStartClick),
        Triple(Icons.Default.Info, "My Clicking Journey", onMyClickingJourneyClick)
    )

    val firstRowItems = items.take(3)
    val secondRowItems = items.drop(3)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            firstRowItems.forEach { (icon, label, onClick) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                ) {
                    IconButton(
                        onClick = onClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(24.dp),
                            tint = Color.Black
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }
            }
        }


        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            secondRowItems.forEach { (icon, label, onClick) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                ) {
                    IconButton(
                        onClick = onClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(24.dp),
                            tint = Color.Black
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

data class PremiumSetting(
    val title: String,
    val subtitle: String? = null
)

@Composable
fun PremiumSettings() {
    val premiumSettings = listOf(
        PremiumSetting("Game Mode", "Only Show Start/Pause Button during Runtime"),
        PremiumSetting("Script Timer", "Record script runtime, loop count, and gesture progress"),
        PremiumSetting("One-click script switch", "Switch scripts through the sidebar during runtime"),
        PremiumSetting("Folded Controller Bar", "Auto-collapsing Menu Bar during Runtime"),
        PremiumSetting("Horizontal Controller Bar")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()

    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.LightGray,
                    RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "Premium Settings \uD83C\uDF1F",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            premiumSettings.forEach { setting ->
                var isChecked by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = setting.title,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black
                        )
                        setting.subtitle?.let {
                            Text(
                                text = it,
                                fontSize = 13.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Switch(
                        checked = isChecked,
                        onCheckedChange = { isChecked = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun AntiDetection() {
    val setting2 = "Random Click Interval"
    val setting3 = "Random Click Position"

    var isChecked by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.LightGray, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
          Row (modifier = Modifier
              .fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically){
              Text(
                  text = "Anti-Detection \uD83C\uDF1F",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.Black
              )
              Switch(
                  checked = isChecked,
                  onCheckedChange = { isChecked = it },
                  colors = SwitchDefaults.colors(
                      checkedThumbColor = MaterialTheme.colorScheme.primary
                  )
              )
          }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = setting2,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "10ms",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            // Third row wih Text
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = setting3,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "0px",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }


            Button(
                onClick = { /* TODO */ },
                modifier = Modifier
                    .width(180.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
            ) {
                Text("Edit\uD83C\uDF1F")
            }
        }
    }
}

@Composable
fun UpgradeToMembershipCard(
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .width(380.dp) // fixed width
            .padding(vertical = 8.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.LightGray),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left side content
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star, // Change to crown if needed
                        contentDescription = "Membership Icon",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Upgrade to membership",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Close, // Replace with Ad icon if needed
                            contentDescription = "Remove Ads",
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove ADs", fontSize = 12.sp, color = Color.Gray)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Unlock Features",
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock All Features", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Right side arrow
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Arrow Icon",
                tint = Color.Gray,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}






