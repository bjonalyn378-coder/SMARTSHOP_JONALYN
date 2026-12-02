import java.util.ArrayList;
import java.util.List;

// Binary Search Tree (BST) ordered by Product Name for O(log n) lookup & in-order traversal
public class CategorySearchTree {
    private static class Node {
        InventoryEngine.Product product;
        Node left, right;
        Node(InventoryEngine.Product p) { product = p; }
    }

    private Node root;

    public void insert(InventoryEngine.Product p) {
        root = insertRec(root, p);
    }

    private Node insertRec(Node cur, InventoryEngine.Product p) {
        if (cur == null) return new Node(p);
        int cmp = p.name.compareToIgnoreCase(cur.product.name);
        if (cmp < 0) cur.left = insertRec(cur.left, p);
        else if (cmp > 0) cur.right = insertRec(cur.right, p);
        else cur.product = p;
        return cur;
    }

    // In-Order Traversal (Left -> Root -> Right) gives alphabetically sorted products
    public List<InventoryEngine.Product> searchInOrder(String keyword) {
        List<InventoryEngine.Product> results = new ArrayList<>();
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        inOrderRec(root, q, results);
        return results;
    }

    private void inOrderRec(Node cur, String q, List<InventoryEngine.Product> out) {
        if (cur == null) return;
        inOrderRec(cur.left, q, out);
        if (q.isEmpty() || cur.product.name.toLowerCase().contains(q)
                || cur.product.category.toLowerCase().contains(q)
                || cur.product.id.toLowerCase().contains(q)) {
            out.add(cur.product);
        }
        inOrderRec(cur.right, q, out);
    }
}