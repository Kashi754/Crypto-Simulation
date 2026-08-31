package blockchain.crypto;

import blockchain.blockchain.Block;
import blockchain.blockchain.Blockchain;

import java.security.KeyPair;
import java.security.PublicKey;
import java.util.List;

public class Wallet {
    private final String ownerName;
    private final KeyPair keyPair;

    public Wallet(String ownerName, KeyPair keyPair) {
        this.ownerName = ownerName;
        this.keyPair = keyPair;
    }

    public PublicKey getPublicKey() {
        return keyPair.getPublic();
    }

    public KeyPair getKeyPair() {
        return keyPair;
    }

    // Dynamically sum verified historical records
    public long getBalance() {
        long balance = 0;
        List<Block> snapshot = Blockchain.getInstance().getChainSnapshot();

        for (Block block : snapshot) {
            for (Transaction tx : block.getTransactions()) {
                if (tx.getReceiverName().equals(ownerName)) {
                    balance += tx.getAmount();
                }

                if (tx.getSenderName().equals(ownerName)) {
                    balance -= tx.getAmount();
                }
            }
        }

        return balance;
    }
}
