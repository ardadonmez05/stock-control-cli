package com.example.stock;

import java.nio.file.Path;

import com.example.stock.cli.App;

public class Main {

    static final String VERSION = "1.0.0-SNAPSHOT";

    public static void main(String[] args) {
        System.exit(run(args));  //Logic is in run(args), returns an exit code.
    }

    static int run(String[] args) {
        String dataDir = System.getenv().getOrDefault("STOCK_DATA_DIR", "./data");
        App.StorageMode storageMode = App.StorageMode.FILE;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help" -> {
                    System.out.println(usage());
                    return 0;
                }
                case "--version" -> {
                    System.out.println("stock-control " + VERSION);
                    return 0;
                }
                case "--data-dir" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("Error: --data-dir needs a value.");
                        return 2;
                    }
                    dataDir = args[++i];
                }
                case "--storage" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("Error: --storage needs a value (file or db).");
                        return 2;
                    }
                    String value = args[++i].toLowerCase();
                    switch (value) {
                        case "file" -> storageMode = App.StorageMode.FILE;
                        case "db" -> storageMode = App.StorageMode.DB;
                        default -> {
                            System.err.println("Error: unknown storage '" + value + "' (use 'file' or 'db').");
                            return 2;
                        }
                    }
                }
                default -> {
                    System.err.println("Error: unknown option " + args[i]);
                    System.err.println(usage());
                    return 2;
                }
            }
        }

        Path dir = Path.of(dataDir).toAbsolutePath().normalize();
        System.out.println("Data directory: " + dir + " (storage: " + storageMode.name().toLowerCase() + ")");
        return App.run(dir, storageMode, System.in, System.out, System.err);
    }

    static String usage() {
        return """
                Usage: java -jar stock-control.jar [options]
                  --data-dir <path>   where data files are stored
                                      (default: env STOCK_DATA_DIR, else ./data)
                  --storage <mode>    storage backend: file or db (default: file)
                  --help              show this help
                  --version           show the version""";
    }
}