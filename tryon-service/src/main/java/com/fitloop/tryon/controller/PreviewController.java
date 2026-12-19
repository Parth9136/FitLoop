package com.fitloop.tryon.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/tryon/previews")
public class PreviewController {

    @GetMapping(value = "/{name:.+}", produces = "image/svg+xml")
    public ResponseEntity<byte[]> preview(
            @PathVariable String name,
            @RequestParam(defaultValue = "#7B2338") String colour,
            @RequestParam(defaultValue = "M") String size) {
        String safeColour = colour.matches("^#[0-9a-fA-F]{6}$") ? colour : "#7B2338";
        String safeSize = size.replaceAll("[^A-Za-z0-9]", "");
        String safeName = name.replaceAll("[^A-Za-z0-9.-]", "");

        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 520" role="img" aria-label="Try-on preview">
                  <rect width="420" height="520" rx="28" fill="#f4e8e0"/>
                  <circle cx="210" cy="220" r="170" fill="#fff" opacity=".55"/>
                  <path d="M138 58 L210 94 L282 58 L348 112 L314 176 L290 160 L302 452 L118 452 L130 160 L106 176 L72 112 Z" fill="%s"/>
                  <path d="M138 58 Q210 126 282 58" fill="none" stroke="#f3d79a" stroke-width="9"/>
                  <text x="210" y="500" text-anchor="middle" font-family="sans-serif" font-size="20" fill="#6d1f36">%s · AI preview</text>
                </svg>
                """.formatted(safeColour, safeSize.isEmpty() ? "M" : safeSize);

        return ResponseEntity.ok()
                .header("X-Preview-Name", safeName)
                .contentType(MediaType.parseMediaType("image/svg+xml"))
                .body(svg.getBytes(StandardCharsets.UTF_8));
    }
}
