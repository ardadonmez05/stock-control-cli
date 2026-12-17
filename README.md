# Stock Control CLI

A small management information system that runs in the terminal (BIM2005
Computer Programming III, Term Project, Fall 2026). It manages suppliers,
products and stock movements (stock in and stock out), enforces business rules,
offers search and filters, prints reports, and stores all records either in CSV
files or in an embedded database.

## Requirements

- Java 25
- Nothing else: the Maven wrapper is included in the repository.

## Build and run

```
./mvnw clean package
java -jar target/stock-control.jar --data-dir ./data
```

On Windows PowerShell use `.\mvnw clean package`.

Run the tests only: `./mvnw test`

### Command line options

| Option | Meaning |
|---|---|
| `--data-dir <path>` | Folder where data is stored. Default: the environment variable `STOCK_DATA_DIR`, otherwise `./data`. |
| `--storage <mode>` | `file` (CSV files, the default) or `db` (embedded database). |
| `--help` | Show usage. |
| `--version` | Show the version. |

Exit codes: `0` success, `2` wrong usage (for example an unknown option), `1` a
storage problem at startup or when saving. Results go to stdout, errors go to stderr.

## Storage

**File mode (default).** Three files are kept in the data folder:
`suppliers.csv`, `products.csv` and `movements.csv`. They are read when the
program starts and written when the program exits and by the background
auto-save (see Concurrency). Files are written to a temporary file first and
then moved over the real file with `ATOMIC_MOVE`, so a crash cannot leave a
half-written file. If a file is damaged, the program does not start. It prints
the file name and line number and leaves the file untouched.

**Database mode (`--storage db`).** An embedded H2 database is used through
JDBC. It is stored as `stock.mv.db` in the data folder. The tables
`suppliers`, `products` and `movements` are created at startup if they do not
exist, with foreign keys between them. All SQL uses `PreparedStatement`; no
SQL is built by joining strings. Every change is committed to the database
immediately, so there is nothing extra to save on exit except closing the
connection.

Stock in and stock out run in a transaction: the product quantity and the new
movement are saved together, and if anything fails (a broken rule or a
database error) the transaction is rolled back and nothing is changed. In
file mode the same code runs through a no-op transaction manager.

Both modes use the same `Repository<T, ID>` interface, so the services and the
shell do not know which storage is used. File storage still works when the
database mode is not selected.

## Commands

Type `help` in the program to see the list. Options in `[brackets]` are optional.

| Command | What it does |
|---|---|
| `supplier add --name <text> --email <email> --city <text>` | Add a supplier |
| `supplier list` | List all suppliers |
| `supplier find --id <n>` | Show one supplier |
| `supplier update --id <n> --name <text> --email <email> --city <text>` | Change a supplier |
| `supplier delete --id <n>` | Delete a supplier (only if it has no products) |
| `product add --sku <text> --name <text> --category <text> --supplier <id> --price <n> [--reorder <n>]` | Add a product (it starts with 0 in stock) |
| `product list` | List all products |
| `product find --id <n>` | Show one product |
| `product update --id <n> --name <text> --category <text> --supplier <id> --price <n> --reorder <n>` | Change a product (SKU and quantity stay the same) |
| `product delete --id <n>` | Delete a product (only if it has no stock movements) |
| `product search [--name <text>] [--category <text>] [--supplier <id>] [--low-stock]` | Find products; all given filters must match |
| `stock in --product <id> --qty <n> [--note <text>]` | Receive stock |
| `stock out --product <id> --qty <n> [--note <text>]` | Remove stock (never below zero) |
| `stock history [--product <id>]` | List stock movements, oldest first |
| `report low-stock` | Products at or below their reorder level |
| `report value-by-supplier` | Stock value (quantity x price) per supplier |
| `report most-moved [--top <n>]` | Products with the most items taken out (default top 5) |
| `report export-low-stock --file <path>` | Write the low-stock report to a CSV file |
| `help` | Show the command list |
| `exit` | Save and leave the program |

Text with spaces must be in double quotes, for example `--name "Blue Pen"`.

### Business rules

- Stock quantity must be greater than 0 for every movement.
- The product must exist for a stock movement.
- Stock can never go below zero: a stock out of more than the available
  quantity is rejected and nothing changes.
- When a movement brings the quantity to or below the product's reorder level,
  a low-stock warning is printed.
- A product needs an existing supplier, and SKUs are unique (not case sensitive).
- A supplier with products cannot be deleted. A product with stock movements
  cannot be deleted.

### Bad input

Wrong input never crashes the program. Unknown commands, missing options,
letters instead of numbers, invalid emails, broken quotes and broken rules all
print a clear message on stderr, and the prompt comes back.

## Example session

```
$ java -jar target/stock-control.jar --data-dir ./data
Data directory: /home/user/stock-control-cli/data
Stock control. Type 'help' for commands, 'exit' to quit.
stock> supplier add --name Acme --email a@acme.com --city Ankara
Supplier 1 added.
stock> product add --sku PEN --name "Blue Pen" --category Office --supplier 1 --price 2.5 --reorder 5
Product 1 added. Use 'stock in' to put items in stock.
stock> stock in --product 1 --qty 10 --note delivery
Stock in recorded (movement 1). Blue Pen now has 10 in stock.
stock> stock out --product 1 --qty 6 --note sale
Stock out recorded (movement 2). Blue Pen now has 4 in stock.
WARNING: low stock! Blue Pen is at or below its reorder level (5).
stock> stock out --product 1 --qty 50
Error: Not enough stock for Blue Pen: available 4, requested 50
stock> stock in --product abc --qty 5
Usage error: --product must be a whole number, got: abc
stock> product search --category office --low-stock
  1  PEN        Blue Pen             Office       supplier=1  price=2.50  qty=4  reorder=5
stock> report value-by-supplier
Acme                                 10.00
stock> report most-moved
  1  Blue Pen                  6 out
stock> report export-low-stock --file low-stock.csv
1 product(s) exported to /home/user/stock-control-cli/low-stock.csv
stock> exit
```

## Data structure choices

- **Records** (`Supplier`, `Product`, `StockMovement`): immutable values with
  `equals`, `hashCode` and `toString` generated correctly. A change creates a
  new object, for example `Product.withQuantity`.
- **`ConcurrentHashMap<ID, T>`** inside the repositories: lookup, replace and
  delete by id in constant time, and safe when the auto-save thread reads while
  the shell changes data. Records are sorted by id only when a file is written.
- **`List` (`ArrayList`)** for results of searches and reports: the order
  matters (sorted by name, quantity or history time), and duplicates are not a
  problem.
- **`TreeMap<String, Double>`** for the stock value report: keeps suppliers
  sorted by name.
- **`HashMap`** for the parsed command options, and **`TreeMap`** in the command
  registry so that `help` lists the commands in alphabetical order.
- **`AtomicInteger`** in `IdGenerator` for ids that stay unique across threads,
  and **`AtomicBoolean`** as the "changed since last save" flag of a file
  repository.
- TODO: add one line for every other collection you use (for example a `Set`
  or a `Deque`).

## How the course topics are covered

- **Command line:** `Main` handles `--help`, `--version`, `--data-dir`,
  `--storage`, the `STOCK_DATA_DIR` variable and the exit codes.
- **Maven and Git:** Maven project with the wrapper, Java 25, runnable jar.
- **Files:** `java.nio.file` with try-with-resources, CSV with quoting,
  safe save with a temporary file and `ATOMIC_MOVE`, CSV export of a report.
- **Generics:** `Repository<T, ID>`, `FileRepository<T, ID>`, `CsvCodec<T>`.
- **Annotations:** `@Override` everywhere, and our own runtime annotation
  `@Command`. At startup `CommandRegistry` finds every `@Command` method by
  reflection, so a new command is one annotated method.
- **Functional programming:** lambdas, method references, `Comparator.comparing`,
  `Optional` for lookups.
- **Streams:** the three reports (low stock, value by supplier, most moved),
  the search, and the checks in the services.
- **Concurrency:** a background auto-save task (TODO: check the interval, we
  planned 60 seconds, and say how it is shut down on `exit`). `stockIn` and
  `stockOut` are `synchronized`, so two threads cannot both pass the "enough
  stock" check.
- **Atomic variables:** `IdGenerator` (`AtomicInteger`), `ConcurrentHashMap`.
- **Database:** embedded H2 through JDBC as a second storage option
  (`--storage db`), behind the same `Repository<T, ID>` interface, with
  `PreparedStatement` only and a transaction around stock in and out
  (`TransactionManager`).

## Tests

`./mvnw test` runs the JUnit tests: models and validation, the repositories,
`@TempDir` file tests (safe save, CSV round trip, damaged files), services and
business rules, the three reports, the argument parser and command registry,
the whole shell driven by typed commands, a multi-threaded id test and a
multi-threaded stock-out test. Failure cases are tested as well as normal cases.
JdbcStorageTest tests the database repositories and the transaction rollback.

## Team

| Member | Git author name |
|---|---|
| Arda Dönmez | ardadonmez05 |
| Bekir Gökçe | Bekir Gökçe |

We built the project mostly together, in pair-programming sessions, so most
parts were designed, written and tested by both of us. Commits were shared
between us, so the commit author shows who made the commit and not necessarily
who worked on the part. Who made the commits (see `git log`):

- Arda: project setup and Maven wrapper, README skeleton, model records and
  validation, `Repository` and `InMemoryRepository`, `IdGenerator`,
  `SafeFileWriter`, the stream reports, CSV files and `FileRepository`,
  the export, auto-save, database storage option.
- Bekir: supplier, product and stock services with the business rules, the
  `@Command` annotation, argument parser and command registry, the shell
  and the commands.

Both of us have read and can explain every class in the project.