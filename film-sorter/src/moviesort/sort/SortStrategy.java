package moviesort.sort;

import moviesort.model.Movie;


public interface SortStrategy {

   
    String name();

    String complexity();

  
    SortStats sort(Movie[] data);
}
