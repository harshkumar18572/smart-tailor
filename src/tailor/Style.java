package tailor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Style {
    static final Color INK = new Color(0x142F31), TEAL = new Color(0x086B61),
            MUTED = new Color(0x536968), PAPER = new Color(0xF5F4EF),
            LIGHT = new Color(0xE7F4EF), LINE = new Color(0xDCE5E1),
            GOLD = new Color(0xF3C373), AMBER = new Color(0x8C470F),
            CREAM = new Color(0xFFF2DD), WHITE = Color.WHITE;
    static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
    static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH);

    static Font font(int size, boolean bold) {
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static void pad(JComponent c, int top, int left, int bottom, int right) {
        c.setBorder(new EmptyBorder(top, left, bottom, right));
    }

    static class Card extends JPanel {
        Card(Color color, LayoutManager layout, int inset) {
            super(layout);
            setOpaque(false);
            setBackground(color);
            pad(this, inset, inset, inset, inset);
        }

        protected void paintComponent(Graphics g) {
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(getBackground());
            p.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            if (getBackground().equals(WHITE)) {
                p.setColor(LINE);
                p.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
            }
            p.dispose();
            super.paintComponent(g);
        }
    }

    static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = isEnabled() ? getBackground() : LINE;
                if (isEnabled() && getModel().isRollover()) base = base.darker();
                p.setColor(base);
                p.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (hasFocus()) {
                    p.setColor(GOLD);
                    p.drawRoundRect(2, 2, getWidth()-5, getHeight()-5, 10, 10);
                }
                p.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(fg);
        b.setBackground(bg);
        b.setFont(font(13, true));
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pad(b, 9, 14, 9, 14);
        return b;
    }

    static class Spool extends JComponent {
        Spool() { setPreferredSize(new Dimension(44, 44)); }
        protected void paintComponent(Graphics g) {
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            p.translate(0, (getHeight()-44)/2);
            p.setColor(GOLD);
            p.fillRoundRect(0,0,44,44,13,13);
            p.setColor(INK);
            p.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            p.drawRoundRect(12,9,18,4,3,3);
            p.drawRoundRect(12,30,18,4,3,3);
            p.drawRect(15,13,12,17);
            for(int y=17; y<=29; y+=4) p.drawLine(15,y,27,y-3);
            p.drawArc(27,21,9,8,180,180);
            p.dispose();
        }
    }

    static class Week extends JPanel {
        Planner plan;
        Week() { setOpaque(false); }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (plan == null) return;
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int pending = 0;
            for (Order o : plan.orders) pending += o.remaining();
            int w = getWidth()/7;
            for (int i=0; i<7; i++) {
                LocalDate day = plan.today.plusDays(i);
                int center = i*w + w/2;
                int used = i==0 ? Math.min(plan.sewnToday, plan.capacity) : 0;
                int planned = plan.open(day) ? Math.min(plan.capacity-used, pending) : 0;
                pending -= planned;
                int load = plan.open(day) ? used+planned : 0;
                int bar = w-17;
                int bottom = getHeight()-31;
                int maxHeight = Math.max(10, bottom-24);
                p.setColor(plan.open(day) ? LIGHT : PAPER);
                p.fillRoundRect(center-bar/2,24,bar,maxHeight,9,9);
                if(load>0) {
                    int h = Math.max(3, maxHeight * load / plan.capacity);
                    p.setColor(load==plan.capacity ? TEAL : new Color(0x59AA96));
                    p.fillRoundRect(center-bar/2,bottom-h,bar,h,8,8);
                }
                String value = plan.open(day) ? load+" / "+plan.capacity : "Closed";
                centered(p, value, center, 16, MUTED, 12);
                String date = i==0 ? "Today" : day.format(DateTimeFormatter.ofPattern("EEE d",Locale.ENGLISH));
                centered(p,date,center,getHeight()-7,i==0 ? TEAL : INK,13);
            }
            p.dispose();
        }

        void centered(Graphics2D p, String text, int x, int y, Color color, int size) {
            p.setColor(color);
            p.setFont(font(size,true));
            p.drawString(text,x-p.getFontMetrics().stringWidth(text)/2,y);
        }
    }
}
