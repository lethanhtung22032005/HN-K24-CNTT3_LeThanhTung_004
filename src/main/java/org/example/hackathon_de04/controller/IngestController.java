package org.example.hackathon_de04.controller;

import lombok.RequiredArgsConstructor;
import org.example.hackathon_de04.service.RAGService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/ingest-store-info")
@RequiredArgsConstructor
public class IngestController {

    private final RAGService ragService;

    @PostMapping
    public Map<String, String> ingest() {
        return Map.of("message", ragService.ingestSportsComplexInfo());
    }

    @GetMapping
    public Map<String, Object> status() {
        return Map.of("vectorStoreRowCount", ragService.countVectorStore());
    }
}
