# Design v3: fixes for three design concerns

These files replace the v2 versions with the same names in
`Project-Requirements-and-Diagrams/`. The other diagrams (use case, AddCard
sequence, deployment) are unchanged.

## 1. Adding a game needs only new classes (NFR-1)

- `CardCategory` is now a value object `(gameId, code)` instead of a closed enum.
  Each game declares its categories in its own class (`YugiohCategories`,
  `PokemonCategories`), and `CardGameFactory.getCategories()` lists them.
- New `CardMapper` per game (`YugiohCardMapper`, `PokemonCardMapper`) converts
  game-specific fields to and from a flat attribute map.
- The `cards` table drops its per-game columns and stores those fields in one
  `attributes` JSON column. `SqliteCardRepository` finds the right mapper
  through the domain interface `CardMapperLookup`, which `GameRegistry`
  implements, so infrastructure never depends on the application layer.
- `GameRegistry.register(factory)` is the single line a new game adds.

New game checklist: factory, categories class, builder, validators, sort
strategy, card mapper, set subclass, and one `register(...)` call.

## 2. Remembered login (FR-2, FR-3, A-3, NFR-2)

- The device file stores only the raw token (`DeviceSessionStore.save(token)`).
- New `session_tokens` table (replaces `device_session`) stores only the
  SHA-256 hash of the token, mapped to a user. `SessionTokenRepository`
  (`save`, `findUserId`, `delete`) and `SessionTokens` (`generate`, `hash`).
- `UserRepository.findById` added for `resumeSession()`.
- Logout deletes the table row and clears the file. An unknown token on launch
  clears the file and shows the login screen.

## 3. Cards know their set, sets know their game (FR-11, FR-14, FR-17, NFR-6)

- `Card.getSetId()` and `getGameId()`; `BaseCard.setId` is not null.
- `CardSet.gameId`; `CardSet.addCard()` rejects a card from another set or game.
- `CardBuilder` is created with the `setId` fixed:
  `CardGameFactory.createCardBuilder(setId)`.
- New `SetRepository` (`findById`, `findByGame`, `save`) and
  `CatalogReader.findSet(setId)`.
- `RealCatalog.addCard(setId, card)` rejects a missing set, a mismatched
  `setId`, or a mismatched game.
- `CatalogImportService` now has `addSet(gameId, setId, name, officialSize)`,
  `newCardBuilder(setId)` and `addCard(card)` (replaces `importSet`).
- ERD: `card_sets.game_id` is NOT NULL, and every connection runs
  `PRAGMA foreign_keys = ON`.

## Files

| File | What changed |
| --- | --- |
| ClassDiagram.puml | All three fixes |
| DataModel_ERD.puml | `attributes` JSON column, `session_tokens`, FK pragma |
| Login_SequenceDiagram.puml | Token hash lookup, `findById`, logout deletes row |
| MaintainerAddCard_SequenceDiagram.puml | Set lookup first, builder with fixed `setId`, set and game checks |
| ArchitechturalDiagram.puml | Mappers, set and session token repositories, missing arrows |
