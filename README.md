# Stock Control CLI

A terminal stock control system (BIM2005 Term Project, Fall 2026).
Manages suppliers, products and stock movements (stock in / stock out)
with business rules, search, reports and file storage.

## Build and run

Requires Java 25.

    ./mvnw clean package
    java -jar target/stock-control.jar --data-dir ./data

Options: `--help`, `--version`, `--data-dir <path>`.
The data directory can also come from the environment variable
`STOCK_DATA_DIR` (default: `./data`).

## Commands


## Data structure choices


## Team

| Member | Work done |
|---|---|