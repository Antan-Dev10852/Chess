package antan.cobblemonchess.config;

public final class ClientConfig implements ConfigSection {
    public boolean showLegalMoves = true;
    public boolean showClock = true;
    public float effectsVolume = 1.0F;

    @Override
    public void validate() {
        effectsVolume = ConfigValues.clamp("effectsVolume", effectsVolume, 0.0F, 1.0F);
    }
}
