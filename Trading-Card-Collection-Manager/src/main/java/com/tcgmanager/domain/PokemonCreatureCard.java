package com.tcgmanager.domain;

public class PokemonCreatureCard extends PokemonCard {
    private final Integer hp;
    private final String energyType;
    private final String stage;
    private final Integer retreatCost;

    public PokemonCreatureCard(CardRecord common, Integer hp, String energyType, String stage,
                               Integer retreatCost) {
        super(PokemonCategories.POKEMON, common);
        this.hp = hp;
        this.energyType = energyType;
        this.stage = stage;
        this.retreatCost = retreatCost;
    }

    public Integer getHp() { return hp; }
    public String getEnergyType() { return energyType; }
    public String getStage() { return stage; }
    public Integer getRetreatCost() { return retreatCost; }
}
