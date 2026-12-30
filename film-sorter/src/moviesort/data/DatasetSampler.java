package moviesort.data;

import moviesort.model.Movie;

import java.util.List;
import java.util.Random;

/** Mengambil n film dari dataset: sampling tanpa pengembalian; jika n > ukuran dataset, data diduplikasi berputar. */
public final class DatasetSampler {

    private DatasetSampler() { }

    public static Movie[] sample(List<Movie> source, int n, long seed) {
        if (source.isEmpty()) throw new IllegalArgumentException("Dataset kosong");
        Random rnd = new Random(seed);
        int size = source.size();

        // indeks 0..size-1 diacak parsial (Fisher–Yates), cukup n langkah pertama
        int[] idx = new int[size];
        for (int i = 0; i < size; i++) idx[i] = i;
        int take = Math.min(n, size);
        for (int i = 0; i < take; i++) {
            int j = i + rnd.nextInt(size - i);
            int t = idx[i]; idx[i] = idx[j]; idx[j] = t;
        }

        Movie[] out = new Movie[n];
        for (int i = 0; i < n; i++) {
            out[i] = source.get(idx[i % take]);          // i >= take => duplikasi
        }
        return out;
    }
}
