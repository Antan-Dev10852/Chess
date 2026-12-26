package antan.cobblemonchess.config;

import antan.cobblemonchess.chess.PieceColor;
import antan.cobblemonchess.chess.PieceType;
import antan.cobblemonchess.piece.PieceSet;
import antan.cobblemonchess.piece.SidePieces;
import antan.cobblemonchess.piece.StandardPieceSet;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PieceSetsConfig implements ConfigSection {
    public static final String STANDARD_SET = "kanto_standard";

    public Map<String, PieceSet> sets = new LinkedHashMap<>();

    @Override
    public void validate() {
        if (sets == null) {
            sets = new LinkedHashMap<>();
        }
        sets.values().removeIf(set -> set == null);
        for (String name : StandardPieceSet.names()) {
            sets.computeIfAbsent(name, StandardPieceSet::create);
        }
        for (Map.Entry<String, PieceSet> entry : sets.entrySet()) {
            PieceSet set = entry.getValue();
            PieceSet standard = StandardPieceSet.create(entry.getKey());
            if (set.white == null) {
                set.white = new SidePieces();
            }
            if (set.black == null) {
                set.black = new SidePieces();
            }
            for (PieceColor color : PieceColor.values()) {
                SidePieces side = set.side(color);
                side.fillMissing(standard.side(color));
                for (PieceType type : PieceType.values()) {
                    side.get(type).scale = ConfigValues.clamp("piece scale", side.get(type).scale, 0.1F, 3.0F);
                }
            }
        }
    }
}
