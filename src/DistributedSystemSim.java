import java.util.TreeSet;

public class DistributedSystemSim {
    static class ZookeeperNode {
        private final TreeSet<String> lockNodes = new TreeSet<>();
        private int globalSequence = 0;

        public synchronized String createLockNode() {
            String nodeName = "lock-" + String.format("%03d", globalSequence++);
            lockNodes.add(nodeName);
            return nodeName;
        }

        public synchronized String getPredecessor(String myNode) {
            return lockNodes.lower(myNode);
        }

        public synchronized void releaseLock(String myNode) {
            lockNodes.remove(myNode);
            System.out.println("[ZK-Server] " + myNode + " deleted. Notifying next in line...");
        }
    }

    static class AppServer extends Thread {
        private ZookeeperNode zookeeperNode;
        private String myNode;
        private boolean willCrash;

        public AppServer(String name, ZookeeperNode zookeeperNode, boolean willCrash) {
            super(name);
            this.zookeeperNode = zookeeperNode;
            this.willCrash = willCrash;
        }

        @Override
        public void run() {
            try {
                myNode = zookeeperNode.createLockNode();
                System.out.println(getName() + " created: " + myNode);
                while (true) {
                    String predecessor = zookeeperNode.getPredecessor(myNode);

                    if (predecessor == null) {
                        System.out.println(">>> " + getName() + " (" + myNode + ") HAS THE LOCK!");

                        // The destruction logic so I can simulate a real world experience
                        if (willCrash) {
                            Thread.sleep(1000);
                            System.err.println("!!! BOOM: " + getName() + " CRASHED HARD LMOA !!!");
                            zookeeperNode.releaseLock(myNode);
                            return;
                        }


                        Thread.sleep(2000);
                        System.out.println(getName() + " finished work.");
                        zookeeperNode.releaseLock(myNode);
                        break;
                    } else {
                        System.out.println(getName() + " is watching " + predecessor);
                        Thread.sleep(1000);
                    }
                }
            } catch (InterruptedException e) {
                System.err.println(getName() + " interrupted. Cleaning up your mess from " + myNode);
            }
        }
    }

    public static void main(String[] args) {
        ZookeeperNode zookeeperNodeCluster = new ZookeeperNode();
        System.out.println("--- Commencing Zookeeper Lock Simulation with a crash so we can see how it handles fault ---");

        new AppServer("Payments-Service", zookeeperNodeCluster, true).start();
        new AppServer("Inventory-Service", zookeeperNodeCluster, false).start();
        new AppServer("Shipping-Service", zookeeperNodeCluster, false).start();
    }
}