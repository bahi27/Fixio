package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

class Bahi27ApplicationTest {

  @Test
  void laClassePrincipaleScanneTousLesModules() {
    SpringBootApplication annotation =
        Bahi27Application.class.getAnnotation(SpringBootApplication.class);

    assertThat(annotation).isNotNull();
    assertThat(annotation.scanBasePackages()).containsExactly("fr.bahi27");
  }
}
