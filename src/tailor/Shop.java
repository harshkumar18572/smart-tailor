package tailor;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class Shop {
    int capacity = 3;
    boolean sundayOff = true;
    int nextId = 1;
    int sewn = 0;
    LocalDate progressDate;
    final List<Order> orders = new ArrayList<>();

    Shop(LocalDate today) {
        progressDate = today;
    }

    Planner plan(LocalDate today) {
        int used = progressDate.equals(today) ? sewn : 0;
        return new Planner(today, capacity, sundayOff, used, orders);
    }

    void book(String label, int suits, LocalDate due, LocalDate today) {
        if (!plan(today).canBook(suits, due)) {
            throw new IllegalArgumentException("This order no longer fits. Check the suggested date.");
        }
        orders.add(new Order(nextId, label, suits, 0, due));
        nextId++;
    }

    void finishOne(Order order, LocalDate today) {
        int index = orders.indexOf(order);
        if (index < 0 || order.remaining() == 0) throw new IllegalArgumentException("No suit left.");
        if (!today.equals(progressDate)) {
            progressDate = today;
            sewn = 0;
        }
        sewn++;
        orders.set(index, new Order(order.id(), order.customer(), order.suits(),
                order.finished() + 1, order.due()));
    }

    static Shop demo(LocalDate today) {
        Shop shop = new Shop(today);
        // Fictional tickets. The first date is the next open day, including today.
        LocalDate day = today;
        String[] names = {"A. Khan", "S. Ahmed", "N. Ali", "R. Malik", "Z. Noor"};
        int[] sizes = {3, 2, 3, 1, 2};
        for (int i = 0; i < names.length; i++) {
            if (!shop.plan(today).open(day)) day = day.plusDays(1);
            shop.orders.add(new Order(shop.nextId++, names[i], sizes[i], 0, day));
            day = day.plusDays(1);
        }
        return shop;
    }

    // Write to a temporary file first, so an interrupted write does not truncate the book.
    void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        List<String> rows = new ArrayList<>();
        rows.add("ST1\t" + capacity + "\t" + sundayOff + "\t" + nextId + "\t" + progressDate + "\t" + sewn);
        for (Order o : orders) {
            rows.add(o.id() + "\t" + o.customer() + "\t" + o.suits() + "\t" + o.finished() + "\t" + o.due());
        }
        Path temp = Files.createTempFile(file.getParent(), "book-", ".tmp");
        try {
            Files.write(temp, rows);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    static Shop load(Path file, LocalDate today) throws IOException {
        if (Files.notExists(file)) return new Shop(today);
        List<String> rows = Files.readAllLines(file);
        try {
            String[] h = rows.get(0).split("\t", -1);
            if (h.length != 6 || !h[0].equals("ST1") || !List.of("true", "false").contains(h[2]))
                throw new IllegalArgumentException();
            Shop shop = new Shop(LocalDate.parse(h[4]));
            shop.capacity = Integer.parseInt(h[1]);
            shop.sundayOff = Boolean.parseBoolean(h[2]);
            shop.nextId = Integer.parseInt(h[3]);
            shop.sewn = Integer.parseInt(h[5]);
            if (shop.nextId < 1 || shop.sewn < 0) throw new IllegalArgumentException();
            Set<Integer> ids = new HashSet<>();
            for (int i = 1; i < rows.size(); i++) {
                String[] f = rows.get(i).split("\t", -1);
                int id = Integer.parseInt(f[0]);
                if (f.length != 5 || !ids.add(id) || id >= shop.nextId) throw new IllegalArgumentException();
                shop.orders.add(new Order(id, f[1], Integer.parseInt(f[2]),
                        Integer.parseInt(f[3]), LocalDate.parse(f[4])));
            }
            shop.plan(today);
            return shop;
        } catch (RuntimeException e) {
            throw new IOException("Invalid order book. The original file has been preserved.", e);
        }
    }
}
