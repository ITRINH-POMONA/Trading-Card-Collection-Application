package com.tcgmanager.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds Pokemon, Trainer and Energy cards. */
public class PokemonCardBuilder extends CardBuilder {
    private static final List<String> CREATURE_FIELDS = List.of("hp", "energyType", "stage", "retreatCost");
    private static final List<String> TRAINER_FIELDS = List.of("trainerType", "rulesText");
    private static final List<String> ENERGY_FIELDS = List.of("energyKind", "energyType", "rulesText");
    /** Rarities printed without holofoil. Everything else is foil. */
    private static final Set<String> NON_FOIL = Set.of("COMMON", "UNCOMMON", "RARE", "PROMO");

    private Integer hp;
    private String energyType;
    private String stage;
    private Integer retreatCost;
    private TrainerType trainerType;
    private String rulesText;
    private EnergyKind energyKind;

    public PokemonCardBuilder(String setId, Map<CardCategory, ValidationStrategy> validators) {
        super(setId, validators);
    }

    @Override public String getGameId() { return PokemonCard.GAME_ID; }

    @Override public List<String> fieldNames(CardCategory category) {
        if (PokemonCategories.POKEMON.equals(category)) return CREATURE_FIELDS;
        if (PokemonCategories.TRAINER.equals(category)) return TRAINER_FIELDS;
        if (PokemonCategories.ENERGY.equals(category)) return ENERGY_FIELDS;
        return List.of();
    }

    @Override public boolean isFoilRarity(String rarity) {
        return rarity != null && !rarity.isBlank() && !NON_FOIL.contains(CardRules.norm(rarity));
    }

    @Override public PokemonCardBuilder setCategory(CardCategory c) { super.setCategory(c); return this; }
    @Override public PokemonCardBuilder setCardId(String id) { super.setCardId(id); return this; }
    @Override public PokemonCardBuilder setName(String n) { super.setName(n); return this; }
    @Override public PokemonCardBuilder setSetCode(String c) { super.setSetCode(c); return this; }
    @Override public PokemonCardBuilder setNumber(String n) { super.setNumber(n); return this; }
    @Override public PokemonCardBuilder setRarity(String r) { super.setRarity(r); return this; }
    @Override public PokemonCardBuilder setPrice(double p) { super.setPrice(p); return this; }
    @Override public PokemonCardBuilder addModifier(CardModifier m) { super.addModifier(m); return this; }

    public PokemonCardBuilder setHp(int hp) { this.hp = hp; mark("hp"); return this; }
    public PokemonCardBuilder setEnergyType(String type) { energyType = trim(type); mark("energyType"); return this; }
    public PokemonCardBuilder setStage(String stage) { this.stage = trim(stage); mark("stage"); return this; }
    public PokemonCardBuilder setRetreatCost(int cost) { retreatCost = cost; mark("retreatCost"); return this; }
    public PokemonCardBuilder setTrainerType(TrainerType t) { trainerType = t; mark("trainerType"); return this; }
    public PokemonCardBuilder setRulesText(String text) { rulesText = trim(text); mark("rulesText"); return this; }
    public PokemonCardBuilder setEnergyKind(EnergyKind k) { energyKind = k; mark("energyKind"); return this; }

    @Override protected void applyGameField(String key, String v) {
        switch (key) {
            case "hp" -> setHp(parseInt(v, key));
            case "energyType" -> setEnergyType(v);
            case "stage" -> setStage(v);
            case "retreatCost" -> setRetreatCost(parseInt(v, key));
            case "trainerType" -> setTrainerType(parseEnum(TrainerType.class, v, key));
            case "rulesText" -> setRulesText(v);
            case "energyKind" -> setEnergyKind(parseEnum(EnergyKind.class, v, key));
            default -> throw new IllegalArgumentException("Unknown Pokemon field '" + key + "'");
        }
    }

    @Override protected BaseCard createCard() {
        CardRecord c = common();
        if (PokemonCategories.POKEMON.equals(category)) {
            return new PokemonCreatureCard(c, hp, energyType, stage, retreatCost);
        }
        if (PokemonCategories.TRAINER.equals(category)) return new TrainerCard(c, trainerType, rulesText);
        if (PokemonCategories.ENERGY.equals(category)) return new EnergyCard(c, energyKind, energyType, rulesText);
        throw new IllegalStateException("Unexpected category " + category);
    }
}
