import java.util.List;
import java.util.Random;

public class InventoryEngine {
    public static class Product {
        public final String id;
        public final String name;
        public final String category;
        public final double price;
        public int stock;

        public Product(String id, String name, String category, double price, int stock) {
            this.id = id; this.name = name; this.category = category;
            this.price = price; this.stock = stock;
        }
    }

    public final InventoryHashTable<Product> productTable = new InventoryHashTable<>(2048);
    public final CategorySearchTree catalogTree = new CategorySearchTree();
    public final FifoLifoStructures.OrderQueue orderQueue = new FifoLifoStructures.OrderQueue();
    public final FifoLifoStructures.ActionStack undoStack = new FifoLifoStructures.ActionStack();
    public final StockPriorityQueue lowStockHeap = new StockPriorityQueue();

    private int orderCounter = 1001;
    private double totalRevenue = 0.0;

    public InventoryEngine() {
        // Initial Pharmacy & School Supply Products
        addProduct("MED-101", "Paracetamol 500mg (Box)", "Pharmacy", 120.00, 8);
        addProduct("MED-102", "Vitamin C + Zinc (Bottle)", "Pharmacy", 250.00, 35);
        addProduct("MED-103", "Alcohol 70% 500ml", "Pharmacy", 85.00, 5);
        addProduct("SCH-201", "A4 Bond Paper (Ream)", "School Supply", 210.00, 40);
        addProduct("SCH-202", "Scientific Calculator", "School Supply", 650.00, 12);
        addProduct("SCH-203", "Ballpen Black (Box of 12)", "School Supply", 95.00, 50);
    }

    // ADMIN: Add or update product in Hash Table, BST, and Priority Queue
    public String addProduct(String id, String name, String category, double price, int stock) {
        if (productTable.get(id) != null) {
            return "Duplicate ID blocked! Product " + id + " already exists in Hash Table.";
        }
        Product p = new Product(id, name, category, price, stock);
        productTable.put(id, p);
        catalogTree.insert(p);
        lowStockHeap.rebuild(productTable.values());
        return "Added " + name + " (" + id + ") to Catalog Tree & Hash Table.";
    }

    // BUYER: Enqueue order into FIFO Queue
    public String placeBuyerOrder(String buyerName, String itemId, int qty) {
        Product p = productTable.get(itemId);
        if (p == null) return "Product not found.";
        if (qty <= 0) return "Quantity must be at least 1.";
        if (p.stock < qty) return "Insufficient stock! Only " + p.stock + " left.";

        String oid = "ORD-" + (orderCounter++);
        double total = p.price * qty;
        orderQueue.enqueue(new FifoLifoStructures.Order(oid, buyerName, p.id, p.name, qty, total));
        return "Order " + oid + " added to FIFO Queue! Waiting for Seller approval.";
    }

    // SELLER: Dequeue next FIFO order, deduct stock, and push to LIFO Undo Stack
    public String processNextOrder() {
        FifoLifoStructures.Order o = orderQueue.dequeue();
        if (o == null) return "FIFO Order Queue is empty!";

        Product p = productTable.get(o.itemId);
        if (p == null || p.stock < o.qty) {
            return "Order " + o.orderId + " skipped (insufficient stock).";
        }
        p.stock -= o.qty;
        totalRevenue += o.total;
        undoStack.push(new FifoLifoStructures.StockAction(
                "Sold " + o.qty + "x " + p.name + " to " + o.buyerName, p.id, -o.qty));
        lowStockHeap.rebuild(productTable.values());
        return String.format("Processed %s (FIFO): Sold %dx %s (₱%.2f)", o.orderId, o.qty, p.name, o.total);
    }

    // SELLER / ADMIN: Restock item and push to LIFO Stack
    public String restockItem(String itemId, int addQty) {
        Product p = productTable.get(itemId);
        if (p == null || addQty <= 0) return "Invalid item or quantity.";
        p.stock += addQty;
        undoStack.push(new FifoLifoStructures.StockAction(
                "Restocked +" + addQty + "x " + p.name, p.id, addQty));
        lowStockHeap.rebuild(productTable.values());
        return "Restocked " + p.name + " -> New Stock: " + p.stock;
    }

    // SELLER / ADMIN: LIFO Stack Undo (Pop last stock change)
    public String undoLastAction() {
        FifoLifoStructures.StockAction last = undoStack.pop();
        if (last == null) return "LIFO Undo Stack is empty!";
        Product p = productTable.get(last.itemId);
        if (p != null) {
            p.stock -= last.qtyDelta; // reverse the delta
            if (last.qtyDelta < 0) {
                totalRevenue -= Math.abs(last.qtyDelta) * p.price;
            }
        }
        lowStockHeap.rebuild(productTable.values());
        return "UNDO SUCCESS (LIFO Pop): Reverted '" + last.description + "'";
    }

    // ADMIN: Load 1,000 items for performance benchmark
    public String seed1000Products() {
        long t0 = System.nanoTime();
        String[] cats = {"Pharmacy", "School Supply", "Warehouse"};
        String[] items = {"Bandage Roll", "Amoxicillin Cap", "Notebook Spiral", "Marker Pen", "Surgical Mask", "Folder Long"};
        Random rng = new Random(42);
        for (int i = 1; i <= 1000; i++) {
            String id = String.format("SKU-%04d", i);
            if (productTable.get(id) != null) continue;
            String name = items[rng.nextInt(items.length)] + " #" + i;
            String cat = cats[rng.nextInt(cats.length)];
            double price = 20 + rng.nextInt(300);
            int stock = 3 + rng.nextInt(60);
            Product p = new Product(id, name, cat, price, stock);
            productTable.put(id, p);
            catalogTree.insert(p);
        }
        lowStockHeap.rebuild(productTable.values());
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        return String.format("Loaded 1,000 SKUs into Hash Table, BST & Min-Heap in %.2f ms!", ms);
    }

    public double getTotalRevenue() { return totalRevenue; }
}