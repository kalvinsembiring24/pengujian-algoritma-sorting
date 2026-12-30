package moviesort.bench;

import java.util.Random;
import moviesort.model.Movie;
import moviesort.sort.ShellSortStrategy;


public final class DataPatterns {

    public enum Pattern {
        SORTED("Sudah terurut"),
        REVERSE("Urutan terbalik"),
        RANDOM("Acak"),
        NEARLY_SORTED("Hampir terurut (5% ditukar)"),
        BALANCED("Pivot seimbang (best case Quick Sort)");

        public final String label;
        Pattern(String label) { this.label = label; }
    }

    private DataPatterns() { }

    /** Salinan terurut menurun (acuan). */
    public static Movie[] referenceSorted(Movie[] base) {
        Movie[] copy = base.clone();
        new ShellSortStrategy().sort(copy);
        return copy;
    }

    /** Membangun satu susunan data bertipe {@code p} dari acuan terurut. */
    public static Movie[] build(Pattern p, Movie[] sortedRef, Random rnd) {
        int n = sortedRef.length;
        Movie[] a = sortedRef.clone();
        switch (p) {
            case SORTED -> { }
            case REVERSE -> {
                for (int i = 0, j = n - 1; i < j; i++, j--) swap(a, i, j);
            }
            case RANDOM -> shuffle(a, rnd);
            case NEARLY_SORTED -> {
                int swaps = Math.max(1, n / 20);
                for (int k = 0; k < swaps; k++) swap(a, rnd.nextInt(n), rnd.nextInt(n));
            }
            case BALANCED -> {
                Movie[] tmp = new Movie[n];
                arrangeBalanced(sortedRef, a, tmp, 0, n - 1);
            }
        }
        return a;
    }

    public static void shuffle(Movie[] a, Random rnd) {
        for (int i = a.length - 1; i > 0; i--) swap(a, i, rnd.nextInt(i + 1));
    }

  
    private static void arrangeBalanced(Movie[] sorted, Movie[] out, Movie[] tmp, int lo, int hi) {
        if (lo > hi) return;
        if (lo == hi) { out[lo] = sorted[lo]; return; }
        int mid = (lo + hi) >>> 1;
        arrangeBalanced(sorted, out, tmp, lo, mid - 1);
        arrangeBalanced(sorted, tmp, out, mid + 1, hi);       // tmp = keluaran sementara bagian kanan
        out[mid] = tmp[hi];
        for (int p = mid + 1; p < hi; p++) out[p] = tmp[p];
        out[hi] = sorted[mid];                                // pivot ditulis terakhir (area 'out' dipakai sbg scratch)
    }

    private static void swap(Movie[] a, int i, int j) {
        Movie t = a[i]; a[i] = a[j]; a[j] = t;
    }
}
