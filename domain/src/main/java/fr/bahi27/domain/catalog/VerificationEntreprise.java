package fr.bahi27.domain.catalog;

/**
 * Controle d'un SIRET aupres d'un registre public. L'implementation ne leve jamais d'exception pour
 * une panne du registre : elle repond {@link ResultatAnnuaire#NON_CONTROLE}.
 */
@FunctionalInterface
public interface VerificationEntreprise {

  ResultatAnnuaire verifier(String numeroSiret);
}
