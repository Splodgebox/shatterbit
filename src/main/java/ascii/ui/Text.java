package ascii.ui;

import ascii.render.GlyphFrame;
import ascii.render.Label;
import ascii.render.Label.Align;
import ascii.render.TextSize;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class Text {
    public static void draw(GlyphFrame frame, int col, int row, String s, TextSize size, Ink ink) {
        put(frame, col, row, s, size, ink, 1f, Align.LEFT, false);
    }

    public static void centre(GlyphFrame frame, int centreCol, int row, String s, TextSize size, Ink ink) {
        put(frame, centreCol, row, s, size, ink, 1f, Align.CENTRE, false);
    }

    public static void right(GlyphFrame frame, int rightCol, int row, String s, TextSize size, Ink ink) {
        put(frame, rightCol + 1, row, s, size, ink, 1f, Align.RIGHT, false);
    }

    public static void plated(GlyphFrame frame, int centreCol, int row, String s, TextSize size, Ink ink, float alpha) {
        put(frame, centreCol, row, s, size, ink, alpha, Align.CENTRE, true);
    }

    public static void put(GlyphFrame frame, float col, float row, String s, TextSize size, Ink ink,
                           float alpha, Align align, boolean plate) {
        if (s.isEmpty() || alpha <= 0f) return;
        float k = Math.min(1.15f, 0.45f + 0.75f * ink.brightness());
        frame.label(new Label(s, col, row, size, ink.red() * k, ink.green() * k, ink.blue() * k,
                Math.min(1f, alpha), align, plate));
    }

    public static int cols(String s, TextSize size) {
        return size.cols(s);
    }

    public static List<String> wrap(String s, int maxCols, TextSize size) {
        int fit = Math.max(1, size.fit(maxCols));
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (word.isEmpty()) continue;
            if (line.length() > 0 && line.length() + 1 + word.length() > fit) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    public static String fit(String s, int maxCols, TextSize size) {
        int fit = size.fit(maxCols);
        return s.length() <= fit ? s : s.substring(0, Math.max(0, fit - 2)) + "..";
    }
}
