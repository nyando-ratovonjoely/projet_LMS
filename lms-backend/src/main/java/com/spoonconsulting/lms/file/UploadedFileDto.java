package com.spoonconsulting.lms.file;

// Ce que l'on renvoie après l'envoi d'un PDF :
// fileUrl = l'adresse pour l'ouvrir (à enregistrer dans la pièce jointe)
public record UploadedFileDto(
        String fileUrl,
        String name,
        String fileExtension,
        long size
) {
}