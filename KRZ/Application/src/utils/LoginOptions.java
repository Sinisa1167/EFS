package utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;

import fileService.DirectoryManager;
import fileService.FileSharing;

public class LoginOptions {

	public static void displayOptions(String username, String userHomePath, DirectoryManager fileManager, FileSharing fileShare) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\nOpcije:\n");
            System.out.println("1. Dodavanje datoteke");
            System.out.println("2. Preuzimanje datoteke");
            System.out.println("3. Kreiranje direktorijuma");
            System.out.println("4. Brisanje direktorijuma/datoteke");
            System.out.println("5. Podijeli datoteku");
            System.out.println("6. Prikaz dijeljenog direktorijuma");
            System.out.println("7. Odjava");

            System.out.print("\nIzaberite opciju: ");
            int choice = scanner.nextInt();
            scanner.nextLine();

            try {
                switch (choice) {
                    case 1:
                        System.out.print("Unesite APSOLUTNU putanju do izvorne datoteke na host fajl sistemu: ");
                        String sourcePath = scanner.nextLine();
                        System.out.print("Unesite RELATIVNU putanju do ciljnog direktorijuma: " + username + "/");
                        String targetPath = Paths.get(userHomePath, scanner.nextLine()).toString();
                        
                        try {
                        	fileManager.uploadFile(sourcePath, targetPath);
                        } catch (Exception e) {
                        	System.out.println("\nGreška: " + e.getMessage());
						}
                        
                        fileManager.displayDirectoryTree(userHomePath);
                        break;

                        
                    case 2:
                        System.out.print("Unesite putanju do datoteke na EFS-u:  " + username + "/");
                        String efsPath = Paths.get(userHomePath, scanner.nextLine()).toString();
                        
                        File sourceFile = new File(efsPath);
                        
                        if (!sourceFile.exists() || !sourceFile.isFile()) {
                            throw new IOException("Datoteka na EFS-u ne postoji.");
                        }
                        
                        System.out.print("Unesite APSOLUTNU putanju za preuzimanje: ");
                        String localPath = scanner.nextLine();
                        
                        File target1 = new File(localPath);
            			if (target1.isDirectory()) {
            				target1 = new File(localPath, sourceFile.getName());
            				if(target1.exists()) {
            					System.out.println("Fajl ili direktorijum vec postoji na lokaciji: " + target1.getAbsolutePath());
            				    break;
            				}
            				
            			}
                        
                        try {
                        	fileManager.downloadFile(efsPath, localPath);
                        } catch (Exception e) {
                        	System.out.println("\nGreška: " + e.getMessage());
                        }
                        
                        break;

                        
                    case 3:
                        System.out.print("Unesite naziv ili relativnu putanju za novi direktorijum: " + username + "/");
                        String newDirPath = Paths.get(userHomePath, scanner.nextLine()).toString();
                        fileManager.createDirectory(newDirPath);
                        fileManager.displayDirectoryTree(userHomePath);
                        break;

                        
                    case 4:
                        System.out.print("Unesite putanju direktorijuma ili datoteke za brisanje: " + username + "/");
                        String delDirPath = Paths.get(userHomePath, scanner.nextLine()).toString();
                        fileManager.deleteContent(delDirPath);
                        fileManager.displayDirectoryTree(userHomePath);
                        break;

                        
                    case 5:
                        System.out.print("Unesite RELATIVNU putanju do fajla u vašem direktorijumu za dijeljenje: " + username + "/");
                        String fileToShare = Paths.get(userHomePath, scanner.nextLine()).toString();
                        System.out.print("Izaberite algoritam za hashiranje (SHA-256, SHA-512, MD5): ");
                        String hashAlgorithm = scanner.nextLine();
                        
                        if (CryptoUtils.verifyIntegrity(fileToShare, hashAlgorithm)) {
                        	System.out.print("Unesite algoritam koji je korišten za šifrovanje fajla (AES, DES, Blowfish): ");
                        	String decryptionAlgorithm = scanner.nextLine().trim();
                        	System.out.print("Unesite ključ za dešifrovanje fajla: ");
                        	String decryptionKeyInput = scanner.nextLine();
                        	byte[] decryptionKey = CryptoUtils.adjustKeyLength(decryptionKeyInput, decryptionAlgorithm);
                        	
                        	File source = new File(fileToShare);
                        	// privremeni fajl
                        	String decryptedFilePath = source.getAbsolutePath() + ".dec";
                        	try {
                        		CryptoUtils.decryptFile(fileToShare, decryptedFilePath, decryptionAlgorithm, decryptionKey);

                        		System.out.print("Unesite korisničko ime kome želite podijeliti datoteku: ");
                        		String user = scanner.nextLine();
                        		FileSharing.shareFile(decryptedFilePath, user);

                        		new File(decryptedFilePath).delete();

                        	} catch (Exception e) {
                        		System.out.println("Greška pri dešifrovanju ili šifrovanju fajla: " + e.getMessage());
                        	}
                        }
                        
                        break;
                        
                        
                    case 6:
                        if (FileSharing.sharedContents()) {

                        	System.out.print("\nDa li želite da preuzmete datoteku? (da/ne): ");
                        	String response = scanner.nextLine().trim().toLowerCase();

                        	if (response.equals("da")) {
                        		System.out.print("Unesite naziv fajla: ");
                        		String fileName = scanner.nextLine().trim();
                            
                        		System.out.print("Unesite putanju gdje želite sačuvati datoteku: ");
                        		String destinationPath = scanner.nextLine().trim();

                        		// Privremeni fajl za dešifrovanje
                        		File tempFile = new File(destinationPath + File.separator + fileName + ".tmp");
                        		
                        		try {
                        			// desifrovanje i cuvanje u privremeni fajl
                                
                        			System.out.println("Dešifrovanje datoteke...");
                        			FileSharing.retrieveFile(username, fileName, tempFile.getAbsolutePath());

                        			Files.move(tempFile.toPath(), Paths.get(destinationPath, fileName.replace(".enc", "")));
                        			System.out.println("Datoteka uspješno preuzeta i dekriptovana na lokaciji: " + destinationPath);

                        		} catch (Exception e) {
                        			System.out.println("Greška pri preuzimanju datoteke: " + e.getMessage());
                        			if (tempFile.exists()) {
                        				tempFile.delete();
                        			}
                        		}
                        	}
                        }
                        break;

                        
                    case 7:
                    	System.out.println("Odjavljivanje.");
                    	return;

                	default:
                        System.out.println("Nepoznata opcija. Pokušajte ponovo.");
                }
            } catch (IOException e) {
                System.out.println("\nGreška: " + e.getMessage());
            }
        }
    }
	
}
