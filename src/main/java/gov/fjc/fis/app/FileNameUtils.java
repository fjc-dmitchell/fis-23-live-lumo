package gov.fjc.fis.app;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Provides utility methods for generating and sanitizing file names used by
 * the FIS application.
 *
 * <p>The methods in this class help ensure that file names derived from
 * user-entered or configuration data are safe for use on Windows, Linux,
 * macOS, and other UNIX-based operating systems. Common use cases include
 * report names, exported files, and other generated documents whose names
 * may incorporate division names, branch names, codes, fiscal years, or
 * other descriptive values.</p>
 *
 * @author Doug Mitchell
 */
public final class FileNameUtils {

    /**
     * Matches characters that are not permitted in Windows file names and
     * should be removed or replaced when constructing cross-platform file names.
     */
    private static final Pattern INVALID_FILENAME_CHARS =
            Pattern.compile("[\\\\/:*?\"<>|]");

    /**
     * Matches ASCII control characters, which are not suitable for file names
     * and may cause issues on some file systems or during file transfers.
     */
    private static final Pattern CONTROL_CHARS =
            Pattern.compile("[\\p{Cntrl}]");

    /**
     * Matches consecutive whitespace characters so they can be normalized to
     * a single space in generated file names.
     */
    private static final Pattern MULTIPLE_WHITESPACE =
            Pattern.compile("\\s+");

    /**
     * Default file name returned when sanitization removes all usable
     * characters from the supplied value or when the input is {@code null}.
     */
    private static final String DEFAULT_FILE_NAME = "file";

    /**
     * Windows-reserved device names that cannot be used as file names regardless
     * of extension. Sanitized file names matching one of these values require
     * additional modification before use.
     */
    private static final Set<String> WINDOWS_RESERVED_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5",
            "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5",
            "LPT6", "LPT7", "LPT8", "LPT9"
    );

    /**
     * Prevents instantiation of this utility class.
     */
    private FileNameUtils() {
    }

    /**
     * Sanitizes a string for use as a file name on Windows, Linux, macOS,
     * and other UNIX-based operating systems.
     *
     * <p>This method removes or replaces invalid file-name characters,
     * removes control characters, normalizes whitespace, trims leading and
     * trailing whitespace, removes trailing periods, and prevents use of
     * Windows reserved device names.</p>
     *
     * <p>This method is intended for file names generated from user-entered
     * or reference data such as division titles, branch titles, organization
     * names, codes, report names, and other descriptive values.</p>
     *
     * <p>Examples:</p>
     *
     * <pre>
     * sanitizeFileName(" Education Division ")
     *     = "Education Division"
     *
     * sanitizeFileName("Programs for: Legal Staff")
     *     = "Programs for Legal Staff"
     *
     * sanitizeFileName("Budget/Payroll?")
     *     = "Budget Payroll"
     *
     * sanitizeFileName("CON")
     *     = "CON_"
     * </pre>
     *
     * @param input the value to sanitize; may be {@code null}
     * @return a file-system-safe file name; never {@code null}
     */
    public static String sanitizeFileName(String input) {
        if (input == null) {
            return DEFAULT_FILE_NAME;
        }

        String result = CONTROL_CHARS.matcher(input).replaceAll("");
        result = INVALID_FILENAME_CHARS.matcher(result).replaceAll(" ");
        result = MULTIPLE_WHITESPACE.matcher(result).replaceAll(" ").trim();

        // Windows disallows trailing spaces and periods.
        result = result.replaceAll("[ .]+$", "");

        if (result.isEmpty()) {
            return DEFAULT_FILE_NAME;
        }

        if (WINDOWS_RESERVED_NAMES.contains(result.toUpperCase(Locale.ROOT))) {
            result += "_";
        }

        return result;
    }
}