import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FifoLifoStructures {

    // === 1. FIFO QUEUE (First-In, First-Out Customer Order Line) ===
    public static class Order {
        public final String orderId;
        public final String buyerName;
        public final String itemId;
        public final String itemName;
        public final int qty;
        public final double total;

        public Order(String orderId, String buyerName, String itemId, String itemName, int qty, double total) {
            this.orderId = orderId; this.buyerName = buyerName;
            this.itemId = itemId; this.itemName = itemName;
            this.qty = qty; this.total = total;
        }
    }

    public static class OrderQueue {
        private static class Node {
            Order data;
            Node next;
            Node(Order d) { data = d; }
        }
        private Node head, tail;
        private int count = 0;

        public void enqueue(Order o) {
            Node n = new Node(o);
            if (tail != null) tail.next = n;
            tail = n;
            if (head == null) head = n;
            count++;
        }

        public Order dequeue() {
            if (head == null) return null;
            Order o = head.data;
            head = head.next;
            if (head == null) tail = null;
            count--;
            return o;
        }

        public List<Order> getAllPending() {
            List<Order> list = new ArrayList<>();
            Node cur = head;
            while (cur != null) { list.add(cur.data); cur = cur.next; }
            return list;
        }

        public int size() { return count; }
    }

    // === 2. LIFO STACK (Last-In, First-Out Undo Sale / Stock Rollback) ===
    public static class StockAction {
        public final String description;
        public final String itemId;
        public final int qtyDelta; // negative if sold, positive if restocked

        public StockAction(String description, String itemId, int qtyDelta) {
            this.description = description; this.itemId = itemId; this.qtyDelta = qtyDelta;
        }
    }

    public static class ActionStack {
        private final List<StockAction> stack = new ArrayList<>();

        public void push(StockAction action) { stack.add(action); }
        public StockAction pop() { return stack.isEmpty() ? null : stack.remove(stack.size() - 1); }
        public int size() { return stack.size(); }

        public List<StockAction> newestFirst() {
            List<StockAction> copy = new ArrayList<>(stack);
            Collections.reverse(copy);
            return copy;
        }
    }
}