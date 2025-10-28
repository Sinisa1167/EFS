package fileService;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Scanner;
import utils.CryptoUtils;

public class DirectoryManager {
	

    public void displayDirectoryTree(String directoryPath) {
    	System.out.println();
        File root = new File(directoryPath);
        if (root.exists() && root.isDirectory()) {
            printTree(root, 0);
        } else {
            System.out.println("Direktorijum ne postoji ili nije validan.");
        }
    }

    private void printTree(File node, int level) {
        for (int i = 0; i < level; i++) {
            System.out.print("  ");
        }
        System.out.println("|-- " + node.getName());

        if (node.isDirectory()) {
            File[] subNodes = node.listFiles();
            if (subNodes != null) {
                for (File child : subNodes) {
                    printTree(child, level + 1);
                }
            }
        }
    }

    public void uploadFile(String sourcePath, String targetPath) throws Exception {
        Scanner scanner = new Scanner(System.in);

        File source = new File(sourcePath);
        File target = new File(targetPath);

        if (!source.exists() || !source.isFile()) {
            throw new IOException("Izvorna datoteka ne postoji.");
        }

        if (target.isDirectory()) {
            target = new File(targetPath, source.getName());
        }
        
        if (!target.exists()) {
        	// Enkriptovanje fajla
        	System.out.print("Izaberite algoritam za enkripciju (AES, DES, BLOWFISH): ");
        	String algorithm = scanner.nextLine();

        	System.out.print("Unesite ključ za enkripciju: ");
        	String tempkey = scanner.nextLine();
        	byte[] key = CryptoUtils.adjustKeyLength(tempkey, algorithm);

        	String encryptedFilePath = target.getAbsolutePath() + ".enc";
        	CryptoUtils.encryptFile(sourcePath, encryptedFilePath, algorithm, key);

        	// Kopiranje enkriptovanog fajla na EFS
        	Files.copy(new File(encryptedFilePath).toPath(), target.toPath());
        	new File(encryptedFilePath).delete();
        
        
        	//Generisanje hasha enkriptovanog fajla
        	System.out.print("Izaberite algoritam za hashiranje (SHA-256, SHA-512, MD5): ");
        	String hashAlgorithm = scanner.nextLine();
        	String hashValue = CryptoUtils.generateHash(target.getAbsolutePath(), hashAlgorithm);

        	CryptoUtils.saveHash(target.getPath(), hashValue);
        
        	System.out.println("\nUspješno ste dodali datoteku!");
       	}
        else
        	System.err.println("\nDatoteka vec postoji!");
        
    }
    
    

    public void downloadFile(String efsFilePath, String localPath) throws Exception {
    	File source = new File(efsFilePath);
        
       // if (!source.exists() || !source.isFile()) {
       //     throw new IOException("Datoteka na EFS-u ne postoji.");
       // }
        
    	Scanner scanner = new Scanner(System.in);
        System.out.print("Izaberite algoritam za hashiranje (SHA-256, SHA-512, MD5): ");
        String hashAlgorithm = scanner.nextLine();
        
		if (CryptoUtils.verifyIntegrity(efsFilePath, hashAlgorithm)) {
        
			System.out.print("Izaberite algoritam za dekripciju (AES, DES, BLOWFISH): ");
			String algorithm = scanner.nextLine();

			System.out.print("Unesite ključ za dekripciju: ");
			String tempkey = scanner.nextLine();
			byte[] key = CryptoUtils.adjustKeyLength(tempkey, algorithm);

			File target = new File(localPath);
			if (target.isDirectory()) {
				target = new File(localPath, source.getName()); 
			}

			// Dekriptovanje fajla
			String decryptedFilePath = target.getAbsolutePath() + ".dec";
			CryptoUtils.decryptFile(efsFilePath, decryptedFilePath, algorithm, key);

			Files.copy(new File(decryptedFilePath).toPath(), target.toPath());
			new File(decryptedFilePath).delete();

			System.out.println("\nDatoteka preuzeta: " + target.getAbsolutePath());
        }
    }

    public void createDirectory(String directoryPath) throws IOException {
        File directory = new File(directoryPath);

        if (directory.exists()) {
            throw new IOException("\nDirektorijum već postoji.");
        }
        
        System.out.println("\nDirektorijum uspješno kreiran.");
        
        if (!directory.mkdirs()) {
            throw new IOException("\nGreška pri kreiranju direktorijuma.");
        }
    }

    public void deleteContent(String directoryPath) throws IOException {
        File directory = new File(directoryPath);

        if (!directory.exists()) {
            throw new IOException("Direktorijum ne postoji ili nije validan.");
        }

        delete(directory);
        System.out.println("\nUspješno obrisano.");
    }

    private void delete(File file) throws IOException {
        if (file.isDirectory()) {
            File[] contents = file.listFiles();
            if (contents != null) {
                for (File child : contents) {
                	delete(child);
                }
            }
        }
        if (!file.delete()) {
            throw new IOException("Greška pri brisanju: " + file.getAbsolutePath());
        }
    }
    
}
