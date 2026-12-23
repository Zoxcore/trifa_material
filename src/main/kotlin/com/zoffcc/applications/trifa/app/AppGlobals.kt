@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.application
import ca.gosyer.appdirs.AppDirs
import com.zoffcc.applications.trifa.CustomSemaphore
import com.zoffcc.applications.trifa.PrefsSettings
import java.io.File
import java.util.concurrent.Executors
import java.util.prefs.Preferences
import kotlinx.coroutines.asCoroutineDispatcher

/*
 * Things that exist once per running app: preferences, folders, fonts and
 * the locks that protect the lists in the UI.
 *
 * The locks are used by the stores (ContactStore, GroupStore, MessageStore ...),
 * because Tox threads and UI threads change those lists at the same time.
 */

var closing_application = false
val global_prefs: Preferences = Preferences.userNodeForPackage(com.zoffcc.applications.trifa.PrefsSettings::class.java)
val ImageloaderDispatcher = Executors.newFixedThreadPool(5).asCoroutineDispatcher()
var global_semaphore_contactlist_ui = CustomSemaphore(1)
var global_semaphore_grouppeerlist_ui = CustomSemaphore(1)
var global_semaphore_grouplist_ui = CustomSemaphore(1)
var global_semaphore_messagelist_ui = CustomSemaphore(1)
var global_semaphore_groupmessagelist_ui = CustomSemaphore(1)
val APPDIRS = AppDirs("trifa_material", "zoxcore")
val RESOURCESDIR = File(System.getProperty("compose.application.resources.dir"))
const val GENERIC_TOR_USERAGENT = "Mozilla/5.0 (Windows NT 6.1; rv:60.0) Gecko/20100101 Firefox/60.0"
var NotoEmojiFont: FontFamily? = null
var DefaultFont: FontFamily? = null
