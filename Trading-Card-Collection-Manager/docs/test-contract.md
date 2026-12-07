# API contract the JUnit 5 suite targets

> Superseded: this was the v2 working contract between the tests and the app. The current API is `design-v3/ClassDiagram.puml`.

Written by the tests thread. Where the class diagram is silent, these are the assumptions the tests make.
The fuller class diagram is `UseCaseDiagram.puml` (it adds GameRegistry, AuthService, Session,
PasswordHasher, UserRepository, DeviceSessionStore, RarityStyle), so it is treated as the source of truth.

## Layout
- Maven, Java 17+, project at `/mnt/project-files/Trading-Card-Collection-Manager/`.
- Tests live in `src/test/java` (owned by the tests thread).
- Base package `com.tcgmanager`, one flat package per layer: `domain`, `application`, `infrastructure`, `presentation`.
  - domain: cards, enums, decorators, CardSet/YugiohSet/PokemonSet, Collection, CollectionEntry, CollectionMemento (nested),
    Subject, CollectionListener, CollectionEvent, EventType, factories, builders, strategies, CompletionReport, User, Role
  - application: AuthService, Session, PasswordHasher, CollectionService, CatalogImportService, CollectionHistory, GameRegistry
  - infrastructure: CatalogReader, CatalogWriter, Catalog, RealCatalog, CatalogProxy, CardRepository, CollectionRepository,
    UserRepository, ImageStore, LocalFileImageStore, DeviceSessionStore, LocalDeviceSessionStore, Sqlite*, Database
  - presentation: CollectionView, RarityStyle, CollectionGUI, LoginScreen

## Signatures and behaviour
1. Concrete cards are created through builders. Getters follow field names (getAtk, getDef, getLevel, getLevelOrRank,
   getLinkRating, getHp, getTrainerType, getRulesText, getSubtype, getKind, getPendulum ...).
2. `CardBuilder.build()` throws `IllegalArgumentException` (message = reason) when a card breaks its game's rules.
   Extra setters: `YugiohCardBuilder.setSubtype/setEffectText/setMonsterType`, `PokemonCardBuilder.setRulesText/setRetreatCost`.
3. Factories have no-arg constructors. `new GameRegistry()` pre-registers `"yugioh"` and `"pokemon"`, has
   `register(String gameId, CardGameFactory f)`; `getFactory(unknown)` throws `IllegalArgumentException`.
4. `new CatalogProxy(Catalog real, Role role)`: writes throw `SecurityException` unless MAINTAINER.
   `new RealCatalog(CardRepository, ImageStore)`; `addCard` to an unknown set throws `IllegalArgumentException`;
   `findCard(unknown)` returns null; `attachImage` rejects non-PNG/JPG names, undecodable data or oversize data
   with `IllegalArgumentException`.
5. `new Collection()`: `getQuantity(unknown)` = 0; `removeCard` of an unowned card is a no-op and fires no event;
   `getEntries()` returns an unmodifiable `List<CollectionEntry>`. `CollectionHistory.pop()` on empty throws
   `NoSuchElementException`.
6. `new CollectionService(User, Collection, CollectionHistory, CatalogReader, CollectionRepository, GameRegistry)`;
   `addCard(unknownId)` throws `IllegalArgumentException`; `undo()` with empty history is a no-op.
   Saves via the repository after every successful change.
7. `new AuthService(UserRepository, PasswordHasher, DeviceSessionStore)`; `login` with bad credentials throws
   `SecurityException`; `resumeSession()` returns null when there is no valid token; `register` always makes COLLECTOR.
   `UserRepository` adds `findById(String)`. `User(userId, username, passwordHash, role)` with getters.
   `AuthService.ensureMaintainerSeeded(String username, String password)` creates the maintainer on first boot (A-2).
8. `new LocalDeviceSessionStore(Path file)`, `new LocalFileImageStore(Path rootDir)`.
9. `Database.open(String jdbcUrl)` returns a `Connection` with `PRAGMA foreign_keys=ON` and the ERD schema.
   Sqlite repositories take a `Connection` in their constructor.
10. `new FoilDecorator(Card)`, `new FirstEditionDecorator(Card)`. Decorated `getRarity()` contains "Foil" /
    "1st Edition"; `applyVisuals` on a BaseCard returns the image unchanged.
11. `new CollectionView(CatalogReader)`; `RarityStyle` has a no-arg constructor.
12. Sets: `new YugiohSet(String setId, String setName, int officialSize)` and same for `PokemonSet`;
    getters `getSetId/getSetName/getOfficialSize`, `getGameId()` returns "yugioh" / "pokemon".
13. Completion: `BaseSetCompletion` counts distinct card *numbers* owned out of `officialSize`;
    `MasterSetCompletion` counts distinct cardIds owned out of `set.getCards().size()` (every printing/rarity).
    `CompletionReport(int ownedCount, int totalCount)`, getters, `percentComplete()` in 0..100.
14. Sorts: `NameSort` A-Z case-insensitive; `ValueSort` highest price first; `RaritySort` rarest first
    (Common < Rare < Super Rare < Ultra Rare < Secret Rare, unknown last); `YugiohSetCodeSort` by set code then number;
    `PokemonNumberSort` by the numeric part of `number` ("2/102" before "10/102").
15. Users and sessions: `UserRepository` = `findByUsername`, `save`, `findById`, `findBySessionToken(token)`,
    `saveSessionToken(userId, token)`, `deleteSessionToken(token)`. `Session.getUser()/getRole()`.
16. `CollectionEvent.getType()/getCardId()`; `CollectionEntry.getCardId()/getQuantity()`.
17. `new CatalogImportService(GameRegistry, CatalogWriter)`; `uploadImage(String cardId, File file)`.
18. Builder rules: Yu-Gi-Oh! builder rejects Pokemon categories and vice versa (IllegalArgumentException).
    Main deck monsters use `setLevelOrRank` for level.
