package blockchain.client;

import blockchain.Main;
import blockchain.Node;
import blockchain.blockchain.Blockchain;
import blockchain.crypto.Transaction;
import blockchain.crypto.Wallet;

import java.util.List;
import java.util.Random;

public class Client implements Runnable {
    private static final long DURATION = 100;
    private final String name;
    private final Random random;
    private final Wallet wallet;


    public Client(String name, Wallet wallet) {
        this.name = name;
        this.wallet = wallet;
        this.random = new Random();
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(DURATION + random.nextInt(40));

                // Fetch live balance from confirmed chain history
                long currentBalance = wallet.getBalance();
                if (currentBalance <= 0) continue;

                // Determine random spend amount
                int spendAmount = 1 + random.nextInt((int) currentBalance);

                // Pick a random valid node recipient from active simulation registry
                List<Node> activeNodes = Main.getActiveNodes();
                Node recipient = activeNodes.get(random.nextInt(activeNodes.size()));

                if (recipient.getName().equals(this.name)) continue;

                // Double-Spend Prevention Check: Reject if spending more than available
                if (spendAmount <= wallet.getBalance()) {
                    Transaction tx = new Transaction(
                            recipient.getName(),
                            recipient.getWallet().getPublicKey(),
                            spendAmount,
                            name,
                            wallet.getKeyPair()
                    );

                    Blockchain.getInstance().addTransaction(tx);
                }
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
