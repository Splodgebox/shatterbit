package ascii.content;

import lombok.experimental.UtilityClass;

import java.util.HashMap;
import java.util.Map;

@UtilityClass
public class MaskLibrary {
    private static final Map<String, ContentGrid> CACHE = new HashMap<>();

    public static ContentGrid get(String fileName) {
        return CACHE.computeIfAbsent(fileName, f -> MaskLoader.load("masks/" + f));
    }
}
