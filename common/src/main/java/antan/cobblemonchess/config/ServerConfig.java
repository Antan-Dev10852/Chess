package antan.cobblemonchess.config;

public final class ServerConfig implements ConfigSection {
    public Challenge challenge = new Challenge();
    public Rules rules = new Rules();
    public Arena arena = new Arena();
    public Disconnect disconnect = new Disconnect();
    public Clock clock = new Clock();
    public Spectators spectators = new Spectators();
    public Records records = new Records();
    public Pieces pieces = new Pieces();
    public Permissions permissions = new Permissions();

    @Override
    public void validate() {
        if (challenge == null) {
            challenge = new Challenge();
        }
        if (rules == null) {
            rules = new Rules();
        }
        if (arena == null) {
            arena = new Arena();
        }
        arena.squareSize = ConfigValues.clamp("arena.squareSize", arena.squareSize, 2, 5);
        arena.spacing = ConfigValues.clamp("arena.spacing", arena.spacing, 128, 4096);
        arena.moveTicks = ConfigValues.clamp("arena.moveTicks", arena.moveTicks, 1, 60);
        arena.endDelaySeconds = ConfigValues.clamp("arena.endDelaySeconds", arena.endDelaySeconds, 0, 60);
        if (arena.checkSound == null) {
            arena.checkSound = "";
        }
        if (arena.castleSound == null) {
            arena.castleSound = "";
        }
        if (arena.promoteSound == null) {
            arena.promoteSound = "";
        }
        if (arena.checkmateSound == null) {
            arena.checkmateSound = "minecraft:entity.lightning_bolt.thunder";
        }
        if (disconnect == null) {
            disconnect = new Disconnect();
        }
        disconnect.graceSeconds = ConfigValues.clamp("disconnect.graceSeconds", disconnect.graceSeconds, 0, 600);
        if (clock == null) {
            clock = new Clock();
        }
        if (spectators == null) {
            spectators = new Spectators();
        }
        if (records == null) {
            records = new Records();
        }
        if (pieces == null) {
            pieces = new Pieces();
        }
        if (permissions == null) {
            permissions = new Permissions();
        }
        permissions.challengeLevel = ConfigValues.clamp("permissions.challengeLevel", permissions.challengeLevel, 0, 4);
        permissions.spectateLevel = ConfigValues.clamp("permissions.spectateLevel", permissions.spectateLevel, 0, 4);
        permissions.adminLevel = ConfigValues.clamp("permissions.adminLevel", permissions.adminLevel, 0, 4);
        arena.maxMatches = ConfigValues.clamp("arena.maxMatches", arena.maxMatches, 1, 64);
        challenge.timeoutSeconds = ConfigValues.clamp("challenge.timeoutSeconds", challenge.timeoutSeconds, 5, 600);
        challenge.maxDistance = ConfigValues.clamp("challenge.maxDistance", challenge.maxDistance, 2, 128);
        challenge.coinFlipSeconds = ConfigValues.clamp("challenge.coinFlipSeconds", challenge.coinFlipSeconds, 2, 15);
        clock.initialSeconds = ConfigValues.clamp("clock.initialSeconds", clock.initialSeconds, 30, 86400);
        clock.incrementSeconds = ConfigValues.clamp("clock.incrementSeconds", clock.incrementSeconds, 0, 600);
        spectators.maxPerMatch = ConfigValues.clamp("spectators.maxPerMatch", spectators.maxPerMatch, 0, 100);
        if (pieces.activeSet == null || pieces.activeSet.isBlank()) {
            pieces.activeSet = PieceSetsConfig.STANDARD_SET;
        }
    }

    public static final class Challenge {
        public boolean requireBothHoldingSet = true;
        public int timeoutSeconds = 30;
        public int maxDistance = 16;
        public int coinFlipSeconds = 4;
        public boolean requireClientMod = true;
    }

    public static final class Permissions {
        public int challengeLevel = 0;
        public int spectateLevel = 0;
        public int adminLevel = 2;
    }

    public static final class Rules {
        public boolean automaticDrawClaims = true;
    }

    public static final class Arena {
        public int squareSize = 3;
        public int spacing = 256;
        public int moveTicks = 12;
        public int endDelaySeconds = 5;
        public int maxMatches = 8;
        public boolean trailParticles = true;
        public boolean captureCry = true;
        public boolean ambientSounds = true;
        public String checkSound = "minecraft:block.note_block.bell";
        public String castleSound = "minecraft:block.anvil.place";
        public String promoteSound = "minecraft:entity.player.levelup";
        public boolean showArrows = true;
        public boolean glowPieces = true;
        public String checkmateSound = "minecraft:entity.lightning_bolt.thunder";
    }

    public static final class Disconnect {
        public int graceSeconds = 60;
    }

    public static final class Clock {
        public boolean enabled = true;
        public int initialSeconds = 600;
        public int incrementSeconds = 5;
    }

    public static final class Spectators {
        public boolean enabled = true;
        public int maxPerMatch = 8;
    }

    public static final class Records {
        public boolean enabled = true;
    }

    public static final class Pieces {
        public String activeSet = PieceSetsConfig.STANDARD_SET;
    }
}
