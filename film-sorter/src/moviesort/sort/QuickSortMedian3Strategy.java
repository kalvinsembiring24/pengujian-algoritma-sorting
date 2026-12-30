package moviesort.sort;

import moviesort.model.Movie;


public class QuickSortMedian3Strategy extends QuickSortStrategy {

    @Override
    public String name() { return "Quick Sort median-of-3 (rekursif)"; }

    @Override
    public String complexity() { return "O(n log n) rata-rata; data terurut tidak lagi memicu O(n^2), tetapi input adversarial masih bisa"; }

    @Override
    protected void choosePivot(Movie[] a, int lo, int hi) {
        int mid = (lo + hi) >>> 1;
        if (before(a[mid], a[lo])) swap(a, lo, mid);
        if (before(a[hi], a[lo])) swap(a, lo, hi);
        if (before(a[hi], a[mid])) swap(a, mid, hi);
        swap(a, mid, hi);                           // median -> a[hi] sebagai pivot
    }
}
