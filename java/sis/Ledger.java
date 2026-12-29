package sis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * The ledger: one line per attempt, append only, chained by hash.
 *
 * <pre>
 * n [tab] mark [tab] parent [tab] child [tab] gain [tab] cost [tab] why [tab] link
 *
 * mark is one of   =  genesis    +  accepted    -  rejected
 *                  !  broke an invariant or left the boundary
 *                  &lt;  rollback   z  rest
 * </pre>
 *
 * The format is the one of python/sis/ledger.py: every version shares it.
 */
public final class Ledger {
    public record Entry(long n, char mark, String parent, String child, double gain,
                        long cost, String why, String link) {}

    public final List<String> lines = new ArrayList<>();
    private final Path path;                    // null: only in memory

    public Ledger() {
        path = null;
    }

    /** Open a ledger, or start one. A broken chain is an error, not a warning. */
    public Ledger(Path path) {
        this.path = path;
        if (Files.exists(path)) {
            try {
                Files.readString(path).lines().forEach(lines::add);
            } catch (IOException problem) {
                throw new UncheckedIOException(problem);
            }
            verify();
        }
    }

    /** The digest of some text, as lower-case hexadecimal. */
    public static String digest(String text) {
        try {
            var sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Bodies are known by their content, never by a version number. */
    public static String name(Object body) {
        return digest(Text.of(body)).substring(0, 12);
    }

    public String lastLink() {
        if (lines.isEmpty()) return "0".repeat(16);
        String last = lines.get(lines.size() - 1);
        return last.substring(last.lastIndexOf('\t') + 1);
    }

    /** The past seeds the future: any loop can be replayed from here. */
    public long seed() {
        return Long.parseUnsignedLong(lastLink(), 16);
    }

    /** Write one attempt down: what happened to which child of which parent. */
    public void remember(char mark, String parent, String child, double gain, long cost,
                         String why) {
        String line = String.join("\t", "" + lines.size(), "" + mark, parent, child,
                Text.signed(gain, 6), "" + cost, Text.squeeze(why));
        line += "\t" + digest(lastLink() + "\n" + line).substring(0, 16);
        if (path != null) {
            try {
                Files.writeString(path, line + "\n", StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            } catch (IOException problem) {
                throw new UncheckedIOException(problem);
            }
        }
        lines.add(line);
    }

    public Entry entry(int n) {
        String[] part = lines.get(n).split("\t", -1);
        return new Entry(Long.parseLong(part[0]), part[1].charAt(0), part[2], part[3],
                Double.parseDouble(part[4]), Long.parseLong(part[5]), part[6], part[7]);
    }

    public List<Entry> entries() {
        var out = new ArrayList<Entry>();
        for (int n = 0; n < lines.size(); n++) out.add(entry(n));
        return out;
    }

    /** The name of the body that should be alive now. */
    public String current() {
        for (int n = lines.size() - 1; n >= 0; n--)
            if ("=+<".indexOf(entry(n).mark()) >= 0) return entry(n).child();
        return null;
    }

    /** Has this exact step been refused, or taken and then undone? */
    public boolean tried(String parent, String child) {
        return entries().stream().anyMatch(e -> switch (e.mark()) {
            case '-', '!' -> e.parent().equals(parent) && e.child().equals(child);
            case '<' -> e.child().equals(parent) && e.parent().equals(child);
            default -> false;
        });
    }

    /** Recompute every link. One altered byte breaks the chain. */
    public void verify() {
        String link = "0".repeat(16);
        for (int n = 0; n < lines.size(); n++) {
            String line = lines.get(n);
            int cut = Math.max(0, line.lastIndexOf('\t'));
            link = digest(link + "\n" + line.substring(0, cut)).substring(0, 16);
            if (!line.substring(cut).equals("\t" + link))
                throw new IllegalStateException("ledger broken at entry " + n);
        }
    }
}
