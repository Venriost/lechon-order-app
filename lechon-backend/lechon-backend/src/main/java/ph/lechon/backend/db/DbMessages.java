package ph.lechon.backend.db;

/** Cleans database error text before it is shown to API users. */
public final class DbMessages {
    private DbMessages() {}

    /** "ERROR: Invalid order status change: a -> b\n  Where: ..." becomes "Invalid order status change: a -> b" */
    public static String clean(String message) {
        if (message == null) return "";
        String m = message;
        int newline = m.indexOf('\n');
        if (newline >= 0) m = m.substring(0, newline);
        if (m.startsWith("ERROR: ")) m = m.substring("ERROR: ".length());
        return m.trim();
    }
}
