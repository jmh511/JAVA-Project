package planner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * "Start with Windows": a small launcher script in the user's Startup folder runs run.bat
 * (without a console window) when the user signs in. The script holds the folder this program
 * runs from, found at run time; turning the option off deletes the script.
 * Whether the option is on is simply whether the script exists, so nothing is saved for it.
 */
public final class AutoStart {

    private static final String FILE_NAME = "DesktopPlanner.vbs";

    private AutoStart() {
    }

    /** Only on Windows, and only when the Startup folder can be found. */
    public static boolean isSupported() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")
                && startupFolder() != null;
    }

    public static boolean isEnabled() {
        Path f = scriptFile();
        return f != null && Files.exists(f);
    }

    /** Turns the option on or off. Returns an error message, or null when it worked. */
    public static String setEnabled(boolean on) {
        Path f = scriptFile();
        if (f == null) {
            return "The Windows Startup folder was not found.";
        }
        try {
            if (!on) {
                Files.deleteIfExists(f);
                return null;
            }
            Path home = Paths.get("").toAbsolutePath(); // the program folder (where run.bat is)
            if (!Files.exists(home.resolve("run.bat"))) {
                return "run.bat was not found in " + home + ".";
            }
            String dir = home.toString().replace("\"", "\"\"");
            String script = "' Starts Desktop Planner at sign-in. Made by its Settings window.\r\n"
                    + "Set sh = CreateObject(\"WScript.Shell\")\r\n"
                    + "sh.CurrentDirectory = \"" + dir + "\"\r\n"
                    + "sh.Run \"cmd /c run.bat\", 0, False\r\n";
            // UTF-16 with a byte order mark: Windows Script Host then reads any folder name correctly.
            byte[] text = script.getBytes(StandardCharsets.UTF_16LE);
            byte[] out = new byte[text.length + 2];
            out[0] = (byte) 0xFF;
            out[1] = (byte) 0xFE;
            System.arraycopy(text, 0, out, 2, text.length);
            Files.write(f, out);
            return null;
        } catch (IOException | RuntimeException e) {
            return "Could not change the startup setting: " + e.getMessage();
        }
    }

    private static Path scriptFile() {
        Path dir = startupFolder();
        return dir == null ? null : dir.resolve(FILE_NAME);
    }

    private static Path startupFolder() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isEmpty()) {
            return null;
        }
        Path dir = Paths.get(appData, "Microsoft", "Windows", "Start Menu", "Programs", "Startup");
        return Files.isDirectory(dir) ? dir : null;
    }
}
