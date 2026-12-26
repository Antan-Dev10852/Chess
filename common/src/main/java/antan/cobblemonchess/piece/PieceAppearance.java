package antan.cobblemonchess.piece;

public final class PieceAppearance {
    public String species;
    public boolean shiny;
    public String form;
    public float scale;

    public PieceAppearance() {
        this(null, 1.0F);
    }

    public PieceAppearance(String species, float scale) {
        this.species = species;
        this.scale = scale;
    }
}
