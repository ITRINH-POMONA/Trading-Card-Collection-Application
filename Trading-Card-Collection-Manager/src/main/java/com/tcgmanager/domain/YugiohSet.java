package com.tcgmanager.domain;

public class YugiohSet extends CardSet {
    public YugiohSet(String setId, String setName, int officialSize) {
        super(YugiohCard.GAME_ID, setId, setName, officialSize);
    }
}
