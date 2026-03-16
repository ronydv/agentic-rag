package com.danvega.documentloader;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    /**
     * Load a single markdown file
     * POST /api/documents/load-single
     * Body: { "filePath": "/absolute/path/to/document.md" }
     */
    @PostMapping("/load-single")
    public ResponseEntity<Map<String, Object>> loadSingleDocument(@RequestBody LoadSingleRequest request) {
        boolean success = documentService.loadSingleDocument(request.filePath());

        if (success) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Document loaded successfully",
                    "filePath", request.filePath()
            ));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to load document. Check if file exists and is a .md file",
                            "filePath", request.filePath()
                    ));
        }
    }

    /**
     * Load all markdown files recursively from a directory
     * POST /api/documents/load-directory
     * Body: { "directoryPath": "/absolute/path/to/directory" }
     * This will find all .md files in the directory and ALL subdirectories
     */
    @PostMapping("/load-directory")
    public ResponseEntity<Map<String, Object>> loadDirectory(@RequestBody LoadDirectoryRequest request) {
        int loaded = documentService.loadDocumentsRecursively(request.directoryPath());

        if (loaded > 0) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", String.format("Loaded %d documents recursively", loaded),
                    "documentsLoaded", loaded,
                    "directory", request.directoryPath()
            ));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "success", false,
                            "message", "No documents loaded. Check if directory exists and contains .md files",
                            "directory", request.directoryPath()
                    ));
        }
    }

    /**
     * Add document content directly
     * POST /api/documents/add-content
     * Body: { "content": "document text", "source": "filename.md" }
     */
    @PostMapping("/add-content")
    public ResponseEntity<Map<String, Object>> addContent(@RequestBody AddContentRequest request) {
        try {
            documentService.addDocument(request.content(), request.source());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Document added successfully",
                    "source", request.source()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Error adding document: " + e.getMessage()
                    ));
        }
    }

    /**
     * Test search functionality
     * GET /api/documents/search?query=your+search+query
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(@RequestParam String query) {
        try {
            String results = documentService.searchDocumentation(query);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "query", query,
                    "results", results
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Error searching documents: " + e.getMessage()
                    ));
        }
    }

    /**
     * Get summary of loaded documents
     * GET /api/documents/summary
     */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        try {
            String summary = documentService.getDocumentSummary();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "summary", summary
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Error getting summary: " + e.getMessage()
                    ));
        }
    }

    // Request DTOs
    public record LoadSingleRequest(String filePath) {}
    public record LoadDirectoryRequest(String directoryPath) {}
    public record AddContentRequest(String content, String source) {}
}