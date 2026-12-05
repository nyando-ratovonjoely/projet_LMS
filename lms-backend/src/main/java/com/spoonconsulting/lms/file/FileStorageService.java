package com.spoonconsulting.lms.file;

import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.io.IOException;

// Rangement des PDF sur le disque du serveur (dossier "lms.files.dir").
// C'est le SEUL endroit qui sait où et comment les fichiers sont stockés.
@Service
public class FileStorageService {

    // Nom d'un fichier rangé : un identifiant aléatoire (UUID) + ".pdf"
    private static final String STORED_NAME_PATTERN = "[0-9a-f\\-]{36}\\.pdf";

    private final Path folder;

    // Taille maximum d'un PDF, en Mo (lms.files.max-size-mb)
    private final int maxSizeMb;

    // Le dossier et la taille maximum viennent de application.yaml ; le dossier est créé s'il n'existe pas
    public FileStorageService(@Value("${lms.files.dir}") String dir,
                              @Value("${lms.files.max-size-mb}") int maxSizeMb) {
        this.maxSizeMb = maxSizeMb;
        this.folder = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de créer le dossier des fichiers : " + folder, e);
        }
    }

    // ---------- ENVOI ----------

    // Vérifie le PDF, le range sous un nom aléatoire, et renvoie son adresse
    public UploadedFileDto storePdf(MultipartFile file) {
        // Règle 1 : un fichier doit être envoyé
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please choose a PDF file");
        }

        // Le nom d'origine (sans chemin), pour l'afficher
        String originalName = file.getOriginalFilename() == null
                ? "document.pdf"
                : Paths.get(file.getOriginalFilename()).getFileName().toString();

        // Règle 2 : extension .pdf
        if (!originalName.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("Only PDF files are accepted");
        }

        // Règle 3 : taille maximum (configuration)
        if (file.getSize() > maxSizeMb * 1024L * 1024L) {
            throw new BusinessException("The file is too large (" + maxSizeMb + " MB maximum)");
        }

        // Règle 4 : le contenu doit vraiment être un PDF (signature "%PDF-")
        if (!hasPdfSignature(file)) {
            throw new BusinessException("This file is not a valid PDF");
        }

        // Rangement sous un nom aléatoire (pas de collision, adresse impossible à deviner)
        String storedName = UUID.randomUUID() + ".pdf";
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, folder.resolve(storedName));
        } catch (IOException e) {
            throw new IllegalStateException("Erreur lors de l'enregistrement du fichier", e);
        }

        return new UploadedFileDto("/files/" + storedName, originalName, "PDF", file.getSize());
    }

    // ---------- LECTURE ----------

    // Renvoie le PDF demandé (erreur 404 s'il n'existe pas)
    public Resource loadPdf(String storedName) {
        // Sécurité : seul un nom au format "uuid.pdf" est accepté (pas de "../", pas d'autre fichier)
        if (!storedName.matches(STORED_NAME_PATTERN)) {
            throw new ResourceNotFoundException("File", storedName);
        }
        Path path = folder.resolve(storedName);
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("File", storedName);
        }
        return new FileSystemResource(path);
    }

    // Contenu d'un PDF à partir de son adresse (ex : "/files/3f2a....pdf"), pour l'envoyer à l'IA
    public byte[] readPdf(String fileUrl) {
        String storedName = fileUrl.substring(fileUrl.lastIndexOf('/') + 1);
        try {
            return loadPdf(storedName).getContentAsByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Erreur lors de la lecture du fichier " + storedName, e);
        }
    }

    // ---------- UTILITAIRE ----------

    // Un vrai PDF commence toujours par les 5 caractères "%PDF-"
    private boolean hasPdfSignature(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(5);
            return new String(header, StandardCharsets.US_ASCII).equals("%PDF-");
        } catch (IOException e) {
            return false;
        }
    }
}