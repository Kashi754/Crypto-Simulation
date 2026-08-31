package blockchain.blockchain;

import blockchain.ByteUtils;
import blockchain.crypto.Transaction;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

public class Block {
    private final int id;
    private final int minerId;
    private final String previousBlockHash;
    private final int previousDifficulty;
    private final List<Transaction> transactions;

    private MiningResult miningResult;
    private long timestamp;
    private int finalDifficulty;

    public Block(String previousBlockHash, int id, int minerId, List<Transaction> messages) {
        this.previousBlockHash = previousBlockHash;
        this.id = id;
        this.minerId = minerId;
        Blockchain blockchain = Blockchain.getInstance();
        this.previousDifficulty = blockchain.getDifficulty();
        this.transactions = messages;
    }

    public MiningResult getMiningResult() {
        return miningResult;
    }

    public void setMiningResult(MiningResult miningResult) {
        this.miningResult = miningResult;
    }

    public int getId() {
        return id;
    }

    public String getPreviousBlockHash() {
        return previousBlockHash;
    }

    public byte[] headerToHash() {
        byte[] data = String.format("%s%d%sTransactions payload from %d", previousBlockHash, id, timestamp, minerId).getBytes(StandardCharsets.UTF_8);
        byte[] transactionBytes = concatTransactionBytes();

        return ByteUtils.join(data, transactionBytes);
    }

    private byte[] concatTransactionBytes() {
        List<byte[]> signedTransactions = transactions.stream().map(Transaction::getHashingBytes).toList();

        byte[] result;

        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            for (byte[] signedTransaction : signedTransactions) {
                if (signedTransaction != null) {
                    outputStream.write(signedTransaction);
                }
            }

            result = outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Couldn't flatten transaction bytes for hashing!");
        }

        return result;
    }

    public void setTimestamp() {
        this.timestamp = new Date().getTime();
    }

    public long getTimestamp() {
        return timestamp;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public void setFinalDifficulty(int difficulty) {
        this.finalDifficulty = difficulty;
    }

    private String getDifficultyChange() {
        if (previousDifficulty < finalDifficulty) {
            return "N was increased to " + finalDifficulty;
        } else if (previousDifficulty > finalDifficulty) {
            return "N was decreased by " + (previousDifficulty - finalDifficulty);
        } else {
            return "N stays the same";
        }
    }

    @Override
    public String toString() {
        String blockData = transactions.isEmpty() ? "No transactions" : "\n" + String.join("\n", transactions.stream().map(Transaction::toString).toList());

        return "Block:" + "\n" +
                "Created by: miner" + minerId + "\n" +
                "miner" + minerId + " gets 100 VC" + "\n" +
                "Id: " + id + "\n" +
                "Timestamp: " + timestamp + "\n" +
                "Magic number: " + miningResult.magicNumber() + "\n" +
                "Hash of the previous block:\n" + previousBlockHash + "\n" +
                "Hash of the block:\n" + miningResult.hash() + "\n" +
                "Block data: " + blockData + "\n" +
                "Block was generating for " + miningResult.timeElapsed() + " seconds\n" +
                getDifficultyChange() + "\n";
    }
}
