package io.github.zeusisgood.weakspot.resources;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * mojmap26/ の写しは、先頭の「// base: 元の SHA-256」で mojmap/ の元と結ぶ。元を直して写しを直し忘れると、
 * 26.3 だけ古い中身のまま黙ってビルドされるので、ここで落とす（main と test の両方）。
 */
public class Mojmap26BaseTest {

    private static final String PREFIX = "// base: ";

    @Test
    public void copiesMatchTheirMojmapOriginals() throws IOException {
        Path root = Paths.get("mojmap26");
        if (!Files.isDirectory(root)) {
            return;
        }
        List<Path> copies;
        try (Stream<Path> walk = Files.walk(root)) {
            copies = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        List<String> bad = new ArrayList<>();
        for (Path copy : copies) {
            Path original = Paths.get("mojmap").resolve(root.relativize(copy));
            String first = Files.readAllLines(copy).get(0);
            if (!Files.exists(original)) {
                bad.add("move " + copy + " to mc26.3/ (" + original + " is gone)");
            } else if (!first.equals(PREFIX + sha256(original))) {
                bad.add("update " + copy + " for the new " + original + ", then its first line to " + PREFIX + sha256(original));
            }
        }
        assertTrue(String.join("\n", bad), bad.isEmpty());
    }

    static String sha256(Path file) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
