package tailor;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

public class SmartTailorTest {
    static int checks;
    static final LocalDate SAT = LocalDate.of(2026,12,26);
    static void check(boolean result,String what) {
        if (!result) throw new AssertionError(what);
        checks++;
    }

    static void reject(Runnable task) {
        try { task.run(); throw new AssertionError("Expected invalid input to be rejected"); }
        catch (IllegalArgumentException expected) { checks++; }
    }

    // Independent simulation: use each real working day to serve the earliest deadline.
    static boolean simulate(Planner plan,int count,LocalDate due) {
        if(!plan.open(due)) return false;
        List<Order> all = new ArrayList<>(plan.orders);
        all.add(new Order(999,"New",count,0,due));
        all.sort(Comparator.comparing(Order::due));
        LocalDate day = plan.today;
        int used = plan.sewnToday;
        for (Order o : all) {
            for(int s=0;s<o.remaining();s++) {
                while(used>=plan.capacity || !plan.open(day)) {
                    day=day.plusDays(1);
                    used=0;
                }
                if(day.isAfter(o.due())) return false;
                used++;
            }
        }
        return true;
    }

    static void verifyPlans() {
        Random r = new Random(73);
        for(int i=0;i<300;i++) {
            LocalDate day = SAT.plusDays(r.nextInt(7));
            int capacity = r.nextInt(6)+1;
            List<Order> tickets = new ArrayList<>();
            for(int n=1;n<=4;n++) {
                int size = 1 + r.nextInt(4);
                tickets.add(new Order(n,"Ticket "+n,size,r.nextInt(size+1),day.plusDays(r.nextInt(12))));
            }
            Planner p = new Planner(day,capacity,r.nextBoolean(),r.nextInt(capacity+1),tickets);
            int count=1+r.nextInt(4);
            LocalDate first=null;
            for(int n=0;n<35;n++) {
                LocalDate date=day.plusDays(n);
                boolean ok=simulate(p,count,date);
                if(ok && first==null) first=date;
                check(ok==p.canBook(count,date),"capacity trial "+i+" on "+date);
            }
            check(Objects.equals(first,p.earliest(count)),"earliest trial "+i);
        }
    }

    static void layout(Container panel) {
        panel.doLayout();
        for(Component child:panel.getComponents()) if(child instanceof Container nested) layout(nested);
    }

    static void capture(SmartTailor app, String path, int width, int height) {
        if(path==null) return;
        app.setSize(width,height);
        layout(app);
        BufferedImage image = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        app.printAll(g);
        g.dispose();
        try { ImageIO.write(image,"png",Path.of(path).toFile()); }
        catch(java.io.IOException e){ throw new RuntimeException(e); }
    }

    static void screen(Path file,String[] args) {
        SmartTailor app = new SmartTailor(new Shop(SAT),file,SAT,true);
        check(!app.book.isEnabled(),"demo must reject Monday");
        check(SAT.plusDays(4).equals(app.offer),"offer Wednesday");
        capture(app,args.length>0?args[0]:null,1130,700);
        capture(app,args.length>1?args[1]:null,964,601);
        app.suggest.doClick(0);
        check(app.book.isEnabled(),"suggestion enables booking");
        app.book.doClick(0);
        check(app.rows.size()==6,"demo booking");
        app.finish.doClick(0);
        check(app.shop.sewn==1,"finished a suit");
        app.switchMode.doClick(0);
        check(app.rows.isEmpty() && !Files.exists(file),"demo isolated");
        app.customer.setText("Test");
        app.due.setText("2026-02-30");
        check(!app.book.isEnabled(),"invalid date");
        app.due.setText("2026-12-27");
        check(!app.book.isEnabled(),"Sunday off");
        app.due.setText(SAT.toString());
        app.quantity.setText("0");
        check(!app.book.isEnabled(),"zero suits");
        app.quantity.setText("3");
        app.book.doClick(0);
        check(app.shop.orders.size()==1 && Files.exists(file),"save booking");
        app.finish.doClick(0);
        check(!app.shop.plan(SAT).canBook(1,SAT),"no reused slots");
    }

    public static void main(String[] args) throws Exception {
        Shop shop = new Shop(SAT);
        shop.book("Ticket A",3,SAT,SAT);
        reject(()->shop.book("Overflow",1,SAT,SAT));
        reject(()->shop.book(" ",1,SAT.plusDays(2),SAT));
        reject(()->shop.book("Bad",0,SAT,SAT));
        check(shop.plan(SAT).earliest(1).equals(SAT.plusDays(2)),"weekend");
        check(shop.plan(SAT).slotsThrough(SAT.plusDays(6))==18,"week limit");
        check(shop.plan(SAT.plusDays(2)).firstConflict()!=null,"late order");
        Shop busy=new Shop(SAT);
        busy.book("Three days",6,SAT.plusDays(2),SAT);
        check(!busy.plan(SAT).canBook(1,SAT),"future promise protected");
        check(busy.plan(SAT).earliest(1).equals(SAT.plusDays(3)),"next working date");
        verifyPlans();
        Path temp = Files.createTempDirectory("tailor-test");
        Path file = temp.resolve("example.tsv");
        SwingUtilities.invokeAndWait(()->screen(file,args));
        Shop read = Shop.load(file,SAT);
        check(read.sewn==1 && read.orders.get(0).remaining()==2,"restored");
        check(read.plan(SAT.plusDays(1)).sewnToday==0,"new day");
        Files.writeString(file,"broken");
        try { Shop.load(file,SAT); throw new AssertionError("bad file accepted"); }
        catch(java.io.IOException e) {check("broken".equals(Files.readString(file)),"file preserved");}
        Files.delete(file);
        Files.delete(temp);
        System.out.println("PASS: "+checks+" checks (300 randomized schedules, UI and saved data)");
    }
}
