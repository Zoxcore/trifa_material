@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")
@file:OptIn(DelicateCoroutinesApi::class)

import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.FriendAlias
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.on_call_ended_actions
import com.zoffcc.applications.trifa.MainActivity.Companion.set_toxav_video_sending_quality
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.toxav_call
import com.zoffcc.applications.trifa.MainActivity.Companion.toxav_call_control
import com.zoffcc.applications.trifa.MainActivity.Companion.toxav_option_set
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.ToxVars
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.HelperGeneric

/*
 * Starting and ending audio/video calls with a friend.
 *
 * call buttons (ChatApp.kt, CallPanel.kt) -> CallActions -> Tox core (MainActivity.toxav_...)
 *                                                        -> AVState (devices, call state)
 *
 * Accepting and declining an incoming call are in MainActivity
 * (accept_incoming_av_call, decline_incoming_av_call).
 */

private const val TAG = "trifa.CallActions"

// the video quality is set this long after a call was started, so the call is set up by then
const val CALL_SET_VIDEO_QUALITY_DELAY_MS = 1000L

object CallActions
{
    /**
     * What the video call button does:
     * no call      -> call this friend
     * in a call    -> end the call, also if it is with another friend
     * being called -> nothing (the user has to accept or decline first)
     */
    fun start_or_end_call(friend_pubkey: String?)
    {
        if (avstatestore.state.calling_state_get() == AVState.CALL_STATUS.CALL_STATUS_INCOMING)
        {
            println("toxav: we have an unanswered incoming call. ret 007")
            return
        }
        val friendnum = tox_friend_by_public_key(friend_pubkey)
        if (avstatestore.state.calling_state_get() == AVState.CALL_STATUS.CALL_STATUS_CALLING)
        {
            // HINT: the user can press the button in the chat of another friend,
            //       so do not use [friend_pubkey] here
            end_current_call()
            println("toxav: ret 001")
            return
        }
        val call_res = toxav_call(friendnum, TRIFAGlobals.GLOBAL_AUDIO_BITRATE.toLong(), TRIFAGlobals.GLOBAL_VIDEO_BITRATE.toLong())
        println("toxav call_res: $call_res")
        if (call_res != 1)
        {
            on_call_ended_actions()
            println("toxav: ret 002")
            show_call_failed_toast(friendnum)
            return
        }
        avstatestore.state.calling_state_set(AVState.CALL_STATUS.CALL_STATUS_CALLING)
        avstatestore.state.call_with_friend_pubkey_set(friend_pubkey)
        avstatestore.state.start_av_call()
        GlobalScope.launch {
            delay(CALL_SET_VIDEO_QUALITY_DELAY_MS)
            set_toxav_video_sending_quality(MainActivity.PREF__video_bitrate_mode)
            println("toxav: set 003")
        }
    }

    private fun show_call_failed_toast(friendnum: Long)
    {
        if (HelperGeneric.is_friend_online_real(friendnum) == 0)
        {
            SnackBarToast(i18n("ui.call.friend_offline"))
        }
        else
        {
            SnackBarToast(i18n("ui.call.failed"))
        }
    }

    /**
     * Ends the call that is running now.
     */
    fun end_current_call()
    {
        val friendnum = tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get())
        Log.i(TAG, "ffmpeg_devices_stop:002")
        avstatestore.state.ffmpeg_devices_stop()
        toxav_call_control(friendnum, ToxVars.TOXAV_CALL_CONTROL.TOXAV_CALL_CONTROL_CANCEL.value)
        on_call_ended_actions()
    }

    /**
     * Picks the video encoder for the current call: H265 (true) or VP8 (false).
     */
    fun set_video_encoder_h265(use_h265: Boolean)
    {
        var codec = ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_VP8
        if (use_h265)
        {
            codec = ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_H265
        }
        toxav_option_set(
            tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
            ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
            codec.value.toLong())
    }

    /**
     * The name to show for the friend who is calling us (alias first), or "" if it is not known.
     */
    fun calling_friend_display_name(): String
    {
        try
        {
            val call_pubkey = avstatestore.state.call_with_friend_pubkey_get()
            return FriendAlias.display_name(call_pubkey, tox_friend_get_name(tox_friend_by_public_key(call_pubkey)))
        }
        catch (_: Exception)
        {
            return ""
        }
    }

    /**
     * Switches the audio/video sync of the Tox core off (1) or on (0).
     */
    fun set_do_not_sync_av(do_not_sync: Int)
    {
        MainActivity.tox_set_do_not_sync_av(do_not_sync)
    }
}
