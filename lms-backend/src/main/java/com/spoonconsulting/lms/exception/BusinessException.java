package com.spoonconsulting.lms.exception;

import java.util.List;

// Règle métier non respectée → erreur 400.
// Le champ (facultatif) indique le champ du formulaire concerné : il est renvoyé dans fieldErrors.
// Les détails (facultatifs) sont une liste d'erreurs (ex : import Excel, une erreur par ligne) : renvoyés dans details.
public class BusinessException extends RuntimeException {

    private final String field;
    private final List<String> details;

    public BusinessException(String message) {
        this(null, message);
    }

    public BusinessException(String field, String message) {
        super(message);
        this.field = field;
        this.details = null;
    }

    // Un message général + la liste de toutes les erreurs
    public BusinessException(String message, List<String> details) {
        super(message);
        this.field = null;
        this.details = details;
    }

    public String getField() {
        return field;
    }

    public List<String> getDetails() {
        return details;
    }
}
