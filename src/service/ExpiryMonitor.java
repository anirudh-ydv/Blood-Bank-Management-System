package service;

/** Background thread that periodically removes expired units from inventory. */
public class ExpiryMonitor extends Thread {
    private final InventoryService inventory;
    private final long intervalMillis;
    private volatile boolean running = true;

    public ExpiryMonitor(InventoryService inventory, long intervalMillis) {
        super("ExpiryMonitor");
        this.inventory = inventory;
        this.intervalMillis = intervalMillis;
        setDaemon(true); // never blocks JVM shutdown
    }

    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(intervalMillis); // wait first, then purge
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            int removed = inventory.removeExpired();
            if (removed > 0)
                System.out.println("[ExpiryMonitor] Removed " + removed + " expired unit(s).");
        }
    }

    public void stopMonitor() {
        running = false;
        interrupt();
    }
}
