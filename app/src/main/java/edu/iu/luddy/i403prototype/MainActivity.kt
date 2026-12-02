package edu.iu.luddy.i403prototype

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import edu.iu.luddy.i403prototype.ui.theme.I403PrototypeTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

data class Step(
    var route: String,
    var distance: Int,
    var direction: String,
    var street: String
)

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val previewStep: MutableState<Step> = remember {
                mutableStateOf(
                    Step(
                        route = "",
                        distance = -1,
                        direction = "",
                        street = ""
                    )
                )
            }

            I403PrototypeTheme {
                // Need to pass context for launching other activities
                Scaffold(
                    topBar = { TopBar(this, "Navigation") { } },
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = { Actions(this, previewStep) }
                ) { innerPadding ->
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Orientator(
                            distance = previewStep.value.distance,
                            direction = previewStep.value.direction,
                            street = previewStep.value.street
                        )
                    }
                }
            }
        }
    }
}

/**
 * Application-wide center-aligned `TopAppBar()` showcasing constant application actions.
 * Such as going back to the previous page (back arrow), settings page (cog), and mute volume.
 * Each page has a title, shown in the center.
 *
 * @param context context of the `MainActivity` (launches intents)
 * @param title the page title
 * @param onNavigate what the back arrow should do (not present on `MainActivity`; `finish()`)
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TopBar(context: Context, title: String, onNavigate: () -> Unit) {
    Column() {
        // Bar
        CenterAlignedTopAppBar(
            title = { Text(title) },
            expandedHeight = 52.dp,
            navigationIcon = {
                if (context !is MainActivity) { // No need to show a back arrow on the `MainActivity`
                    IconButton(
                        onClick = onNavigate,
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.back),
                            contentDescription = "Go Back (Arrow)",
                        )
                    }
                }
            },
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    modifier = Modifier.padding(end = 20.dp)
                ) {
                    // Settings
                    IconButton(
                        onClick = {
                            val intent = Intent(context, Settings::class.java)
                            context.startActivity(intent)
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.settings),
                            contentDescription = "Settings",
                        )
                    }

                    // Mute Toggle
                    IconButton(
                        onClick = {},
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.mute),
                            contentDescription = "Mute",
                        )
                    }
                }
            }
        )

        // Divider
        HorizontalDivider(thickness = 2.dp, color = Color.DarkGray)
    }
}

/**
 * Showcases directions in a huge format for the user. These directions are paired with the distance,
 * direction (plus its word form), and the current street. If the user wishes to an overhead view, they
 * can click the "View Map" button to toggle a map.
 *
 * @param distance numerical feet until the turn
 * @param direction what change of current direction is next (to get onto this road)
 * @param street the street name
 */
@Composable
fun Orientator(distance: Int, direction: String, street: String) {
    val mode = rememberSaveable { mutableIntStateOf(0) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (mode.intValue == 0) Arrangement.SpaceAround else Arrangement.Bottom,
        modifier = Modifier
            .height(620.dp)
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 20.dp) // Margin
            .background(
                color = Color.LightGray,
                shape = RoundedCornerShape(10.dp)
            )
            .paint(
                painter = if (mode.intValue == 0) ColorPainter(Color.Transparent) else painterResource(
                    R.drawable.map_view
                ),
                contentScale = ContentScale.Inside
            )
            .padding(
                start = if (mode.intValue == 0) 20.dp else 20.dp,
                top = if (mode.intValue == 0) 20.dp else 0.dp,
                end = if (mode.intValue == 0) 20.dp else 20.dp,
                bottom = if (mode.intValue == 0) 20.dp else 36.dp
            ) // Actual Padding
    ) {
        if (distance == -1) { // Default state (no route)
            Text(
                text = "No route selected! Please go to the route page and select one.",
                fontSize = 36.sp,
                textAlign = TextAlign.Center,
                lineHeight = 54.sp, // 36 * 1.5
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            if (mode.intValue == 0) {
                Text("${distance}ft • Turn $direction", fontSize = 36.sp)

                Image(
                    painter = painterResource(
                        when (direction.lowercase()) {
                            "left" -> R.drawable.left
                            else -> R.drawable.right
                        }
                    ),
                    contentDescription = "Turn $direction arrow",
                    modifier = Modifier.size(256.dp)
                )

                Text(street, fontSize = 36.sp)
            }

            IconButton(
                onClick = { if (mode.intValue == 0) mode.intValue = 1 else mode.intValue = 0 },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                colors = IconButtonColors(
                    containerColor = Color.Gray,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Gray,
                    disabledContentColor = Color.White
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.map),
                        contentDescription = "Map",
                    )

                    Text(
                        text = if (mode.intValue == 0) "View Map" else "View Directions",
                        fontSize = 32.sp
                    )
                }
            }
        }
    }
}

/**
 * A semi-application-wide `bottomBar` of actions that the user can do main user actions
 * with. Most importantly, with the AI agent (displayed via a popout sheet) which allows
 * the user to converse and make important decisions with. Then, the emergency contacts
 * allowing the user to contact 911, IUPD, family members, and most importantly Prof.
 * James. Lastly is the directions page, which just showcases a summary of turns or
 * the possibility of changing your points (A, B).
 *
 * @param context of the `MainActivity` (launches intents)
 * @param previewStep takes in the `previewStep` (mainly the street name and direction) of the first step in the route
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun Actions(context: Context, previewStep: MutableState<Step>? = null) {
    val showAISheet = rememberSaveable { mutableStateOf(false) }
    val showEmergencyDialog = rememberSaveable { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.SpaceAround,
        modifier = Modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(vertical = 20.dp)
    ) {
        // Emergency Services Dialog Launcher
        ActionButton(0, "Emergency Contacts (Star)") { showEmergencyDialog.value = !showEmergencyDialog.value }

        if (showEmergencyDialog.value) EmergencyDialog() { showEmergencyDialog.value = false }

        // AI Sheet Launcher
        ActionButton(1, "AI Mascot (Robot)") { showAISheet.value = !showAISheet.value }

        if (showAISheet.value) AISheet(onDismiss = { showAISheet.value = false })

        // Directions Page Launcher
        if (context is MainActivity) {
            // Capture (previewStep) data from `Directions.kt`
            val launcher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    // Grab results (from chosen route) and set the previewStep
                    previewStep?.value = Step(
                        route = result.data?.getStringExtra("ROUTE").toString(),
                        distance = result.data?.getIntExtra("DISTANCE", 200) ?: 200,
                        direction = result.data?.getStringExtra("DIRECTION").toString(),
                        street = result.data?.getStringExtra("STREET_NAME").toString()
                    )
                }
            }


            // Launch it
            ActionButton(2, "Navigation (Arrow)") {
                val intent = Intent(context, Directions::class.java).apply {
                    putExtra("ROUTE", previewStep?.value?.route)
                }

                launcher.launch(intent)
            }
        }
    }
}

/**
 * Simple reusable and adaptable button component for user actions.
 * Click events are controlled at the invocation location, to save
 * this from being a massive function.
 *
 * @param type the action type (0: emergency, 1: AI, 2: directions)
 * @param alt the `contentDescription` of the icons
 * @param onClick lambda for determining how to launch the action
 */
@Composable
fun ActionButton(type: Int, alt: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(72.dp)
            .width(if (type == 1) 200.dp else 72.dp),
        colors = IconButtonColors(
            containerColor = if (type == 1) Color(0xFF4287F5) else Color.Transparent,
            contentColor = if (type == 1) Color.White else Color.DarkGray,
            disabledContainerColor = if (type == 1) Color(0xFF4287F5) else Color.Transparent,
            disabledContentColor = if (type == 1) Color.White else Color.DarkGray
        )
    ) {
        Icon(
            painter = painterResource(
                when (type) {
                    0 -> R.drawable.emergency
                    1 -> R.drawable.robot
                    else -> R.drawable.navigation
                }
            ),
            contentDescription = alt,
            modifier = Modifier.size(48.dp)
        )
    }
}

/**
 * Shows the user a bottom sheet of a mock AI conversation (big part of our Wizard of Oz),
 * with a dummy button for voice capture.
 *
 * @param onDismiss toggles a `MutableState<Boolean>` outside this function to handle the visibility state
 */
@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AISheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState( skipPartiallyExpanded = false )

    val chatListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var voiceState by rememberSaveable() { mutableStateOf(false) }
    var voiceCaptureStart by rememberSaveable() { mutableLongStateOf(0) }

    var chats = remember {
        mutableListOf<@Composable () -> Unit>(
            {
                ChatEntry(
                    entity = 0,
                    type = 0,
                    alt = "AI Mascot (Robot)",
                    name = "Mr. James Rouety",
                    text = "Hello! I'm here for you every step of the way. How can I help you navigate today?",
                    voiceDuration = null
                )
            }
        )
    }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            LazyColumn(
                state = chatListState,
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                items(items = chats) { chat ->
                    chat()
                }
            }

            IconButton(
                onClick = {
                    voiceState = true
                    voiceCaptureStart = System.currentTimeMillis()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .fillMaxWidth(),
                colors = IconButtonColors(
                    containerColor = Color(0xFF23873D),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF23873D),
                    disabledContentColor = Color.White
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.waveform),
                        contentDescription = "AI Mascot (Robot)",
                        modifier = Modifier.size(32.dp)
                    )

                    Text("Speak to Mr. James Routey", fontSize = 20.sp)
                }
            }
        }
    }

    if (voiceState) {
        VoiceDialog {
            val duration = (System.currentTimeMillis() - voiceCaptureStart) / 1000
            voiceState = false

            chats.add {
                // You (Voice Captured)
                ChatEntry(
                    entity = 1,
                    type = 1,
                    alt = "You (Person)",
                    name = "You",
                    text = "Voice Captured.",
                    voiceDuration = duration
                )

                // AI/James/Response
                ChatEntry(
                    entity = 0,
                    type = 2,
                    alt = "AI Mascot (Robot)",
                    name = "Mr. James Rouety",
                    text = "",
                    voiceDuration = null
                )
            }

            // Scroll down upon new chats being added
            coroutineScope.launch { chatListState.animateScrollToItem(chats.lastIndex) }
        }
    }
}

/**
 * Chat component to build towards a "mock conversation." Depending on the `entity` it changes
 * the `name` and the icon associated with it. The `text` is what the `entity` says in this
 * conversation.
 *
 * @param entity either the AI (0) or a person (1; you)
 * @param alt the `contentDescription` of the icons
 * @param name the name of the `entity`
 * @param text what the `entity` says
 */
@OptIn(ExperimentalComposeUiApi::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ChatEntry(
    entity: Int,
    type: Int,
    alt: String,
    name: String,
    text: String,
    voiceDuration: Long?
) {
    Column( verticalArrangement = Arrangement.spacedBy(4.dp) ) {
        Row(
            horizontalArrangement = if (entity == 0) Arrangement.Start else Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ordering = listOf<@Composable () -> Unit>(
                    {
                        Icon(
                            painter = painterResource(
                                when(entity) {
                                    0 -> R.drawable.robot
                                    else -> R.drawable.person
                                }
                            ),
                            contentDescription = alt,
                            modifier = Modifier.size(48.dp)
                        )
                    },
                    { Text(name, fontSize = 26.sp) }
                )

                if (entity == 0) ordering.forEach { it() }
                else ordering.reversed().forEach { it() }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = Color.Gray)

        if (type == 0) { // Text
            Text(
                text = text,
                fontSize = 16.sp,
                textAlign = if (entity == 0) TextAlign.Left else TextAlign.Right,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (entity == 0) 6.dp else 0.dp,
                        end = if (entity == 0) 0.dp else 6.dp
                    )
            )
        } else if (type == 1) { // Voice
            Row(
                horizontalArrangement = if (entity == 0) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(R.drawable.waveform),
                    contentDescription = "Voice Activity/Capture (Graph Lines)"
                )

                Spacer( modifier = Modifier.width(6.dp) )

                Text(
                    text = "Voice Input • ${voiceDuration}s",
                    fontSize = 18.sp
                )
            }
        } else if (type == 2) { // Text Input (Wizard of Oz)
            val wizardResponse = rememberTextFieldState("Processing...")

            InterceptPlatformTextInput( // Block user keyboard input
                interceptor = { _, _ -> awaitCancellation() }
            ) {
                BasicTextField(
                    state = wizardResponse,
                    enabled = true,
                    textStyle = TextStyle( fontSize = 18.sp ),
                )
            }
        }
    }
}

/**
 * Launches a "voice dialog" (it's completely fake) where we simulate the user talking
 * to the agent (which will be a wizard via scrcpy). This "audio" will be put into the
 * window upon dismissal or clicking the "DONE" button.
 *
 * @param onDismiss toggles a `MutableState<Boolean>` outside this function to handle the visibility state
 */
@Composable
fun VoiceDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(60.dp),
                modifier = Modifier.padding(40.dp)
            ) {
                // Modal Title
                Text(
                    "Voice Capture",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )

                // Microphone Icon
                Icon(
                    painter = painterResource(R.drawable.microphone),
                    contentDescription = "Voice Input (Microphone)",
                    modifier = Modifier
                        .size(120.dp)
                        .drawBehind {
                            drawCircle(
                                color = Color(0xFF95EBB2),
                                radius = 200.0f
                            )
                        }
                        .background(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF37E170)
                        )
                )

                // Done Button
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonColors(
                        containerColor = Color(0xFF23873D),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF23873D),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .fillMaxWidth()
                ) { Text("DONE") }
            }
        }
    }
}

/**
 * Brings a `Dialog` to the foreground to allow the user to immediately (dummy) call emergency contacts.
 * It includes: 911, IUPD, family members, and Prof. James, just as dummy buttons (don't feel like
 * programming that).
 *
 * @param onDismiss toggles a `MutableState<Boolean>` outside this function to handle the visibility state
 */
@Composable
fun EmergencyDialog(onDismiss: () -> Unit) {
    val buttonHeight: Dp = 48.dp

    Dialog(onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                // Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.emergency),
                        contentDescription = "Emergency Contacts (Star)"
                    )

                    Text(
                        "Emergency Contacts",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Description
                Text(
                    "To initiate a call to an emergency contact, simply click the button to start a call:",
                    fontSize = 14.sp
                )

                // Button Column
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 911
                    Button(
                        onClick = { },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonColors(
                            containerColor = Color(0xFF872323),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF872323),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(buttonHeight)
                            .fillMaxWidth()
                    ) {
                        Text("Call 911", fontSize = 28.sp)
                    }

                    // IUPD
                    Button(
                        onClick = { },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonColors(
                            containerColor = Color(0xFF872323),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF872323),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(buttonHeight)
                            .fillMaxWidth()
                    ) {
                        Text("Call IUPD", fontSize = 28.sp)
                    }

                    // Mom
                    Button(
                        onClick = { },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonColors(
                            containerColor = Color(0xFF872323),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF872323),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(buttonHeight)
                            .fillMaxWidth()
                    ) {
                        Text("Call Mom", fontSize = 28.sp)
                    }

                    // Dad
                    Button(
                        onClick = { },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonColors(
                            containerColor = Color(0xFF872323),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF872323),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(buttonHeight)
                            .fillMaxWidth()
                    ) {
                        Text("Call Dad", fontSize = 28.sp)
                    }

                    // Prof. James
                    Button(
                        onClick = { },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonColors(
                            containerColor = Color(0xFF872323),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF872323),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .fillMaxWidth()
                    ) {
                        Text("Call Prof. James", fontSize = 28.sp)
                    }
                }

                // Cancel Button
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonColors(
                            containerColor = Color.Gray,
                            contentColor = Color.White,
                            disabledContainerColor = Color.Gray,
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .fillMaxWidth()
                    ) { Text("CANCEL") }
                }
            }
        }
    }
}