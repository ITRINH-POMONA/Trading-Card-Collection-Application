package com.tcgmanager.domain;

public class TrainerCard extends PokemonCard {
    private final TrainerType trainerType;
    private final String rulesText;

    public TrainerCard(CardRecord common, TrainerType trainerType, String rulesText) {
        super(PokemonCategories.TRAINER, common);
        this.trainerType = trainerType;
        this.rulesText = rulesText;
    }

    public TrainerType getTrainerType() { return trainerType; }
    public String getRulesText() { return rulesText; }
}
