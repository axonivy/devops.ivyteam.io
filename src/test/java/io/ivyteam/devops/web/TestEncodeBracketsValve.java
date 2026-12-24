package io.ivyteam.devops.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServer;
import org.springframework.web.filter.ForwardedHeaderFilter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

class TestEncodeBracketsValve {

  private WebServer server;

  @BeforeEach
  void beforeEach() {
    var factory = new TomcatServletWebServerFactory(0);
    factory.addConnectorCustomizers(connector -> connector.setProperty("relaxedPathChars", "[]"));
    new EncodeBracketsValve.Customizer().customize(factory);
    server = factory.getWebServer(context -> {
      context.addFilter("forwarded", new ForwardedHeaderFilter(false))
          .addMappingForUrlPatterns(EnumSet.of(DispatcherType.REQUEST), false, "/*");
      context.addServlet("echo", new EchoServlet()).addMapping("/*");
    });
    server.start();
  }

  @AfterEach
  void afterEach() {
    server.stop();
  }

  @Test
  void rawBrackets() throws Exception {
    assertThat(get("/users/renovate[bot]?filter=main%2Cdev"))
        .startsWith("HTTP/1.1 200")
        .contains("https://devops.example.com/users/renovate%5Bbot%5D?filter=main%2Cdev path=/users/renovate[bot]");
  }

  @Test
  void encodedBrackets() throws Exception {
    assertThat(get("/users/renovate%5Bbot%5D"))
        .startsWith("HTTP/1.1 200")
        .contains("https://devops.example.com/users/renovate%5Bbot%5D?null path=/users/renovate[bot]");
  }

  @Test
  void noBrackets() throws Exception {
    assertThat(get("/users/alex%20suter"))
        .startsWith("HTTP/1.1 200")
        .contains("https://devops.example.com/users/alex%20suter?null path=/users/alex suter");
  }

  // java.net.http.HttpClient refuses to send unencoded brackets
  private String get(String path) throws IOException {
    try (var socket = new Socket("localhost", server.getPort())) {
      var request = "GET " + path + " HTTP/1.1\r\n"
          + "Host: localhost\r\n"
          + "X-Forwarded-Proto: https\r\n"
          + "X-Forwarded-Host: devops.example.com\r\n"
          + "Connection: close\r\n\r\n";
      socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
      return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static class EchoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
      response.getWriter().print(request.getRequestURL() + "?" + request.getQueryString()
          + " path=" + request.getPathInfo());
    }
  }
}
