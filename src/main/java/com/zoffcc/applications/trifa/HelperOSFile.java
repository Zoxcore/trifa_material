package com.zoffcc.applications.trifa;

import com.zoffcc.applications.trifa.ui.OpenFileQuestion;

import java.awt.*;
import java.io.File;
import java.net.URI;

/*
 * Opens a file, a folder or a web page with the program the operating
 * system uses for it.
 */

public class HelperOSFile {

    private static final String TAG = "trifa.Hlp.HelperOSFile";

    // HINT: UI test builds (CI) set this to false. A test click that
    //       lands on a file must not open the file explorer or a web
    //       browser, those windows would cover the app in a screenshot.
    //       In normal builds this is always true
    public static volatile boolean external_programs_allowed = true;

    /**
     * Returns true if other programs may be opened. Writes a line to the
     * log if not, so that a test log shows what was left out.
     */
    private static boolean may_open_external_program(final String what)
    {
        if (external_programs_allowed)
        {
            return true;
        }
        Log.i(TAG, "UI test build, not opening: " + what);
        return false;
    }

    public static void show_containing_dir_in_explorer(final String filename_with_path)
    {
        if (!may_open_external_program("" + filename_with_path))
        {
            return;
        }
        try
        {
            String containing_dir = new File(filename_with_path).getParent();
            if (containing_dir != null)
            {
                if (!containing_dir.equals(""))
                {
                    File c_dir = new File(containing_dir);
                    if (c_dir.isDirectory())
                    {
                        Desktop.getDesktop().open(c_dir);
                    }
                }
            }
        }
        catch (Exception e2)
        {
            e2.printStackTrace();
        }
    }

    public static void open_webpage(String url_string) {
        if (url_string == null) {
            return;
        }
        if (!may_open_external_program(url_string))
        {
            return;
        }
        Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
        if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
            try {
                desktop.browse(new URI(url_string));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Opens a file with the program the operating system uses for it. If
     * that does not work the folder of the file is shown.
     */
    public static void open_file(final String filename_with_path)
    {
        if (!may_open_external_program("" + filename_with_path))
        {
            return;
        }
        try
        {
            Desktop.getDesktop().open(new File(filename_with_path));
        }
        catch (Exception e)
        {
            e.printStackTrace();
            show_containing_dir_in_explorer(filename_with_path);
        }
    }

    public static void show_file_in_explorer_or_open(String filename_with_path)
    {
        if (!may_open_external_program("" + filename_with_path))
        {
            return;
        }
        if (OperatingSystem.getCurrent() == OperatingSystem.WINDOWS)
        {
            final String filename_for_windows = filename_with_path.replace("/", "\\");
            try
            {
                Desktop.getDesktop().browseFileDirectory(new File(filename_for_windows));
            }
            catch (Exception e)
            {
                e.printStackTrace();
                show_containing_dir_in_explorer(filename_for_windows);
            }
        }
        else if ((OperatingSystem.getCurrent() == OperatingSystem.LINUX) || (OperatingSystem.getCurrent() == OperatingSystem.RASPI))
        {
            if (MainActivity.getDB_PREF__open_files_directly())
            {
                if (FilesToOpenDirectly.is_allowed(filename_with_path))
                {
                    open_file(filename_with_path);
                }
                else
                {
                    OpenFileQuestion.ask(filename_with_path);
                }
            }
            else
            {
                try
                {
                    Desktop.getDesktop().browseFileDirectory(new File(filename_with_path));
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                    show_containing_dir_in_explorer(filename_with_path);
                }
            }
        }
        else if ((OperatingSystem.getCurrent() == OperatingSystem.MACOS)
                || (OperatingSystem.getCurrent() == OperatingSystem.MACARM))
        {
            try
            {
                Desktop.getDesktop().browseFileDirectory(new File(filename_with_path));
            }
            catch (Exception e)
            {
                e.printStackTrace();
                show_containing_dir_in_explorer(filename_with_path);
            }
        }
    }
}
