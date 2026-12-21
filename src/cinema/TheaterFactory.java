package cinema;

/** Keeps room creation and format-specific capacities/prices outside the GUI. */
public final class TheaterFactory {
    private TheaterFactory() {}
    public static Theater create(String format, String name) {
        if (name.trim().isEmpty()) throw new IllegalArgumentException("Enter a room name.");
        switch (format) {
            case "Cinema Hall": return new Hall(name.trim());
            case "IMAX": return new Imax(name.trim());
            default: throw new IllegalArgumentException("Unknown room format.");
        }
    }
    /** A standard room offers 24 seats at EGP 100 each. */
    private static final class Hall extends Theater {
        Hall(String name) { super(name, 4, 100); }
        public String format() { return "Cinema Hall"; }
    }
    /** A large-format room offers 36 seats at EGP 160 each. */
    private static final class Imax extends Theater {
        Imax(String name) { super(name, 6, 160); }
        public String format() { return "IMAX"; }
    }
}
