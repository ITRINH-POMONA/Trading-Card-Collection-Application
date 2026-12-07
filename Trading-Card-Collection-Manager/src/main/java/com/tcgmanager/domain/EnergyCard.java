package com.tcgmanager.domain;

public class EnergyCard extends PokemonCard {
    private final EnergyKind energyKind;
    private final String energyType;
    private final String rulesText;

    public EnergyCard(CardRecord common, EnergyKind energyKind, String energyType, String rulesText) {
        super(PokemonCategories.ENERGY, common);
        this.energyKind = energyKind;
        this.energyType = energyType;
        this.rulesText = rulesText;
    }

    public EnergyKind getEnergyKind() { return energyKind; }
    public String getEnergyType() { return energyType; }
    /** Special Energy text; null for basic energy. */
    public String getRulesText() { return rulesText; }
}
