package sis;

/** The programs say what happens. The book says why. */
public final class Book {
    private Book() {}

    public static final String BOOK = "https://sisloop.com";

    /** The last line of every experiment. */
    public static void reason(String section) {
        Text.print("%nWhy? Section %s of the book: %s", section, BOOK);
    }
}
