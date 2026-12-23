package com.zoffcc.applications.trifa

import java.nio.ByteBuffer

/**
 * Compatibility wrapper around the slot-based jni-c-toxcore call API
 * (jni-c-toxcore patches 0001-0016).
 *
 * The desktop app is single-call, so every call is mapped to JNI call slot 0.
 * All changed / new native calls go through this object, so the rest of the
 * app does not need to know about call slots. If the JNI API changes again,
 * or the desktop app gains a second call, only this wrapper needs to change.
 *
 * The wrapper also works with an OLD native library: it probes once for the
 * new symbols and falls back to the legacy single-buffer API when they are
 * missing. With the old library the slot/gain calls become no-ops, which is
 * correct because the old JNI only ever had one implicit call.
 *
 * The native symbols themselves are declared in MainActivity, because JNI
 * binds them to com.zoffcc.applications.trifa.MainActivity.
 */
object JniCallSlotCompat
{
    // The desktop app only ever has one call, so it always uses slot 0.
    private const val SLOT = 0
    private const val DEFAULT_PLAY_GAIN_PERCENT = 100

    // Probe once: setting slot 0 gain to the default 100 is a safe no-op on
    // the new JNI. On an old JNI the symbol is missing -> UnsatisfiedLinkError.
    private val newApiAvailable: Boolean by lazy {
        try
        {
            MainActivity.set_call_audio_play_gain(SLOT, DEFAULT_PLAY_GAIN_PERCENT)
            true
        }
        catch (_: UnsatisfiedLinkError)
        {
            false
        }
    }

    /**
     * Register the incoming video buffer for the current call.
     * Drop-in replacement for the legacy set_JNI_video_buffer(buffer, w, h).
     * A null buffer clears the slot's native buffer (new JNI only).
     */
    @JvmStatic
    fun setIncomingVideoBuffer(buffer: ByteBuffer?, frame_width_px: Int, frame_height_px: Int): Long
    {
        return try
        {
            if (newApiAvailable)
            {
                MainActivity.set_JNI_video_buffer_slot(buffer, frame_width_px, frame_height_px, SLOT)
            }
            else
            {
                MainActivity.set_JNI_video_buffer(buffer, frame_width_px, frame_height_px)
            }
        }
        catch (_: Exception)
        {
            0L
        }
    }

    /**
     * Called when a call starts. Maps the friend to the call slot and resets
     * the per-call playback gain to the default (100%). No-op on the old JNI.
     */
    @JvmStatic
    fun callStarted(friend_number: Long)
    {
        if (!newApiAvailable)
        {
            return
        }
        try
        {
            MainActivity.set_call_slot(friend_number, SLOT)
            MainActivity.set_call_audio_play_gain(SLOT, DEFAULT_PLAY_GAIN_PERCENT)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("JniCallSlotCompat.kt:callStarted", e)
        }
    }

    /**
     * Called when a call ends. Releases the call slot and clears the slot's
     * native incoming video buffer. The caller must also drop its own Java
     * ByteBuffer reference so the next call re-allocates and re-registers.
     * No-op on the old JNI (the next call simply re-registers the buffer).
     */
    @JvmStatic
    fun callEnded(friend_number: Long)
    {
        if (!newApiAvailable)
        {
            return
        }
        try
        {
            if (friend_number != -1L)
            {
                MainActivity.set_call_slot(friend_number, -1)
            }
            MainActivity.set_JNI_video_buffer_slot(null, 0, 0, SLOT)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("JniCallSlotCompat.kt:callEnded", e)
        }
    }

    /**
     * Per-call playback gain in percent (0..100). The desktop app currently
     * has only a master volume, so this is normally left at 100.
     * No-op on the old JNI.
     */
    @JvmStatic
    fun setCallGain(percent: Int)
    {
        if (!newApiAvailable)
        {
            return
        }
        try
        {
            MainActivity.set_call_audio_play_gain(SLOT, percent)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("JniCallSlotCompat.kt:setCallGain", e)
        }
    }
}
