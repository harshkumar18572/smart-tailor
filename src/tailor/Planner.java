package tailor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One shop, one shared daily limit, one slot per suit. */
public class Planner {
    final LocalDate today;
    final int capacity;
    final boolean sundayOff;
    final int sewnToday;
    final List<Order> orders;

    public Planner(LocalDate today, int capacity, boolean sundayOff, int sewnToday, List<Order> orders) {
        if (capacity < 1 || capacity > 99 || sewnToday < 0) {
            throw new IllegalArgumentException("Daily capacity must be between 1 and 99.");
        }
        this.today = today;
        this.capacity = capacity;
        this.sundayOff = sundayOff;
        this.sewnToday = sewnToday;
        this.orders = new ArrayList<>(orders);
        this.orders.sort(Comparator.comparing(Order::due).thenComparingInt(Order::id));
    }

    boolean open(LocalDate day) {
        return !sundayOff || day.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    // Count both today and the delivery date. Completed work still used time today.
    long slotsThrough(LocalDate day) {
        if (day.isBefore(today)) return 0;
        long days = ChronoUnit.DAYS.between(today, day) + 1;
        long workDays = days;
        if (sundayOff) {
            workDays -= days / 7;
            for (int i = 0; i < days % 7; i++) {
                if (!open(today.plusDays(i))) workDays--;
            }
        }
        int used = open(today) ? Math.min(sewnToday, capacity) : 0;
        return workDays * capacity - used;
    }

    // Test every promise in deadline order, not just the last date in the book.
    Order firstConflict() {
        long promised = 0;
        for (Order order : orders) {
            if (order.remaining() == 0) continue;
            promised += order.remaining();
            if (promised > slotsThrough(order.due())) return order;
        }
        return null;
    }

    // Insert the new work before every deadline on or after the requested date.
    long freeFor(LocalDate requested) {
        long free = slotsThrough(requested);
        long promised = 0;
        for (Order order : orders) {
            promised += order.remaining();
            LocalDate check = order.due().isAfter(requested) ? order.due() : requested;
            free = Math.min(free, slotsThrough(check) - promised);
        }
        return Math.max(0, free);
    }

    // If a deadline cannot absorb the new order, finish those older promises first.
    LocalDate earliest(int quantity) {
        if (quantity < 1 || quantity > 999) throw new IllegalArgumentException("Use 1 to 999 suits.");
        if (firstConflict() != null) return null;
        long promised = 0;
        long needed = quantity;
        for (Order order : orders) {
            promised += order.remaining();
            if (promised + quantity > slotsThrough(order.due())) {
                needed = promised + quantity;
            }
        }
        LocalDate day = today;
        while (!open(day) || slotsThrough(day) < needed) day = day.plusDays(1);
        return day;
    }

    boolean canBook(int quantity, LocalDate requested) {
        return quantity >= 1 && quantity <= 999 && !requested.isBefore(today)
                && open(requested) && firstConflict() == null && quantity <= freeFor(requested);
    }
}
