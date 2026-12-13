package gui;

import model.Booking;
import model.Movie;
import model.Seat;
import model.Show;
import model.Ticket;
import model.User;
import service.BookingService;
import service.MovieService;
import util.InputValidator;
import util.InvalidInputException;
import util.SeatAlreadyBookedException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

// Swing GUI reusing existing model, service, and util classes
public class MovieBookingGUI extends JFrame {
    private static final Color AVAILABLE_COLOR = new Color(46, 160, 67);   // Green
    private static final Color BOOKED_COLOR = new Color(215, 58, 73);      // Red
    private static final Color SELECTED_COLOR = new Color(33, 136, 255);   // Blue (selected)

    private final MovieService movieService;
    private final BookingService bookingService;
    private User currentUser;

    // Booking tab components
    private JLabel userInfoLabel;
    private DefaultListModel<String> movieListModel;
    private JList<String> movieList;
    private JComboBox<String> showComboBox;
    private final JToggleButton[][] seatButtons = new JToggleButton[Show.ROWS][Show.COLS];
    private JComboBox<String> ticketTypeCombo;
    private JTextField couponField;
    private JButton bookButton;
    private JButton cancelButton;
    private JButton viewBookingsButton;
    private JLabel statusLabel;

    // Admin tab components
    private JTextField titleField;
    private JTextField genreField;
    private JTextField durationField;
    private JTextField showtimesField;
    private JComboBox<String> removeMovieCombo;

    public MovieBookingGUI() {
        this.movieService = new MovieService();
        this.bookingService = new BookingService(movieService);

        if (!promptUserLogin()) {
            System.exit(0);
        }

        initFrame();
        refreshMovieViews();
    }

    private boolean promptUserLogin() {
        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Enter your name:"));
        panel.add(nameField);
        panel.add(new JLabel("Enter your email:"));
        panel.add(emailField);

        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    null,
                    panel,
                    "Movie Ticket Booking System - Login",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (result != JOptionPane.OK_OPTION) {
                return false;
            }

            try {
                String name = InputValidator.validateNonEmpty(nameField.getText(), "Name");
                String email = InputValidator.validateEmail(emailField.getText());
                this.currentUser = new User("U1", name, email);
                return true;
            } catch (InvalidInputException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Invalid Input", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void initFrame() {
        setTitle("Movie Ticket Booking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 560);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Book & Manage Tickets", createBookingTab());
        tabbedPane.addTab("Admin (Add / Remove Movie)", createAdminTab());

        add(tabbedPane);
    }

    private JPanel createBookingTab() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top bar: user info and show selection
        JPanel topPanel = new JPanel(new BorderLayout(10, 5));
        userInfoLabel = new JLabel("Logged in as: " + currentUser.getName() + " (" + currentUser.getEmail() + ")");
        userInfoLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel showSelectPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        showSelectPanel.add(new JLabel("Select Show:"));
        showComboBox = new JComboBox<>();
        showComboBox.setPreferredSize(new Dimension(230, 26));
        showComboBox.addActionListener(e -> refreshSeatGrid());
        showSelectPanel.add(showComboBox);

        topPanel.add(userInfoLabel, BorderLayout.WEST);
        topPanel.add(showSelectPanel, BorderLayout.EAST);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Left panel: Movie list
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        leftPanel.setPreferredSize(new Dimension(260, 0));
        leftPanel.setBorder(BorderFactory.createTitledBorder("Movies"));

        movieListModel = new DefaultListModel<>();
        movieList = new JList<>(movieListModel);
        movieList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        movieList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshShowDropdown();
            }
        });
        leftPanel.add(new JScrollPane(movieList), BorderLayout.CENTER);
        mainPanel.add(leftPanel, BorderLayout.WEST);

        // Center panel: 20-seat grid + legend
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.setBorder(BorderFactory.createTitledBorder("Seat Selection (4x5 = 20 Seats)"));

        JLabel screenLabel = new JLabel("[  SCREEN THIS WAY  ]", SwingConstants.CENTER);
        screenLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        screenLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        centerPanel.add(screenLabel, BorderLayout.NORTH);

        JPanel gridPanel = new JPanel(new GridLayout(Show.ROWS, Show.COLS, 8, 8));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        for (int r = 0; r < Show.ROWS; r++) {
            for (int c = 0; c < Show.COLS; c++) {
                JToggleButton btn = new JToggleButton();
                btn.setOpaque(true);
                btn.setFocusPainted(false);
                btn.setForeground(Color.WHITE);
                btn.setFont(new Font("SansSerif", Font.BOLD, 12));
                btn.addActionListener(e -> updateSeatButtonAppearance(btn));
                seatButtons[r][c] = btn;
                gridPanel.add(btn);
            }
        }
        centerPanel.add(gridPanel, BorderLayout.CENTER);

        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 4));
        legendPanel.add(createLegendBadge("Available", AVAILABLE_COLOR));
        legendPanel.add(createLegendBadge("Selected", SELECTED_COLOR));
        legendPanel.add(createLegendBadge("Booked", BOOKED_COLOR));
        centerPanel.add(legendPanel, BorderLayout.SOUTH);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Bottom panel: Ticket options, action buttons, and status
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        controlsRow.add(new JLabel("Ticket Type:"));
        ticketTypeCombo = new JComboBox<>(new String[]{"REGULAR (Rs. 150)", "PREMIUM (Rs. 250)"});
        controlsRow.add(ticketTypeCombo);

        controlsRow.add(new JLabel("Coupon:"));
        couponField = new JTextField(10);
        couponField.setToolTipText("Optional: SAVE10 or MOVIE20");
        controlsRow.add(couponField);

        bookButton = new JButton("Book");
        bookButton.addActionListener(e -> handleBookAction());
        controlsRow.add(bookButton);

        cancelButton = new JButton("Cancel Booking");
        cancelButton.addActionListener(e -> handleCancelAction());
        controlsRow.add(cancelButton);

        viewBookingsButton = new JButton("View My Bookings");
        viewBookingsButton.addActionListener(e -> handleViewMyBookingsAction());
        controlsRow.add(viewBookingsButton);

        statusLabel = new JLabel("Select seats and click Book. (Coupons: SAVE10, MOVIE20)");
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        bottomPanel.add(controlsRow);
        bottomPanel.add(statusLabel);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        return mainPanel;
    }

    private JLabel createLegendBadge(String text, Color bgColor) {
        JLabel label = new JLabel(" " + text + " ");
        label.setOpaque(true);
        label.setBackground(bgColor);
        label.setForeground(Color.WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        return label;
    }

    private JPanel createAdminTab() {
        JPanel adminPanel = new JPanel(new BorderLayout(15, 15));
        adminPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Add Movie Form
        JPanel addPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add New Movie"));

        titleField = new JTextField();
        genreField = new JTextField();
        durationField = new JTextField();
        showtimesField = new JTextField();

        addPanel.add(new JLabel("Movie Title:"));
        addPanel.add(titleField);
        addPanel.add(new JLabel("Genre:"));
        addPanel.add(genreField);
        addPanel.add(new JLabel("Duration (30 - 360 mins):"));
        addPanel.add(durationField);
        addPanel.add(new JLabel("Showtimes (comma-separated, e.g. 10:00 AM, 06:00 PM):"));
        addPanel.add(showtimesField);

        JButton addMovieBtn = new JButton("Add Movie");
        addMovieBtn.addActionListener(e -> handleAddMovieAction());
        addPanel.add(new JLabel());
        addPanel.add(addMovieBtn);

        // Remove Movie Panel
        JPanel removePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        removePanel.setBorder(BorderFactory.createTitledBorder("Remove Movie"));

        removeMovieCombo = new JComboBox<>();
        removeMovieCombo.setPreferredSize(new Dimension(320, 28));
        JButton removeMovieBtn = new JButton("Remove Selected Movie");
        removeMovieBtn.addActionListener(e -> handleRemoveMovieAction());

        removePanel.add(new JLabel("Select Movie:"));
        removePanel.add(removeMovieCombo);
        removePanel.add(removeMovieBtn);

        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.add(addPanel);
        wrapper.add(Box.createVerticalStrut(20));
        wrapper.add(removePanel);

        adminPanel.add(wrapper, BorderLayout.NORTH);
        return adminPanel;
    }

    private void refreshMovieViews() {
        movieListModel.clear();
        removeMovieCombo.removeAllItems();

        List<Movie> movies = movieService.getAllMovies();
        for (Movie m : movies) {
            String display = m.getMovieId() + " - " + m.getTitle()
                    + " (" + m.getGenre() + ", " + m.getDurationMinutes() + "m)";
            movieListModel.addElement(display);
            removeMovieCombo.addItem(m.getMovieId() + " - " + m.getTitle());
        }

        if (!movies.isEmpty()) {
            movieList.setSelectedIndex(0);
        } else {
            showComboBox.removeAllItems();
            clearSeatGrid();
        }
    }

    private void refreshShowDropdown() {
        showComboBox.removeAllItems();
        Movie selectedMovie = getSelectedMovie();
        if (selectedMovie == null) {
            clearSeatGrid();
            return;
        }
        for (Show s : selectedMovie.getShows()) {
            showComboBox.addItem(s.getShowId() + " - " + s.getShowTime()
                    + " (" + s.getAvailableSeatCount() + "/20 free)");
        }
        if (showComboBox.getItemCount() > 0) {
            showComboBox.setSelectedIndex(0);
        }
        refreshSeatGrid();
    }

    private void refreshSeatGrid() {
        Show selectedShow = getSelectedShow();
        if (selectedShow == null) {
            clearSeatGrid();
            return;
        }
        Seat[][] seats = selectedShow.getSeats();
        for (int r = 0; r < Show.ROWS; r++) {
            for (int c = 0; c < Show.COLS; c++) {
                Seat seat = seats[r][c];
                JToggleButton btn = seatButtons[r][c];
                btn.setText(seat.getSeatNumber());
                btn.setSelected(false);
                if (seat.isBooked()) {
                    btn.setEnabled(false);
                    btn.setBackground(BOOKED_COLOR);
                } else {
                    btn.setEnabled(true);
                    btn.setBackground(AVAILABLE_COLOR);
                }
            }
        }
    }

    private void clearSeatGrid() {
        for (int r = 0; r < Show.ROWS; r++) {
            for (int c = 0; c < Show.COLS; c++) {
                JToggleButton btn = seatButtons[r][c];
                btn.setText("--");
                btn.setSelected(false);
                btn.setEnabled(false);
                btn.setBackground(Color.GRAY);
            }
        }
    }

    private void updateSeatButtonAppearance(JToggleButton btn) {
        if (!btn.isEnabled()) {
            btn.setBackground(BOOKED_COLOR);
        } else if (btn.isSelected()) {
            btn.setBackground(SELECTED_COLOR);
        } else {
            btn.setBackground(AVAILABLE_COLOR);
        }
    }

    private Movie getSelectedMovie() {
        int idx = movieList.getSelectedIndex();
        List<Movie> movies = movieService.getAllMovies();
        if (idx < 0 || idx >= movies.size()) {
            return null;
        }
        return movies.get(idx);
    }

    private Show getSelectedShow() {
        Movie movie = getSelectedMovie();
        if (movie == null) {
            return null;
        }
        int idx = showComboBox.getSelectedIndex();
        List<Show> shows = movie.getShows();
        if (idx < 0 || idx >= shows.size()) {
            return null;
        }
        return shows.get(idx);
    }

    private List<String> getSelectedSeatNumbers() {
        List<String> selected = new ArrayList<>();
        for (int r = 0; r < Show.ROWS; r++) {
            for (int c = 0; c < Show.COLS; c++) {
                if (seatButtons[r][c].isEnabled() && seatButtons[r][c].isSelected()) {
                    selected.add(seatButtons[r][c].getText());
                }
            }
        }
        return selected;
    }

    private void handleBookAction() {
        Movie movie = getSelectedMovie();
        Show show = getSelectedShow();
        List<String> seats = getSelectedSeatNumbers();

        if (movie == null || show == null) {
            showError("Please select a movie and a showtime.");
            return;
        }
        if (seats.isEmpty()) {
            showError("Please select at least one green available seat.");
            return;
        }

        String ticketType = (ticketTypeCombo.getSelectedIndex() == 0) ? "REGULAR" : "PREMIUM";
        String coupon = couponField.getText().trim();

        setControlsEnabled(false);
        statusLabel.setText("Processing payment on background thread...");

        // Run booking (which starts PaymentProcessor thread) off the Swing EDT
        SwingWorker<Booking, Void> worker = new SwingWorker<>() {
            @Override
            protected Booking doInBackground() throws SeatAlreadyBookedException, InvalidInputException {
                if (coupon.isEmpty()) {
                    return bookingService.bookTicket(currentUser, movie, show, seats, ticketType);
                } else {
                    return bookingService.bookTicket(currentUser, movie, show, seats, ticketType, coupon);
                }
            }

            @Override
            protected void done() {
                setControlsEnabled(true);
                try {
                    Booking booking = get();
                    couponField.setText("");
                    int selectedShowIdx = showComboBox.getSelectedIndex();
                    refreshShowDropdown();
                    if (selectedShowIdx >= 0 && selectedShowIdx < showComboBox.getItemCount()) {
                        showComboBox.setSelectedIndex(selectedShowIdx);
                    }
                    statusLabel.setText("Booking confirmed: " + booking.getBookingId());

                    String msg = String.format(
                            "Booking Confirmed!%nBooking ID: %s%nMovie: %s%nShow: %s%nSeats: %s (%s)%nCoupon: %s%nTotal Paid: Rs. %.2f",
                            booking.getBookingId(),
                            booking.getMovieTitle(),
                            booking.getShowTime(),
                            String.join(", ", booking.getSeatNumbers()),
                            ticketType,
                            booking.getCouponCode(),
                            booking.getTotalAmount()
                    );
                    JOptionPane.showMessageDialog(MovieBookingGUI.this, msg, "Booking Receipt", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    statusLabel.setText("Booking failed: " + cause.getMessage());
                    refreshSeatGrid();
                    showError(cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void handleCancelAction() {
        List<Booking> myBookings = bookingService.getBookingsForUser(currentUser);
        List<String> activeIds = new ArrayList<>();
        for (Booking b : myBookings) {
            if ("CONFIRMED".equalsIgnoreCase(b.getStatus())) {
                activeIds.add(b.getBookingId() + " - " + b.getMovieTitle()
                        + " (" + String.join(", ", b.getSeatNumbers()) + ")");
            }
        }

        if (activeIds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You have no active bookings to cancel.",
                    "Cancel Booking", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String choice = (String) JOptionPane.showInputDialog(
                this,
                "Select a booking to cancel:",
                "Cancel Booking",
                JOptionPane.QUESTION_MESSAGE,
                null,
                activeIds.toArray(new String[0]),
                activeIds.get(0)
        );

        if (choice == null) {
            return;
        }

        String bookingId = choice.split(" - ")[0].trim();
        try {
            Booking cancelled = bookingService.cancelBooking(bookingId, currentUser);
            int selectedShowIdx = showComboBox.getSelectedIndex();
            refreshShowDropdown();
            if (selectedShowIdx >= 0 && selectedShowIdx < showComboBox.getItemCount()) {
                showComboBox.setSelectedIndex(selectedShowIdx);
            }
            statusLabel.setText("Cancelled booking: " + cancelled.getBookingId());
            JOptionPane.showMessageDialog(this,
                    "Booking " + cancelled.getBookingId() + " cancelled and seats released.",
                    "Cancelled", JOptionPane.INFORMATION_MESSAGE);
        } catch (InvalidInputException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    private void handleViewMyBookingsAction() {
        List<Booking> myBookings = bookingService.getBookingsForUser(currentUser);
        if (myBookings.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No bookings found for " + currentUser.getEmail(),
                    "My Bookings", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (Booking b : myBookings) {
            List<Ticket> tickets = b.getTickets();
            String type = tickets.isEmpty() ? "N/A" : tickets.get(0).getTicketType();
            sb.append("Booking ID : ").append(b.getBookingId()).append(" [").append(b.getStatus()).append("]\n")
              .append("Movie      : ").append(b.getMovieTitle()).append(" (").append(b.getMovieId()).append(")\n")
              .append("Showtime   : ").append(b.getShowTime()).append(" (").append(b.getShowId()).append(")\n")
              .append("Seats      : ").append(String.join(", ", b.getSeatNumbers())).append(" (").append(type).append(")\n")
              .append("Coupon     : ").append(b.getCouponCode()).append("\n")
              .append(String.format("Total Paid : Rs. %.2f%n", b.getTotalAmount()))
              .append("--------------------------------------------------\n");
        }

        JTextArea textArea = new JTextArea(sb.toString(), 16, 42);
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(textArea),
                "My Bookings (" + currentUser.getName() + ")", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleAddMovieAction() {
        try {
            String title = InputValidator.validateNonEmpty(titleField.getText(), "Movie title");
            String genre = InputValidator.validateNonEmpty(genreField.getText(), "Genre");
            int duration = InputValidator.validateIntInRange(durationField.getText(), 30, 360, "Duration");

            String rawShowtimes = showtimesField.getText();
            if (rawShowtimes == null || rawShowtimes.trim().isEmpty()) {
                throw new InvalidInputException("Please enter at least one showtime.");
            }
            String[] parts = rawShowtimes.split(",");
            List<String> showTimes = new ArrayList<>();
            for (String part : parts) {
                if (!part.trim().isEmpty()) {
                    showTimes.add(InputValidator.validateNonEmpty(part, "Showtime"));
                }
            }
            if (showTimes.isEmpty() || showTimes.size() > 5) {
                throw new InvalidInputException("Please provide between 1 and 5 showtimes.");
            }

            Movie added = movieService.addMovie(title, genre, duration, showTimes);
            titleField.setText("");
            genreField.setText("");
            durationField.setText("");
            showtimesField.setText("");

            refreshMovieViews();
            JOptionPane.showMessageDialog(this,
                    "Added movie: " + added.getTitle() + " (" + added.getMovieId() + ")",
                    "Movie Added", JOptionPane.INFORMATION_MESSAGE);
        } catch (InvalidInputException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    private void handleRemoveMovieAction() {
        if (removeMovieCombo.getSelectedItem() == null) {
            showError("No movies available to remove.");
            return;
        }
        String selected = (String) removeMovieCombo.getSelectedItem();
        String movieId = selected.split(" - ")[0].trim();

        try {
            Movie removed = movieService.removeMovie(movieId);
            refreshMovieViews();
            JOptionPane.showMessageDialog(this,
                    "Removed movie: " + removed.getTitle() + " (" + removed.getMovieId() + ")",
                    "Movie Removed", JOptionPane.INFORMATION_MESSAGE);
        } catch (InvalidInputException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    private void setControlsEnabled(boolean enabled) {
        bookButton.setEnabled(enabled);
        cancelButton.setEnabled(enabled);
        viewBookingsButton.setEnabled(enabled);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                MovieBookingGUI gui = new MovieBookingGUI();
                gui.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                        null,
                        e.getMessage(),
                        "Database Connection Error",
                        JOptionPane.ERROR_MESSAGE
                );
                System.exit(1);
            }
        });
    }
}
