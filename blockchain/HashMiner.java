package blockchain.blockchain;

import blockchain.crypto.Transaction;
import blockchain.crypto.Wallet;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class HashMiner implements Runnable {
    private final int minerId;
    private final String nodeName;
    private final Wallet wallet;

    public HashMiner(int minerId, String nodeName, Wallet wallet) {
        this.minerId = minerId;
        this.nodeName = nodeName;
        this.wallet = wallet;
    }

    @Override
    public void run() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            while (!Thread.currentThread().isInterrupted()) {
                Blockchain blockchain = Blockchain.getInstance();
                Block newBlock = getNewBlock(blockchain);
                mineSha256HashWithBitZeroes(newBlock, digest, blockchain);
            }
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException();
        }
    }

    private Block getNewBlock(Blockchain blockchain) {
        Block latestBlock = blockchain.getLastBlock();

        int nextId = (latestBlock == null) ? 1 : latestBlock.getId() + 1;
        String prevHash = (latestBlock == null) ? "0" : latestBlock.getMiningResult().hash();

        List<Transaction> transactions = new ArrayList<>();

        if (latestBlock != null) {
            transactions.addAll(blockchain.getActiveTransactionsSnapshot());
        }

        Transaction rewardTx = new Transaction(nodeName, wallet.getPublicKey(), 100);
        transactions.add(rewardTx);

        return new Block(prevHash, nextId, minerId, transactions);
    }

    public void mineSha256HashWithBitZeroes(Block block, MessageDigest digest, Blockchain blockchain) {
        int requiredBitZeros = blockchain.getDifficulty();
        String targetPrefix = "0".repeat(requiredBitZeros);

        block.setTimestamp();
        byte[] inputBytes = block.headerToHash();
        AtomicInteger checkCounter = new AtomicInteger(0);

        while (true) {
            if (Thread.currentThread().isInterrupted()) return;
            if (!checkIfStale(checkCounter, block, requiredBitZeros, blockchain)) break;

            int magicNumber = ThreadLocalRandom.current().nextInt();
            byte[] magicBytes = getMagicBytes(magicNumber);

            byte[] hash = hash(digest, magicBytes, inputBytes);

            if (!publishResult(requiredBitZeros, hash, targetPrefix, block, magicNumber, blockchain)) break;

            digest.reset();
        }
    }

    private boolean publishResult(int requiredBitZeros, byte[] hash, String targetPrefix, Block block, int magicNumber, Blockchain blockchain) {
        if (requiredBitZeros < 2 || hash[0] == 0) {
            String resultHash = bytesToHex(hash);
            if (resultHash.startsWith(targetPrefix)) {
                long timeElapsed = Duration.between(Instant.ofEpochMilli(block.getTimestamp()), Instant.now()).toSeconds();

                // Attempt to package and publish the new block
                block.setMiningResult(new MiningResult(magicNumber, resultHash, timeElapsed));

                if (blockchain.addBlock(block)) {
                    return false;
                }

                return false;
            }
        }

        return true;
    }

    private byte[] hash(MessageDigest digest, byte[] magicBytes, byte[] inputBytes) {
        digest.update(magicBytes);
        digest.update(inputBytes);
        return digest.digest();
    }

    private boolean checkIfStale(AtomicInteger checkCounter, Block block, int requiredBitZeros, Blockchain blockchain) {
        if (checkCounter.incrementAndGet() % 5000 == 0) {
            checkCounter.set(0);
            // Check if another miner beat us to it while we were looping
            Block parallelLast = blockchain.getLastBlock();
            String parallelPrevHash = (parallelLast == null) ? "0" : parallelLast.getMiningResult().hash();
            int parallelDifficulty = blockchain.getDifficulty();

            if (!parallelPrevHash.equals(block.getPreviousBlockHash()) && parallelDifficulty == requiredBitZeros) {
                // Abandon stale computations, restart with updated block parameters
                return false;
            }

            // OPTIMIZATION: If new messages arrived during a long round, restart to include them in the hash
            List<Transaction> liveTransactions = blockchain.getActiveTransactionsSnapshot();
            return liveTransactions.size() == block.getTransactions().size();
        }

        return true;
    }

    private byte[] getMagicBytes(int magicNumber) {
        return new byte[] {
                (byte) (magicNumber >> 24),
                (byte) (magicNumber >> 16),
                (byte) (magicNumber >> 8),
                (byte) magicNumber
        };
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder(64);
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }

        return hexString.toString();
    }


}
