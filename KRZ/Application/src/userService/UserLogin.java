package userService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Scanner;

import fileService.DirectoryManager;
import fileService.FileSharing;
import utils.LoginOptions;
import utils.CertificateUtils;
import utils.CryptoUtils; 

public class UserLogin {
	
	private String currentDir = System.getProperty("user.dir");
	private String databasePath = currentDir + File.separator + ".." + File.separator + "database.txt";
    private String homePath = currentDir + File.separator + ".." + File.separator + "Directoriums";

    private String username = "", password = "";
    
    public void loginUser() throws Exception {
        Scanner scanner = new Scanner(System.in);
        
        while(username.length() == 0) {
        	System.out.print("Unesite korisničko ime: ");
        	username = scanner.nextLine();
        }
        
        while(password.length() == 0) {
        	System.out.print("Unesite lozinku: ");
        	password = scanner.nextLine();
        }
        
        if (validateUser(username, password)) {
        	CertificateUtils validator = new CertificateUtils();
            if (validator.validateCertificate(username)) {
                System.out.println("\nPrijava uspješna! Dobrodošli, " + username + ".");
                
                DirectoryManager fileManager = new DirectoryManager();
                FileSharing fileShare = new FileSharing();
                
                String userHomePath = Paths.get(homePath, username).toString();
                fileManager.displayDirectoryTree(userHomePath);

                LoginOptions.displayOptions(username, userHomePath, fileManager, fileShare);
                
            } else {
                System.err.println("\nSertifikat nije validan.");
            }
        } else {
            System.err.println("\nNeispravno korisničko ime ili lozinka.");
        }
       
    }

    private boolean validateUser(String username, String password) {
        String passwordHash = CryptoUtils.hashPassword(password);

        try (Scanner fileScanner = new Scanner(new File(databasePath))) {
            while (fileScanner.hasNextLine()) {
                String[] userData = fileScanner.nextLine().split(";");
                if (userData.length >= 2 && userData[0].equals(username) && userData[1].equals(passwordHash)) {
                    return true;
                }
            }
        } catch (IOException e) {
            System.out.println("Greška pri čitanju baze podataka: " + e.getMessage());
        }

        return false;
    }
    
    
}
