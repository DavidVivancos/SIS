// Hello.java - a program that learns to say hello
//              java examples/Hello.java 200
package examples;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Random;

class Hello {
    static final String BODY = "zqjx mwvkp f";      // body: the loop grows this

    static final String WANT = "hello, world";      // intent: what we want
    static final String ABC = " ,abcdefghijklmnopqrstuvwxyz";
    static final Random DICE = new Random();

    static int misses(String text) {                // judge: fewer is better
        int count = 0;
        for (int i = 0; i < 12; i++) if (text.charAt(i) != WANT.charAt(i)) count++;
        return count;
    }

    static String propose(String text) {            // maker: blind, one letter
        int i = DICE.nextInt(12);
        char letter = ABC.charAt(DICE.nextInt(ABC.length()));
        return text.substring(0, i) + letter + text.substring(i + 1);
    }

    public static void main(String[] args) throws Exception {
        int budget = Integer.parseInt(args[0]);     // budget: how many tries
        String best = BODY;
        for (int n = 0; n < budget; n++) {
            String child = propose(best);
            if (misses(child) < misses(best)) best = child;             // decide
        }

        var source = Hello.class.getProtectionDomain().getCodeSource().getLocation();
        if (!source.getPath().endsWith(".java"))
            throw new Exception("run my source, not a copy: java examples/Hello.java 200");
        Path me = Path.of(source.toURI());
        String line = "BODY = \"%s\"";                                  // boundary: this line only
        Files.writeString(me, Files.readString(me)
                .replace(line.formatted(BODY), line.formatted(best)));
        Files.writeString(Path.of("hello.ledger"),                      // ledger: what happened
                "%d tries: %s -> %s\n".formatted(budget, BODY, best),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        System.out.println(best);
    }
}
