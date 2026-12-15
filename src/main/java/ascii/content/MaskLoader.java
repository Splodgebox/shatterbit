package ascii.content;

import lombok.experimental.UtilityClass;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@UtilityClass
public class MaskLoader {
    public static ContentGrid load(String resourcePath) {
        String text;
        try (InputStream in = MaskLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) throw new IllegalArgumentException("Mask not found on classpath: " + resourcePath);
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read mask " + resourcePath, e);
        }
        return parse(resourcePath, text);
    }

    public static ContentGrid parse(String name, String text) {
        Map<Character, Material> legend = new HashMap<>();
        List<String> rows = new ArrayList<>();
        boolean inMask = false;

        String[] lines = text.split("\r?\n", -1);
        for (int n = 0; n < lines.length; n++) {
            String line = lines[n];
            if (inMask) {
                rows.add(line);
                continue;
            }
            String trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith(";")) continue;
            if (trimmed.equals("mask")) {
                inMask = true;
            } else if (trimmed.startsWith("legend ")) {
                String[] parts = trimmed.split("\\s+");
                if (parts.length != 3 || parts[1].length() != 1) {
                    throw error(name, n, "expected 'legend <symbol> <MATERIAL>'");
                }
                try {
                    legend.put(parts[1].charAt(0), Material.valueOf(parts[2]));
                } catch (IllegalArgumentException e) {
                    throw error(name, n, "unknown material " + parts[2]);
                }
            } else {
                throw error(name, n, "unexpected line before 'mask': " + trimmed);
            }
        }
        if (!inMask) throw new IllegalArgumentException(name + ": no 'mask' section");

        while (!rows.isEmpty() && rows.get(rows.size() - 1).isBlank()) rows.remove(rows.size() - 1);

        int cols = rows.stream().mapToInt(String::length).max().orElse(0);
        int maskStart = lines.length - rows.size();
        Material[] cells = new Material[cols * rows.size()];
        for (int row = 0; row < rows.size(); row++) {
            String s = rows.get(row);
            for (int col = 0; col < s.length(); col++) {
                char c = s.charAt(col);
                if (c == '.' || c == ' ') continue;
                Material m = legend.get(c);
                if (m == null) throw error(name, maskStart + row, "symbol '" + c + "' not in legend");
                cells[row * cols + col] = m;
            }
        }
        return new ContentGrid(cols, rows.size(), cells);
    }

    private static IllegalArgumentException error(String name, int lineIndex, String msg) {
        return new IllegalArgumentException(name + ":" + (lineIndex + 1) + ": " + msg);
    }
}
