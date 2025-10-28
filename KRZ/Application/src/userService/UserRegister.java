package userService;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Scanner;
import utils.CryptoUtils;

public class UserRegister {

	private String currentDir = System.getProperty("user.dir");
	private String certificatesFolder = currentDir + File.separator + ".." + File.separator + "Certificates" + File.separator;
	private String databasePath = currentDir + File.separator + ".." + File.separator + "database.txt";
	private String homePath = currentDir + File.separator + ".." + File.separator + "Directoriums";

    public void registerUser() {
        Scanner scanner = new Scanner(System.in);

        String username = getMandatoryInput(scanner, "Unesite korisničko ime: ");
        try {
			if (isUserExists(username)) {
			    System.out.println("Korisničko ime '" + username + "' već postoji.");
			    System.out.print("Da li želite da pokušate ponovo? (da/ne): ");
			    String response = scanner.nextLine().trim().toLowerCase();

			    if (response.equals("ne")) {
			        System.out.println("Registracija prekinuta.");
			        return;
			    } else {
			        registerUser();
			        return;
			    }
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
        
        String password = getMandatoryInput(scanner, "Unesite lozinku: ");
        
        System.out.println("\nUnesite dodatne informacije potrebne za izdavanje Vašeg sertifikata: ");

        String countryName = getMandatoryInput(scanner, "Unesite naziv zemlje (countryName): ");
        String stateOrProvinceName = getMandatoryInput(scanner, "Unesite naziv države/provincije (stateOrProvinceName): ");
        String cityName = getMandatoryInput(scanner, "Unesite naziv grada (localityName): ");
        String organizationName = getMandatoryInput(scanner, "Unesite naziv organizacije (organizationName): ");
        String organizationalUnitName = getMandatoryInput(scanner, "Unesite naziv organizacione jedinice (organizationalUnitName): ");
        String commonName = getMandatoryInput(scanner, "Unesite ime (commonName): ");
        String emailAddress = getMandatoryInput(scanner, "Unesite email adresu (emailAddress): ");
        
        
        try {
            if (register(username, password, countryName, stateOrProvinceName, cityName, organizationName, organizationalUnitName, commonName, emailAddress)) { // certificatePath
            	System.out.println("Korisnik je registrovan! Možete se prijaviti nakon izdavanja sertifikata!");
            } else {
                System.out.println("Registracija nije uspjela.");
            }
        } catch (IOException e) {
            System.out.println("Greška pri registraciji: " + e.getMessage());
        }
    }

    public boolean register(String username, String password, String countryName, String stateOrProvinceName, String cityName, String organizationName, String organizationalUnitName, String commonName, String emailAddress) throws IOException { //, String certificatePath
  
        String passwordHash = CryptoUtils.hashPassword(password);
        try (FileWriter writer = new FileWriter(databasePath, true)) {
            writer.write(username + ";" + passwordHash + "\n");
        }
        
        File userDirectory = Paths.get(homePath, username).toFile();
        if (!userDirectory.exists()) {
            if (userDirectory.mkdir()) {
                System.out.println("\nDirektorijum za korisnika '" + username + "' je kreiran.");
            } else {
                System.out.println("Greška pri kreiranju direktorijuma korisnika.");
                return false;
            }
        }
        
       try {
			CryptoUtils.generateKeyPair(username);
		} catch (Exception e) {
			System.out.println("Greška pri kreiranju para ključeva za korisnika:" + e.getMessage());
		}
        
        
        
        String csrContent = generateCSRContent(username, countryName, stateOrProvinceName, cityName, organizationName, organizationalUnitName, commonName, emailAddress);
        String csrFilePath = certificatesFolder + "ZAHTJEVI.txt";
        try (FileWriter writer = new FileWriter(csrFilePath, true)) {
            writer.write(csrContent + "\n\n");
		}

        return true;
        
    }
    
    private String getMandatoryInput(Scanner scanner, String info) {
        String input = "";
        while (input.trim().isEmpty()) {
            System.out.print(info);
            input = scanner.nextLine();
            if (input.trim().isEmpty()) {
                System.out.println("Pokušajte ponovo.");
            }
        }
        return input;
    }
    
    private boolean isUserExists(String username) throws IOException {
        File databaseFile = new File(databasePath);

        if (!databaseFile.exists()) {
            return false;
        }

        Scanner scanner = new Scanner(databaseFile);
        while (scanner.hasNextLine()) {
            String[] userData = scanner.nextLine().split(";");
            if (userData[0].equals(username)) {
                return true;
            }
        }

        return false;
    }

    private String generateCSRContent(String username, String countryName, String stateOrProvinceName, String cityName, String organizationName, String organizationalUnitName, String commonName, String emailAddress) {
        return "-----BEGIN  '" + username + "'  CERTIFICATE REQUEST-----\n"
                + "Country Name: " + countryName + "\n"
                + "State or Province Name: " + stateOrProvinceName + "\n"
                + "City: " + cityName + "\n"
                + "Organization Name: " + organizationName + "\n"
                + "Organizational Unit Name: " + organizationalUnitName + "\n"
                + "Common Name: " + commonName + "\n"
                + "Email Address: " + emailAddress + "\n"
                + "Kljuc: private/" +username + ".key\n"
                + "-----END CERTIFICATE REQUEST-----";
    }

}
