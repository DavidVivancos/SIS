package sis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Hires any external program as the maker: a search tool, a compiler, a
 * language model, a colleague behind a script, or whatever comes next.
 *
 * <pre>
 * The program receives one JSON object on its standard input,
 *     {"body": ..., "aim": ..., "seed": ...}
 * and answers with one JSON object on its standard output,
 *     {"child": ..., "why": ..., "cost": ...}
 * </pre>
 *
 * Here a body is a text.
 */
public final class CommandMaker implements Maker<String> {
    private static final long LIMIT = 1 << 26;      // no answer needs more bytes
    private final List<String> command;
    private final int timeout;                      // in seconds
    private Map<String, String> answer = Map.of();
    private long cost = 1;

    public CommandMaker(List<String> command, int timeout) {
        this.command = command;
        this.timeout = timeout;
    }

    @Override
    public String suppose(String body, String aim, Rng rng) {
        String question = "{\"body\": " + Json.quote(body)
                + ", \"aim\": " + (aim.isEmpty() ? "null" : Json.quote(aim))
                + ", \"seed\": " + Long.toUnsignedString(rng.next()) + "}\n";
        try {
            answer = Json.object(ask(question));
            double price = Double.parseDouble(answer.getOrDefault("cost", "1"));
            if (!(Math.abs(price) < 1e15)) throw new IOException("nobody costs that");
            cost = Math.max(1, (long) price);
        } catch (IOException | RuntimeException problem) {  // late, broken, lying or gone
            answer = Map.of("why", "the maker gave no answer");
            cost = 1;
        }
        return answer.getOrDefault("why", "");
    }

    @Override
    public String build(String body, String idea) {
        return answer.getOrDefault("child", body);
    }

    @Override
    public long cost() {
        return cost;
    }

    private String ask(String question) throws IOException {
        Path in = Files.createTempFile("sis", ".question");
        Path out = Files.createTempFile("sis", ".answer");
        try {
            Files.writeString(in, question);
            Process worker = new ProcessBuilder(command).redirectInput(in.toFile())
                    .redirectOutput(out.toFile())
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            if (!worker.waitFor(timeout, TimeUnit.SECONDS)) {
                worker.descendants().forEach(ProcessHandle::destroyForcibly);
                worker.destroyForcibly().waitFor();
                throw new IOException("late");
            }
            if (Files.size(out) > LIMIT) throw new IOException("too long");
            return Files.readString(out);
        } catch (InterruptedException stop) {
            Thread.currentThread().interrupt();
            throw new IOException(stop);
        } finally {
            Files.deleteIfExists(in);
            Files.deleteIfExists(out);
        }
    }
}
