package tailor;

import static tailor.Style.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

public class SmartTailor extends JPanel {
    final Path file;
    Shop real, shop;
    boolean demo;
    LocalDate today;
    final JLabel date = label("", 13, false, WHITE);
    final JButton switchMode = button("Try demo", GOLD, INK);
    final JButton settings = button("", new Color(0x285052), WHITE);
    final JTextField customer = field(), quantity = field(), due = field();
    final JLabel status = label("", 19, true, INK);
    final JLabel detail = label("", 13, false, INK);
    final JLabel hint = label("", 13, false, INK);
    final JButton suggest = button("", WHITE, AMBER);
    final JButton book = button("Book order", TEAL, WHITE);
    final Card verdict = new Card(LIGHT, new GridLayout(4,1,0,2),14);
    final Week week = new Week();
    final JLabel numbers = label("",13,true,TEAL);
    final JLabel title = label("",19,true,INK);
    final JLabel footer = label("",12,false,MUTED);
    final JButton finish = button("Finish 1 suit",TEAL,WHITE);
    final JButton change = button("Move date",LIGHT,TEAL);
    final JButton cancel = button("Cancel order",CREAM,AMBER);
    final List<Order> rows = new ArrayList<>();
    final JTable table = new JTable();
    final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Ticket","Customer","Due date","Sewn","Status"},0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    LocalDate offer;
    boolean updating;

    public SmartTailor(Shop real, Path file, LocalDate today, boolean demo) {
        this.real = real;
        this.file = file;
        this.today = today;
        setLayout(new BorderLayout());
        setBackground(PAPER);
        add(header(),BorderLayout.NORTH);
        JPanel body = panel(new BorderLayout(18,0));
        pad(body,20,24,12,24);
        body.add(form(),BorderLayout.WEST);
        body.add(schedule(),BorderLayout.CENTER);
        add(body);
        pad(footer,0,27,12,12);
        add(footer,BorderLayout.SOUTH);
        connect();
        setDemo(demo);
    }

    JPanel header() {
        JPanel h = new JPanel(new BorderLayout(12,0));
        h.setBackground(INK);
        pad(h,14,24,14,24);
        h.add(new Spool(),BorderLayout.WEST);
        JLabel brand = label("Smart Tailor",26,true,WHITE);
        brand.setFont(new Font("Georgia", Font.BOLD, 25));
        h.add(brand);
        JPanel controls = panel(new FlowLayout(FlowLayout.RIGHT,12,3));
        pad(date,0,0,0,8);
        controls.add(date);
        controls.add(settings);
        controls.add(switchMode);
        h.add(controls,BorderLayout.EAST);
        return h;
    }

    static JTextField field() {
        JTextField f = new JTextField();
        f.setFont(font(15,false));
        f.setForeground(INK);
        f.setBackground(new Color(0xF9FBFA));
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xC5D5D0)),
                new javax.swing.border.EmptyBorder(6,10,6,10)));
        return f;
    }

    JPanel input(String text, JComponent field) {
        JPanel line = panel(new BorderLayout(0,5));
        line.add(label(text,13,true,MUTED),BorderLayout.NORTH);
        line.add(field);
        return line;
    }

    JPanel form() {
        Card card = new Card(WHITE,new BorderLayout(0,8),17);
        card.setPreferredSize(new Dimension(329,0));
        JPanel top = panel(new GridLayout(2,1,0,3));
        top.add(label("New order",22,true,INK));
        top.add(label("Check a date before you promise it.",14,false,MUTED));
        card.add(top,BorderLayout.NORTH);
        JPanel fields = panel(new GridLayout(3,1,0,6));
        fields.add(input("Customer or ticket name",customer));
        fields.add(input("Number of suits",quantity));
        JPanel dates = panel(new BorderLayout(6,0));
        JButton minus = button("−",LIGHT,TEAL);
        JButton plus = button("+",LIGHT,TEAL);
        minus.setToolTipText("One day earlier");
        plus.setToolTipText("One day later");
        minus.addActionListener(e -> shift(-1));
        plus.addActionListener(e -> shift(1));
        dates.add(minus,BorderLayout.WEST);
        dates.add(due);
        due.setHorizontalAlignment(JTextField.CENTER);
        dates.add(plus,BorderLayout.EAST);
        fields.add(input("Delivery date   /   YYYY-MM-DD",dates));
        card.add(fields);
        JPanel lower = panel(new BorderLayout(0,9));
        verdict.setPreferredSize(new Dimension(240,132));
        pad(verdict,9,12,9,12);
        verdict.add(status);
        verdict.add(detail);
        verdict.add(hint);
        pad(suggest,1,4,1,4);
        verdict.add(suggest);
        lower.add(verdict);
        book.setPreferredSize(new Dimension(200,43));
        lower.add(book,BorderLayout.SOUTH);
        card.add(lower,BorderLayout.SOUTH);
        return card;
    }

    JPanel schedule() {
        JPanel right = panel(new BorderLayout(0,16));
        Card graph = new Card(WHITE,new BorderLayout(0,10),17);
        graph.setPreferredSize(new Dimension(100,191));
        JPanel bar = panel(new BorderLayout());
        bar.add(label("7-day workload",19,true,INK));
        bar.add(numbers,BorderLayout.EAST);
        graph.add(bar,BorderLayout.NORTH);
        graph.add(week);
        week.setToolTipText("Pending suits are planned in due-date order, starting today. Today's total includes completed work.");
        right.add(graph,BorderLayout.NORTH);

        Card list = new Card(WHITE,new BorderLayout(0,12),17);
        JPanel listTitle = panel(new BorderLayout());
        listTitle.add(title);
        listTitle.add(label("Earliest deadline first",12,false,MUTED),BorderLayout.EAST);
        list.add(listTitle,BorderLayout.NORTH);
        table.setModel(model);
        table.setRowHeight(36);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0,0));
        table.setFillsViewportHeight(true);
        table.setBackground(WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(10,30));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(renderer(true));
        table.setDefaultRenderer(Object.class, renderer(false));
        int[] widths = {65,154,107,64,107};
        for(int i=0; i<widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(null);
        list.add(scroll);
        JPanel actions = panel(new FlowLayout(FlowLayout.LEFT,7,0));
        actions.add(finish);
        actions.add(change);
        actions.add(cancel);
        list.add(actions,BorderLayout.SOUTH);
        right.add(list);
        return right;
    }

    DefaultTableCellRenderer renderer(boolean header) {
        return new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,
                                                          boolean focus,int row,int col) {
                super.getTableCellRendererComponent(t,value,selected,false,row,col);
                setFont(font(header ? 12 : 13, header || col==1 || col==4));
                setBackground(header ? PAPER : selected ? new Color(0xDEF2EA) : WHITE);
                setForeground(header ? MUTED : col==4 ? TEAL : INK);
                if(!header && col==4 && ("Late".equals(value) || "At risk".equals(value))) setForeground(AMBER);
                setBorder(new javax.swing.border.EmptyBorder(0,7,0,4));
                setToolTipText(String.valueOf(value));
                return this;
            }
        };
    }

    void setDemo(boolean enabled) {
        demo = enabled;
        shop = demo ? Shop.demo(today) : real;
        switchMode.setText(demo ? "Exit demo" : "Try demo");
        updating = true;
        customer.setText(demo ? "M. Raza" : "");
        quantity.setText(demo ? "2" : "1");
        due.setText((demo ? shop.orders.get(1).due() : today).toString());
        updating = false;
        refresh();
    }

    void connect() {
        DocumentListener listen = new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { preview(); }
            public void insertUpdate(DocumentEvent e) { preview(); }
            public void removeUpdate(DocumentEvent e) { preview(); }
        };
        for (JTextField field : new JTextField[]{customer,quantity,due}) field.getDocument().addDocumentListener(listen);
        switchMode.addActionListener(e -> setDemo(!demo));
        settings.addActionListener(e -> editSettings());
        suggest.addActionListener(e -> { if(offer!=null) due.setText(offer.toString()); });
        book.addActionListener(e -> addOrder());
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        finish.addActionListener(e -> finishSuit());
        cancel.addActionListener(e -> cancelOrder());
        change.addActionListener(e -> changeDate());
    }

    void shift(int delta) {
        try {
            LocalDate next = LocalDate.parse(due.getText().trim()).plusDays(delta);
            due.setText((next.isBefore(today) ? today : next).toString());
        } catch (DateTimeException ex) { due.setText(today.toString()); }
    }

    void verdict(boolean ok, String headline, String line1, String line2) {
        status.setText(headline);
        detail.setText(line1);
        hint.setText(line2);
        verdict.setBackground(ok ? LIGHT : CREAM);
        status.setForeground(ok ? TEAL : AMBER);
        verdict.repaint();
    }

    void preview() {
        if(updating) return;
        book.setEnabled(false);
        suggest.setVisible(false);
        offer = null;
        Planner plan = shop.plan(today);
        Order problem = plan.firstConflict();
        if(problem!=null) {
            verdict(false,"Review ticket #" + problem.id(),"A current deadline cannot be met.","Move its date or update progress.");
            return;
        }
        try {
            int count = Integer.parseInt(quantity.getText().strip());
            if(count<1 || count>999) throw new NumberFormatException();
            LocalDate date = LocalDate.parse(due.getText().strip());
            if(date.isBefore(today) || date.getYear()>9999) throw new DateTimeException("Date out of range");
            LocalDate first = plan.earliest(count);
            if(plan.canBook(count,date)) {
                String label = customer.getText().strip();
                boolean valid = !label.isEmpty() && label.length()<=45 && label.chars().noneMatch(Character::isISOControl);
                verdict(true,"Available on time","Earliest pickup: "+first.format(LONG),
                        valid ? "All current deadlines still fit." : "Enter a name (1 to 45 characters).");
                book.setEnabled(valid);
            } else {
                LocalDate alternative = date.isAfter(first) ? date.plusDays(1) : first;
                while(!plan.open(alternative)) alternative = alternative.plusDays(1);
                offer = alternative;
                verdict(false,plan.open(date) ? "Offer a later date" : "Shop closed on Sunday",
                        plan.open(date) ? "Suits you can promise: "+plan.freeFor(date)+" of "+count : "Choose an open day for pickup.",
                        "Next pickup: "+alternative.format(LONG));
                suggest.setText("Use "+alternative.format(SHORT)+" instead");
                suggest.setVisible(true);
            }
        } catch(NumberFormatException badCount) {
            verdict(false,"Check quantity","Enter 1 to 999 whole suits.","");
        } catch(DateTimeException badDate) {
            verdict(false,"Check delivery date","Use YYYY-MM-DD, starting today.",today.toString());
        }
    }

    void refresh() {
        Planner plan = shop.plan(today);
        date.setText(today.format(LONG));
        settings.setText("Capacity: "+shop.capacity+" / day  ·  "+(shop.sundayOff?"Sun off":"7 days"));
        int selected = table.getSelectedRow();
        int oldId = selected<0 ? -1 : rows.get(selected).id();
        table.clearSelection();
        model.setRowCount(0);
        rows.clear();
        int pending = 0, active = 0;
        int select = 0;
        for(Order o : plan.orders) {
            pending += o.remaining();
            if(o.remaining()>0) active++;
            if(oldId==o.id()) select = rows.size();
            rows.add(o);
            String state = "On track";
            if(o.remaining()==0) state = "Ready";
            else if(o.due().isBefore(today)) state = "Late";
            else if(pending>plan.slotsThrough(o.due())) state = "At risk";
            else if(o.due().equals(today)) state = "Due today";
            model.addRow(new Object[]{"#"+o.id(),o.customer(),o.due().format(
                    o.due().getYear()==today.getYear()?SHORT:java.time.format.DateTimeFormatter.ISO_DATE),
                    o.finished()+" / "+o.suits(),state});
        }
        if(!rows.isEmpty()) table.setRowSelectionInterval(select,select);
        numbers.setText(pending+" pending   /   "+plan.sewnToday+" sewn today");
        title.setText((demo ? "Demo orders" : "Order book")+"  ·  "+active+" active");
        week.plan = plan;
        week.repaint();
        footer.setText(demo ? "DEMO    /    Sample tickets only. Exit demo to return to your own orders."
                : "MY SHOP    /    Saved locally   ·   Select a ticket to update it. The workload includes today’s finished suits.");
        updateActions();
        preview();
    }

    void updateActions() {
        int i = table.getSelectedRow();
        boolean active = i>=0 && i<rows.size() && rows.get(i).remaining()>0;
        finish.setEnabled(active);
        change.setEnabled(active);
        cancel.setEnabled(active);
    }

    void commit() {
        if (!demo) {
            try { shop.save(file); }
            catch (IOException | SecurityException e) {
                JOptionPane.showMessageDialog(this,"Could not save changes. Keep this window open and check the folder.\n"+e.getMessage());
                refresh();
                footer.setText("NOT SAVED    /    Check folder access before closing the app.");
                return;
            }
        }
        refresh();
    }

    void addOrder() {
        if (!book.isEnabled()) return;
        shop.book(customer.getText(), Integer.parseInt(quantity.getText().strip()),
                LocalDate.parse(due.getText().strip()), today);
        customer.setText("");
        quantity.setText("1");
        commit();
        for(int i=0;i<rows.size();i++) if(rows.get(i).id()==shop.nextId-1) {
            table.setRowSelectionInterval(i,i);
            table.scrollRectToVisible(table.getCellRect(i,0,true));
        }
        customer.requestFocusInWindow();
    }

    void finishSuit() {
        Order o = rows.get(table.getSelectedRow());
        shop.finishOne(o,today);
        commit();
    }

    boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this,message,"Smart Tailor",JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    void cancelOrder() {
        Order o = rows.get(table.getSelectedRow());
        if(confirm("Remove ticket #"+o.id()+" and cancel its remaining work?")) {
            shop.orders.remove(o);
            commit();
        }
    }

    void changeDate() {
        Order o = rows.get(table.getSelectedRow());
        String value = JOptionPane.showInputDialog(this,"New delivery date for ticket #"+o.id()+" (YYYY-MM-DD)",o.due());
        if(value==null) return;
        try {
            LocalDate d = LocalDate.parse(value.strip());
            if (d.isBefore(today) || !shop.plan(today).open(d) || d.getYear()>9999)
                throw new DateTimeException("Closed");
            int idx = shop.orders.indexOf(o);
            List<Order> revised = new ArrayList<>(shop.orders);
            revised.set(idx, new Order(o.id(),o.customer(),o.suits(),o.finished(),d));
            Planner plan = new Planner(today,shop.capacity,shop.sundayOff,shop.plan(today).sewnToday,revised);
            if(plan.firstConflict()!=null && !confirm("Some work will still be at risk. Save this date anyway?")) return;
            shop.orders.set(idx,revised.get(idx));
            commit();
        } catch(DateTimeException e) {
            JOptionPane.showMessageDialog(this,"Choose an open day from today onwards, in YYYY-MM-DD format.");
        }
    }

    void editSettings() {
        JSpinner cap = new JSpinner(new SpinnerNumberModel(shop.capacity,1,99,1));
        JCheckBox off = new JCheckBox("Closed on Sundays",shop.sundayOff);
        Object[] fields = {"Whole suits per working day", cap, off};
        if(JOptionPane.showConfirmDialog(this,fields,"Shop capacity",JOptionPane.OK_CANCEL_OPTION)
                !=JOptionPane.OK_OPTION) return;
        try { cap.commitEdit(); }
        catch(java.text.ParseException ex) {
            JOptionPane.showMessageDialog(this,"Enter a number from 1 to 99."); return;
        }
        int value = (int) cap.getValue();
        Planner next = new Planner(today,value,off.isSelected(),shop.plan(today).sewnToday,shop.orders);
        for (Order o : shop.orders) {
            if(o.remaining()>0 && !next.open(o.due())) {
                JOptionPane.showMessageDialog(this,"Move the Sunday pickup on ticket #"+o.id()+" before closing Sundays.");
                return;
            }
        }
        if(next.firstConflict()!=null && !confirm("Some deadlines will be at risk. Apply these settings anyway?")) return;
        shop.capacity = value;
        shop.sundayOff = off.isSelected();
        commit();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path file = Path.of(System.getProperty("user.home"),".smart-tailor","orders.tsv");
            LocalDate day = LocalDate.now();
            try {
                Shop shop = Shop.load(file,day);
                boolean demo = args.length>0 && args[0].equals("--demo");
                SmartTailor app = new SmartTailor(shop,file,day,demo);
                JFrame frame = new JFrame("Smart Tailor  |  Order book");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(app);
                frame.setMinimumSize(new Dimension(980,640));
                Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                frame.setSize(Math.min(1160,area.width),Math.min(755,area.height));
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                new Timer(30000, event -> {
                    LocalDate now = LocalDate.now();
                    if(!now.equals(app.today)) {app.today = now; app.refresh();}
                }).start();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,"Could not read "+file+"\n"+e.getMessage(),"Smart Tailor",JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
