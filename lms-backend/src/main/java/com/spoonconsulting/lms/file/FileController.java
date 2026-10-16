package com.spoonconsulting.lms.file;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Import des PDF : envoyer un fichier, puis l'ouvrir par son adresse
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    // POST /api/files (envoi "multipart", champ "file") → range le PDF et renvoie son adresse
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UploadedFileDto upload(@RequestParam("file") MultipartFile file) {
        return fileStorageService.storePdf(file);
    }

    // GET /api/files/3f2a....pdf → ouvre le PDF dans le navigateur
    @GetMapping("/{storedName}")
    public ResponseEntity<Resource> open(@PathVariable String storedName) {
        Resource pdf = fileStorageService.loadPdf(storedName);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(pdf);
    }
}