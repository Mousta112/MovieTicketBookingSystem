package cinema;

import java.awt.*;
import java.io.IOException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import static cinema.CinemaStyle.*;

/** Three views share a single service. All Swing state is updated on the event thread. */
public final class BookingWindow extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH);
    private final TicketBookingSystem system;
    private final SessionManager session = SessionManager.getInstance();
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = panel(cards, BACK, 0);
    private final JPanel navigation = panel(new FlowLayout(FlowLayout.LEFT, 6, 0), BACK, 0);
    private final JButton profile = button("", false);
    private final JComboBox<String> genre = new JComboBox<>(new String[]{"All genres", "Action", "Comedy", "Drama"});
    private final JPanel films = panel(new GridLayout(0, 1, 0, 6), PANEL, 0);
    private final JPanel seats = panel(new GridLayout(), PANEL, 0);
    private final Screen screen = new Screen();
    private final JLabel seatLabel = label("", 18, TEXT);
    private final JLabel subtotal = label("", 14, MUTED);
    private final JLabel breakdown = label("", 14, GOLD);
    private final JLabel total = label("", 24, GOLD);
    private final JCheckBox student = option("Student discount (20%)");
    private final JCheckBox snack = option("Snack (+35 EGP)");
    private final JButton confirm = button("Book seat", true);
    private final JTable history = table("Movie", "Room", "Starts", "Seat", "Ticket", "EGP");
    private final JTable timetable = table("Movie", "Genre", "Room", "Format", "Starts");
    private java.util.List<Booking> receipts;
    private java.util.List<Showtime> schedule;
    private Showtime selected;
    private String seat;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                JFrame frame = new JFrame("Movie Ticket Booking System");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(new BookingWindow(TicketBookingSystem.getInstance()));
                frame.setMinimumSize(new Dimension(970, 640));
                frame.setSize(1200, 750);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, ex.toString(), "Could not start cinema", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    BookingWindow(TicketBookingSystem system) {
        super(new BorderLayout(0, 14));
        this.system = system;
        setBackground(BACK);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        JPanel header = panel(new BorderLayout(26, 0), BACK, 0);
        header.add(label("Grand Cinema", 24, GOLD), BorderLayout.WEST);
        header.add(navigation);
        header.add(profile, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        add(pages);
        addPage("Book tickets", bookingPage());
        addPage("My bookings", recordsPage(false));
        addPage("Schedule", recordsPage(true));
        profile.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Customer name", session.customer());
            if (name != null) act(() -> {
                session.switchTo(name);
                student.setSelected(false);
                snack.setSelected(false);
                loadProfile();
            });
        });
        genre.addActionListener(e -> {
            session.prefer((String) genre.getSelectedItem());
            refresh();
        });
        // Observer: a single committed change refreshes all three pages.
        system.observe(event -> refresh());
        loadProfile();
        ((JButton) navigation.getComponent(0)).doClick(0);
    }

    private void loadProfile() {
        String name = session.customer();
        profile.setText("Profile  /  " + (name.length() > 15 ? name.substring(0, 14) + "..." : name));
        profile.setToolTipText("Switch profile: " + name);
        genre.setSelectedItem(session.genre());
        refresh();
    }

    private void addPage(String name, JPanel page) {
        JButton tab = button(name, false);
        navigation.add(tab);
        pages.add(page, name);
        tab.addActionListener(e -> {
            for (Component item : navigation.getComponents()) {
                item.setBackground(item == tab ? TILE : BACK);
                item.setForeground(item == tab ? GOLD : MUTED);
            }
            cards.show(pages, name);
        });
    }

    /** Keep movie selection, seat map and itemised price visible together. */
    private JPanel bookingPage() {
        JPanel page = panel(new BorderLayout(14, 0), BACK, 0);
        JPanel browse = panel(new BorderLayout(0, 15), PANEL, 15);
        browse.setPreferredSize(new Dimension(267, 0));
        JPanel filters = panel(new GridLayout(2, 1, 0, 9), PANEL, 0);
        filters.add(label("Now showing", 23, TEXT));
        genre.setBackground(TILE);
        genre.setForeground(TEXT);
        genre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        filters.add(genre);
        browse.add(filters, BorderLayout.NORTH);
        JPanel list = panel(new BorderLayout(), PANEL, 0);
        list.add(films, BorderLayout.NORTH);
        browse.add(scroll(list));
        page.add(browse, BorderLayout.WEST);

        JPanel room = panel(new BorderLayout(0, 6), BACK, 0);
        room.add(screen, BorderLayout.NORTH);
        seats.setBackground(BACK);
        room.add(seats);
        JPanel legend = panel(new FlowLayout(FlowLayout.CENTER, 12, 4), BACK, 0);
        legend.add(label("\u25a0 Available", 13, new Color(0xEA605D)));
        legend.add(label("\u25a0 Selected", 13, GOLD));
        legend.add(label("X  Sold", 13, MUTED));
        room.add(legend, BorderLayout.SOUTH);
        page.add(room);
        page.add(checkout(), BorderLayout.EAST);
        return page;
    }

    private JPanel checkout() {
        JPanel box = panel(new BorderLayout(), PANEL, 18);
        box.setPreferredSize(new Dimension(250, 0));
        JPanel summary = panel(new BorderLayout(0, 12), PANEL, 0);
        summary.add(banner("popcorn", "Your ticket", 95), BorderLayout.NORTH);
        JPanel charges = panel(new GridLayout(0, 1, 0, 7), PANEL, 0);
        charges.add(seatLabel);
        charges.add(subtotal);
        charges.add(student);
        charges.add(snack);
        charges.add(breakdown);
        summary.add(charges);
        box.add(summary, BorderLayout.NORTH);
        JPanel payment = panel(new GridLayout(3, 1, 0, 6), PANEL, 0);
        payment.add(label("Total", 14, MUTED));
        payment.add(total);
        payment.add(confirm);
        box.add(payment, BorderLayout.SOUTH);
        student.addActionListener(e -> updatePrice());
        snack.addActionListener(e -> updatePrice());
        confirm.addActionListener(e -> act(() -> {
            // A successful sale triggers refresh synchronously, so retain the original film for the receipt.
            Showtime booked = selected;
            Booking b = system.book(session.customer(), booked.id, seat, student.isSelected(), snack.isSelected());
            JOptionPane.showMessageDialog(this, booked.movie.title + "   /   " + booked.room.name
                    + "\n" + TIME.format(booked.start) + "   /   Seat " + b.seat
                    + "\n" + b.fare + "   /   " + b.total + " EGP\nReference: " + b.id,
                    "Booking confirmed", JOptionPane.INFORMATION_MESSAGE);
        }));
        return box;
    }

    /** Show a poster and the exact time for each screening, including repeats. */
    private void drawFilms() {
        films.removeAll();
        for (Showtime s : schedule) {
            if (!s.start.isAfter(LocalDateTime.now())) continue;
            if (genre.getSelectedIndex() != 0 && !s.movie.genre().equals(genre.getSelectedItem())) continue;
            if (selected == null) selected = s;
            JButton item = button("", false);
            item.setLayout(new BorderLayout(9, 0));
            item.setPreferredSize(new Dimension(200, 112));
            item.setBackground(selected == s ? TILE : PANEL);
            item.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(selected == s ? GOLD : TILE),
                    BorderFactory.createEmptyBorder(7, 7, 7, 7)));
            item.add(new JLabel(new Poster(s.movie.genre())), BorderLayout.WEST);
            JPanel info = panel(new GridLayout(3, 1), item.getBackground(), 0);
            info.add(label(s.movie.title, 16, TEXT));
            info.add(label(s.movie.genre() + " / " + s.room.format(), 12, MUTED));
            info.add(label(TIME.format(s.start), 13, GOLD));
            item.add(info);
            item.setToolTipText(s.toString());
            item.getAccessibleContext().setAccessibleName(s.toString());
            item.addActionListener(e -> {
                selected = s;
                seat = null;
                drawFilms();
                drawSeats();
            });
            films.add(item);
        }
        if (films.getComponentCount() == 0) films.add(label("No upcoming shows", 14, MUTED));
        films.revalidate();
        films.repaint();
    }

    /** The central aisle separates blocks of three. Sold seats carry an X as well as a different color. */
    private void drawSeats() {
        seats.removeAll();
        screen.display(selected == null ? "No screenings" : selected.movie.title,
                selected == null ? "Add a show in Schedule" : selected.room + "   /   " + TIME.format(selected.start));
        if (selected != null) {
            seats.setLayout(new GridLayout(selected.room.rows, 1, 0, 3));
            for (int row = 0; row < selected.room.rows; row++) {
                JPanel line = panel(new GridLayout(1, 2, 24, 0), BACK, 0);
                // The rows nearest the screen appear narrower from the back of the hall.
                int inset = (selected.room.rows - row) * 5;
                line.setBorder(BorderFactory.createEmptyBorder(0, inset, 0, inset));
                for (int side = 0; side < 2; side++) {
                    JPanel block = panel(new GridLayout(1, 3, 6, 0), BACK, 0);
                    for (int col = 0; col < 3; col++) {
                        String id = selected.room.seat(row * 6 + side * 3 + col);
                        boolean sold = system.occupied(selected.id, id);
                        JButton place = new Seat(id, sold, id.equals(seat));
                        place.setToolTipText("Seat " + id + (sold ? " (sold)" : ""));
                        place.addActionListener(e -> {
                            seat = id.equals(seat) ? null : id;
                            drawSeats();
                        });
                        block.add(place);
                    }
                    line.add(block);
                }
                seats.add(line);
            }
        }
        seats.revalidate();
        seats.repaint();
        updatePrice();
    }

    private void updatePrice() {
        seatLabel.setText(seat == null ? "Choose a seat" : "Seat " + seat);
        confirm.setEnabled(seat != null);
        confirm.setBackground(seat == null ? SOLD : GOLD);
        subtotal.setText(selected == null ? "" : "Base price     " + selected.room.basePrice + " EGP");
        if (selected == null) {
            breakdown.setText("");
            total.setText("--");
            return;
        }
        int admission = system.quote(selected, student.isSelected(), false).price();
        int price = system.quote(selected, student.isSelected(), snack.isSelected()).price();
        breakdown.setText(snack.isSelected() ? admission + " EGP + " + (price-admission) + " EGP snack"
                : student.isSelected() ? "Student fare   " + admission + " EGP" : "");
        total.setText(price + " EGP");
    }

    /** Booking and schedule tables use the same read-only layout and separate actions. */
    private JPanel recordsPage(boolean manage) {
        JPanel page = panel(new BorderLayout(0, 18), PANEL, 20);
        page.add(banner(manage ? "reel" : "booth", manage ? "Screening schedule" : "My bookings", 105), BorderLayout.NORTH);
        page.add(scroll(manage ? timetable : history));
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 10, 0), PANEL, 0);
        if (manage) {
            actions.add(command("Remove screening", false, () -> {
                Showtime s = schedule.get(selectedRow(timetable));
                if (ask("Remove " + s + "?")) system.removeShow(s.id);
            }));
            actions.add(command("Repeat screening", false, () -> edit(schedule.get(selectedRow(timetable)))));
            actions.add(command("Add screening", true, () -> edit(null)));
        } else {
            actions.add(command("Cancel booking", false, () -> {
                Booking b = receipts.get(selectedRow(history));
                if (ask("Cancel " + system.show(b.showId).movie.title + ", seat " + b.seat + "?"))
                    system.cancel(session.customer(), b.id);
            }));
        }
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    private int selectedRow(JTable table) {
        if (table.getSelectedRow() < 0) throw new IllegalArgumentException("Select a row first.");
        return table.getSelectedRow();
    }

    /** Repeat asks for a date only. The prototype supplies the film and room. */
    private void edit(Showtime original) throws IOException {
        JTextField title = new JTextField(18);
        JTextField room = new JTextField(18);
        JComboBox<String> type = new JComboBox<>(new String[]{"Action", "Comedy", "Drama"});
        JComboBox<String> format = new JComboBox<>(new String[]{"Cinema Hall", "IMAX"});
        LocalDateTime start = LocalDateTime.now().plusDays(1).withSecond(0).withNano(0);
        if (original != null) {
            start = original.start.plusDays(1);
            if (!start.isAfter(LocalDateTime.now())) start = LocalDate.now().plusDays(1).atTime(original.start.toLocalTime());
        }
        JSpinner time = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor editor = new JSpinner.DateEditor(time, "yyyy-MM-dd HH:mm");
        editor.getFormat().setLenient(false);
        time.setEditor(editor);
        time.setValue(Date.from(start.atZone(ZoneId.systemDefault()).toInstant()));
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        if (original == null) {
            form.add(new JLabel("Movie title"));
            form.add(title);
            form.add(new JLabel("Genre"));
            form.add(type);
            form.add(new JLabel("Room name"));
            form.add(room);
            form.add(new JLabel("Format"));
            form.add(format);
        } else {
            form.add(new JLabel(original.movie.title));
            form.add(new JLabel(original.room.toString()));
        }
        form.add(new JLabel("Start (yyyy-MM-dd HH:mm)"));
        form.add(time);
        String caption = original == null ? "Add screening" : "Repeat screening";
        if (JOptionPane.showConfirmDialog(this, form, caption, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            time.commitEdit();
        } catch (java.text.ParseException ex) {
            throw new IllegalArgumentException("Enter a valid date and time.");
        }
        start = LocalDateTime.ofInstant(((Date) time.getValue()).toInstant(), ZoneId.systemDefault());
        if (original != null) system.repeat(original.id, start);
        else system.schedule(MovieFactory.create((String) type.getSelectedItem(), title.getText()),
                TheaterFactory.create((String) format.getSelectedItem(), room.getText()), start);
    }

    /** Keep the selected film only while it is still in the filtered schedule. */
    private void refresh() {
        seat = null;
        schedule = system.shows();
        if (selected != null && (!schedule.contains(selected) || !selected.start.isAfter(LocalDateTime.now())
                || (genre.getSelectedIndex() != 0 && !selected.movie.genre().equals(genre.getSelectedItem())))) selected = null;
        drawFilms();
        drawSeats();
        DefaultTableModel shows = (DefaultTableModel) timetable.getModel();
        shows.setRowCount(0);
        for (Showtime s : schedule) {
            shows.addRow(new Object[]{s.movie.title, s.movie.genre(), s.room.name, s.room.format(), s.start.toString().replace('T', ' ')});
        }
        DefaultTableModel orders = (DefaultTableModel) history.getModel();
        orders.setRowCount(0);
        receipts = system.bookings(session.customer());
        for (Booking b : receipts) {
            Showtime s = system.show(b.showId);
            orders.addRow(new Object[]{s.movie.title, s.room.name, s.start.toString().replace('T', ' '), b.seat, b.fare, b.total});
        }
    }

    private static JCheckBox option(String text) {
        JCheckBox box = new JCheckBox(text);
        box.setForeground(TEXT);
        box.setBackground(PANEL);
        box.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        return box;
    }

    private static JScrollPane scroll(Component content) {
        JScrollPane pane = new JScrollPane(content);
        pane.setBorder(null);
        pane.getViewport().setBackground(PANEL);
        pane.getVerticalScrollBar().setUnitIncrement(24);
        return pane;
    }

    private static JTable table(String... columns) {
        JTable table = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setGridColor(TILE);
        table.setSelectionBackground(GOLD);
        table.setSelectionForeground(BACK);
        table.setRowHeight(42);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        javax.swing.table.DefaultTableCellRenderer header = new javax.swing.table.DefaultTableCellRenderer();
        header.setBackground(TILE);
        header.setForeground(GOLD);
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        table.getTableHeader().setDefaultRenderer(header);
        table.getTableHeader().setPreferredSize(new Dimension(0, 35));
        table.getTableHeader().setBackground(TILE);
        table.getTableHeader().setForeground(TEXT);
        return table;
    }

    /** Form callbacks may fail validation or encounter a disk error. */
    private interface Action { void run() throws IOException; }

    private JButton command(String name, boolean primary, Action action) {
        JButton b = button(name, primary);
        b.addActionListener(e -> act(action));
        return b;
    }

    private void act(Action action) {
        try {
            action.run();
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cinema booking", JOptionPane.WARNING_MESSAGE);
        }
    }

    private boolean ask(String question) {
        return JOptionPane.showConfirmDialog(this, question, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
