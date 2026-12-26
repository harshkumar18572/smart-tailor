package tailor;

import java.time.LocalDate;

public record Order(int id, String customer, int suits, int finished, LocalDate due) {
    public Order {
        customer = customer.strip();
        if (id < 1 || customer.isEmpty() || customer.length() > 45 ||
                customer.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Use a name or ticket label of 1 to 45 characters.");
        }
        if (suits < 1 || suits > 999 || finished < 0 || finished > suits || due == null) {
            throw new IllegalArgumentException("Invalid order quantity or date.");
        }
    }

    public int remaining() {
        return suits - finished;
    }
}
