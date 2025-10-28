package utils;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Scanner;
import java.io.File;
import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;


public class CryptoUtils {
	private static String currentDir = System.getProperty("user.dir");
	private static String hashFilePath = currentDir + File.separator + ".." + File.separator + "hash.txt";
	
    public static String hashPassword(String password) {
        try {
            // Koristi SHA-256 algoritam za heširanje
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();

            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algoritam nije pronađen!", e);
        }
    }
    
    public static void encryptFile(String sourceFile, String destFile, String algorithm, byte[] key) throws Exception {
        SecretKey secretKey = new SecretKeySpec(key, algorithm);
        Cipher cipher = Cipher.getInstance(algorithm);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);

        try (FileInputStream in = new FileInputStream(sourceFile);
             FileOutputStream out = new FileOutputStream(destFile);
             CipherOutputStream cipherOut = new CipherOutputStream(out, cipher)) {

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                cipherOut.write(buffer, 0, bytesRead);
            }
        }
    }

    public static void decryptFile(String sourceFile, String destFile, String algorithm, byte[] key) throws Exception {
        SecretKey secretKey = new SecretKeySpec(key, algorithm);
        Cipher cipher = Cipher.getInstance(algorithm);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        
        try (FileInputStream in = new FileInputStream(sourceFile);
             FileOutputStream out = new FileOutputStream(destFile);
             CipherInputStream cipherIn = new CipherInputStream(in, cipher)) {

        	
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = cipherIn.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }
    
    public static byte[] adjustKeyLength(String key, String algorithm) {
        int requiredLength;
        switch (algorithm.toUpperCase()) {
        case "AES":
            requiredLength = 16; // AES-128
            break;
        case "DES":
            requiredLength = 8; // DES
            break;
        case "BLOWFISH":
            requiredLength = Math.min(key.getBytes(StandardCharsets.UTF_8).length, 56);
            break;
        default:
            throw new IllegalArgumentException("Nepodržan algoritam: " + algorithm);
        }

        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length > requiredLength) {
            return Arrays.copyOf(keyBytes, requiredLength); // Skrati ključ
        } else if (keyBytes.length < requiredLength) {
            byte[] adjustedKey = new byte[requiredLength];
            System.arraycopy(keyBytes, 0, adjustedKey, 0, keyBytes.length); // Proširi ključ nulama
            return adjustedKey;
        } else {
            return keyBytes;
        }
    }

    public static String generateHash(String path, String algorithm) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);

        try (FileInputStream fis = new FileInputStream(path)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }

        byte[] hashBytes = digest.digest();
        StringBuilder hashString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hashString.append('0');
            }
            hashString.append(hex);
        }

        return hashString.toString();
    }

    public static void saveHash(String filePath, String hashValue) throws IOException {
        try (FileWriter writer = new FileWriter(hashFilePath, true)) {
            writer.write(filePath + " : " + hashValue + System.lineSeparator() + "\n");
        }
    }
    
    public static boolean verifyIntegrity(String filePath, String algorithm) throws Exception {
        String generatedHash = generateHash(filePath, algorithm);

        String savedHash = null;
        try (Scanner scanner = new Scanner(new File(hashFilePath))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.startsWith(filePath + " : ")) {
                    savedHash = line.split(" : ")[1];
                    break;
                }
            }
        }

        if (savedHash == null) {
            throw new Exception("Hash za datoteku nije pronađen u hash fajlu.");
        }

        if (!generatedHash.equals(savedHash)) {
            System.err.println("\nGreška: Integritet datoteke je narušen!");
            return false;
        }

        return true;
    }
    
    public static void generateKeyPair(String user) throws Exception {
    	
    	String currentDir = System.getProperty("user.dir");
    	String privateKeysFolder = currentDir + File.separator + ".." + File.separator + "Certificates" + File.separator + "private" + File.separator;
    	String keys = currentDir + File.separator + ".." + File.separator + "Keys" + File.separator;
    	
    	try {
    	    String certKey = "openssl genrsa -out " + privateKeysFolder + user + ".key 2048";
    	    executeCommand(certKey);
    	} catch (Exception e) {
    	    System.err.println("Greška openssl: " + e.getMessage());
    	}
        
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("RSA");
        keyPairGen.initialize(2048);
        KeyPair keyPair = keyPairGen.generateKeyPair();

        String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        String privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());

        Files.createDirectories(Path.of(keys + user));
        Files.writeString(Path.of(keys + user + File.separator + user + "_public.key"), publicKey);
        Files.writeString(Path.of(keys + user + File.separator + user + "_private.key"), privateKey);

        System.out.println("Ključevi generisani za korisnika: " + user);
    }

    private static void executeCommand(String command) throws IOException {
    	Process process = Runtime.getRuntime().exec(command);
    	try {
    		process.waitFor();
    	} catch (InterruptedException e) {
    		e.printStackTrace();
    	}
    }
    
}
