package shatterbit.content;

import bitgrid.content.ContentGrid;
import bitgrid.content.MaskLibrary;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Masks {
    private static final MaskLibrary LIBRARY = new MaskLibrary("masks", Materials.PALETTE);

    public static ContentGrid get(String fileName) {
        return LIBRARY.get(fileName);
    }
}
