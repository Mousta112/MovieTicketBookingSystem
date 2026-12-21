package cinema;

/** Factory product. The concrete type supplies the genre used by the preference filter. */
public abstract class Movie {
    public final String title;
    protected Movie(String title) { this.title = title; }
    public abstract String genre();
    @Override public String toString() { return title + " (" + genre() + ")"; }
}
