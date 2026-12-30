package moviesort.model;

import java.util.Locale;


public record Movie(String id, String title, String genres, double popularity, String releaseDate) {

    @Override
    public String toString() {
        return String.format(Locale.US, "%-42s | %-32s | %9.4f", cut(title, 42), cut(genres, 32), popularity);
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
