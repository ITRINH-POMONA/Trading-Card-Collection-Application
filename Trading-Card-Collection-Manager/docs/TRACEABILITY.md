# Requirements traceability: JUnit 5 suite

Status: **258 tests, 0 failures, 0 errors** (`mvn test`, Java 21, JUnit 5) against the implementation in `src/main/java`, run 7 Dec 2026. Requirement text is from the revised requirements document (FR-5 to FR-7 rewritten); class names follow design v3 (`design-v3/ClassDiagram.puml`).

Every requirement test carries its ID twice: in `@Tag("FR-13")` (so you can run one requirement with `mvn test -Dgroups=FR-13`) and in square brackets at the start of its `@DisplayName`, for example `[FR-13] a Link monster with DEF is rejected`. Tests named `Unit: ...` check method correctness and are not tied to a requirement.

## Notes

- **FR-5 to FR-7** now test the revised text. `CollectorCollectionRequirementsTest` wires them as the app does: a collector's `CollectionService` reads through a COLLECTOR `CatalogProxy` over the `RealCatalog` the maintainer fills. A Swing window cannot open in a headless test run, so for FR-5 and FR-6 a listener stands in for `CollectionGUI`, and one test checks that `CollectionGUI` is a `JFrame` that implements `CollectionListener`.
- **Design v3 fixes, and the tests that prove them:**
  - *Adding a game (NFR-1):* `AddingAGameTest` defines a whole third game in test code only (`testsupport/TestGame`: categories, card, builder, validator, set, mapper, factory), registers it with one `register(...)` call, and runs it through SQLite, the catalog, the proxy and both services. Architecture tests check that `CardCategory` is not an enum, that shared classes (schema, card and set repositories, catalog, services) name no specific game, and that game fields go in the `attributes` JSON column.
  - *Remembered login (FR-2, FR-3, A-3, NFR-2):* the device file holds only the raw token; the `session_tokens` table holds only its SHA-256 hash. Tests check the stored hash, that a copied database hash cannot log in, that resume looks the user up by id, that an unknown token clears the file, and that logout deletes the row.
  - *Cards know their set (FR-14, NFR-6):* builders are created for a set, cards carry `getSetId()`/`getGameId()`, and `CardSet`, `RealCatalog` and the database each refuse a card from another set or game.
- **A-1** (local, one installation) has no test of its own: it is covered by the NFR-4 tests. **A-5** is tagged on all FR-13 tests.
- **NFR-5** is a timing test (`@Tag("performance")`). It measures the service and the listener call, not Swing painting, and can be skipped on slow CI with `-DexcludedGroups=performance`.
- **NFR-7 is read strictly**: domain code may import only `java.awt.image.*` from AWT. The SQL check looks for uppercase SQL statements (for example `SELECT ... FROM`) in string literals, so ordinary UI text such as "Select a card" is not flagged.
- **Not tested**: the image size limit in FR-16 (the limit value is not specified), and Swing painting itself (FR-5, FR-9 and FR-17 are tested through `CollectionService`, `RarityStyle` and `CollectionView`, which the GUI uses).
- Regression checks: disabling the `CatalogProxy` role check fails 3 FR-15 tests, removing the catalog lookup in `CollectionService.addCard` fails 4 FR-7 tests, and storing raw tokens instead of hashes fails 2 FR-2 tests.

## Summary
| ID | Requirement | Test methods |
|---|---|---|
| FR-1 | Login screen at launch; role decides catalog write access | 6 |
| FR-2 | Remember a successful login on the device | 13 |
| FR-3 | Log out ends the remembered session | 6 |
| FR-4 | Register a collector account | 6 |
| FR-5 | Graphical view of the collection; add and remove cards | 8 |
| FR-6 | Display updates automatically when cards are added or removed | 7 |
| FR-7 | Collectors add only cards from sets the maintainer added | 6 |
| FR-8 | Foil rarity shown with a foil effect over the image | 6 |
| FR-9 | Name color by rarity; copy count when more than one | 5 |
| FR-10 | Undo additions and removals | 9 |
| FR-11 | Maintainer adds a set for a supported game | 10 |
| FR-12 | Maintainer adds cards to a set | 6 |
| FR-13 | Only cards valid for play enter the catalog | 35 |
| FR-14 | No card without an existing set | 14 |
| FR-15 | Collectors cannot add sets or cards | 5 |
| FR-16 | Maintainer uploads a card image that collectors can see | 10 |
| FR-17 | Select a game, browse sets, view card details | 6 |
| FR-18 | Change the sort order | 7 |
| FR-19 | Set completion progress, base or master | 7 |
| NFR-1 | Extensibility: new game = new classes + one registry entry | 13 |
| NFR-2 | Security: one write guard, salted hashes, token-only device storage | 15 |
| NFR-3 | Testability: layers depend on interfaces | 3 |
| NFR-4 | Local operation: offline, single JAR, local data folder | 5 |
| NFR-5 | Responsiveness under 200 ms at 5,000 entries | 3 |
| NFR-6 | Data integrity: save every change, foreign keys, non-null set | 15 |
| NFR-7 | Maintainability: SQL only in repositories, no GUI in domain | 3 |
| A-1 | Local only, one installation | covered by NFR-4 |
| A-2 | Registration makes collectors; maintainer seeded on first boot | 3 |
| A-3 | Remembered login stores only a token; logout deletes it | 4 |
| A-4 | Undo is step by step, most recent first, per session | 3 |
| A-5 | Valid for play = required fields + game rules | tagged on all FR-13 tests |
| A-6 | Supported games are those with a registered factory | 4 |

## Tests by requirement

### FR-1: Login screen at launch; role decides catalog write access

| Test | What it checks |
|---|---|
| `AuthServiceTest#loginScreenOnFirstLaunch` | at launch with no remembered session, resumeSession() is null so the login screen shows |
| `AuthServiceTest#wrongPassword` | wrong password is refused and creates no session |
| `AuthServiceTest#unknownUser` | unknown user is refused |
| `AuthServiceTest#collectorRole` | the session carries the account's role (collector) |
| `AuthServiceTest#maintainerRole` | the seeded maintainer logs in with the MAINTAINER role |
| `CatalogProxyTest#maintainerWrites` | a maintainer's writes are delegated to the real catalog |

### FR-2: Remember a successful login on the device

| Test | What it checks |
|---|---|
| `AuthServiceTest#remembered` | after 'remember me', reopening the app resumes the session without a login |
| `AuthServiceTest#notRemembered` | without 'remember me', reopening asks for login again |
| `AuthServiceTest#deviceStoresOnlyToken` | the device stores only a token, never the password or its hash |
| `AuthServiceTest#invalidToken` | a forged or stale token does not resume a session |
| `AuthServiceTest#databaseStoresOnlyHash` | the database keeps only a SHA-256 hash of the token, mapped to the user |
| `AuthServiceTest#hashIsNotAToken` | a copied database alone cannot log in: the stored hash is not a valid token |
| `AuthServiceTest#resumeLooksUpUserById` | resuming looks the user up by id from the token row, so a renamed or reloaded user still resumes |
| `AuthServiceTest#tokenForDeletedUser` | a token whose user no longer exists does not resume a session |
| `AuthServiceTest#tokensUnique` | each remembered login gets a different token |
| `SessionTokensTest#hashStable` | hashing is stable, so the stored hash finds the user on the next launch |
| `LocalDeviceSessionStoreTest#persistsAcrossInstances` | the token survives a restart because it lives in a file in the app data folder |
| `SqliteRepositoryTest#sessionTokens` | a token hash is stored for a user, resolves to that user id, and is deleted on logout |
| `SqliteRepositoryTest#tokenTableShape` | the session_tokens table has a token_hash column and no raw token column |

### FR-3: Log out ends the remembered session

| Test | What it checks |
|---|---|
| `AuthServiceTest#logoutClearsDevice` | logging out deletes the device token |
| `AuthServiceTest#logoutEndsRemembered` | after logout, reopening the app shows the login screen |
| `AuthServiceTest#tokenRevoked` | the old token is revoked, so a copied token stops working |
| `AuthServiceTest#logoutWithoutSession` | logout without a session does not fail |
| `LocalDeviceSessionStoreTest#clear` | clear deletes the stored token |
| `SqliteRepositoryTest#sessionTokens` | a token hash is stored for a user, resolves to that user id, and is deleted on logout |

### FR-4: Register a collector account

| Test | What it checks |
|---|---|
| `AuthServiceTest#registerThenLogin` | a new user can register and then log in |
| `AuthServiceTest#registerIsCollector` | registration always creates a COLLECTOR, never a maintainer |
| `AuthServiceTest#duplicateUsername` | a username cannot be registered twice |
| `AuthServiceTest#blankRefused` | blank usernames or passwords are refused |
| `AuthServiceTest#storesHash` | the saved user stores a salted hash, not the password |
| `SqliteRepositoryTest#userRoundTrip` | SqliteUserRepository saves and finds a user by name and id |

### FR-5: Graphical view of the collection; add and remove cards

| Test | What it checks |
|---|---|
| `CollectionServiceTest#add` | adding a catalog card increases its quantity |
| `CollectionServiceTest#unknownCardRejected` | a card that is not in the catalog cannot be added |
| `CollectionServiceTest#remove` | removing decrements the quantity |
| `CollectionServiceTest#eventsFlowToGui` | the GUI listener hears ADDED then REMOVED |
| `CollectorCollectionRequirementsTest#guiIsSwingListener` | the collection window is a Swing frame that listens to the collection |
| `CollectorCollectionRequirementsTest#addedCardShown` | a card the collector adds appears among the owned cards the view shows |
| `CollectorCollectionRequirementsTest#removedCardGone` | a removed card disappears from the owned cards |
| `CollectorCollectionRequirementsTest#viewRendersOwned` | owned cards can be laid out by the view (sorted, with an image for each tile) |

### FR-6: Display updates automatically when cards are added or removed

| Test | What it checks |
|---|---|
| `CollectionServiceTest#eventsFlowToGui` | the GUI listener hears ADDED then REMOVED |
| `CollectorCollectionRequirementsTest#addRefreshes` | adding notifies the display once, and the new quantity is already visible to it |
| `CollectorCollectionRequirementsTest#removeRefreshes` | removing notifies the display with the lowered quantity |
| `CollectorCollectionRequirementsTest#undoRefreshes` | an undo also refreshes the display |
| `CollectorCollectionRequirementsTest#noChangeNoRefresh` | no refresh is sent when nothing changed (refused add) |
| `CollectionTest#notifiesOnChange` | add/remove notify listeners with ADDED/REMOVED and the card id |
| `CollectionTest#multipleListeners` | every attached listener is notified |

### FR-7: Collectors add only cards from sets the maintainer added

| Test | What it checks |
|---|---|
| `AddingAGameTest#collectorsCanCollect` | collectors can collect the new game's cards like any other |
| `CollectionServiceTest#unknownCardRejected` | a card that is not in the catalog cannot be added |
| `CollectorCollectionRequirementsTest#notYetPublished` | before the maintainer adds the card, the collector cannot add it |
| `CollectorCollectionRequirementsTest#publishedCardAllowed` | once the maintainer adds the set and card, the collector can add it |
| `CollectorCollectionRequirementsTest#setWithoutThatCard` | a set alone is not enough: a card id that is not in any set is refused |
| `CollectorCollectionRequirementsTest#collectorCannotPublish` | the collector cannot get around it by publishing the card themselves |

### FR-8: Foil rarity shown with a foil effect over the image

| Test | What it checks |
|---|---|
| `CardDecoratorTest#foilChangesImage` | a foil card's image is changed by the foil effect |
| `CardDecoratorTest#foilRarity` | foil rarity is reported so the display knows to apply the effect |
| `CardDecoratorTest#stackedOrderMatters` | stacked layers apply in order: inner card first, then this layer |
| `YugiohCardBuilderTest#foilRarityAutoWrapped` | a card built with a foil rarity comes back wrapped in a FoilDecorator |
| `YugiohCardBuilderTest#commonNotWrapped` | a Common card is not given a foil layer |
| `CollectionViewTest#rendersFoil` | renderCard applies the foil layer to a foil card |

### FR-9: Name color by rarity; copy count when more than one

| Test | What it checks |
|---|---|
| `RarityStyleTest#distinctColors` | different rarities get different name colors |
| `RarityStyleTest#stable` | the color is decided by rarity alone, so it is stable |
| `RarityStyleTest#unknownRarity` | an unknown rarity still gets a color, never null |
| `RarityStyleTest#noBadge` | no badge for quantity … |
| `RarityStyleTest#badge` | badge shown for quantity … |

### FR-10: Undo additions and removals

| Test | What it checks |
|---|---|
| `CollectionServiceTest#undoAdd` | undo reverses an addition |
| `CollectionServiceTest#undoRemove` | undo reverses a removal |
| `CollectionServiceTest#stepByStep` | undo is step by step, most recent change first |
| `CollectionServiceTest#undoEmpty` | undo with nothing to undo is a harmless no-op |
| `CollectionServiceTest#undoNotifies` | undo notifies the GUI with RESTORED |
| `CollectorCollectionRequirementsTest#undoRefreshes` | an undo also refreshes the display |
| `CollectionTest#mementoRoundTrip` | restoring a memento brings back the exact earlier state |
| `CollectionTest#mementoIsSnapshot` | a memento is a snapshot: later changes do not leak into it |
| `CollectionTest#restoreNotifies` | restore notifies listeners with RESTORED so the GUI refreshes after undo |

### FR-11: Maintainer adds a set for a supported game

| Test | What it checks |
|---|---|
| `AddingAGameTest#addSet` | the maintainer can add a set for the new game |
| `CatalogImportServiceTest#addSet` | the maintainer can add a set for a supported game, and it is listed under that game |
| `CatalogImportServiceTest#addSetUnsupportedGame` | a set for a game with no registered factory is refused |
| `GameRegistryTest#unknownGame` | an unsupported game has no factory, so no set can be made for it |
| `CatalogProxyTest#maintainerWrites` | a maintainer's writes are delegated to the real catalog |
| `RealCatalogTest#listed` | an added set is listed under its game |
| `RealCatalogTest#findSet` | an added set can be looked up by id and is persisted through the set repository |
| `RealCatalogTest#perGame` | sets are kept per game |
| `RealCatalogTest#duplicate` | the same set id cannot be added twice |
| `SqliteRepositoryTest#setFind` | SqliteSetRepository finds a stored set by id and by game, keeping its game id |

### FR-12: Maintainer adds cards to a set

| Test | What it checks |
|---|---|
| `AddingAGameTest#cardsRoundTripThroughSqlite` | the new game's cards are built by its own builder and stored with its own fields |
| `CatalogImportServiceTest#builderForSet` | newCardBuilder gives the set's own game builder with the set already fixed |
| `CatalogImportServiceTest#addCard` | a built card is added to its set in the catalog |
| `CatalogProxyTest#maintainerWrites` | a maintainer's writes are delegated to the real catalog |
| `RealCatalogTest#addAndFind` | a card added to a set can be found by id and by set |
| `RealCatalogTest#matchingStubAccepted` | a matching card from the same game is accepted |

### FR-13: Only cards valid for play enter the catalog

| Test | What it checks |
|---|---|
| `AddingAGameTest#ownValidationApplies` | the new game's own validator rejects cards that break its rules |
| `PokemonCardBuilderTest#validCardsAccepted` | valid Pokemon, Trainer and Energy cards are accepted |
| `PokemonCardBuilderTest#creatureNeedsHp` | a Pokemon without HP is rejected |
| `PokemonCardBuilderTest#creatureHpPositive` | a Pokemon with zero or negative HP is rejected |
| `PokemonCardBuilderTest#trainerWithHpRejected` | a Trainer with HP is rejected |
| `PokemonCardBuilderTest#trainerWithEnergyTypeRejected` | a Trainer with an energy type is rejected |
| `PokemonCardBuilderTest#trainerNeedsType` | a Trainer without a trainer type is rejected |
| `PokemonCardBuilderTest#trainerNeedsRules` | a Trainer without rules text is rejected |
| `PokemonCardBuilderTest#energyNeedsKind` | an Energy card without an energy kind is rejected |
| `PokemonCardBuilderTest#crossGameCategoryRejected` | the Pokemon builder refuses Yu-Gi-Oh! categories |
| `ValidationStrategyTest#acceptsValid` | each validator accepts a valid card of its own category |
| `ValidationStrategyTest#rejectsWrongCategory` | a validator rejects a card of the wrong category |
| `ValidationStrategyTest#rejectsNull` | a validator rejects null |
| `YugiohCardBuilderTest#normalMonsterWithFlavorOnly` | a valid Normal monster with flavor text only is accepted |
| `YugiohCardBuilderTest#mainDeckNeedsEffectOrFlavor` | a main deck monster with neither effect nor flavor text is rejected |
| `YugiohCardBuilderTest#mainDeckNeedsLevel` | a main deck monster without a level is rejected |
| `YugiohCardBuilderTest#pendulumScaleOutOfRange` | pendulum scale … is rejected |
| `YugiohCardBuilderTest#pendulumScaleBoundaries` | pendulum scale … is accepted |
| `YugiohCardBuilderTest#pendulumNeedsEffect` | a pendulum monster without pendulum effect text is rejected |
| `YugiohCardBuilderTest#xyzValid` | a valid Xyz monster (rank + ATK + DEF) is accepted, effect text optional |
| `YugiohCardBuilderTest#xyzNeedsDef` | a Fusion/Synchro/Xyz monster without DEF is rejected |
| `YugiohCardBuilderTest#linkValid` | a valid Link monster (link rating + ATK, no DEF) is accepted |
| `YugiohCardBuilderTest#linkWithDefRejected` | a Link monster with DEF is rejected |
| `YugiohCardBuilderTest#linkPendulumRejected` | a Link monster can never be a pendulum |
| `YugiohCardBuilderTest#linkNeedsRating` | a Link monster without a link rating is rejected |
| `YugiohCardBuilderTest#spellWithAtkRejected` | a Spell with ATK is rejected |
| `YugiohCardBuilderTest#trapWithDefOrLevelRejected` | a Trap with DEF or a level is rejected |
| `YugiohCardBuilderTest#validSpellSubtypes` | Spell subtype \"…\" is accepted |
| `YugiohCardBuilderTest#validTrapSubtypes` | Trap subtype \"…\" is accepted |
| `YugiohCardBuilderTest#counterSpellRejected` | Counter is Trap-only: a Counter Spell is rejected |
| `YugiohCardBuilderTest#equipTrapRejected` | Equip is Spell-only: an Equip Trap is rejected |
| `YugiohCardBuilderTest#nameRequired` | a card without a name is rejected |
| `YugiohCardBuilderTest#categoryRequired` | a card without a category is rejected |
| `YugiohCardBuilderTest#crossGameCategoryRejected` | the Yu-Gi-Oh! builder refuses Pokemon categories |
| `YugiohCardBuilderTest#rejectionHasReason` | a rejected build gives a reason |

### FR-14: No card without an existing set

| Test | What it checks |
|---|---|
| `AddingAGameTest#gamesStaySeparate` | the new game's cards cannot be filed in another game's set |
| `CatalogImportServiceTest#builderForSet` | newCardBuilder gives the set's own game builder with the set already fixed |
| `CatalogImportServiceTest#noBuilderWithoutSet` | there is no builder for a set that does not exist, so no card can be made without a set |
| `CardGameFactoryTest#builderFixesSet` | a factory's builder is tied to a set, and built cards carry that set and game |
| `CompletionStrategyTest#setRejectsOtherSet` | a set refuses a card that belongs to another set |
| `CompletionStrategyTest#setRejectsOtherGame` | a Yu-Gi-Oh! set refuses a Pokemon card, even with a matching set id |
| `YugiohCardBuilderTest#cardKnowsItsSet` | the card keeps the set the builder was created for, and its game |
| `RealCatalogTest#noSetNoCard` | a card cannot be added to a set that does not exist |
| `RealCatalogTest#setIdMismatch` | a card built for one set cannot be filed under another |
| `RealCatalogTest#gameMismatch` | a card from another game cannot enter a set, even with a matching set id |
| `RealCatalogTest#nullSet` | a card cannot be added with a null set id |
| `SqliteRepositoryTest#nullSetRefused` | a card row with a null set is refused |
| `SqliteRepositoryTest#missingSetRefused` | a card row pointing to a missing set is refused |
| `SqliteRepositoryTest#cardNeedsStoredSet` | SqliteCardRepository refuses a card whose set is not in the database |

### FR-15: Collectors cannot add sets or cards

| Test | What it checks |
|---|---|
| `CatalogImportServiceTest#collectorCannotUseService` | the same service used with a collector's proxy cannot write |
| `CollectorCollectionRequirementsTest#collectorCannotPublish` | the collector cannot get around it by publishing the card themselves |
| `CatalogProxyTest#addSetRefused` | a collector cannot add a set |
| `CatalogProxyTest#addCardRefused` | a collector cannot add a card to an existing set |
| `CatalogProxyTest#attachImageRefused` | a collector cannot upload a card image |

### FR-16: Maintainer uploads a card image that collectors can see

| Test | What it checks |
|---|---|
| `CatalogImportServiceTest#uploadImage` | uploadImage reads the file and stores it for the card, so collectors can load it |
| `CatalogProxyTest#maintainerWrites` | a maintainer's writes are delegated to the real catalog |
| `LocalFileImageStoreTest#saveLoad` | save writes under the local root, named by card id, and returns a relative path |
| `RealCatalogTest#pngSaved` | a valid PNG is saved and collectors can load it back |
| `RealCatalogTest#jpgSaved` | a valid JPG is accepted |
| `RealCatalogTest#relativePath` | the card stores a relative path, not an absolute one |
| `RealCatalogTest#wrongType` | a non-image file type is rejected |
| `RealCatalogTest#undecodable` | a file named .png that does not decode is rejected |
| `RealCatalogTest#unknownCard` | an image for a card that does not exist is rejected |
| `CollectionViewTest#rendersUploadedImage` | renderCard loads the uploaded image from the catalog for the detail view |

### FR-17: Select a game, browse sets, view card details

| Test | What it checks |
|---|---|
| `CollectionServiceTest#selectSupported` | a supported game can be selected |
| `CollectionServiceTest#selectUnsupported` | an unsupported game cannot be selected |
| `CollectionServiceTest#browseSets` | the sets of a game and the cards of a set can be browsed through the catalog |
| `CatalogProxyTest#collectorReads` | a collector can browse sets, cards and images |
| `RealCatalogTest#findSet` | an added set can be looked up by id and is persisted through the set repository |
| `CollectionViewTest#rendersUploadedImage` | renderCard loads the uploaded image from the catalog for the detail view |

### FR-18: Change the sort order

| Test | What it checks |
|---|---|
| `SortStrategyTest#byName` | NameSort orders A-Z ignoring case |
| `SortStrategyTest#byValue` | ValueSort puts the most valuable card first |
| `SortStrategyTest#byRarity` | RaritySort puts the rarest card first |
| `SortStrategyTest#bySetCode` | YugiohSetCodeSort orders by set code |
| `SortStrategyTest#byPokemonNumber` | PokemonNumberSort orders numerically, not as text (2/102 before 10/102) |
| `SortStrategyTest#labels` | every strategy has a non-blank label for the sort menu |
| `CollectionViewTest#sortSwitch` | display() follows the chosen sort strategy, and switching it re-orders |

### FR-19: Set completion progress, base or master

| Test | What it checks |
|---|---|
| `CompletionStrategyTest#baseSetCountsNumbers` | base set: owning either printing of a number counts once |
| `CompletionStrategyTest#masterSetCountsPrintings` | master set: every printing counts, so the total is larger |
| `CompletionStrategyTest#duplicatesIgnored` | duplicates do not inflate progress |
| `CompletionStrategyTest#complete` | owning everything reaches 100% for both strategies |
| `CompletionStrategyTest#otherSetsIgnored` | cards from other sets are not counted |
| `CompletionStrategyTest#labels` | each strategy has a label (base / master) for the UI |
| `CollectionViewTest#progressSwitch` | progress() switches between base and master set completion |

### NFR-1: Extensibility: new game = new classes + one registry entry

| Test | What it checks |
|---|---|
| `AddingAGameTest#addSet` | the maintainer can add a set for the new game |
| `AddingAGameTest#cardsRoundTripThroughSqlite` | the new game's cards are built by its own builder and stored with its own fields |
| `AddingAGameTest#ownValidationApplies` | the new game's own validator rejects cards that break its rules |
| `AddingAGameTest#collectorsCanCollect` | collectors can collect the new game's cards like any other |
| `AddingAGameTest#gamesStaySeparate` | the new game's cards cannot be filed in another game's set |
| `GameRegistryTest#extensible` | a new game is supported after one register() call, and existing games are untouched |
| `GameRegistryTest#factoryIsInterface` | CardGameFactory is an interface, so new games implement it rather than edit it |
| `ArchitectureTest#familiesIndependent` | game families stay apart: Yu-Gi-Oh! classes never mention Pokemon classes and vice versa |
| `ArchitectureTest#factoriesNamedInOnePlace` | only the game registry (and the app entry point) names the concrete game factories |
| `ArchitectureTest#categoryIsOpen` | CardCategory is an open value type, not an enum that every new game would have to edit |
| `ArchitectureTest#sharedCodeIsGameNeutral` | shared code names no specific game: the schema, card/set repositories, catalog and services are game-neutral |
| `SqliteRepositoryTest#cardRoundTrip` | SqliteCardRepository round-trips game-specific fields through the game's mapper |
| `SqliteRepositoryTest#attributesColumn` | game-specific fields live in the attributes JSON column, not in per-game columns |

### NFR-2: Security: one write guard, salted hashes, token-only device storage

| Test | What it checks |
|---|---|
| `AuthServiceTest#storesHash` | the saved user stores a salted hash, not the password |
| `AuthServiceTest#deviceStoresOnlyToken` | the device stores only a token, never the password or its hash |
| `AuthServiceTest#databaseStoresOnlyHash` | the database keeps only a SHA-256 hash of the token, mapped to the user |
| `AuthServiceTest#hashIsNotAToken` | a copied database alone cannot log in: the stored hash is not a valid token |
| `PasswordHasherTest#notPlaintext` | the stored hash never contains the plain password |
| `PasswordHasherTest#salted` | hashes are salted: the same password hashes differently each time |
| `SessionTokensTest#generate` | tokens are long, random and URL safe (32 random bytes, Base64 URL) |
| `SessionTokensTest#hashFormat` | the hash is SHA-256 in lowercase hex and differs from the token |
| `ArchitectureTest#oneGuard` | the maintainer check is enforced in one place: below the GUI, only CatalogProxy checks Role.MAINTAINER |
| `CatalogProxyTest#addSetRefused` | a collector cannot add a set |
| `CatalogProxyTest#addCardRefused` | a collector cannot add a card to an existing set |
| `CatalogProxyTest#attachImageRefused` | a collector cannot upload a card image |
| `CatalogProxyTest#readerHasNoWrites` | the read interface has no write methods (compile-time safety for collector code) |
| `LocalDeviceSessionStoreTest#noPassword` | the session file holds no password field |
| `SqliteRepositoryTest#tokenTableShape` | the session_tokens table has a token_hash column and no raw token column |

### NFR-3: Testability: layers depend on interfaces

| Test | What it checks |
|---|---|
| `ArchitectureTest#layering` | dependencies point downward only (presentation > application > domain; infrastructure never imports upper layers) |
| `ArchitectureTest#servicesDependOnInterfaces` | the services' collaborators are interfaces, so they can be faked without a database or GUI |
| `ArchitectureTest#noSqliteAboveInfrastructure` | application and domain code never name a Sqlite class directly |

### NFR-4: Local operation: offline, single JAR, local data folder

| Test | What it checks |
|---|---|
| `ArchitectureTest#offline` | the app makes no network calls (no java.net / HTTP client imports) |
| `ArchitectureTest#singleJar` | the build packages a single JAR |
| `LocalOperationTest#embeddedFileDatabase` | the database is an embedded SQLite file in the local data folder, created on first open |
| `LocalOperationTest#reopen` | reopening the same file keeps the schema (no network or server needed) |
| `LocalFileImageStoreTest#saveLoad` | save writes under the local root, named by card id, and returns a relative path |

### NFR-5: Responsiveness under 200 ms at 5,000 entries

| Test | What it checks |
|---|---|
| `PerformanceTest#add` | adding a card updates the display in under 200 ms |
| `PerformanceTest#remove` | removing a card updates the display in under 200 ms |
| `PerformanceTest#undo` | undoing updates the display in under 200 ms |

### NFR-6: Data integrity: save every change, foreign keys, non-null set

| Test | What it checks |
|---|---|
| `CollectionServiceTest#savesEveryChange` | add, remove and undo each save the collection |
| `CollectionServiceTest#refusedDoesNotSave` | a refused add does not save |
| `CompletionStrategyTest#setRejectsOtherSet` | a set refuses a card that belongs to another set |
| `RealCatalogTest#noSetNoCard` | a card cannot be added to a set that does not exist |
| `RealCatalogTest#setIdMismatch` | a card built for one set cannot be filed under another |
| `SqliteRepositoryTest#foreignKeysOn` | foreign keys are switched on |
| `SqliteRepositoryTest#nullSetRefused` | a card row with a null set is refused |
| `SqliteRepositoryTest#missingSetRefused` | a card row pointing to a missing set is refused |
| `SqliteRepositoryTest#entryNeedsCard` | a collection entry for a card that does not exist is refused |
| `SqliteRepositoryTest#validCard` | a valid card row in an existing set is accepted |
| `SqliteRepositoryTest#tokenNeedsUser` | a session token for a user that does not exist is refused by the foreign key |
| `SqliteRepositoryTest#cardRoundTrip` | SqliteCardRepository round-trips game-specific fields through the game's mapper |
| `SqliteRepositoryTest#cardNeedsStoredSet` | SqliteCardRepository refuses a card whose set is not in the database |
| `SqliteRepositoryTest#collectionRoundTrip` | SqliteCollectionRepository round-trips quantities |
| `SqliteRepositoryTest#collectionRemovalSaved` | saving after a removal drops the removed card |

### NFR-7: Maintainability: SQL only in repositories, no GUI in domain

| Test | What it checks |
|---|---|
| `ArchitectureTest#sqlOnlyInRepositories` | SQL appears only in the SQLite repositories (and the schema in Database) |
| `ArchitectureTest#domainHasNoGui` | domain code has no GUI dependency other than java.awt.image.BufferedImage |
| `ArchitectureTest#layering` | dependencies point downward only (presentation > application > domain; infrastructure never imports upper layers) |

### A-2: Registration makes collectors; maintainer seeded on first boot

| Test | What it checks |
|---|---|
| `AuthServiceTest#registerIsCollector` | registration always creates a COLLECTOR, never a maintainer |
| `AuthServiceTest#maintainerRole` | the seeded maintainer logs in with the MAINTAINER role |
| `AuthServiceTest#seedingIsIdempotent` | seeding the maintainer twice does not create a second account or reset its password |

### A-3: Remembered login stores only a token; logout deletes it

| Test | What it checks |
|---|---|
| `AuthServiceTest#deviceStoresOnlyToken` | the device stores only a token, never the password or its hash |
| `AuthServiceTest#logoutClearsDevice` | logging out deletes the device token |
| `LocalDeviceSessionStoreTest#persistsAcrossInstances` | the token survives a restart because it lives in a file in the app data folder |
| `LocalDeviceSessionStoreTest#clear` | clear deletes the stored token |

### A-4: Undo is step by step, most recent first, per session

| Test | What it checks |
|---|---|
| `CollectionHistoryTest#lifo` | mementos come back most recent first |
| `CollectionServiceTest#stepByStep` | undo is step by step, most recent change first |
| `CollectionServiceTest#historyPerSession` | undo history is per session: a new service starts with nothing to undo |

### A-6: Supported games are those with a registered factory

| Test | What it checks |
|---|---|
| `CatalogImportServiceTest#addSetUnsupportedGame` | a set for a game with no registered factory is refused |
| `CollectionServiceTest#selectUnsupported` | an unsupported game cannot be selected |
| `GameRegistryTest#defaults` | Yu-Gi-Oh! and Pokemon are supported out of the box |
| `GameRegistryTest#unknownGame` | an unsupported game has no factory, so no set can be made for it |

## Test classes

| Layer | Class | Covers |
|---|---|---|
| domain | YugiohCardBuilderTest, PokemonCardBuilderTest, ValidationStrategyTest | Builder, validation strategies, FR-13, A-5, FR-8 auto-foil |
| domain | CardDecoratorTest | Decorator, FR-8 |
| domain | CollectionTest | Memento originator, Observer subject, FR-6, FR-10 |
| domain | SortStrategyTest, CompletionStrategyTest | Strategy, FR-18, FR-19 |
| domain | CardGameFactoryTest | Abstract Factory families |
| application | AuthServiceTest, PasswordHasherTest, SessionTokensTest | FR-1 to FR-4, A-2, A-3, NFR-2 |
| application | CollectionServiceTest, CollectionHistoryTest | FR-5, FR-6, FR-7, FR-10, FR-17, A-4, NFR-6 |
| application | CollectorCollectionRequirementsTest | FR-5, FR-6, FR-7 end to end through the proxy and real catalog |
| application | GameRegistryTest, AddingAGameTest | NFR-1, A-6 (a third game end to end) |
| application | CatalogImportServiceTest | FR-11, FR-12, FR-14, FR-15, FR-16 |
| application | PerformanceTest | NFR-5 |
| infrastructure | CatalogProxyTest | Proxy, FR-1, FR-15, NFR-2 |
| infrastructure | RealCatalogTest, LocalFileImageStoreTest | FR-11, FR-12, FR-14, FR-16 |
| infrastructure | LocalDeviceSessionStoreTest | FR-2, FR-3, A-3 |
| infrastructure | SqliteRepositoryTest | NFR-1, NFR-6, FR-2, FR-11, FR-14 (in-memory SQLite) |
| presentation | RarityStyleTest, CollectionViewTest | FR-8, FR-9, FR-17, FR-18, FR-19 |
| architecture | ArchitectureTest, LocalOperationTest | NFR-1, NFR-2, NFR-3, NFR-4, NFR-7 |

Shared test helpers live in `com.tcgmanager.testsupport`: in-memory fakes for every repository and store (no database or GUI needed, NFR-3), a stub card, valid card builders, the test-only third game, and image utilities.
