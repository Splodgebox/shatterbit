package ascii.render;

public record Label(String text, float col, float row, TextSize size,
                    float red, float green, float blue, float alpha, Align align, boolean plate) {
    public enum Align { LEFT, CENTRE, RIGHT }
}
