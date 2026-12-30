package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.InvitationArtisan;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Invitations en memoire. */
public class FakeInvitationArtisanRepository implements InvitationArtisanRepository {

  private final List<InvitationArtisan> invitations = new ArrayList<>();

  @Override
  public InvitationArtisan sauvegarder(InvitationArtisan invitation) {
    invitations.add(invitation);
    return invitation;
  }

  @Override
  public Optional<InvitationArtisan> trouverParEmpreinte(String empreinte) {
    return invitations.stream().filter(i -> i.empreinte().equals(empreinte)).findFirst();
  }

  @Override
  public void supprimerParSiret(String numeroSiret) {
    invitations.removeIf(i -> i.numeroSiret().equals(numeroSiret));
  }

  @Override
  public void supprimerExpirees(Instant maintenant) {
    invitations.removeIf(i -> i.estExpiree(maintenant));
  }
}
