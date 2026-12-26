# Smart Tailor

**Can I promise two more suits by Monday without delaying another customer?** This Java desktop app checks the order book before the tailor accepts a deadline. When a date is too early, it offers the first open day that fits.

![Smart Tailor showing a two-suit request that needs a later pickup](preview.png)

## Try the 30-second demo

1. Choose **Try demo**. The five fictional tickets are separate from your saved shop. Dates move with the day you run the program.
2. Look at the two-suit request. Only one extra suit fits by the requested date. The booking button stays disabled.
3. Click **Use … instead**, then **Book order**. Notice how the seven-day workload changes. Select the ticket and click **Finish 1 suit**.
4. Choose **Exit demo**. Your real order book is unchanged. Start the demo again to reset the sample.

## Run with JDK 17 or newer

On Windows, extract the project first and double-click **Start-Windows.cmd**. It uses an installed JDK to compile the Java files if the release JAR is absent. For IntelliJ IDEA, open the project folder, choose a JDK, mark **src** as Sources Root and run the main method in **src/tailor/SmartTailor.java**. No libraries, server or accounts are required.

From the project directory in a terminal:

```sh
javac --release 17 -encoding UTF-8 -d out src/tailor/*.java
java -cp out tailor.SmartTailor --demo
```

Omit `--demo` to start with your own shop. For the packaged version use `java -jar SmartTailor.jar`.

## Using the order book

- Click the **Capacity** button to set the number of suits the shop can finish in one day and whether Sunday is closed.
- Enter a ticket name, number of suits and pickup date. The check runs as you type. Use an alias or ticket number for privacy.
- Select a row to record a finished suit, reschedule pickup, or cancel remaining work. Finishing a suit consumes today's time. Completed tickets remain visible. A cancellation removes the ticket after confirmation.
- **At risk** or **Late** means a previous promise needs attention. New bookings pause while the book is infeasible. Record actual progress or renegotiate the affected dates.
- The chart shows how soon pending work could be sewn if the shop works in deadline order. It includes today's completed work. It does not show pickup counts.

## Worked example

Assume Saturday 26 December 2026, three suits per day, Sunday closed and no work completed yet today. A new customer wants **two suits** by Monday.

| Deadline | Working capacity so far | Existing suits due so far | Spare slots |
| --- | ---: | ---: | ---: |
| Sat 26 Dec | 3 | 3 | 0 |
| Mon 28 Dec | 6 | 5 | 1 |
| Tue 29 Dec | 9 | 8 | 1 |
| Wed 30 Dec | 12 | 9 | 3 |
| Thu 31 Dec | 15 | 11 | 4 |

Monday and Tuesday have room for only one extra suit. **Wednesday 30 December** fits both without displacing Thursday's work. This example uses fictional tickets.

## Why check later orders too?

With three slots per day, six suits due tomorrow can already occupy all of today and tomorrow. A check that counts only today's due tickets could wrongly accept one more suit today. The planner checks every deadline affected by the new order.

1. Sort tickets by the promised date. Count only unsewn suits.
2. Count working days through each deadline, including today. Subtract slots already used today.
3. Compare cumulative remaining work against cumulative capacity. For a new request the smallest remaining margin at or after its date is the safe limit.
4. To suggest a date, protect every deadline that cannot absorb the request, then find the first open day with enough cumulative capacity.

For n tickets and d days searched, sorting plus a full preview takes O(n log n + d) time and O(n) additional space.

| File | Role |
| --- | --- |
| [Order.java](src/tailor/Order.java) | One customer ticket and its remaining suits |
| [Planner.java](src/tailor/Planner.java) | Capacity, deadline checks and suggested dates |
| [Shop.java](src/tailor/Shop.java) | Bookings, progress, demo and local storage |
| [SmartTailor.java](src/tailor/SmartTailor.java) | Form, order table and actions |
| [Style.java](src/tailor/Style.java) | Colors, controls and chart |
| [SmartTailorTest.java](test/tailor/SmartTailorTest.java) | Repeatable scheduling, UI and storage checks |

## Run the tests

```sh
javac --release 17 -encoding UTF-8 -d out src/tailor/*.java test/tailor/*.java
java -cp out tailor.SmartTailorTest
```

Expected output: `PASS: 10822 checks (300 randomized schedules, UI and saved data)`. The tests compare the planner with a separate day-by-day simulation. They also exercise the actual Swing controls and a temporary order book. No customer records are read.

## Assumptions and limits

Each suit takes one slot, work can start now, and pickup is at the end of an open day. Partial work across days is allowed. There are no rush rates, individual worker calendars, fittings or public holidays. Use one app window at a time. Normal bookings save in plain text under the current user's home folder in `.smart-tailor/orders.tsv`. Back up that file privately and keep it out of version control. Demo orders stay in memory.

## References

- [The Express Tribune on the pre-Eid rush](https://tribune.com.pk/story/2534648/overwhelmed-tailors-raise-prices) describes a tailor closing bookings to protect existing orders.
- [Dartmouth scheduling lecture](https://www.cs.dartmouth.edu/~deepc/Courses/S09/Lectures/lecture5.pdf) explains the earliest-deadline ordering principle for work available now.
- [Java 17 LocalDate](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/LocalDate.html) documents the date operations used in the planner.
