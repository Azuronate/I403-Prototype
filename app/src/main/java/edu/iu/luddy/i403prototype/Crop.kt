package edu.iu.luddy.i403prototype

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
    --THIS FILE WASN'T CREATED BY US--

    Below, is a way to remove the default vertical padding on the
    `ExposedDropdownMenuBox`, which is UNMODIFIABLE (hard-coded).

    The following code is created by: Allen Hu, found from StackOverFlow
    via: https://stackoverflow.com/a/77192927.

        It creates a new function (extension) to `Modifier`, allowing us to
        crop any composable (both vertically and horizontally, but we only use
        vertical in our case). "Cropping" is done through measuring the composable
        element, and changing the raw width and height to be placed/shifted relatively
        by that delta.

    All credit for this fix goes to again, Allen Hu.
 */


fun Modifier.crop(
    horizontal: Dp = 0.dp,
    vertical: Dp = 0.dp,
): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    fun Dp.toPxInt(): Int = this.toPx().toInt()

    layout(
        placeable.width - (horizontal * 2).toPxInt(),
        placeable.height - (vertical * 2).toPxInt()
    ) {
        placeable.placeRelative(-horizontal.toPx().toInt(), -vertical.toPx().toInt())
    }
}
