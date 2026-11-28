package com.example.securetask.common;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Refuse les balises HTML (caractères &lt; et &gt;) et les caractères de contrôle (dont l'octet nul).
 * Défense en profondeur contre le XSS stocké et contre les erreurs de base de données
 * (PostgreSQL refuse l'octet 0x00 dans un texte). Ajouté après le scan OWASP ZAP.
 */
@Documented
@Constraint(validatedBy = SafeTextValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeText {

    String message() default "ne doit contenir ni balise HTML (< >) ni caractère de contrôle";

    /** Autorise les retours à la ligne et tabulations (champ texte multi-lignes). */
    boolean multiline() default false;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
