package com.tcgmanager.application;

import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.PokemonFactory;
import com.tcgmanager.domain.YugiohFactory;
import com.tcgmanager.testsupport.TestGame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GameRegistry")
class GameRegistryTest {

    @Test
    @Tag("A-6")
    @DisplayName("[A-6] Yu-Gi-Oh! and Pokemon are supported out of the box")
    void defaults() {
        GameRegistry r = new GameRegistry();
        assertTrue(r.getSupportedGames().containsAll(List.of("yugioh", "pokemon")));
        assertInstanceOf(YugiohFactory.class, r.getFactory("yugioh"));
        assertInstanceOf(PokemonFactory.class, r.getFactory("pokemon"));
        assertTrue(r.isSupported("yugioh"));
        assertFalse(r.isSupported("magic"));
        assertFalse(r.isSupported(null));
    }

    @Test
    @Tag("A-6")
    @Tag("FR-11")
    @DisplayName("[A-6][FR-11] an unsupported game has no factory, so no set can be made for it")
    void unknownGame() {
        assertThrows(IllegalArgumentException.class, () -> new GameRegistry().getFactory("magic"));
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] a new game is supported after one register() call, and existing games are untouched")
    void extensible() {
        GameRegistry r = new GameRegistry();
        r.register(new TestGame.Factory());
        assertTrue(r.isSupported(TestGame.ID));
        assertInstanceOf(TestGame.Factory.class, r.getFactory(TestGame.ID));
        assertInstanceOf(TestGame.Mapper.class, r.mapperFor(TestGame.ID));
        assertInstanceOf(YugiohFactory.class, r.getFactory("yugioh"));
        assertInstanceOf(PokemonFactory.class, r.getFactory("pokemon"));
    }

    @Test
    @DisplayName("Unit: the same game cannot be registered twice")
    void duplicateRegistration() {
        GameRegistry r = new GameRegistry();
        assertThrows(IllegalArgumentException.class, () -> r.register(new YugiohFactory()));
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] CardGameFactory is an interface, so new games implement it rather than edit it")
    void factoryIsInterface() {
        assertTrue(CardGameFactory.class.isInterface());
    }
}
