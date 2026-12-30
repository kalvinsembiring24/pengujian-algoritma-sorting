package moviesort.sort;


public record SortStats(String algorithm, int n, long comparisons, long nanos) {

    public double millis() { return nanos / 1_000_000.0; }

    public double micros() { return nanos / 1_000.0; }
}
