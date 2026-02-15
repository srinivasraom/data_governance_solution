package com.hospital.registration.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Controller to serve API documentation pages.
 * These are public endpoints - no authentication required.
 */
@RestController
public class ApiDocsController {

    private static final Logger logger = LoggerFactory.getLogger(ApiDocsController.class);

    @GetMapping(value = "/docs-test")
    public String test() {
        logger.info("Test endpoint called");
        return "API Docs controller is working!";
    }

    @GetMapping(value = "/docs.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> docs() throws IOException {
        logger.info("Serving docs.html");
        return serveHtml("static/docs.html");
    }

    @GetMapping(value = "/scalar.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> scalar() throws IOException {
        return serveHtml("static/scalar.html");
    }

    @GetMapping(value = "/redoc.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> redoc() throws IOException {
        return serveHtml("static/redoc.html");
    }

    @GetMapping(value = "/rapidoc.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> rapidoc() throws IOException {
        return serveHtml("static/rapidoc.html");
    }

    private ResponseEntity<String> serveHtml(String path) throws IOException {
        Resource resource = new ClassPathResource(path);
        String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(content);
    }
}
