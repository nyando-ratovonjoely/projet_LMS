package com.spoonconsulting.lms.exception;

// Règle métier non respectée → erreur 400.
// Le champ (facultatif) indique le champ du formulaire concerné : il est renvoyé dans fieldErrors.
public class BusinessException extends RuntimeException {

    private final String field;

    public BusinessException(String message) {
        this(null, message);
    }

    public BusinessException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
