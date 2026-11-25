package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue en lecture : ouvert a tous car aucune donnee personnelle n'y figure. */
@RestController
@RequestMapping("/api")
public class CatalogueController {

  private final CatalogueService catalogueService;

  public CatalogueController(CatalogueService catalogueService) {
    this.catalogueService = catalogueService;
  }

  @GetMapping("/categories")
  public PageReponse<CategorieReponse> listerCategories(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        catalogueService.listerCategories(pageRequete), pageRequete, CategorieReponse::depuis);
  }

  @GetMapping("/specialites")
  public PageReponse<SpecialiteReponse> listerSpecialites(
      @RequestParam(required = false) Long categorieId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        catalogueService.listerSpecialites(categorieId, pageRequete),
        pageRequete,
        SpecialiteReponse::depuis);
  }
}
