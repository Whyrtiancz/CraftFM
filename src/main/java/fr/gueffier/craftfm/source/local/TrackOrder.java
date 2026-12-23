package fr.gueffier.craftfm.source.local;

import java.nio.file.Path;
import java.util.Comparator;

/**
 * Orders files by name the way Windows Explorer does: case-insensitive, with numbers compared
 * by value ("2 - B" before "10 - C"). In each folder, files come before subfolders.
 */
final class TrackOrder {

    /** Compares paths relative to the music folder. */
    static final Comparator<Path> BY_NAME = TrackOrder::comparePaths;

    private TrackOrder() {}

    private static int comparePaths(Path a, Path b) {
        int common = Math.min(a.getNameCount(), b.getNameCount());
        for (int i = 0; i < common; i++) {
            boolean aIsFile = i == a.getNameCount() - 1;
            boolean bIsFile = i == b.getNameCount() - 1;
            if (aIsFile != bIsFile) return aIsFile ? -1 : 1;
            int result = compareNames(a.getName(i).toString(), b.getName(i).toString());
            if (result != 0) return result;
        }
        return Integer.compare(a.getNameCount(), b.getNameCount());
    }

    static int compareNames(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            char ca = a.charAt(i), cb = b.charAt(j);
            if (isDigit(ca) && isDigit(cb)) {
                int endA = endOfNumber(a, i), endB = endOfNumber(b, j);
                String na = stripZeros(a.substring(i, endA)), nb = stripZeros(b.substring(j, endB));
                int result = na.length() != nb.length()
                        ? Integer.compare(na.length(), nb.length()) : na.compareTo(nb);
                if (result != 0) return result;
                i = endA;
                j = endB;
            } else {
                int result = Character.compare(fold(ca), fold(cb));
                if (result != 0) return result;
                i++;
                j++;
            }
        }
        int result = Integer.compare(a.length() - i, b.length() - j);
        return result != 0 ? result : a.compareTo(b); // stable order for "01" and "1"
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static char fold(char c) {
        return Character.toLowerCase(Character.toUpperCase(c));
    }

    private static int endOfNumber(String s, int start) {
        int end = start;
        while (end < s.length() && isDigit(s.charAt(end))) end++;
        return end;
    }

    private static String stripZeros(String number) {
        int start = 0;
        while (start < number.length() - 1 && number.charAt(start) == '0') start++;
        return number.substring(start);
    }
}
