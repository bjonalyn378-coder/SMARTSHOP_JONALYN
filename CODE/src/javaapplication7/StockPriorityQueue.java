import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Binary Min-Heap: Lowest stock items always bubble up to the top (O(log n))
public class StockPriorityQueue {
    private final List<InventoryEngine.Product> heap = new ArrayList<>();

    public void rebuild(List<InventoryEngine.Product> allProducts) {
        heap.clear();
        for (InventoryEngine.Product p : allProducts) {
            if (p.stock <= 15) { // Only critical/low-stock items enter the alert heap
                insert(p);
            }
        }
    }

    public void insert(InventoryEngine.Product p) {
        heap.add(p);
        int i = heap.size() - 1;
        while (i > 0 && heap.get(i).stock < heap.get((i - 1) / 2).stock) {
            Collections.swap(heap, i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }

    public InventoryEngine.Product extractMin() {
        if (heap.isEmpty()) return null;
        if (heap.size() == 1) return heap.remove(0);
        InventoryEngine.Product min = heap.get(0);
        heap.set(0, heap.remove(heap.size() - 1));
        int i = 0;
        while (true) {
            int smallest = i, l = 2 * i + 1, r = 2 * i + 2;
            if (l < heap.size() && heap.get(l).stock < heap.get(smallest).stock) smallest = l;
            if (r < heap.size() && heap.get(r).stock < heap.get(smallest).stock) smallest = r;
            if (smallest != i) { Collections.swap(heap, i, smallest); i = smallest; }
            else break;
        }
        return min;
    }

    public List<InventoryEngine.Product> getSortedAlerts() {
        StockPriorityQueue temp = new StockPriorityQueue();
        for (InventoryEngine.Product p : heap) temp.insert(p);
        List<InventoryEngine.Product> ordered = new ArrayList<>();
        while (!temp.heap.isEmpty()) ordered.add(temp.extractMin());
        return ordered;
    }

    public int size() { return heap.size(); }
}