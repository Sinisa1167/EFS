package test;

import java.util.Scanner;
import userService.*;


public class TestClass {
	
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            System.out.println("\nDobrodošli u EFS sistem!\n");
            System.out.println("1. Registracija korisnika");
            System.out.println("2. Prijava korisnika");
            System.out.println("3. Izlaz");
            System.out.print("\nIzaberite opciju: ");

            try {
            	
                int choice = Integer.parseInt(scanner.nextLine());

                switch (choice) {
                	case 1: {
                		UserRegister registration = new UserRegister();
                		registration.registerUser();
                		break;
                	}
                	case 2: {
                		UserLogin login = new UserLogin();
                		login.loginUser();
                		break;
                	}
                	case 3: {
                		System.out.println("Izlaz.");
                		return;
                	}
                	default: {
                		System.out.println("Nepoznata opcija, pokušajte ponovo.");
                		break;
                	} 
                }
            } catch (NumberFormatException e) {
                System.out.println("Neispravan unos. Unesite broj između 1 i 3.");
            }
        }
    }
}
