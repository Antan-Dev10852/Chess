package antan.cobblemonchess.config;

public final class BoardStyle {
    public String light;
    public String dark;
    public String border;
    public String pillar;
    public String lamp;
    public String ambient;

    public BoardStyle() {
    }

    public BoardStyle(String light, String dark, String border, String lamp, String ambient) {
        this.light = light;
        this.dark = dark;
        this.border = border;
        this.pillar = border;
        this.lamp = lamp;
        this.ambient = ambient;
    }
}
