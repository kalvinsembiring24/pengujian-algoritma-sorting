package moviesort.sort;

import moviesort.model.Movie;


public class ShellSortStrategy extends AbstractMovieSort {

    @Override
    public String name() { return "Shell Sort (iteratif)"; }

    @Override
    public String complexity() { return "O(n^1.5) terburuk (gap Knuth), adaptif pada data hampir terurut, memori O(1)"; }

    @Override
    protected void doSort(Movie[] a) {
        int n = a.length;
        int h = 1;
        while (h < n / 3) h = 3 * h + 1;           // gap terbesar

        for (; h >= 1; h /= 3) {
            for (int i = h; i < n; i++) {
                Movie temp = a[i];
                int j = i;
                while (j >= h && before(temp, a[j - h])) {
                    a[j] = a[j - h];
                    j -= h;
                }
                a[j] = temp;
            }
        }
    }
}
