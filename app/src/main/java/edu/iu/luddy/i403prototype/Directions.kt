package edu.iu.luddy.i403prototype

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class Directions : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val route = remember { mutableStateOf(intent.getStringExtra("ROUTE")) } // If there is a current "presetRoute" grab it
            val directions = remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }

            Scaffold(
                topBar = {
                    TopBar(this, "Directions") {
                        val returnIntent = Intent().apply {
                            // Send data back (for previewStep)
                            putExtra("ROUTE", route.value)
                            putExtra("DISTANCE", 200)
                            putExtra("DIRECTION", directions.value.values.elementAt(0).first)
                            putExtra("STREET_NAME", directions.value.keys.elementAt(0))
                        }

                        setResult(RESULT_OK, returnIntent)
                        finish()
                    }
                },
                modifier = Modifier.fillMaxSize(),
                bottomBar = { Actions(this) }
            ) { innerPadding ->
                Column(
                    verticalArrangement = if (!directions.value.isEmpty()) Arrangement.spacedBy(12.dp) else Arrangement.Top,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    RoutePicker(route as MutableState<String>, directions) // Allows user to change route (and for wizard)

                    // Current && Future Location
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        if (!directions.value.isEmpty()) {
                            // Point A
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp) // Account for Icon inner padding
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.current_location),
                                        contentDescription = "Current Location (Pin with person)",
                                        modifier = Modifier.size(36.dp)
                                    )

                                    Text(
                                        "Current Location: ",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(directions.value.keys.elementAt(0), fontSize = 20.sp)
                            }

                            // Point B
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp) // Account for Icon inner padding
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.destination_location),
                                        contentDescription = "Destination Location (Home with person)",
                                        modifier = Modifier.size(36.dp)
                                    )

                                    Text(
                                        "Destination: ",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text("Teter Quad", fontSize = 20.sp)
                            }
                        }
                    }

                    // Pipe all directions into the LazyColumn
                    LazyColumn() {
                        directions.value.forEach { (street, information) ->
                            item { DirectionView(street, information.first, information.second) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A dropdown to allow the route to be changed (and to simulate the AI making changes to the route).
 * The picked route is propagated back up to be displayed.
 *
 * @param presetRoute allows a route to be pre-selected (if navigated back to the Directions page)
 * @param directions the current set of directions/"route" the user/wizard picked in the dropdown
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePicker(presetRoute: MutableState<String>, directions: MutableState<Map<String, Pair<String, String>>>) {
    // Hardcoded Routes
    val homeRoute: Map<String, Pair<String, String>> = mapOf(
        "S Dunn Street" to ("Left" to ""),
        "Atwater Avenue" to ("Straight" to ""),
        "S Eagleson Avenue" to ("Left" to "DANGER: UNLIT AND RECENT CRIME"),
        "E Seventh Street" to ("Right" to ""),
        "N Sunrise Drive" to ("Left" to ""),
    )

    val jamesSuggestedRoute: Map<String, Pair<String, String>> = mapOf(
        "S Dunn Street" to ("Left" to ""),
        "Atwater Avenue" to ("Straight" to ""),
        "S Rose Avenue" to ("Left" to "Using this road due to a danger on N Eagleson Avenue"),
        "E Seventh Street" to ("Left" to ""),
        "N Sunrise Drive" to ("Right" to ""),
    )

    val userOverriddenRoute: Map<String, Pair<String, String>> = mapOf(
        "N Indiana Avenue" to ("Left" to ""),
        "E Seventh Street" to ("Right" to ""),
        "N Woodlawn Avenue" to ("Left" to ""),
        "E Tenth Street" to ("Right" to ""),
        "N Sunrise Drive" to ("Right" to ""),
    )

    val routes = mapOf<String, Map<String, Pair<String, String>>>(
        "Home (Naïve A*)" to homeRoute,
        "Mr. James Routey Reroute (AI)" to jamesSuggestedRoute,
        "User Override (Riding Campus)" to userOverriddenRoute
    )

    // If there is preset route, update/fill the directions
    when (presetRoute.value) {
        "Home (Naïve A*)" -> directions.value = homeRoute
        "Mr. James Routey Reroute (AI)" -> directions.value = jamesSuggestedRoute
        "User Override (Riding Campus)" -> directions.value = userOverriddenRoute
    }


    var expanded by rememberSaveable() { mutableStateOf(false) }

    // Physical Box Itself
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        // What it attaches to (a TextField)
        TextField(
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
                .height(55.dp)
                .clip(RoundedCornerShape(10.dp)),
            readOnly = true,
            value = presetRoute.value,
            onValueChange = {},
            textStyle = TextStyle(
                Color(0xFF777786),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            ),
            placeholder = {
                Text(
                    text = "Select a route",
                    color = Color(0xFF777786),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            },
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.arrow),
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) 0f else 180f)
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFF3F3F5),
                unfocusedContainerColor = Color(0xFFF3F3F5),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        // The wrapper for the options
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.crop(vertical = 8.dp)
        ) {
            routes.forEach { (routeName, routeDirections) ->
                // Each option (route names)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = routeName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    onClick = {
                        directions.value = routeDirections.toMutableMap()
                        expanded = !expanded
                        presetRoute.value = routeName
                    }
                )
            }
        }
    }
}

/**
 * Compact way to constantly display steps/direction to the user. Each step has a
 * `direction` (left, right, straight) the street in which this direction change takes
 * place, and an optional `danger`.
 *
 * @param street the name of the street which to turn onto
 * @param direction the direction from your current position to turn onto the `street`
 * @param danger an optional text subtitle for the `street`
 */
@Composable
fun DirectionView(street: String, direction: String, danger: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(92.dp)
    ) {
        Icon(
            painter = painterResource(
                when (direction) {
                    "Left" -> R.drawable.left
                    "Right" -> R.drawable.right
                    else -> R.drawable.straight
                }
            ),
            contentDescription = if (direction == "Left") "Left" else "Right",
            tint = if (danger.isNotBlank() && danger.startsWith("DANGER:")) Color.Red else Color.Black
        )

        Column() {
            Text(
                text = street.uppercase(),
                fontSize = 28.sp,
                color = if (danger.isNotBlank() && danger.startsWith("DANGER:")) Color.Red else Color.Black
            )

            if (danger.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.danger),
                        contentDescription = "Dangerous (Octagon with an X)",
                        tint = Color.Red
                    )

                    Text(danger, fontSize = 14.sp, color = Color.Red)
                }
            }
        }
    }
}