package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.InvitationArtisanService;
import fr.bahi27.application.catalog.InvitationEnvoyable;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * L'administrateur invite un artisan (role ADMIN). Les deux routes /api/auth sont publiques :
 * l'artisan n'a pas encore de compte, le jeton de son lien fait foi.
 */
@RestController
@RequestMapping("/api")
public class InvitationArtisanController {

  private final InvitationArtisanService invitationArtisanService;

  public InvitationArtisanController(InvitationArtisanService invitationArtisanService) {
    this.invitationArtisanService = invitationArtisanService;
  }

  @PostMapping("/admin/invitations")
  @ResponseStatus(HttpStatus.CREATED)
  public InvitationEnvoyable inviter(@Valid @RequestBody InvitationArtisanRequete corps) {
    return invitationArtisanService.inviter(corps.versCommande());
  }

  @PostMapping("/auth/invitation")
  public InvitationArtisanReponse consulter(@Valid @RequestBody JetonInvitationRequete corps) {
    return InvitationArtisanReponse.depuis(invitationArtisanService.consulter(corps.jeton()));
  }

  @PostMapping("/auth/invitation/acceptation")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void accepter(@Valid @RequestBody AcceptationInvitationRequete corps) {
    invitationArtisanService.accepter(corps.jeton(), corps.versCommande());
  }
}
