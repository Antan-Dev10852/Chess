package antan.cobblemonchess.item;

import java.util.List;

public record ChessSetType(String id, String region, String pieceSet, String dye) {
    public static final List<ChessSetType> ALL = List.of(
            new ChessSetType("kanto", "Kanto", "kanto_standard", null),
            new ChessSetType("johto", "Johto", "johto_standard", "yellow"),
            new ChessSetType("hoenn", "Hoenn", "hoenn_standard", "red"),
            new ChessSetType("sinnoh", "Sinnoh", "sinnoh_standard", "blue"),
            new ChessSetType("unova", "Unova", "unova_standard", "gray"),
            new ChessSetType("kalos", "Kalos", "kalos_standard", "purple"),
            new ChessSetType("alola", "Alola", "alola_standard", "orange"),
            new ChessSetType("galar", "Galar", "galar_standard", "magenta"),
            new ChessSetType("paldea", "Paldea", "paldea_standard", "lime")
    );

    public String itemName() {
        return id.equals("kanto") ? "chess_set" : "chess_set_" + id;
    }
}
