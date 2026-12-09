package com.example.stock;

import java.nio.file.Path;
import com.example.stock.cli.App;

public class Main {

    static final String VERSION = "1.0.0-SNAPSHOT";

    public static void main(String[] args) {
        System.exit(run(args));
    }

    static int run(String[] args) {
        String dataDir = System.getenv().getOrDefault("STOCK_DATA_DIR", "./data");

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
                default -> {
                    System.err.println("Error: unknown option " + args[i]);
                    System.err.println(usage());
                    return 2;
                }
            }
        }

        System.out.println("Data directory: " + Path.of(dataDir).toAbsolutePath());
        // TODO: remove this note when file storage is added
        System.out.println("(Records are kept in memory only for now; file storage comes next.)");
        App.createShell(System.in, System.out, System.err).run();
        return 0;
    }

    static String usage() {
        return """
                Usage: java -jar stock-control.jar [options]
                  --data-dir <path>   where data files are stored
                                      (default: env STOCK_DATA_DIR, else ./data)
                  --help              show this help
                  --version           show the version""";
    }
}