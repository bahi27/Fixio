package fr.bahi27.app.configuration;

import fr.bahi27.web.common.RolesInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Applique le controle de role declare par @RolesAutorises sur les routes /api/. */
@Configuration
public class WebConfiguration implements WebMvcConfigurer {

  @Override
  public void addInterceptors(InterceptorRegistry registre) {
    registre.addInterceptor(new RolesInterceptor()).addPathPatterns("/api/**");
  }
}
