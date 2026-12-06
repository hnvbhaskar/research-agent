package com.example.researchagent;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docs")
public class DocumentController {

    private final DocumentStore store;

    public DocumentController(DocumentStore store) {
        this.store = store;
    }

    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws Exception {
        String name = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
        byte[] bytes = file.getBytes();

        List<Document> pages;
        if (name.toLowerCase().endsWith(".pdf")) {
            var resource = new ByteArrayResource(bytes) {
                @Override public String getFilename() { return name; }
            };
            pages = new PagePdfDocumentReader(resource).get();
        } else if (name.matches("(?i).*\\.(txt|md|csv)$")) {
            pages = List.of(new Document(new String(bytes, StandardCharsets.UTF_8)));
        } else {
            return Map.of("error", "Only .pdf, .txt, .md or .csv files are supported");
        }

        List<Document> pieces = new TokenTextSplitter().apply(pages);
        List<DocumentStore.Chunk> chunks = pieces.stream()
                .filter(d -> d.getText() != null && !d.getText().isBlank())
                .map(d -> new DocumentStore.Chunk(name,
                        String.valueOf(d.getMetadata().getOrDefault("page_number", "-")),
                        d.getText()))
                .toList();

        int added = store.add(name, chunks);
        return Map.of("file", name, "chunks", added);
    }

    @GetMapping
    public Object list() {
        return store.files();
    }
}