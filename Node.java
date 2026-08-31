package blockchain;

import blockchain.blockchain.HashMiner;
import blockchain.client.Client;
import blockchain.client.KeyGenerator;
import blockchain.crypto.Wallet;

import java.security.KeyPair;

public class Node {
    private final String name;
    private final Wallet wallet;
    private final HashMiner miner;
    private final Client clientLoop;

    public Node(String name, int id) {
        this.name = name;
        KeyPair keys = KeyGenerator.generateKeys();
        this.wallet = new Wallet(name, keys);

        this.miner = new HashMiner(id, name, wallet);
        this.clientLoop = new Client(name, wallet);
    }

    public HashMiner getMiner() { return miner; }
    public Client getClientLoop() { return clientLoop; }
    public String getName() { return name; }
    public Wallet getWallet() { return wallet; }
}
