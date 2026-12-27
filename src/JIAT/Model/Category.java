package JIAT.Model;

public record Category(int id, String name, int products) {

    @Override
    public String toString() {
        return name;
    }
}
