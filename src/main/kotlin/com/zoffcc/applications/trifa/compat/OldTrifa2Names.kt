@file:Suppress("PackageDirectoryMismatch")

package com.zoffcc.applications.trifa2

/*
 * Old name for one function that now lives in
 * com.zoffcc.applications.trifa.app (currentTime.common.kt).
 *
 * MainActivity.kt must not be changed, and it still imports
 * timestampMs under the old package name trifa2.
 *
 * New code must import it from com.zoffcc.applications.trifa.app.
 * When MainActivity imports the new name, this file can be deleted.
 */

fun timestampMs(): Long
{
    return com.zoffcc.applications.trifa.app.timestampMs()
}
