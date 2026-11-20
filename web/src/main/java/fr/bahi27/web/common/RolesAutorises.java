package fr.bahi27.web.common;

import fr.bahi27.domain.user.Role;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Roles autorises sur un endpoint ; sans annotation, tout utilisateur authentifie passe. */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RolesAutorises {

  Role[] value();
}
