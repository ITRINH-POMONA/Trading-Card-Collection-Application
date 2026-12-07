# Design notes

Choices the diagrams left open, and where the code differs from them. The code follows
**design v3** (`/design-v3/`: class diagram, ERD, login and maintainer sequences; see its CHANGES.md).

## Choices made where the diagrams are silent

| Topic | Choice |
|---|---|
| Language, build, GUI | Java 21, Maven, Swing. One shaded JAR (`maven-shade-plugin`) with the xerial `sqlite-jdbc` driver inside. |
| Password storage (NFR-2) | PBKDF2-HMAC-SHA256, 16-byte random salt, 210,000 iterations, stored as `pbkdf2$iter$salt$hash`. |
| Remembered login (FR-2, A-3) | As v3 specifies: `SessionTokens.generate()` makes 32 random bytes (Base64 URL); the device file holds only that token; `session_tokens` holds only its SHA-256 (lowercase hex) mapped to the user. Launch looks the hash up, then `UserRepository.findById`. An unknown token is cleared from the device. Logging in again or logging out deletes both. |
| First-boot maintainer (A-2) | On first launch the app asks for the `maintainer` password, then creates the account. No default password is shipped. |
| Which rarities are foil (FR-8) | Yu-Gi-Oh!: every rarity except Common, Rare, Short Print. Pokémon: every rarity except Common, Uncommon, Rare, Promo. The builder adds the FOIL modifier automatically; the maintainer can also tick Foil (e.g. reverse holo) and 1st Edition. Modifiers are stored in `card_modifiers` and rewrapped as decorators on load, as the ERD note says. |
| Foil "shine" | `FoilDecorator` paints a rainbow sheen and a bright streak with pixel operations. The GUI also sweeps an animated glint across foil tiles so they shine on screen rather than sitting still. |
| Decorated rarity and price | Rarity text gains "(Foil)" / a "1st Edition" prefix. Price is unchanged, because the maintainer enters the price of the exact printing. |
| Rarity colors (FR-9) | One color per rarity tier (Common grey, Uncommon green, Rare blue, Super/Holo purple, Ultra gold, Secret pink, and so on); unknown rarities grey. |
| Game rules (A-5) | Yu-Gi-Oh!: 7 attributes, level 1-12, Xyz rank 0-13, Link rating 1-6, pendulum scale 0-13, Spell subtypes Normal/Continuous/Equip/Field/Quick-Play/Ritual, Trap subtypes Normal/Continuous/Counter. Pokémon: HP 10-400 in tens, the 11 types, known stages, retreat cost 0-5; Basic Energy needs one of the 9 basic types; Special Energy needs rules text. A field that does not belong to the category (a Spell with ATK, a Trainer with HP) is rejected by the builder. |
| Completion (FR-19) | Base set: distinct card numbers owned, up to the set's official size (secret rares numbered above it do not count). Master set: every printing in the catalog. |
| Undo history (A-4) | Lives with the login session and keeps the last 1,000 steps. |
| Image upload (FR-16) | PNG or JPG, at most 5 MB, must decode. Saved as `images/<cardId>.<ext>`; the card stores the relative file name. |
| Catalog in memory | `RealCatalog` loads each game's sets and cards on first use and writes through to SQLite, so lookups during add/remove/undo stay fast (NFR-5). `SqliteCollectionRepository` writes only the rows that changed. |
| Game fields in storage (NFR-1) | `cards.attributes` is a flat JSON object of strings, keyed by the builder's field keys (`atk`, `levelOrRank`, `hp` ...). Each game's `CardMapper` writes and reads it; `GameRegistry` hands the mapper to `SqliteCardRepository` through the domain interface `CardMapperLookup`, and the set subclass to `SqliteSetRepository` through `CardSetCreator`. |
| CSV import | `SetImport.fromCsv(path).importInto(service, gameId)` validates every row first, then calls `addSet`, and `addCard` for each card. |
| Older data folders | `Database.open` refuses a v2 `cards.db` (no `attributes` column) and says to move the old data folder aside. |

## Differences from the v3 class diagram

- `ValidationStrategy` keeps `validateCard(card)` and adds a default `problems(card)` listing the reasons, so a rejected card can say why ("rejected, with reason"). `build()` throws `CardValidationException` (an `IllegalArgumentException`).
- Builders gained setters their subtypes need: `setMonsterType`, `setMaterials`, `setSubtype`, `setEffectText`, `setRetreatCost`, `setRulesText`, `addModifier`, and a text-based `applyField(key, value)` used by the form and the CSV import. `CatalogImportService` adds `addCard(setId, fields)` and a static `build(builder, fields)` for the form.
- `CardRecord` is a Java record (accessors such as `cardId()`), and concrete card constructors take `(CardRecord, subtype fields...)`.
- `EnergyCard` has optional `rulesText` (Special Energy). `ExtraDeckMonsterCard.materials` is optional, as the validation note does not list it.
- `SqliteSetRepository(Connection)` returns plain sets carrying the stored game id; `SqliteSetRepository(Connection, CardSetCreator)` (the app passes the `GameRegistry`) returns `YugiohSet` / `PokemonSet`.
- `RarityStyle.labelColor` returns `java.awt.Color` (presentation only). The domain uses nothing from `java.awt` except `java.awt.image.BufferedImage` (NFR-7).

## Notes on the requirements document

- FR-5 to FR-7 (corrected version): FR-5 is the collection window (`CollectionGUI`, "My collection" tab with Add / Remove a copy). FR-6 is the Observer: `Collection` notifies `CollectionGUI` on every add, remove and undo, and the window redraws itself. FR-7 is enforced in `CollectionService.addCard`, which only accepts a card the catalog has, and the catalog only holds cards added to an existing set (FR-14); the database also refuses a collection row for an unknown card (foreign key).
- The patterns table names `FoilDecoration`; the class diagram and the code use `FoilDecorator`.
- Use case diagram v2: every use case maps to a screen action. Upload Card Image <<extend>>s Add Card To Set, so the Add card form has an optional "Choose image…" step; the image can also be uploaded later from the Catalog menu. A maintainer can also collect (Collector <|-- Maintainer), using the same window.
- `ClassDiagram.puml` is an older copy of the class diagram; the current one is inside `UseCaseDiagram.puml`.
