package com.tcgmanager.presentation;

import com.tcgmanager.domain.BaseCard;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.Cards;
import com.tcgmanager.domain.EnergyCard;
import com.tcgmanager.domain.ExtraDeckMonsterCard;
import com.tcgmanager.domain.MainDeckMonsterCard;
import com.tcgmanager.domain.PokemonCreatureCard;
import com.tcgmanager.domain.TrainerCard;
import com.tcgmanager.domain.YugiohMonsterCard;
import com.tcgmanager.domain.YugiohSpellTrapCard;

import java.util.Locale;

/** FR-17: a card's information as text, shown beside its image. */
final class CardDescriber {
    private CardDescriber() {}

    static String describe(Card card, int owned) {
        BaseCard b = Cards.unwrap(card);
        StringBuilder s = new StringBuilder();
        s.append(card.getName()).append("\n\n");
        line(s, "Set / number", card.getSetCode() + "  " + card.getNumber());
        line(s, "Rarity", card.getRarity());
        line(s, "Price", String.format(Locale.ROOT, "%.2f", card.getPrice()));
        line(s, "Category", pretty(card.getCategory().getCode()));
        if (b instanceof YugiohMonsterCard m) {
            line(s, "Attribute", m.getAttribute());
            line(s, "Type", m.getMonsterType());
        }
        if (b instanceof MainDeckMonsterCard m) {
            line(s, "Level", m.getLevel());
            line(s, "ATK / DEF", m.getAtk() + " / " + m.getDef());
        } else if (b instanceof ExtraDeckMonsterCard m) {
            line(s, "Kind", pretty(m.getExtraDeckType() == null ? null : m.getExtraDeckType().name()));
            if (m.isLink()) {
                line(s, "Link rating", m.getLinkRating());
                line(s, "ATK", m.getAtk());
            } else {
                line(s, m.getExtraDeckType() == com.tcgmanager.domain.ExtraDeckType.XYZ ? "Rank" : "Level", m.getLevelOrRank());
                line(s, "ATK / DEF", m.getAtk() + " / " + m.getDef());
            }
            line(s, "Materials", m.getMaterials());
        }
        if (b instanceof YugiohMonsterCard m && m.isPendulum()) {
            line(s, "Pendulum scale", m.getPendulum().getScale());
            para(s, "Pendulum effect", m.getPendulum().getPendulumEffect());
        }
        if (b instanceof MainDeckMonsterCard m) {
            para(s, "Effect", m.getCardEffect());
            para(s, "Flavor text", m.getFlavorText());
        } else if (b instanceof ExtraDeckMonsterCard m) {
            para(s, "Effect", m.getCardEffect());
            para(s, "Flavor text", m.getFlavorText());
        } else if (b instanceof YugiohSpellTrapCard t) {
            line(s, "Kind", pretty(t.getSubtype()) + " " + pretty(t.getKind() == null ? null : t.getKind().name()));
            para(s, "Effect", t.getEffectText());
        } else if (b instanceof PokemonCreatureCard c) {
            line(s, "Stage", c.getStage());
            line(s, "HP", c.getHp());
            line(s, "Type", c.getEnergyType());
            line(s, "Retreat cost", c.getRetreatCost());
        } else if (b instanceof TrainerCard t) {
            line(s, "Trainer type", pretty(t.getTrainerType() == null ? null : t.getTrainerType().name()));
            para(s, "Rules", t.getRulesText());
        } else if (b instanceof EnergyCard e) {
            line(s, "Energy", pretty(e.getEnergyKind() == null ? null : e.getEnergyKind().name()));
            line(s, "Type", e.getEnergyType());
            para(s, "Rules", e.getRulesText());
        }
        s.append('\n');
        line(s, "Copies owned", owned);
        return s.toString();
    }

    private static void line(StringBuilder s, String label, Object value) {
        if (value == null || value.toString().isBlank() || value.toString().equals("null")) return;
        s.append(label).append(": ").append(value).append('\n');
    }

    private static void para(StringBuilder s, String label, String text) {
        if (text == null || text.isBlank()) return;
        s.append('\n').append(label).append(":\n").append(text).append('\n');
    }

    static String pretty(String enumName) {
        if (enumName == null) return null;
        String[] words = enumName.toLowerCase(Locale.ROOT).split("[_ ]");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }
}
