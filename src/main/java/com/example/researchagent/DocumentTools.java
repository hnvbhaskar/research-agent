package com.example.researchagent;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class DocumentTools {

    private final DocumentStore store;

    public DocumentTools(DocumentStore store) {
        this.store = store;
    }

    @Tool(description = "Search the user's uploaded documents (PDF or text). Use it whenever the question "
            + "is about an uploaded file, report, policy or 'the document'. Returns the most relevant "
            + "passages, each labelled [file p.N]; cite those labels in the answer.")
    public String searchDocuments(@ToolParam(description = "keywords or the question to look up") String query) {
        var hits = store.search(query, 4);
        if (hits.isEmpty()) {
            return store.files().isEmpty() ? "No documents uploaded yet."
                    : "No matching passage found in: " + store.files();
        }
        StringBuilder sb = new StringBuilder();
        for (var c : hits) {
            String t = c.text().length() > 1200 ? c.text().substring(0, 1200) + "..." : c.text();
            sb.append('[').append(c.file()).append(" p.").append(c.page()).append("]\n")
                    .append(t).append("\n\n");
        }
        return sb.toString();
    }

    @Tool(description = "List the names of the documents the user has uploaded.")
    public String listDocuments() {
        var files = store.files();
        return files.isEmpty() ? "No documents uploaded yet." : String.join(", ", files);
    }
}