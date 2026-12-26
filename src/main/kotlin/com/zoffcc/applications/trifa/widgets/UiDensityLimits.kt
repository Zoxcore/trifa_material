@file:Suppress("FunctionName", "LocalVariableName")

/*
 * How small and how large the user can make the whole app ("UI Scale" in
 * the settings).
 *
 * HINT: with a value that is too large the settings page does not fit into
 *       the window any more, and the user can not change the value back.
 */

private const val UI_DENSITY_MIN_FACTOR = 0.5f
private const val UI_DENSITY_MAX_FACTOR = 3.0f

/**
 * The allowed values. [screen_density] is what the operating system uses,
 * 1 on a normal screen and for example 2 on a screen with very small pixels.
 */
fun ui_density_range(screen_density: Float): ClosedFloatingPointRange<Float>
{
    return (screen_density * UI_DENSITY_MIN_FACTOR)..(screen_density * UI_DENSITY_MAX_FACTOR)
}

/**
 * Returns [value], or the nearest allowed value if it is too small or too
 * large. A value that is not a number becomes [screen_density].
 */
fun limited_ui_density(value: Float, screen_density: Float): Float
{
    if (value.isNaN())
    {
        return screen_density
    }
    return value.coerceIn(ui_density_range(screen_density))
}
