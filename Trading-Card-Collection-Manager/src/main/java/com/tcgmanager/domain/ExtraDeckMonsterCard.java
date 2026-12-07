package com.tcgmanager.domain;

public class ExtraDeckMonsterCard extends YugiohMonsterCard {
    private final ExtraDeckType extraDeckType;
    private final Integer levelOrRank;
    private final Integer def;
    private final Integer linkRating;
    private final String materials;
    private final String cardEffect;
    private final String flavorText;

    public ExtraDeckMonsterCard(CardRecord common, String attribute, String monsterType, Integer atk,
                                PendulumProperties pendulum, ExtraDeckType extraDeckType,
                                Integer levelOrRank, Integer def, Integer linkRating,
                                String materials, String cardEffect, String flavorText) {
        super(YugiohCategories.EXTRA_DECK_MONSTER, common, attribute, monsterType, atk, pendulum);
        this.extraDeckType = extraDeckType;
        this.levelOrRank = levelOrRank;
        this.def = def;
        this.linkRating = linkRating;
        this.materials = materials;
        this.cardEffect = cardEffect;
        this.flavorText = flavorText;
    }

    public ExtraDeckType getExtraDeckType() { return extraDeckType; }
    public Integer getLevelOrRank() { return levelOrRank; }
    public Integer getDef() { return def; }
    public Integer getLinkRating() { return linkRating; }
    public String getMaterials() { return materials; }
    public String getCardEffect() { return cardEffect; }
    public String getFlavorText() { return flavorText; }
    public boolean isLink() { return extraDeckType == ExtraDeckType.LINK; }
}
