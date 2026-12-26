package com.zoffcc.applications.trifa;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/*
 * Decides which files may be opened with one click. A file can come from a
 * stranger, so only types that are just shown or played are in the list.
 * For all other files the user is asked first, see OpenFileDialog.kt
 *
 * HINT: never add a type that can start something or that is opened by the
 *       web browser, for example: sh, desktop, jar, exe, html, svg.
 */

public class FilesToOpenDirectly {

    private static final Set<String> EXTENSIONS = new HashSet<>(Arrays.asList(
            // pictures
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "tif", "tiff", "heic", "avif",
            // videos
            "mp4", "m4v", "mkv", "webm", "avi", "mov", "mpg", "mpeg", "3gp", "ogv",
            // audio
            "mp3", "ogg", "oga", "opus", "wav", "flac", "m4a", "aac",
            // documents and text
            "pdf", "txt", "log", "md"
    ));

    /**
     * Returns true if the file may be opened directly. Only the last
     * extension counts, so "photo.jpg.sh" is a script and not a picture.
     */
    public static boolean is_allowed(final String filename_with_path)
    {
        if (filename_with_path == null)
        {
            return false;
        }
        final String filename = new File(filename_with_path).getName();
        final int last_dot = filename.lastIndexOf('.');
        if (last_dot < 0)
        {
            return false;
        }
        final String extension = filename.substring(last_dot + 1).toLowerCase(Locale.ROOT);
        return EXTENSIONS.contains(extension);
    }
}
