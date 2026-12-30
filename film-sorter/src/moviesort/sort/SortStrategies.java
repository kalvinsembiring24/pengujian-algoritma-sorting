package moviesort.sort;


public final class SortStrategies {

    private SortStrategies() { }

    public static SortStrategy create(String key) {
        return switch (key.toLowerCase()) {
            case "shell" -> new ShellSortStrategy();
            case "quick" -> new QuickSortStrategy();
            case "quick-m3" -> new QuickSortMedian3Strategy();
            default -> throw new IllegalArgumentException("Algoritma tidak dikenal: " + key + " (pilih: shell | quick)");
        };
    }
}
