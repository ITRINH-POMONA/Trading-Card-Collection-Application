package com.tcgmanager.domain;

public abstract class YugiohCard extends BaseCard {
    public static final String GAME_ID = "yugioh";

    protected YugiohCard(CardCategory category, CardRecord common) {
        super(category, common);
    }
}
