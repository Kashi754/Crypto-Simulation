package blockchain.crypto;

import blockchain.ByteUtils;
import blockchain.blockchain.Blockchain;

import java.security.*;

public class Transaction {
    private final int id;
    private final long amount;
    private final PublicKey senderPublicKey;
    private final String senderName;
    private final PublicKey receiverPublicKey;
    private final String receiverName;
    private final byte[] signature;
    private final boolean isReward;

    public Transaction(String receiverName, PublicKey receiverPublicKey, int amount, String senderName, KeyPair senderKeyPair) throws Exception {
        this.id = Blockchain.getInstance().getNextTransactionId();
        this.amount = amount;
        this.receiverName = receiverName;
        this.receiverPublicKey = receiverPublicKey;
        this.senderName = senderName;
        this.senderPublicKey = senderKeyPair.getPublic();
        this.isReward = false;
        this.signature = sign(amount, receiverPublicKey, this.senderPublicKey, senderKeyPair.getPrivate());
    }

    public Transaction(String receiverName, PublicKey receiverPublicKey, int amount) {
        this.id = Blockchain.getInstance().getNextTransactionId();
        this.amount = amount;
        this.receiverName = receiverName;
        this.receiverPublicKey = receiverPublicKey;
        this.senderName = "SYSTEM";
        this.senderPublicKey = null;
        this.isReward = true;
        this.signature = new byte[0];
    }

    private byte[] sign(long amount, PublicKey receiverPublicKey, PublicKey senderPublicKey, PrivateKey privateKey) throws Exception {
        Signature rsa = Signature.getInstance("SHA1withRSA");
        rsa.initSign(privateKey);

        byte[] idBytes = ByteUtils.intToBytes(id);
        byte[] amountBytes = ByteUtils.longToBytes(amount);
        rsa.update(idBytes);
        rsa.update(amountBytes);
        rsa.update(receiverName.getBytes());
        rsa.update(receiverPublicKey.getEncoded());
        rsa.update(senderName.getBytes());
        rsa.update(senderPublicKey.getEncoded());
        return rsa.sign();
    }

    public byte[] getHashingBytes() {
        byte[] senderBytes = (senderPublicKey == null) ? new byte[0] : senderPublicKey.getEncoded();
        byte[] receiverBytes = (receiverPublicKey == null) ? new byte[0] : receiverPublicKey.getEncoded();

        byte[] base = ByteUtils.join(ByteUtils.intToBytes(id), ByteUtils.longToBytes(amount));
        byte[] names = ByteUtils.join(receiverName.getBytes(), senderName.getBytes());
        byte[] keys = ByteUtils.join(receiverBytes, senderBytes);

        return ByteUtils.join(ByteUtils.join(base, names), ByteUtils.join(keys, signature));
   }

    public long getAmount() { return amount; }
    public String getReceiverName() { return receiverName; }
    public PublicKey getReceiverPublicKey() { return receiverPublicKey; }
    public String getSenderName() { return senderName; }
    public PublicKey getSenderPublicKey() { return senderPublicKey; }
    public byte[] getSignature() { return signature; }
    public int getId() { return id; }

    public boolean verifySignature() throws Exception {
        if (isReward) return true;
        if (senderPublicKey == null) return false;

        Signature rsa = Signature.getInstance("SHA1withRSA");
        rsa.initVerify(senderPublicKey);

        byte[] idBytes = ByteUtils.intToBytes(id);
        byte[] amountBytes = ByteUtils.longToBytes(amount);

        rsa.update(idBytes);
        rsa.update(amountBytes);
        rsa.update(receiverPublicKey.getEncoded());
        rsa.update(senderPublicKey.getEncoded());

        return rsa.verify(signature);
    }

    @Override
    public String toString() {
        return senderName + " sent " + amount + " VC to " + receiverName;
    }
}
