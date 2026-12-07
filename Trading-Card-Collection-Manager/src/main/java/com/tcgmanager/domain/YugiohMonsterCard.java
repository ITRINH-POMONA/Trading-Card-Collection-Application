package com.tcgmanager.domain;

public abstract class YugiohMonsterCard extends YugiohCard {
    protected final String attribute;
    protected final String monsterType;
    protected final Integer atk;
    protected final PendulumProperties pendulum;

    protected YugiohMonsterCard(CardCategory category, CardRecord common,
                                String attribute, String monsterType, Integer atk,
                                PendulumProperties pendulum) {
        super(category, common);
        this.attribute = attribute;
        this.monsterType = monsterType;
        this.atk = atk;
        this.pendulum = pendulum;
    }

    public String getAttribute() { return attribute; }
    public String getMonsterType() { return monsterType; }
    public Integer getAtk() { return atk; }
    public PendulumProperties getPendulum() { return pendulum; }
    public boolean isPendulum() { return pendulum != null; }
}
