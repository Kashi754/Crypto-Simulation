package blockchain.blockchain;

import blockchain.crypto.Transaction;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Blockchain {
    private static final Blockchain INSTANCE = new Blockchain();

    private final List<Block> blocks = Collections.synchronizedList(new ArrayList<>());
    private final List<Transaction> messagePool = Collections.synchronizedList(new ArrayList<>());
    private final Object blockSearchLock = new Object();

    private final AtomicInteger currentDifficulty = new AtomicInteger(0);
    private final AtomicInteger nextMessageId = new AtomicInteger(0);
    private final AtomicInteger previousBlockMaxMessageId = new AtomicInteger(0);

    private static final long TARGET_TIME_MIN_SECONDS = 0;
    private static final long TARGET_TIME_MAX_SECONDS = 1;

    private Blockchain() {
    }

    public static Blockchain getInstance() {
        return INSTANCE;
    }


    public boolean addBlock(Block block) {
        synchronized (this) {
            if (!validateNewBlock(block)) return false;

            blocks.add(block);
            adjustDifficulty(block.getMiningResult().timeElapsed());
            block.setFinalDifficulty(getDifficulty());

            messagePool.removeAll(block.getTransactions());

            // Update the MaxMessageId
            Optional<Integer> nextMaxOption = block.getTransactions().stream().map(Transaction::getId).max(Integer::compare);
            nextMaxOption.ifPresent(previousBlockMaxMessageId::set);

            System.out.println(block);
        }

        synchronized (blockSearchLock) {
            blockSearchLock.notifyAll();
        }

        return true;
    }

    private void adjustDifficulty(long generationTime) {
        if (generationTime < TARGET_TIME_MIN_SECONDS) {
            currentDifficulty.getAndIncrement();
        } else if (generationTime > TARGET_TIME_MAX_SECONDS) {
            currentDifficulty.getAndDecrement();
        }
    }

    private boolean validateNewBlock(Block block) {
        String expectedPrevHash = "0";
        int expectedId = 1;

        if (!blocks.isEmpty()) {
            Block lastBlock = blocks.getLast();
            expectedPrevHash = lastBlock.getMiningResult().hash();
            expectedId = lastBlock.getId() + 1;
        }

        if (block.getId() != expectedId || !block.getPreviousBlockHash().equals(expectedPrevHash)) {
            return false;
        }

        int previousMax = previousBlockMaxMessageId.get();
        List<Transaction> failedMessages = block.getTransactions().stream().filter(message -> message.getId() <= previousMax).toList();

        if (!failedMessages.isEmpty()) {
            return false;
        }

        String targetPrefix = "0".repeat(currentDifficulty.intValue());
        return block.getMiningResult().hash().startsWith(targetPrefix);
    }

    public void addTransaction(Transaction message) {
        int maxId = messagePool.stream().map(Transaction::getId).max(Integer::compareTo).orElse(previousBlockMaxMessageId.get());
        if (message.getId() > maxId) {
            messagePool.add(message);
        }
    }

    public List<Block> getChainSnapshot() {
        synchronized (blocks) {
            return new ArrayList<>(blocks);
        }
    }
    public int getNextTransactionId() { return nextMessageId.getAndIncrement(); }
    public int getDifficulty() { return currentDifficulty.intValue(); }
    public int getChainSize() { return blocks.size(); }
    public Object getBlockSearchLock() { return blockSearchLock; }
    public Block getLastBlock() {
        if (blocks.isEmpty()) return null;
        return blocks.getLast();
    }
    public List<Transaction> getActiveTransactionsSnapshot() {
        synchronized (messagePool) {
            return new ArrayList<>(messagePool);
        }
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        blocks.forEach(block -> builder.append(block).append("\n"));

        return builder.toString();
    }
}
