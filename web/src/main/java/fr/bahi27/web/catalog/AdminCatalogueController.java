package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.CatalogueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administration du catalogue : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin")
public class AdminCatalogueController {

  private final CatalogueService catalogueService;

  public AdminCatalogueController(CatalogueService catalogueService) {
    this.catalogueService = catalogueService;
  }

  @PostMapping("/categories")
  @ResponseStatus(HttpStatus.CREATED)
  public CategorieReponse creerCategorie(@Valid @RequestBody CategorieRequete corps) {
    return CategorieReponse.depuis(
        catalogueService.creerCategorie(corps.nom(), corps.description()));
  }

  @PutMapping("/categories/{categorieId}")
  public CategorieReponse modifierCategorie(
      @PathVariable Long categorieId, @Valid @RequestBody CategorieRequete corps) {
    return CategorieReponse.depuis(
        catalogueService.modifierCategorie(categorieId, corps.nom(), corps.description()));
  }

  @PostMapping("/specialites")
  @ResponseStatus(HttpStatus.CREATED)
  public SpecialiteReponse creerSpecialite(@Valid @RequestBody CreationSpecialiteRequete corps) {
    return SpecialiteReponse.depuis(
        catalogueService.creerSpecialite(corps.categorieId(), corps.nom(), corps.description()));
  }

  @PutMapping("/specialites/{specialiteId}")
  public SpecialiteReponse modifierSpecialite(
      @PathVariable Long specialiteId, @Valid @RequestBody ModificationSpecialiteRequete corps) {
    return SpecialiteReponse.depuis(
        catalogueService.modifierSpecialite(specialiteId, corps.nom(), corps.description()));
  }
}
