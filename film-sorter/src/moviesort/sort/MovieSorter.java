package moviesort.sort;

import moviesort.model.Movie;

public class MovieSorter {

    private static final long STACK_BYTES = 512L * 1024 * 1024;

    private SortStrategy strategy;

    public MovieSorter(SortStrategy strategy) { this.strategy = strategy; }

    public void setStrategy(SortStrategy strategy) { this.strategy = strategy; }

    public SortStrategy getStrategy() { return strategy; }

    /**
     * Mengurutkan data (in-place). Dijalankan pada thread bertumpukan besar agar Quick Sort
     * rekursif tidak StackOverflow pada dataset penuh (45 ribu film) yang sudah terurut
     * (kedalaman rekursi kasus terburuk = n). Waktu yang dilaporkan tetap hanya waktu pengurutan.
     */
    public SortStats sort(Movie[] data) {
        SortStats[] result = new SortStats[1];
        Throwable[] error = new Throwable[1];
        Thread t = new Thread(null, () -> {
            try { result[0] = strategy.sort(data); } catch (Throwable e) { error[0] = e; }
        }, "movie-sort", STACK_BYTES);
        t.start();
        try { t.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        if (error[0] != null) throw new IllegalStateException("Pengurutan gagal: " + error[0], error[0]);
        return result[0];
    }
}
