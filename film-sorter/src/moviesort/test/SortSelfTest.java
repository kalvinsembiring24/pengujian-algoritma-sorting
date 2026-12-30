package moviesort.test;

import java.util.Random;
import moviesort.bench.DataPatterns;
import moviesort.bench.DataPatterns.Pattern;
import moviesort.model.Movie;
import moviesort.sort.MovieSorter;
import moviesort.sort.SortStats;
import moviesort.sort.SortStrategies;
import moviesort.sort.SortStrategy;

public class SortSelfTest {

    private static int passed = 0;

    public static void main(String[] args) {
        String[] keys = {"shell", "quick", "quick-m3"};
        Random rnd = new Random(7);

        for (String key : keys) {
            SortStrategy s = SortStrategies.create(key);
            check(s.name() + ": array kosong", sortsCorrectly(s, new Movie[0]));
            check(s.name() + ": 1 elemen", sortsCorrectly(s, movies(5)));
            check(s.name() + ": 2 elemen", sortsCorrectly(s, movies(3, 9)));
            check(s.name() + ": semua nilai sama (n=500)", sortsCorrectly(s, filled(500, 4.2)));

            boolean allOk = true;
            for (int n = 2; n <= 300; n += 7) {
                Movie[] a = new Movie[n];
                for (int i = 0; i < n; i++) a[i] = m(i, rnd.nextInt(20));   // banyak duplikat
                allOk &= sortsCorrectly(s, a);
            }
            check(s.name() + ": acak + duplikat (n=2..300)", allOk);

            Movie[] sortedAsc = new Movie[1000];
            for (int i = 0; i < 1000; i++) sortedAsc[i] = m(i, i);            // menaik = kebalikan target
            check(s.name() + ": urutan terbalik (n=1000)", sortsCorrectly(s, sortedAsc));
        }

        // Pola kasus terbaik/terburuk Quick Sort: jumlah perbandingan dapat diprediksi
        int n = 1000;
        Movie[] distinct = new Movie[n];
        for (int i = 0; i < n; i++) distinct[i] = m(i, n - i);                // menurun: sudah terurut
        Movie[] ref = DataPatterns.referenceSorted(distinct);
        long worst = SortStrategies.create("quick").sort(DataPatterns.build(Pattern.SORTED, ref, rnd)).comparisons();
        check("Quick Sort data terurut = n(n-1)/2 perbandingan (" + worst + ")", worst == (long) n * (n - 1) / 2);

        long best = SortStrategies.create("quick").sort(DataPatterns.build(Pattern.BALANCED, ref, rnd)).comparisons();
        check("Quick Sort pola BALANCED ~ n log2 n (" + best + " << " + worst + ")", best < 12_000);

        long shellSorted = SortStrategies.create("shell").sort(DataPatterns.build(Pattern.SORTED, ref, rnd)).comparisons();
        check("Shell Sort data terurut: perbandingan jauh < n log2 n*2 (" + shellSorted + ")", shellSorted < 12_000);

        // Dataset besar yang sudah terurut lewat MovieSorter (thread bertumpukan besar): tidak StackOverflow
        int big = 20_000;
        Movie[] bigSorted = new Movie[big];
        for (int i = 0; i < big; i++) bigSorted[i] = m(i, big - i);
        SortStats st = new MovieSorter(SortStrategies.create("quick")).sort(bigSorted);
        check("Quick Sort n=20000 terurut lewat MovieSorter tanpa StackOverflow (" + st.comparisons() + " perbandingan)",
                isNonIncreasing(bigSorted));

        System.out.println("\nSEMUA UJI LULUS: " + passed + " pemeriksaan.");
    }

    // ---------- util ----------
    private static boolean sortsCorrectly(SortStrategy s, Movie[] input) {
        Movie[] work = input.clone();
        s.sort(work);
        double[] expected = insertionReference(input);
        if (work.length != expected.length || !isNonIncreasing(work)) return false;
        for (int i = 0; i < work.length; i++) if (work[i].popularity() != expected[i]) return false;
        return true;
    }

    /** Pembanding independen: insertion sort sederhana pada array popularitas. */
    private static double[] insertionReference(Movie[] a) {
        double[] v = new double[a.length];
        for (int i = 0; i < v.length; i++) v[i] = a[i].popularity();
        for (int i = 1; i < v.length; i++) {
            double x = v[i]; int j = i - 1;
            while (j >= 0 && v[j] < x) { v[j + 1] = v[j]; j--; }
            v[j + 1] = x;
        }
        return v;
    }

    private static boolean isNonIncreasing(Movie[] a) {
        for (int i = 1; i < a.length; i++) if (a[i - 1].popularity() < a[i].popularity()) return false;
        return true;
    }

    private static Movie m(int id, double pop) { return new Movie("" + id, "Film " + id, "Drama", pop, ""); }

    private static Movie[] movies(double... pops) {
        Movie[] a = new Movie[pops.length];
        for (int i = 0; i < a.length; i++) a[i] = m(i, pops[i]);
        return a;
    }

    private static Movie[] filled(int n, double pop) {
        Movie[] a = new Movie[n];
        for (int i = 0; i < n; i++) a[i] = m(i, pop);
        return a;
    }

    private static void check(String name, boolean ok) {
        if (!ok) { System.out.println("GAGAL  : " + name); System.exit(1); }
        passed++;
        System.out.println("lulus  : " + name);
    }
}
