package cinema;

import java.util.prefs.Preferences;
import java.util.HashMap;
import java.util.Map;

/** Singleton for the active local customer and each profile's preferred movie genre. */
public final class SessionManager {
    private static final SessionManager INSTANCE = new SessionManager();
    private Preferences profiles;
    private final Map<String, String> temporary = new HashMap<>();
    private String customer = "Guest";
    private SessionManager() {
        // Restricted lab accounts can still switch profiles during the current run.
        try {
            profiles = Preferences.userNodeForPackage(SessionManager.class);
            customer = profiles.get("active", "Guest");
        } catch (SecurityException denied) {
            profiles = null;
        }
    }
    public static SessionManager getInstance() { return INSTANCE; }
    public String customer() { return customer; }
    /** Cap length so every profile name is a valid Preferences key. */
    public void switchTo(String name) {
        String clean = name.trim();
        if (clean.isEmpty() || clean.length() > 50) throw new IllegalArgumentException("Use a profile name of 1 to 50 characters.");
        customer = clean;
        remember("active", clean);
    }
    private void remember(String key, String value) {
        temporary.put(key, value);
        if (profiles != null) {
            try { profiles.put(key, value); }
            catch (SecurityException denied) { profiles = null; }
        }
    }
    public String genre() {
        String key = "genre." + customer;
        return profiles == null ? temporary.getOrDefault(key, "All genres") : profiles.get(key, "All genres");
    }
    public void prefer(String genre) { remember("genre." + customer, genre); }
}
