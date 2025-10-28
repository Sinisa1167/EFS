package utils;

import java.io.File;
import java.io.FileInputStream;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.cert.CRL;

public class CertificateUtils {

	private String currentDir = System.getProperty("user.dir");
	private String certificatesFolder = currentDir + File.separator + ".." + File.separator + "Certificates" + File.separator + "certs" + File.separator;
    private String caCertificateFile = currentDir + File.separator + ".." + File.separator + "Certificates" + File.separator + "ca.crt" ;
	private String crlPath = currentDir + File.separator + ".." + File.separator + "Certificates" + File.separator + "crl" + File.separator;

    public boolean validateCertificate(String username) {
        // Pretpostavljamo da sertifikat ima naziv korisnicko ime + ".crt"
        File certificateFile = new File(certificatesFolder + username + ".crt");

        if (certificateFile.exists()) {
            try {
                CertificateFactory certFactory = CertificateFactory.getInstance("X.509");
                X509Certificate certificate = (X509Certificate) certFactory.generateCertificate(new FileInputStream(certificateFile));

                // Provjeravamo validnost sertifikata, da li je izdao nas CA i da li je povucen.
                if (isCertificateValid(certificate)) {
                    return true;
                }
            } catch (Exception e) {
                System.out.println("Greška pri validaciji sertifikata: " + e.getMessage());
            }
        } else {
            System.out.println("Sertifikat za korisnika '" + username + "' nije pronađen.");
        }

        return false;
    }

    private boolean isCertificateValid(X509Certificate certificate) {
        try {
            certificate.checkValidity();
        } catch (Exception e) {
            System.out.println("Sertifikat nije važeći: " + e.getMessage());
            return false;
        }

        if (!isCertificateIssuedByCA(certificate)) {
            System.out.println("Sertifikat nije izdao odgovarajući CA.");
            return false;
        }

        if (isCertificateRevoked(certificate)) {
            return false;
        }

        return true;
    }

    private boolean isCertificateIssuedByCA(X509Certificate certificate) {
        try {
            CertificateFactory certFactory = CertificateFactory.getInstance("X.509");
            X509Certificate caCertificate = (X509Certificate) certFactory.generateCertificate(new FileInputStream(caCertificateFile));

            if (certificate.getIssuerX500Principal().equals(caCertificate.getSubjectX500Principal())) {
                return true;
            }
        } catch (Exception e) {
            System.out.println("Greška pri proveri CA: " + e.getMessage());
        }
        return false;
    }

    private boolean isCertificateRevoked(X509Certificate certificate) {
        File crlDir = new File(crlPath);

        if (!crlDir.exists() || !crlDir.isDirectory()) {
            System.out.println("CRL folder nije pronađen.");
            return false;
        }

        File[] crlFiles = crlDir.listFiles((dir, name) -> name.endsWith(".crl"));

        if (crlFiles == null || crlFiles.length == 0) {
            return false; // Ako nema CRL fajlova, smatramo da sertifikat nije povučen
        }

        for (File crlFile : crlFiles) {
            try (FileInputStream crlInputStream = new FileInputStream(crlFile)) {
                CertificateFactory certFactory = CertificateFactory.getInstance("X.509");
                CRL crl = certFactory.generateCRL(crlInputStream);

                if (crl.isRevoked(certificate)) {
                    System.out.println("\nSertifikat je povučen u CRL fajlu: " + crlFile.getName());
                    return true;
                }
            } catch (Exception e) {
                System.out.println("Greška pri proveri CRL fajla " + crlFile.getName() + ": " + e.getMessage());
            }
        }

        return false;
    }
    
}
