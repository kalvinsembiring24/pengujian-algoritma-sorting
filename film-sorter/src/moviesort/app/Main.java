package moviesort.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;
import moviesort.bench.DataPatterns;
import moviesort.bench.DataPatterns.Pattern;
import moviesort.data.DatasetSampler;
import moviesort.data.MovieLoader;
import moviesort.model.Movie;
import moviesort.sort.MovieSorter;
import moviesort.sort.SortStats;
import moviesort.sort.SortStrategies;
import moviesort.sort.SortStrategy;

public class Main {

    private static final long SEED = 2026L;
    private static final Pattern[] APP_PATTERNS = {Pattern.RANDOM, Pattern.SORTED, Pattern.NEARLY_SORTED, Pattern.REVERSE};

    private final List<Movie> movies;
    private final MovieSorter sorter = new MovieSorter(SortStrategies.create("shell"));   // Context Strategy Pattern
    private String algoKey = "shell";
    private int n = 1000;
    private int top = 10;
    private Pattern pattern = Pattern.RANDOM;

    private Main(List<Movie> movies) { this.movies = movies; }

    public static void main(String[] args) throws IOException {
        Path csv = Path.of(opt(args, "--data", "data/movies_slim.csv"));
        if (!Files.exists(csv)) {
            System.out.println("File dataset tidak ditemukan: " + csv.toAbsolutePath());
            System.out.println("Gunakan --data <path ke movies_metadata.csv atau movies_slim.csv>");
            return;
        }
        MovieLoader.LoadResult lr = MovieLoader.load(csv);
        System.out.printf(Locale.US, "=== FITUR URUTKAN FILM BERDASARKAN POPULARITAS ===%nDataset: %s%n"
                + "%,d film dimuat (%d baris dilewati karena popularity tidak valid)%n%n",
                csv.getFileName(), lr.movies().size(), lr.rowsSkipped());

        Main app = new Main(lr.movies());
        app.warmUp();

        boolean oneShot = hasAny(args, "--algo", "--n", "--pattern", "--top", "--compare");
        if (oneShot) {
            app.algoKey = opt(args, "--algo", "shell");
            app.n = Integer.parseInt(opt(args, "--n", "1000"));
            app.top = Integer.parseInt(opt(args, "--top", "10"));
            app.pattern = parsePattern(opt(args, "--pattern", "random"));
            if (hasAny(args, "--compare")) app.compare(); else app.runSort();
        } else {
            app.menuLoop();
        }
    }

    // ------------------------------------------------------------------ menu
    private void menuLoop() {
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.printf(Locale.US, "%n--- MENU ---%n"
                    + "1. Pilih algoritma pengurutan      [saat ini: %s]%n"
                    + "2. Atur jumlah film (sampel)       [saat ini: %d]%n"
                    + "3. Atur pola data awal             [saat ini: %s]%n"
                    + "4. Atur jumlah film yang ditampilkan [saat ini: top %d]%n"
                    + "5. URUTKAN berdasarkan popularitas%n"
                    + "6. Bandingkan Shell Sort vs Quick Sort pada data yang sama%n"
                    + "0. Keluar%nPilihan: ",
                    SortStrategies.create(algoKey).name(), n, pattern.label, top);
            try {
                switch (in.nextLine().trim()) {
                    case "1" -> {
                        System.out.print("Algoritma (1 = Shell Sort iteratif, 2 = Quick Sort rekursif): ");
                        algoKey = in.nextLine().trim().equals("2") ? "quick" : "shell";
                    }
                    case "2" -> {
                        System.out.print("Jumlah film (1 .. 200000; > ukuran dataset akan diduplikasi): ");
                        n = Math.max(1, Math.min(200_000, Integer.parseInt(in.nextLine().trim())));
                    }
                    case "3" -> {
                        System.out.print("Pola: 1 = acak, 2 = sudah terurut, 3 = hampir terurut, 4 = terbalik: ");
                        int c = Integer.parseInt(in.nextLine().trim());
                        pattern = APP_PATTERNS[Math.max(1, Math.min(4, c)) - 1];
                    }
                    case "4" -> {
                        System.out.print("Tampilkan berapa film teratas? ");
                        top = Math.max(1, Integer.parseInt(in.nextLine().trim()));
                    }
                    case "5" -> runSort();
                    case "6" -> compare();
                    case "0" -> { System.out.println("Sampai jumpa!"); return; }
                    default -> System.out.println("Pilihan tidak dikenal.");
                }
            } catch (NoSuchElementException e) {
                return;                                           
            } catch (NumberFormatException e) {
                System.out.println("Masukkan angka yang valid.");
            }
        }
    }

    // ------------------------------------------------------------------ fitur utama
    private void runSort() {
        Movie[] data = buildInput();
        sorter.setStrategy(SortStrategies.create(algoKey));       
        SortStats st = sorter.sort(data);

        System.out.printf(Locale.US, "%nAlgoritma : %s%nKompleksitas: %s%nData      : %,d film, pola awal = %s%n",
                sorter.getStrategy().name(), sorter.getStrategy().complexity(), n, pattern.label);
        printStats(st);
        printTop(data);
    }

    private void compare() {
        Movie[] input = buildInput();
        System.out.printf(Locale.US, "%nPerbandingan pada data yang SAMA: %,d film, pola awal = %s%n", n, pattern.label);
        System.out.printf(Locale.US, "%-24s %14s %16s%n", "Algoritma", "Waktu (ms)", "Perbandingan");
        SortStats[] r = new SortStats[2];
        String[] keys = {"shell", "quick"};
        for (int i = 0; i < 2; i++) {
            sorter.setStrategy(SortStrategies.create(keys[i]));
            r[i] = sorter.sort(input.clone());
            System.out.printf(Locale.US, "%-24s %14.3f %,16d%n", r[i].algorithm(), r[i].millis(), r[i].comparisons());
        }
        double ratio = r[1].nanos() / (double) Math.max(1, r[0].nanos());
        System.out.printf(Locale.US, "Quick Sort = %.2fx waktu Shell Sort.%n", ratio);
        if (ratio > 3) {
            System.out.println("Catatan: data sudah/hampir terurut memicu kasus terburuk Quick Sort (pivot elemen terakhir), O(n^2).");
        }
    }

    private Movie[] buildInput() {
        Movie[] base = DatasetSampler.sample(movies, n, SEED);
        Movie[] ref = DataPatterns.referenceSorted(base);
        return DataPatterns.build(pattern, ref, new Random(SEED));
    }

    private void printStats(SortStats st) {
        System.out.printf(Locale.US, "Waktu eksekusi : %.3f ms%nJumlah perbandingan: %,d%n%n", st.millis(), st.comparisons());
    }

    private void printTop(Movie[] sorted) {
        int k = Math.min(top, sorted.length);
        System.out.printf(Locale.US, "Top %d film paling populer (tren):%n", k);
        System.out.printf("%3s  %-42s | %-32s | %9s%n", "#", "Judul", "Genre", "Popularitas");
        for (int i = 0; i < k; i++) System.out.printf("%3d  %s%n", i + 1, sorted[i]);
    }

    
    private void warmUp() {
        Movie[] base = DatasetSampler.sample(movies, 2000, 1);
        for (int i = 0; i < 20; i++) {
            SortStrategy a = SortStrategies.create("shell"), b = SortStrategies.create("quick");
            a.sort(base.clone());
            b.sort(base.clone());
        }
    }

    // ------------------------------------------------------------------ util argumen
    private static String opt(String[] args, String name, String def) {
        for (int i = 0; i < args.length - 1; i++) if (args[i].equals(name)) return args[i + 1];
        return def;
    }

    private static boolean hasAny(String[] args, String... names) {
        for (String a : args) for (String n : names) if (a.equals(n)) return true;
        return false;
    }

    private static Pattern parsePattern(String s) {
        return switch (s.toLowerCase()) {
            case "sorted", "terurut" -> Pattern.SORTED;
            case "reverse", "terbalik" -> Pattern.REVERSE;
            case "nearly", "hampir" -> Pattern.NEARLY_SORTED;
            default -> Pattern.RANDOM;
        };
    }
}
