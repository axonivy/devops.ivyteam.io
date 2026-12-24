package io.ivyteam.devops.web;

import java.io.IOException;

import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;
import org.springframework.boot.tomcat.ConfigurableTomcatWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;

/**
 * Browsers send [ and ] unencoded in the path, e.g. /users/renovate[bot].
 * Spring's ForwardedHeaderFilter rejects such URIs, so encode them before any
 * filter runs. Tomcat only lets them through because of
 * server.tomcat.relaxed-path-chars.
 */
class EncodeBracketsValve extends ValveBase {

  EncodeBracketsValve() {
    super(true);
  }

  @Override
  public void invoke(Request request, Response response) throws IOException, ServletException {
    var uri = request.getRequestURI();
    if (uri != null && (uri.contains("[") || uri.contains("]"))) {
      var encoded = uri.replace("[", "%5B").replace("]", "%5D");
      request.getCoyoteRequest().requestURI().setString(encoded);
    }
    getNext().invoke(request, response);
  }

  @Component
  static class Customizer implements WebServerFactoryCustomizer<ConfigurableTomcatWebServerFactory> {

    @Override
    public void customize(ConfigurableTomcatWebServerFactory factory) {
      factory.addEngineValves(new EncodeBracketsValve());
    }
  }
}
