package service;

import model.Movie;
import model.Show;
import util.DatabaseManager;
import util.InvalidInputException;

import java.util.ArrayList;
import java.util.List;

// Service Layer: Manages movies and showtimes with MySQL (JDBC) persistence
public class MovieService {
    private final List<Movie> movies;

    public MovieService() {
        this.movies = DatabaseManager.loadMovies();
    }

    public List<Movie> getAllMovies() {
        return movies;
    }

    public Movie findMovieById(String movieId) {
        if (movieId == null) {
            return null;
        }
        for (Movie movie : movies) {
            if (movie.getMovieId().equalsIgnoreCase(movieId.trim())) {
                return movie;
            }
        }
        return null;
    }

    public void displayMoviesAndShows() {
        System.out.println("\n================ NOW SHOWING ================");
        if (movies.isEmpty()) {
            System.out.println("No movies available right now.");
            System.out.println("=============================================");
            return;
        }
        for (Movie movie : movies) {
            System.out.println(movie.getMovieId() + " | " + movie.getTitle()
                    + " | Genre: " + movie.getGenre()
                    + " | Duration: " + movie.getDurationMinutes() + " mins");
            for (Show show : movie.getShows()) {
                System.out.println("     -> " + show.getShowId() + " : " + show.getShowTime()
                        + " (Available seats: " + show.getAvailableSeatCount() + "/20)");
            }
        }
        System.out.println("=============================================");
    }

    public Movie addMovie(String title, String genre, int durationMinutes, List<String> showTimes)
            throws InvalidInputException {
        if (showTimes == null || showTimes.isEmpty()) {
            throw new InvalidInputException("At least one showtime is required.");
        }

        String newId = generateNextMovieId();
        Movie movie = new Movie(newId, title, genre, durationMinutes);
        for (int i = 0; i < showTimes.size(); i++) {
            String showId = "S" + (i + 1);
            movie.addShow(new Show(showId, showTimes.get(i)));
        }

        DatabaseManager.addMovie(movie);
        movies.add(movie);
        return movie;
    }

    public Movie removeMovie(String movieId) throws InvalidInputException {
        Movie movie = findMovieById(movieId);
        if (movie == null) {
            throw new InvalidInputException("Movie not found with ID: " + movieId);
        }
        DatabaseManager.removeMovie(movie.getMovieId());
        movies.remove(movie);
        return movie;
    }

    private String generateNextMovieId() {
        int maxNum = 0;
        for (Movie movie : movies) {
            String id = movie.getMovieId();
            if (id.startsWith("M")) {
                try {
                    int num = Integer.parseInt(id.substring(1));
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "M" + (maxNum + 1);
    }

    public List<String> getMovieSummaryList() {
        List<String> list = new ArrayList<>();
        for (Movie m : movies) {
            list.add(m.getMovieId() + " - " + m.getTitle());
        }
        return list;
    }
}
