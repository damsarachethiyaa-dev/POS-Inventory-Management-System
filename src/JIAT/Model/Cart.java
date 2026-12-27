package JIAT.Model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The sale being rung up. It never holds more of a product than the shop has. */
public class Cart {

    public record Line(Product product, int quantity) {

        public long total() {
            return (long) product.price() * quantity;
        }
    }

    private final Map<Integer, Line> lines = new LinkedHashMap<>();

    /** Adds one more of a product. Returns false when there is no more stock. */
    public boolean add(Product product) {
        return setQuantity(product, quantityOf(product.id()) + 1);
    }

    /** Zero or less removes the line. Returns false, changing nothing, when stock is too low. */
    public boolean setQuantity(Product product, int quantity) {
        if (quantity <= 0) {
            lines.remove(product.id());
            return true;
        }
        if (quantity > product.quantity()) {
            return false;
        }
        lines.put(product.id(), new Line(product, quantity));
        return true;
    }

    public int quantityOf(int productId) {
        Line line = lines.get(productId);
        return line == null ? 0 : line.quantity();
    }

    public void remove(int productId) {
        lines.remove(productId);
    }

    public void clear() {
        lines.clear();
    }

    /**
     * Applies the latest prices and stock. Returns the names of products whose
     * line had to change because they were deleted or stock ran down.
     */
    public List<String> refresh(List<Product> latest) {
        Map<Integer, Product> byId = new LinkedHashMap<>();
        latest.forEach(p -> byId.put(p.id(), p));
        List<String> changed = new ArrayList<>();
        for (Line line : lines()) {
            int id = line.product().id();
            Product now = byId.get(id);
            int quantity = now == null ? 0 : Math.min(line.quantity(), now.quantity());
            if (quantity != line.quantity()) {
                changed.add(line.product().name());
            }
            if (quantity == 0) {
                lines.remove(id);
            } else {
                lines.put(id, new Line(now, quantity));
            }
        }
        return changed;
    }

    public List<Line> lines() {
        return new ArrayList<>(lines.values());
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public int itemCount() {
        return lines.values().stream().mapToInt(Line::quantity).sum();
    }

    public long total() {
        return lines.values().stream().mapToLong(Line::total).sum();
    }
}
