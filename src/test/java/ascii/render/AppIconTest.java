package ascii.render;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppIconTest {
    @Test
    void everySizeHasATransparentCornerAndASolidCentre() throws IOException {
        Path dir = Path.of("build", "reports", "icon");
        Files.createDirectories(dir);
        for (int size : AppIcon.SIZES) {
            int[] px = AppIcon.pixels(size);
            assertEquals(size * size, px.length);
            assertEquals(0, px[0] & 0xff, size + ": the corner is outside the rounded tile");
            assertEquals(0xff, px[(size / 2) * size + size / 2] & 0xff, size + ": the centre is solid");

            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < px.length; i++) {
                int p = px[i];
                img.setRGB(i % size, i / size, (p << 24) | (p >>> 8));
            }
            ImageIO.write(img, "png", dir.resolve("icon_" + size + ".png").toFile());
        }
    }
}
