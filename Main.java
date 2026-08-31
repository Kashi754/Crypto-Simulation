package blockchain;

import blockchain.blockchain.Blockchain;
import blockchain.blockchain.HashMiner;
import blockchain.client.Client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final String[] NAMES = {"Tim", "Sally", "James", "Kate", "Vicky", "Terry"};
    private static final List<Node> activeNodes = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        int nodeCount = 6;
        int targetBlocks = 15;

        ExecutorService networkPool = Executors.newFixedThreadPool(nodeCount);

        try {
            Blockchain blockchain = Blockchain.getInstance();
            Object lockObj = blockchain.getBlockSearchLock();

            for (int i = 0; i < nodeCount; i++) {
                activeNodes.add(new Node(generateRandomName(), i + 1));
            }

            for (Node node : activeNodes) {
                networkPool.submit(node.getMiner());
                networkPool.submit(node.getClientLoop());
            }

            synchronized (lockObj) {
                while (blockchain.getChainSize() < targetBlocks) {
                    lockObj.wait();
                }
            }

            networkPool.shutdownNow();
            networkPool.awaitTermination(5, TimeUnit.SECONDS);

        } catch (Exception e) {
            System.err.println(e.getMessage());
        } finally {
            networkPool.shutdownNow();
        }
    }

    public static List<Node> getActiveNodes() {
        return activeNodes;
    }

    private static String generateRandomName() {
        while (true) {
            Random random = new Random();
            int randomIndex = random.nextInt(NAMES.length);
            String name = NAMES[randomIndex];
            if (name == null) {
                continue;
            }
            NAMES[randomIndex] = null;

            return name;
        }
    }
}
