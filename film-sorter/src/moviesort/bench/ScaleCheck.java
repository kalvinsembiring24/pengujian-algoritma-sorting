package moviesort.bench;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import moviesort.bench.DataPatterns.Pattern;
import moviesort.data.DatasetSampler;
import moviesort.data.MovieLoader;
import moviesort.model.Movie;
import moviesort.sort.MovieSorter;
import moviesort.sort.SortStats;
import moviesort.sort.SortStrategies;


public class ScaleCheck {

    public static void main(String[] args) throws IOException {
        Path csv = Path.of(args.length > 0 ? args[0] : "data/movies_slim.csv");
        Path outDir = Path.of(args.length > 1 ? args[1] : "results");
        List<Movie> movies = MovieLoader.load(csv).movies();

        int[] sizes = {5_000, 20_000, 45_460};
        Pattern[] patterns = {Pattern.RANDOM, Pattern.NEARLY_SORTED, Pattern.SORTED};
        String[] algos = {"shell", "quick", "quick-m3"};
        int reps = 5;

        Movie[] warm = DatasetSampler.sample(movies, 5_000, 1);         // pemanasan JIT (hasil dibuang)
        for (int i = 0; i < 40; i++) for (String key : algos) SortStrategies.create(key).sort(warm.clone());

        StringBuilder sb = new StringBuilder("# Pengecekan skala lebih besar (ms, median 5 percobaan)\n\n");
        sb.append("| n | Pola data | Shell | Quick (pivot terakhir) | Quick median-of-3 |\n|---:|:---|---:|---:|---:|\n");
        for (int n : sizes) {
            Movie[] ref = DataPatterns.referenceSorted(DatasetSampler.sample(movies, n, 99L + n));
            for (Pattern p : patterns) {
                StringBuilder row = new StringBuilder(String.format(Locale.US, "| %,d | %s |", n, p.label));
                for (String key : algos) {
                    double[] t = new double[reps];
                    for (int r = 0; r < reps; r++) {
                        Movie[] a = DataPatterns.build(p, ref, new Random(n + r));
                        SortStats st = new MovieSorter(SortStrategies.create(key)).sort(a);
                        t[r] = st.millis();
                    }
                    row.append(String.format(Locale.US, " %.2f |", median(t)));
                }
                sb.append(row).append('\n');
                System.out.println(row);
            }
        }
        Files.writeString(outDir.resolve("scale_check.md"), sb.toString(), StandardCharsets.UTF_8);
    }

    private static double median(double[] v) {
        double[] a = v.clone();
        for (int i = 1; i < a.length; i++) {                 // insertion sort kecil (tanpa Arrays.sort)
            double x = a[i]; int j = i - 1;
            while (j >= 0 && a[j] > x) { a[j + 1] = a[j]; j--; }
            a[j + 1] = x;
        }
        return a[a.length / 2];
    }
}
