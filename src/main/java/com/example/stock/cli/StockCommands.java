package com.example.stock.cli;
import java.io.IOException;
import java.nio.file.Path;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.stock.model.Product;
import com.example.stock.model.StockMovement;
import com.example.stock.model.Supplier;
import com.example.stock.service.BusinessRuleException;
import com.example.stock.service.ProductService;
import com.example.stock.service.ReportService;
import com.example.stock.service.StockService;
import com.example.stock.service.SupplierService;
import com.example.stock.storage.Codecs;
import com.example.stock.storage.Csv;
import com.example.stock.storage.SafeFileWriter;

public class StockCommands {

    private final SupplierService suppliers;
    private final ProductService products;
    private final StockService stock;
    private final ReportService reports;

    public StockCommands(SupplierService suppliers, ProductService products,
                         StockService stock, ReportService reports) {
        this.suppliers = suppliers;
        this.products = products;
        this.stock = stock;
        this.reports = reports;
    }

    // ---------- suppliers ----------

    @Command(name = "supplier add", usage = "--name <text> --email <email> --city <text>",
            description = "Add a supplier")
    String supplierAdd(Args a) {
        Supplier s = suppliers.add(a.required("name"), a.required("email"), a.required("city"));
        return "Supplier " + s.id() + " added.";
    }

    @Command(name = "supplier list", description = "List all suppliers")
    String supplierList(Args a) {
        return lines(suppliers.list().stream().map(StockCommands::supplierLine).toList(),
                "No suppliers.");
    }

    @Command(name = "supplier find", usage = "--id <n>", description = "Show one supplier")
    String supplierFind(Args a) {
        int id = a.requiredInt("id");
        return suppliers.find(id).map(StockCommands::supplierLine)
                .orElseThrow(() -> new BusinessRuleException("Supplier " + id + " not found"));
    }

    @Command(name = "supplier update",
            usage = "--id <n> --name <text> --email <email> --city <text>",
            description = "Change a supplier")
    String supplierUpdate(Args a) {
        Supplier s = suppliers.update(a.requiredInt("id"), a.required("name"),
                a.required("email"), a.required("city"));
        return "Supplier " + s.id() + " updated.";
    }

    @Command(name = "supplier delete", usage = "--id <n>",
            description = "Delete a supplier (only if it has no products)")
    String supplierDelete(Args a) {
        int id = a.requiredInt("id");
        suppliers.delete(id);
        return "Supplier " + id + " deleted.";
    }

    // ---------- products ----------

    @Command(name = "product add",
            usage = "--sku <text> --name <text> --category <text> --supplier <id> --price <n> [--reorder <n>]",
            description = "Add a product (it starts with 0 in stock)")
    String productAdd(Args a) {
        Integer reorder = a.optionalInt("reorder");
        Product p = products.add(a.required("sku"), a.required("name"), a.required("category"),
                a.requiredInt("supplier"), a.requiredDouble("price"),
                reorder == null ? 0 : reorder);
        return "Product " + p.id() + " added. Use 'stock in' to put items in stock.";
    }

    @Command(name = "product list", description = "List all products")
    String productList(Args a) {
        return lines(products.list().stream().map(StockCommands::productLine).toList(),
                "No products.");
    }

    @Command(name = "product find", usage = "--id <n>", description = "Show one product")
    String productFind(Args a) {
        int id = a.requiredInt("id");
        return products.find(id).map(StockCommands::productLine)
                .orElseThrow(() -> new BusinessRuleException("Product " + id + " not found"));
    }

    @Command(name = "product update",
            usage = "--id <n> --name <text> --category <text> --supplier <id> --price <n> --reorder <n>",
            description = "Change a product (SKU and quantity stay the same)")
    String productUpdate(Args a) {
        Product p = products.update(a.requiredInt("id"), a.required("name"), a.required("category"),
                a.requiredInt("supplier"), a.requiredDouble("price"), a.requiredInt("reorder"));
        return "Product " + p.id() + " updated.";
    }

    @Command(name = "product delete", usage = "--id <n>",
            description = "Delete a product (only if it has no stock movements)")
    String productDelete(Args a) {
        int id = a.requiredInt("id");
        products.delete(id);
        return "Product " + id + " deleted.";
    }

    @Command(name = "product search",
            usage = "[--name <text>] [--category <text>] [--supplier <id>] [--low-stock]",
            description = "Find products; all given filters must match")
    String productSearch(Args a) {
        List<Product> found = products.search(a.optional("name"), a.optional("category"),
                a.optionalInt("supplier"), a.flag("low-stock"));
        return lines(found.stream().map(StockCommands::productLine).toList(),
                "No products match.");
    }

    // ---------- stock movements ----------

    @Command(name = "stock in", usage = "--product <id> --qty <n> [--note <text>]",
            description = "Receive stock")
    String stockIn(Args a) {
        return describe("in", stock.stockIn(a.requiredInt("product"), a.requiredInt("qty"), noteOf(a)));
    }

    @Command(name = "stock out", usage = "--product <id> --qty <n> [--note <text>]",
            description = "Remove stock (never below zero)")
    String stockOut(Args a) {
        return describe("out", stock.stockOut(a.requiredInt("product"), a.requiredInt("qty"), noteOf(a)));
    }

    @Command(name = "stock history", usage = "[--product <id>]",
            description = "List stock movements, oldest first")
    String stockHistory(Args a) {
        return lines(stock.history(a.optionalInt("product")).stream()
                .map(StockCommands::movementLine).toList(), "No stock movements.");
    }

    // ---------- reports ----------

    @Command(name = "report low-stock", description = "Products at or below their reorder level")
    String reportLowStock(Args a) {
        return lines(reports.lowStock(products.list()).stream()
                .map(StockCommands::productLine).toList(), "No low-stock products.");
    }

    @Command(name = "report value-by-supplier", description = "Stock value per supplier")
    String reportValueBySupplier(Args a) {
        List<String> rows = reports.stockValueBySupplier(products.list(), suppliers.list())
                .entrySet().stream()
                .map(e -> String.format(Locale.ROOT, "%-25s %10.2f", e.getKey(), e.getValue()))
                .toList();
        return lines(rows, "No products.");
    }

    @Command(name = "report most-moved", usage = "[--top <n>]",
            description = "Products with the most items taken out (default top 5)")
    String reportMostMoved(Args a) {
        Integer top = a.optionalInt("top");
        List<String> rows = reports.mostMoved(stock.history(null), top == null ? 5 : top).stream()
                .map(m -> String.format(Locale.ROOT, "%3d  %-20s %6d out", m.productId(),
                        products.find(m.productId()).map(Product::name).orElse("(deleted)"),
                        m.totalOut()))
                .toList();
        return lines(rows, "No stock-out movements yet.");
    
        }
    @Command(name = "report export-low-stock", usage = "--file <path>",
            description = "Write the low-stock report to a CSV file")
    String reportExportLowStock(Args a) {
        Path file = Path.of(a.required("file"));
        List<Product> low = reports.lowStock(products.list());
        List<String> lines = new ArrayList<>();
        lines.add(Csv.format(Codecs.PRODUCT.header()));
        low.forEach(p -> lines.add(Csv.format(Codecs.PRODUCT.encode(p))));
        try {
            SafeFileWriter.writeLines(file, lines);
        } catch (IOException e) {
            throw new BusinessRuleException("Cannot write " + file + ": " + e.getMessage());
        }
        return low.size() + " product(s) exported to " + file.toAbsolutePath().normalize();
    }

    // ---------- helpers ----------

    private static String noteOf(Args a) {
        String note = a.optional("note");
        return note == null ? "" : note;
    }

    private static String describe(String verb, StockService.Result r) {
        Product p = r.product();
        String text = "Stock " + verb + " recorded (movement " + r.movement().id() + "). "
                + p.name() + " now has " + p.quantity() + " in stock.";
        if (r.lowStock()) {
            text += "\nWARNING: low stock! " + p.name()
                    + " is at or below its reorder level (" + p.reorderLevel() + ").";
        }
        return text;
    }

    private static String lines(List<String> rows, String whenEmpty) {
        return rows.isEmpty() ? whenEmpty : String.join("\n", rows);
    }

    private static String supplierLine(Supplier s) {
        return String.format(Locale.ROOT, "%3d  %-20s %-25s %s", s.id(), s.name(), s.email(), s.city());
    }

    private static String productLine(Product p) {
        return String.format(Locale.ROOT,
                "%3d  %-10s %-20s %-12s supplier=%d  price=%.2f  qty=%d  reorder=%d",
                p.id(), p.sku(), p.name(), p.category(), p.supplierId(),
                p.unitPrice(), p.quantity(), p.reorderLevel());
    }

    private static String movementLine(StockMovement m) {
        return String.format(Locale.ROOT, "%3d  %s  %-3s product=%d  qty=%d  %s",
                m.id(), m.timestamp().truncatedTo(ChronoUnit.MINUTES), m.type(),
                m.productId(), m.quantity(), m.note());
    }
}