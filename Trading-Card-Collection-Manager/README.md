# Trading Card Collection Manager

A desktop app (Java 21, Swing, SQLite) for collecting Yu-Gi-Oh! and Pokémon cards. A maintainer builds the
catalog of sets and cards; collectors add cards from that catalog to their own collection.
Built from the requirements and PlantUML diagrams, following design v3 (`design-v3/`).

If you ran an earlier build, move its data folder (`~/.tcgmanager`) aside first: the v3 database layout is different.

## Build and run

```
mvn package                      # compiles, runs the JUnit 5 suite, builds target/Trading-Card-Collection-Manager.jar
java -jar target/Trading-Card-Collection-Manager.jar
```

`Trading-Card-Collection-Manager.jar` holds every layer and the SQLite driver (NFR-4). It needs no network.

### Native-access warning (JDK 22 and later)

The SQLite driver loads a native library, and newer JDKs print "A restricted method in java.lang.System
has been called" unless that is allowed. The project allows it wherever it can:

- `java -jar Trading-Card-Collection-Manager.jar`: the JAR's manifest has `Enable-Native-Access: ALL-UNNAMED`, so no flag is needed.
- `mvn test` / `mvn package`: Surefire runs the tests with `--enable-native-access=ALL-UNNAMED`.
- IntelliJ IDEA: use the shared **App** run configuration in `.run/App.run.xml` (it shows up in the run menu),
  or add `--enable-native-access=ALL-UNNAMED` under Run > Edit Configurations > Modify options > Add VM options.
- Running the classes directly: `java --enable-native-access=ALL-UNNAMED -cp ... com.tcgmanager.App`.

Data lives in `~/.tcgmanager/` (`cards.db`, `images/`, `session.token`). To use another folder:
`java -Dtcgmanager.home=/path/to/folder -jar target/Trading-Card-Collection-Manager.jar`.

## First run

1. The app asks you to choose a password for the `maintainer` account (A-2).
2. Log in as `maintainer`. The **Catalog** menu (maintainer only) has Add set, Add card,
   Upload image for selected card, and Import set from CSV.
3. To try it quickly, pick the game, then import `samples/yugioh-LOB-sample.csv` (Yu-Gi-Oh!) or
   `samples/pokemon-BS-sample.csv` (Pokémon).
4. Log out, use **Create account…** on the login screen to make a collector, and log in with
   "Remember me" ticked. Reopening the app skips the login screen until you log out.

## Using it

- **Browse set**: choose a set on the left, select a card, then **Add to collection** (or double-click for details).
  The bar shows base-set or master-set progress.
- **My collection**: add or remove copies. Names are colored by rarity, and a badge shows the
  copy count when you own more than one. Foil cards shine.
- **Undo** (or Ctrl/Cmd+Z) reverses adds and removes one step at a time, newest first.
- **Sort by** switches between the game's own order, name, rarity and value.

## Code layout (package `com.tcgmanager`)

| Package | Contents |
|---|---|
| `presentation` | `LoginScreen`, `CollectionGUI`, `CollectionView`, `RarityStyle`, dialogs, tile renderer |
| `application` | `AuthService`, `Session`, `PasswordHasher`, `SessionTokens`, `CollectionService`, `CatalogImportService`, `CollectionHistory`, `GameRegistry`, `SetImport` |
| `domain` | cards and decorators, `CardCategory` with `YugiohCategories` / `PokemonCategories`, sets, factories, builders, card mappers, validation / sort / completion strategies, `Collection` (with nested `CollectionMemento`), observer types, `User`, `Role` |
| `infrastructure` | `CatalogReader`/`CatalogWriter`/`Catalog`, `CatalogProxy`, `RealCatalog`, card / set / collection / user / session-token repositories and their `Sqlite*` implementations, `Database`, `LocalFileImageStore`, `LocalDeviceSessionStore` |
| `App` | entry point that wires the layers together |

The seven patterns: Decorator (`CardDecorator`, `FoilDecorator`, `FirstEditionDecorator`),
Abstract Factory (`CardGameFactory`, `YugiohFactory`, `PokemonFactory`), Strategy (validation, sort,
completion), Observer (`Collection` → `CollectionGUI`), Builder (`CardBuilder` and the game builders),
Memento (`Collection.CollectionMemento`, `CollectionHistory`), Proxy (`CatalogProxy` → `RealCatalog`).

## CSV import format

```
set,<setId>,<set name>,<official size>
category,cardId,name,setCode,number,rarity,price,modifiers,<game fields...>
MAIN_DECK_MONSTER,LOB-EN001,Blue-Eyes White Dragon,LOB-EN001,001,Ultra Rare,85.00,FIRST_EDITION,LIGHT,Dragon,8,3000,2500,,"flavor text"
```

Game fields are the builder's field keys (see `YugiohCardBuilder.fieldNames` / `PokemonCardBuilder.fieldNames`).
Every row is validated before anything is written; one bad row rejects the whole import.

See `docs/DESIGN-NOTES.md` for the choices the diagrams left open, and `docs/TRACEABILITY.md`
for which tests cover which requirement.

`docs/REFACTORING.md` lists each refactoring, the code smell it removed and its effect on the
requirements and design.
