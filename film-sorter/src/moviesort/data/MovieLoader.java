package moviesort.data;

import moviesort.model.Movie;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class MovieLoader {

    private static final Pattern GENRE_NAME = Pattern.compile("'name':\\s*'([^']*)'");

    /** Hasil impor beserta statistik pembersihan data. */
    public record LoadResult(List<Movie> movies, int rowsRead, int rowsSkipped) { }

    private MovieLoader() { }

    public static LoadResult load(Path csv) throws IOException {
        try (CsvReader reader = new CsvReader(Files.newBufferedReader(csv, StandardCharsets.UTF_8))) {
            List<String> header = reader.readRecord();
            if (header == null) throw new IOException("File CSV kosong: " + csv);

            int iPop = header.indexOf("popularity");
            int iTitle = header.indexOf("title");
            int iGenres = header.indexOf("genres");
            int iId = header.indexOf("id");
            int iDate = header.indexOf("release_date");
            if (iPop < 0 || iTitle < 0) {
                throw new IOException("Kolom 'popularity' dan 'title' wajib ada pada header: " + csv);
            }

            List<Movie> movies = new ArrayList<>();
            int read = 0, skipped = 0;
            List<String> row;
            while ((row = reader.readRecord()) != null) {
                read++;
                try {
                    double popularity = Double.parseDouble(row.get(iPop).trim());
                    String title = row.get(iTitle).trim();
                    if (title.isEmpty() || Double.isNaN(popularity)) { skipped++; continue; }
                    movies.add(new Movie(
                            iId >= 0 ? row.get(iId).trim() : "",
                            title,
                            iGenres >= 0 ? parseGenres(row.get(iGenres)) : "",
                            popularity,
                            iDate >= 0 ? row.get(iDate).trim() : ""));
                } catch (NumberFormatException | IndexOutOfBoundsException e) {
                    skipped++;
                }
            }
            return new LoadResult(movies, read, skipped);
        }
    }

    static String parseGenres(String raw) {
        String s = raw.trim();
        if (!s.startsWith("[")) return s;                // sudah berbentuk "A|B"
        StringBuilder sb = new StringBuilder();
        Matcher m = GENRE_NAME.matcher(s);
        while (m.find()) {
            if (sb.length() > 0) sb.append('|');
            sb.append(m.group(1));
        }
        return sb.toString();
    }
}
