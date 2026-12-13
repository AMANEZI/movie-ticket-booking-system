package model;

import java.util.ArrayList;
import java.util.List;

// OOP & Encapsulation: Represents a movie and its list of showtimes
public class Movie {
    private String movieId;
    private String title;
    private String genre;
    private int durationMinutes;
    private List<Show> shows;

    public Movie(String movieId, String title, String genre, int durationMinutes) {
        this.movieId = movieId;
        this.title = title;
        this.genre = genre;
        this.durationMinutes = durationMinutes;
        this.shows = new ArrayList<>();
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public List<Show> getShows() {
        return shows;
    }

    public void setShows(List<Show> shows) {
        this.shows = shows;
    }

    public void addShow(Show show) {
        this.shows.add(show);
    }

    public Show findShowById(String showId) {
        if (showId == null) {
            return null;
        }
        for (Show show : shows) {
            if (show.getShowId().equalsIgnoreCase(showId.trim())) {
                return show;
            }
        }
        return null;
    }
}
