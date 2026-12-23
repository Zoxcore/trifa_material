@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/*
 * For errors that the code ignores on purpose (a "catch" that goes on as
 * if nothing happened). Such a catch calls IgnoredErrors.log(), so that
 * the error can at least be found in the log.
 *
 * Some of these places run many times per second. To keep the log
 * readable, each place is only logged the first few times.
 */
object IgnoredErrors
{
    private const val TAG = "trifa.IgnoredErrors"

    // HINT: how often the same place is logged before it goes quiet
    private const val MAX_LOG_LINES_PER_PLACE = 5

    private val log_lines_per_place = ConcurrentHashMap<String, AtomicInteger>()

    /**
     * [place] says where the error was ignored, for example
     * "HelperGroup.java:delete_group". Never throws.
     */
    @JvmStatic
    fun log(place: String, error: Throwable?)
    {
        try
        {
            val counter = log_lines_per_place.computeIfAbsent(place) { AtomicInteger(0) }
            val count = counter.incrementAndGet()
            if (count > MAX_LOG_LINES_PER_PLACE)
            {
                return
            }
            Log.i(TAG, place + ":ignored error:" + error)
            if (count == MAX_LOG_LINES_PER_PLACE)
            {
                Log.i(TAG, place + ":more errors at this place are not logged")
            }
        }
        catch (_: Throwable)
        {
            // HINT: logging must never break the caller
        }
    }
}
