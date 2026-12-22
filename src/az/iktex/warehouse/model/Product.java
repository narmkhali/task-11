package az.iktex.warehouse.model;

public class Product {

    private final String id;
    private final String name;
    private final double price;
    private int stock;

    public Product(String id, String name, int stock, double price) {
        this.id = id;
        this.name = name;
        this.stock = stock;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getStock() {
        return stock;
    }

    public double getPrice() {
        return price;
    }

    public void decreaseStock(int quantity) {
        stock -= quantity;
    }

    @Override
    public String toString() {
        return name + " (stok: " + stock + ")";
    }
}
