package moviesort.sort;

import moviesort.model.Movie;


abstract class AbstractMovieSort implements SortStrategy {

    private long comparisons;

    @Override
    public final SortStats sort(Movie[] data) {
        comparisons = 0;
        long start = System.nanoTime();
        doSort(data);
        long elapsed = System.nanoTime() - start;
        return new SortStats(name(), data.length, comparisons, elapsed);
    }

    protected abstract void doSort(Movie[] a);

    /** @return true bila x harus berada SEBELUM y (popularitas x lebih tinggi). */
    protected final boolean before(Movie x, Movie y) {
        comparisons++;
        return x.popularity() > y.popularity();
    }

    protected static void swap(Movie[] a, int i, int j) {
        Movie t = a[i]; a[i] = a[j]; a[j] = t;
    }
}
