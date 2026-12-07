package com.tcgmanager.domain;

public class MainDeckMonsterCard extends YugiohMonsterCard {
    private final Integer level;
    private final Integer def;
    private final String cardEffect;
    private final String flavorText;

    public MainDeckMonsterCard(CardRecord common, String attribute, String monsterType, Integer atk,
                               PendulumProperties pendulum, Integer level, Integer def,
                               String cardEffect, String flavorText) {
        super(YugiohCategories.MAIN_DECK_MONSTER, common, attribute, monsterType, atk, pendulum);
        this.level = level;
        this.def = def;
        this.cardEffect = cardEffect;
        this.flavorText = flavorText;
    }

    public Integer getLevel() { return level; }
    /** Same value as getLevel(); main deck monsters always have a level. */
    public Integer getLevelOrRank() { return level; }
    public Integer getDef() { return def; }
    public String getCardEffect() { return cardEffect; }
    public String getFlavorText() { return flavorText; }
}
