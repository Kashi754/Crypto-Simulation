package blockchain;

import blockchain.crypto.Transaction;

import java.util.List;

public class ByteUtils {
    public static byte[] intToBytes(int num) {
        return new byte[]{
                (byte) (num >> 24),
                (byte) (num >> 16),
                (byte) (num >> 8),
                (byte) num
        };
    }

    public static byte[] longToBytes(long num) {
        byte[] result = new byte[8];

        for (int i = 7; i >= 0; i--) {
            result[i] = (byte) (num & 0xFF);
            num >>>= 8;
        }

        return result;
    }

    public static byte[] join(byte[] bytes1, byte[] bytes2) {
        int totalLength = bytes1.length + bytes2.length;
        byte[] combined = new byte[totalLength];
        System.arraycopy(bytes1, 0, combined, 0, bytes1.length);
        System.arraycopy(bytes2, 0, combined, bytes1.length, bytes2.length);

        return combined;
    }

}
