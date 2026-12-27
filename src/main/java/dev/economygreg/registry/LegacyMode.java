package dev.economygreg.registry;

public final class LegacyMode {

    private LegacyMode() {}

    public static final boolean ENABLED =
            LegacyMode.class.getResource(
                    "/economygreg-fresh.flag"
            ) == null;
}
