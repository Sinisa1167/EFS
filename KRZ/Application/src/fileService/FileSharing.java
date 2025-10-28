package fileService;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class FileSharing {
	
	private static String currentDir = System.getProperty("user.dir");
	private static String sharedDir = currentDir + File.separator + ".." + File.separator + "Shared" + File.separator;
	private static String keys = currentDir + File.separator + ".." + File.separator + "Keys" + File.separator;	
	
	public static void shareFile(String filePath, String targetUser) throws Exception {
        // javni kljuc primaoca
        String publicKeyContent = Files.readString(Path.of(keys + targetUser + File.separator + targetUser + "_public.key"));
        byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyContent);
        PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(publicKeyBytes));

        // generisanje simetricnog AES kljuca
        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
        keyGen.init(128);
        SecretKey aesKey = keyGen.generateKey();

        // enkripcija pomocu AES
        Cipher aesCipher = Cipher.getInstance("AES");
        aesCipher.init(Cipher.ENCRYPT_MODE, aesKey);

        int nextIndex = getNextFileIndex(targetUser);

        String originalExtension = getFileExtension(filePath);
        String encryptedFileName = targetUser + "_" + nextIndex + originalExtension + ".enc";
        String encryptedKeyName = targetUser + "_" + nextIndex + ".key";

        try (FileInputStream fis = new FileInputStream(filePath);
             FileOutputStream fos = new FileOutputStream(sharedDir + encryptedFileName);
             CipherOutputStream cos = new CipherOutputStream(fos, aesCipher)) {

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                cos.write(buffer, 0, bytesRead);
            }
        }

        // Enkripcija AES kljuca pomocu RSA javnog kljuca primaoca
        Cipher rsaCipher = Cipher.getInstance("RSA");
        rsaCipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encryptedAesKey = rsaCipher.doFinal(aesKey.getEncoded());

        Files.write(Path.of(sharedDir + encryptedKeyName), encryptedAesKey);

        System.out.println("\nDatoteka uspješno podijeljena: " + encryptedFileName);
    }

    public static void retrieveFile(String username, String fileName, String outputFilePath) throws Exception {
        File fileToRetrieve = new File(sharedDir, fileName);
        if (!fileToRetrieve.exists()) {
            System.out.println("Datoteka ne postoji u Shared folderu.");
            return;
        }

        // privatni kljuc korisnika
        String privateKeyContent = Files.readString(Path.of(keys + username + File.separator + username + "_private.key"));
        byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyContent);
        PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        // Pronalazak odgovarajuceg kljuca
        String keyFileName = getKeyFileName(fileName);
        byte[] encryptedAesKey = Files.readAllBytes(Path.of(sharedDir + keyFileName));

        Cipher rsaCipher = Cipher.getInstance("RSA");
        rsaCipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] aesKeyBytes = rsaCipher.doFinal(encryptedAesKey);
        SecretKey aesKey = new SecretKeySpec(aesKeyBytes, "AES");

        Cipher aesCipher = Cipher.getInstance("AES");
        aesCipher.init(Cipher.DECRYPT_MODE, aesKey);

        try (FileInputStream fis = new FileInputStream(fileToRetrieve);
             CipherInputStream cis = new CipherInputStream(fis, aesCipher);
             FileOutputStream fos = new FileOutputStream(outputFilePath)) {

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = cis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
        }
    }

    private static int getNextFileIndex(String targetUser) {
        File folder = new File(sharedDir);
        if (!folder.exists()) folder.mkdirs();
        
        File[] userFiles = folder.listFiles((dir, name) -> name.startsWith(targetUser + "_") && name.endsWith(".enc"));
        return (userFiles != null) ? userFiles.length + 1 : 1;
    }
    
    private static String getFileExtension(String filePath) {
    	String fileName = Paths.get(filePath).getFileName().toString();
        if (fileName.endsWith(".dec")) {
            fileName = fileName.substring(0, fileName.length() - 4);
        }
        int dotIndex = fileName.lastIndexOf(".");
        if (dotIndex != -1) {
            fileName = fileName.substring(dotIndex);
        }
        return fileName;
    }

    private static String getKeyFileName(String filePath) {
        String fileName = Paths.get(filePath).getFileName().toString();
        
        if (fileName.endsWith(".enc")) {
            fileName = fileName.substring(0, fileName.length() - 8);
        }
        
        fileName = fileName + ".key";
        return fileName;
    }
    
    public static boolean sharedContents() {
        File folder = new File(sharedDir);

        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();

            if (files != null && files.length > 0) {
                System.out.println("\nSadržaj dijeljenog direktorijuma:\n");
                for (File file : files) {
                    if (file.isFile() && !file.getName().endsWith(".key")) {
                        System.out.println("Fajl: " + file.getName());
                    }
                }
            } else {
                System.out.println("\nDirektorijum je trenutno prazan: ");
                return false;
            }
        } else {
            System.out.println("Putanja nije validan direktorijum:");
        }
        
        return true;
    }
    
    
}
