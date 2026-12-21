package cinema;

/** Maps the genre selected in the schedule editor to the appropriate movie product. */
public final class MovieFactory {
    private MovieFactory() {}
    public static Movie create(String genre, String title) {
        if (title.trim().isEmpty()) throw new IllegalArgumentException("Enter a movie title.");
        switch (genre) {
            case "Action": return new Action(title.trim());
            case "Comedy": return new Comedy(title.trim());
            case "Drama": return new Drama(title.trim());
            default: throw new IllegalArgumentException("Unknown genre.");
        }
    }
    /** Each product identifies its own genre, including after a saved show is reopened. */
    private static final class Action extends Movie {
        Action(String title) { super(title); }
        public String genre() { return "Action"; }
    }
    private static final class Comedy extends Movie {
        Comedy(String title) { super(title); }
        public String genre() { return "Comedy"; }
    }
    private static final class Drama extends Movie {
        Drama(String title) { super(title); }
        public String genre() { return "Drama"; }
    }
}
