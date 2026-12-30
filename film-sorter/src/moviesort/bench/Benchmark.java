package moviesort.bench;

import java.awt.Color;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import moviesort.bench.Charts.Series;
import moviesort.bench.DataPatterns.Pattern;
import moviesort.data.DatasetSampler;
import moviesort.data.MovieLoader;
import moviesort.model.Movie;
import moviesort.sort.SortStats;
import moviesort.sort.SortStrategies;
import moviesort.sort.SortStrategy;


public class Benchmark {

    static final int[] SIZES = {100, 200, 300, 400, 500, 600, 700, 800, 900, 1000};
    static final int REPS = 301;
    static final int WARMUP = 60;

    record Cell(double medianMicros, double avgComparisons) { }

    public static void main(String[] args) throws IOException {
        Path csv = Path.of(args.length > 0 ? args[0] : "data/movies_slim.csv");
        Path outDir = Path.of(args.length > 1 ? args[1] : "results");
        Files.createDirectories(outDir);

        MovieLoader.LoadResult data = MovieLoader.load(csv);
        System.out.printf("Dataset: %d film dimuat (%d baris dibaca, %d dilewati)%n",
                data.movies().size(), data.rowsRead(), data.rowsSkipped());

        String[] algos = {"shell", "quick", "quick-m3"};
        Pattern[] patterns = Pattern.values();

        // hasil[algoritma][pola][ukuran]
        Cell[][][] res = new Cell[algos.length][patterns.length][SIZES.length];

        // Pemanasan JIT global (hasil dibuang)
        System.out.println("Pemanasan JVM ...");
        runAll(data.movies(), algos, patterns, new int[]{1000}, 40, new Cell[algos.length][patterns.length][1]);

        System.out.println("Mengukur ...");
        runAll(data.movies(), algos, patterns, SIZES, REPS, res);

        writeCsv(outDir.resolve("benchmark_results.csv"), algos, patterns, res);
        writeCharts(outDir, algos, patterns, res);
        writeMarkdown(outDir.resolve("hasil_pengujian.md"), algos, patterns, res);
        System.out.println("Selesai. Hasil tersimpan di: " + outDir.toAbsolutePath());
    }

    // ------------------------------------------------------------------ eksekusi
    private static void runAll(List<Movie> source, String[] algos, Pattern[] patterns,
                               int[] sizes, int reps, Cell[][][] res) {
        for (int si = 0; si < sizes.length; si++) {
            int n = sizes[si];
            Movie[] base = DatasetSampler.sample(source, n, 42L + n);
            Movie[] ref = DataPatterns.referenceSorted(base);

            for (int pi = 0; pi < patterns.length; pi++) {
                Pattern p = patterns[pi];
                Random rnd = new Random(1000L * n + pi);
                // Input untuk tiap pengulangan: RANDOM selalu berbeda, pola lain tetap
                Movie[][] inputs = new Movie[reps][];
                Movie[] fixed = DataPatterns.build(p, ref, rnd);
                for (int r = 0; r < reps; r++) inputs[r] = (p == Pattern.RANDOM) ? DataPatterns.build(p, ref, rnd) : fixed;

                for (int ai = 0; ai < algos.length; ai++) {
                    res[ai][pi][si] = measure(SortStrategies.create(algos[ai]), inputs, n);
                }
            }
        }
    }

    private static Cell measure(SortStrategy strategy, Movie[][] inputs, int n) {
        Movie[] work = new Movie[n];
        for (int w = 0; w < WARMUP; w++) {                                   // pemanasan per sel
            System.arraycopy(inputs[w % inputs.length], 0, work, 0, n);
            strategy.sort(work);
        }
        double[] times = new double[inputs.length];
        double comps = 0;
        for (int r = 0; r < inputs.length; r++) {
            System.arraycopy(inputs[r], 0, work, 0, n);                      // salin DI LUAR pengukuran
            SortStats st = strategy.sort(work);
            if (!isNonIncreasing(work)) throw new IllegalStateException("Hasil tidak terurut: " + strategy.name());
            times[r] = st.micros();
            comps += st.comparisons();
        }
        return new Cell(median(times), comps / inputs.length);
    }

    // Median dihitung dengan Shell Sort sendiri pada array double (tanpa Arrays.sort)
    private static double median(double[] v) {
        double[] a = v.clone();
        for (int h = a.length / 2; h >= 1; h /= 2) {
            for (int i = h; i < a.length; i++) {
                double t = a[i]; int j = i;
                while (j >= h && a[j - h] > t) { a[j] = a[j - h]; j -= h; }
                a[j] = t;
            }
        }
        return a[a.length / 2];
    }

    private static boolean isNonIncreasing(Movie[] a) {
        for (int i = 1; i < a.length; i++) if (a[i - 1].popularity() < a[i].popularity()) return false;
        return true;
    }

    // ------------------------------------------------------------------ keluaran
    private static void writeCsv(Path file, String[] algos, Pattern[] patterns, Cell[][][] res) throws IOException {
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            w.println("algoritma,pola_data,n,median_waktu_mikrodetik,rata2_perbandingan");
            for (int ai = 0; ai < algos.length; ai++)
                for (int pi = 0; pi < patterns.length; pi++)
                    for (int si = 0; si < SIZES.length; si++)
                        w.printf(Locale.US, "%s,%s,%d,%.3f,%.1f%n", algos[ai], patterns[pi], SIZES[si],
                                res[ai][pi][si].medianMicros(), res[ai][pi][si].avgComparisons());
        }
    }

    private static Pattern bestOf(int algo) { return algo == 0 ? Pattern.SORTED : Pattern.BALANCED; }
    private static Pattern worstOf(int algo) { return algo == 0 ? Pattern.REVERSE : Pattern.SORTED; }

    private static double[] micros(Cell[] cells) {
        double[] y = new double[cells.length];
        for (int i = 0; i < y.length; i++) y[i] = cells[i].medianMicros();
        return y;
    }

    private static void writeCharts(Path dir, String[] algos, Pattern[] patterns, Cell[][][] res) throws IOException {
        double[] xs = new double[SIZES.length];
        for (int i = 0; i < xs.length; i++) xs[i] = SIZES[i];
        Color shell = new Color(33, 113, 181), quick = new Color(214, 96, 38), m3 = new Color(60, 150, 90);

        Charts.lineChart("Best case: waktu eksekusi vs ukuran data",
                "Shell: data sudah terurut | Quick: pola pivot seimbang (median tiap partisi) | median 301 percobaan",
                "Ukuran data (n film)", "Waktu eksekusi (µs)", xs,
                List.of(new Series("Shell Sort (data terurut)", micros(res[0][bestOf(0).ordinal()]), shell),
                        new Series("Quick Sort (pivot seimbang)", micros(res[1][bestOf(1).ordinal()]), quick)),
                dir.resolve("grafik_best_case.png"));

        Charts.lineChart("Average case: waktu eksekusi vs ukuran data",
                "Kedua algoritma pada data acak yang sama | median 301 susunan acak berbeda",
                "Ukuran data (n film)", "Waktu eksekusi (µs)", xs,
                List.of(new Series("Shell Sort", micros(res[0][Pattern.RANDOM.ordinal()]), shell),
                        new Series("Quick Sort", micros(res[1][Pattern.RANDOM.ordinal()]), quick)),
                dir.resolve("grafik_average_case.png"));

        Charts.lineChart("Worst case: waktu eksekusi vs ukuran data",
                "Shell: urutan terbalik | Quick: data sudah terurut (pivot = elemen terakhir) | median 301 percobaan",
                "Ukuran data (n film)", "Waktu eksekusi (µs)", xs,
                List.of(new Series("Shell Sort (urutan terbalik)", micros(res[0][worstOf(0).ordinal()]), shell),
                        new Series("Quick Sort (data terurut)", micros(res[1][worstOf(1).ordinal()]), quick)),
                dir.resolve("grafik_worst_case.png"));

        // Perbandingan semua pola pada n = 1000 (bukti untuk ADR)
        List<String> cats = new ArrayList<>();
        for (Pattern p : patterns) cats.add(shortLabel(p));
        int last = SIZES.length - 1;
        List<Series> bars = new ArrayList<>();
        Color[] cols = {shell, quick, m3};
        String[] names = {"Shell Sort", "Quick Sort (pivot terakhir)", "Quick Sort median-of-3 (bonus)"};
        for (int ai = 0; ai < algos.length; ai++) {
            double[] y = new double[patterns.length];
            for (int pi = 0; pi < patterns.length; pi++) y[pi] = Math.max(0.01, res[ai][pi][last].medianMicros());
            bars.add(new Series(names[ai], y, cols[ai]));
        }
        StringBuilder spread = new StringBuilder("Rentang waktu antar-pola (maks/min):");
        for (int ai = 0; ai < algos.length; ai++) {
            double mn = Double.MAX_VALUE, mx = 0;
            for (Series ser : bars.subList(ai, ai + 1)) for (double v : ser.y()) { mn = Math.min(mn, v); mx = Math.max(mx, v); }
            spread.append(String.format(Locale.US, "  %s x%.0f%s", names[ai].replace(" (pivot terakhir)", "").replace(" (bonus)", ""),
                    mx / mn, ai < algos.length - 1 ? " |" : ""));
        }
        Charts.groupedBarLog("Konsistensi waktu per pola data (n = 1000)",
                spread.toString(),
                "Waktu eksekusi (µs)", cats, bars, dir.resolve("grafik_pola_data_n1000.png"));
    }

    private static String shortLabel(Pattern p) {
        return switch (p) {
            case SORTED -> "Terurut";
            case REVERSE -> "Terbalik";
            case RANDOM -> "Acak";
            case NEARLY_SORTED -> "Hampir terurut";
            case BALANCED -> "Pivot seimbang";
        };
    }

    private static void writeMarkdown(Path file, String[] algos, Pattern[] patterns, Cell[][][] res) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# Hasil Pengujian Shell Sort vs Quick Sort\n\n");
        sb.append("Waktu = median 301 percobaan (µs). Perbandingan = rata-rata jumlah perbandingan popularitas.\n\n");
        String[] cases = {"Best case", "Average case", "Worst case"};
        for (int c = 0; c < 3; c++) {
            sb.append("## ").append(cases[c]).append("\n\n");
            Pattern ps = c == 0 ? bestOf(0) : c == 1 ? Pattern.RANDOM : worstOf(0);
            Pattern pq = c == 0 ? bestOf(1) : c == 1 ? Pattern.RANDOM : worstOf(1);
            sb.append("Shell Sort pada pola **").append(ps.label).append("**, Quick Sort pada pola **")
              .append(pq.label).append("**.\n\n");
            sb.append("| n | Shell (µs) | Shell perbandingan | Quick (µs) | Quick perbandingan | Lebih cepat |\n");
            sb.append("|---:|---:|---:|---:|---:|:---|\n");
            for (int si = 0; si < SIZES.length; si++) {
                Cell a = res[0][ps.ordinal()][si], b = res[1][pq.ordinal()][si];
                sb.append(String.format(Locale.US, "| %d | %.1f | %,.0f | %.1f | %,.0f | %s |%n", SIZES[si],
                        a.medianMicros(), a.avgComparisons(), b.medianMicros(), b.avgComparisons(),
                        a.medianMicros() <= b.medianMicros() ? "Shell" : "Quick"));
            }
            sb.append('\n');
        }
        sb.append("## Semua pola data pada n = 1000 (µs)\n\n| Pola | Shell | Quick (pivot terakhir) | Quick median-of-3 (bonus) |\n|:---|---:|---:|---:|\n");
        int last = SIZES.length - 1;
        for (int pi = 0; pi < patterns.length; pi++) {
            sb.append(String.format(Locale.US, "| %s | %.1f | %.1f | %.1f |%n", patterns[pi].label,
                    res[0][pi][last].medianMicros(), res[1][pi][last].medianMicros(), res[2][pi][last].medianMicros()));
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        System.out.println("\n" + sb);
    }
}
