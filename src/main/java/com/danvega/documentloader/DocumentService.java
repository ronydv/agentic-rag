package com.danvega.documentloader;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chroma.vectorstore.ChromaVectorStore;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class DocumentService {
    private static final Logger logger = LoggerFactory.getLogger(DocumentService.class);

    private final ChromaVectorStore vectorStore;
    private final EmbeddingModel embeddingModel;

    @Value("${documents.path:classpath:documents/*.md}")
    private String documentsPath;

    @Tool(name = "search_documentation",
            description = "Search through documentation and markdown files for relevant information")
    public String searchDocumentation(String query) {
        logger.info("Searching documentation for: {}", query);

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(5)
                .similarityThreshold(0.7)
                .build();

        List<Document> results = vectorStore.similaritySearch(searchRequest);

        if (results.isEmpty()) {
            return "No relevant documentation found for: " + query;
        }

        return results.stream()
                .map(doc -> String.format("Source: %s\nContent: %s\n---",
                        doc.getMetadata().get("source"),
                        doc.getText()))
                .collect(Collectors.joining("\n\n"));
    }

    @Tool(name = "get_document_summary",
            description = "Get a summary of available documentation topics")
    public String getDocumentSummary() {
        logger.info("Fetching document summary");

        SearchRequest searchRequest = SearchRequest.builder()
                .query("overview summary")
                .topK(10)
                .build();

        List<Document> allDocs = vectorStore.similaritySearch(searchRequest);

        return allDocs.stream()
                .map(doc -> (String) doc.getMetadata().getOrDefault("source", "Unknown"))
                .distinct()
                .collect(Collectors.joining(", "));
    }

    /**
     * Load a single markdown file
     * @param filePath Absolute path to the .md file
     * @return true if successfully loaded
     */
    public boolean loadSingleDocument(String filePath) {
        try {
            logger.info("Loading single document from: {}", filePath);

            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource resource = resolver.getResource("file:" + filePath);

            if (!resource.exists()) {
                logger.error("File not found: {}", filePath);
                return false;
            }

            if (!filePath.toLowerCase().endsWith(".md")) {
                logger.error("File is not a markdown file: {}", filePath);
                return false;
            }

            loadDocument(resource);
            logger.info("Successfully loaded document: {}", filePath);
            return true;

        } catch (Exception e) {
            logger.error("Failed to load document from: {}", filePath, e);
            return false;
        }
    }

    /**
     * Load all markdown files recursively from a directory
     * @param directoryPath Absolute path to directory
     * @return Number of documents successfully loaded
     */
    public int loadDocumentsRecursively(String directoryPath) {
        try {
            logger.info("Loading documents recursively from: {}", directoryPath);

            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

            // Use ** for recursive directory search
            String pattern = directoryPath.endsWith("/")
                    ? directoryPath + "**/*.md"
                    : directoryPath + "/**/*.md";

            Resource[] resources = resolver.getResources("file:" + pattern);

            logger.info("Found {} markdown files (including subdirectories)", resources.length);

            int successCount = 0;
            for (Resource resource : resources) {
                try {
                    loadDocument(resource);
                    successCount++;
                } catch (Exception e) {
                    logger.error("Failed to load resource: {}", resource.getFilename(), e);
                }
            }

            logger.info("Successfully loaded {} out of {} documents", successCount, resources.length);
            return successCount;

        } catch (Exception e) {
            logger.error("Failed to load documents from directory: {}", directoryPath, e);
            return 0;
        }
    }

    private void loadDocument(Resource resource) throws IOException {
        String filename = resource.getFilename();
        logger.info("Processing document: {}", filename);

        TextReader reader = new TextReader(resource);
        List<Document> documents = reader.get();

        // Add metadata
        documents.forEach(doc -> {
            doc.getMetadata().put("source", filename);
            doc.getMetadata().put("type", "markdown");
            try {
                doc.getMetadata().put("path", resource.getFile().getAbsolutePath());
            } catch (IOException e) {
                logger.warn("Could not get absolute path for: {}", filename);
            }
        });

        // Split documents into chunks for better retrieval
        TokenTextSplitter splitter = new TokenTextSplitter();
        List<Document> chunks = splitter.apply(documents);

        // Add to vector store
        vectorStore.add(chunks);

        logger.info("Added {} chunks from {}", chunks.size(), filename);
    }

    // Helper method to manually add documents if needed
    public void addDocument(String content, String source) {
        Document doc = new Document(content);
        doc.getMetadata().put("source", source);
        doc.getMetadata().put("type", "manual");

        TokenTextSplitter splitter = new TokenTextSplitter();
        List<Document> chunks = splitter.apply(List.of(doc));

        vectorStore.add(chunks);
        logger.info("Added manual document: {}", source);
    }

    // Helper to clear the vector store if needed for testing
    public void clearVectorStore() {
        // Note: ChromaVectorStore doesn't have a direct clear method
        // You may need to delete the collection and recreate it
        logger.warn("Vector store clear operation - implementation depends on Chroma version");
    }
}