package moviesort.sort;

import moviesort.model.Movie;


public class QuickSortStrategy extends AbstractMovieSort {

    @Override
    public String name() { return "Quick Sort (rekursif)"; }

    @Override
    public String complexity() { return "O(n log n) rata-rata, O(n^2) terburuk (data terurut, pivot terakhir), memori O(log n) s.d. O(n)"; }

    @Override
    protected void doSort(Movie[] a) {
        quickSort(a, 0, a.length - 1);
    }

    private void quickSort(Movie[] a, int lo, int hi) {
        if (lo >= hi) return;                       // basis rekursi: 0 atau 1 elemen
        int p = partition(a, lo, hi);
        quickSort(a, lo, p - 1);
        quickSort(a, p + 1, hi);
    }

    private int partition(Movie[] a, int lo, int hi) {
        choosePivot(a, lo, hi);                     // pivot dipindah ke a[hi]
        Movie pivot = a[hi];
        int i = lo - 1;
        for (int j = lo; j < hi; j++) {
            if (before(a[j], pivot)) {
                i++;
                swap(a, i, j);
            }
        }
        swap(a, i + 1, hi);
        return i + 1;
    }

    /** Hook pemilihan pivot. Varian klasik: tidak melakukan apa-apa (pivot = elemen terakhir). */
    protected void choosePivot(Movie[] a, int lo, int hi) { }
}
