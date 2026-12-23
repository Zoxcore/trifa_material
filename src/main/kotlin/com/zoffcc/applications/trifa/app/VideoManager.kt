@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

/*
 * Holds the two video processors (incoming and own video) so that the
 * Tox callbacks in MainActivity can reach them. App() sets and clears them.
 */

object VideoManager {
    var incomingProcessor: VideoStreamProcessor? = null
    var outgoingProcessor: VideoStreamProcessor? = null

    // Keep track of the direct ByteBuffers for JNI
    var video_buffer_in: java.nio.ByteBuffer? = null
    var video_buffer_out: java.nio.ByteBuffer? = null

    var currentInWidth = 0
    var currentInHeight = 0
}
