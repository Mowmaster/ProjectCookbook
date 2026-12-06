package com.mowmaster.projectcookbook.Aquaculture;

/** The farmed fish, for their cuts (PCAquaculture.cut): cod, salmon, tropical fish and pufferfish. */
public enum FishKind {
    COD("cod"),
    SALMON("salmon"),
    TROPICAL("tropical_fish"),
    /** Its head and caviar are poisonous, as the whole fish is (fugu); the rest is safe once cut. */
    PUFFER("pufferfish");

    private final String name;

    FishKind(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
