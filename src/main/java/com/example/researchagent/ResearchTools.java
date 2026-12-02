package com.example.researchagent;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ResearchTools {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final List<String> notes = new CopyOnWriteArrayList<>();
    private final String tavilyKey;

    public ResearchTools(@Value("${tavily.api-key:}") String tavilyKey) {
        this.tavilyKey = tavilyKey;
    }

    @Tool(description = "Search the web for current facts, news and sources. "
            + "Returns JSON with titles, URLs and content snippets. "
            + "Use it for anything that may have changed recently.")
    public String webSearch(@ToolParam(description = "A short search query") String query) {
        if (tavilyKey.isBlank()) {
            return "Error: TAVILY_API_KEY is not set, so web search is unavailable.";
        }
        String body = "{\"query\":\"" + escape(query) + "\",\"max_results\":5}";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.tavily.com/search"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + tavilyKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return "Search failed: HTTP " + response.statusCode();
            }
            String json = response.body();
            return json.length() > 6000 ? json.substring(0, 6000) : json;   // keep context small
        } catch (Exception e) {
            return "Search failed: " + e.getMessage();                      // never crash the agent loop
        }
    }

    @Tool(description = "Get today's date (UTC). Use it to judge how recent information is.")
    public String today() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    @Tool(description = "Save a short research note so it can be listed later.")
    public String saveNote(@ToolParam(description = "Note title") String title,
                           @ToolParam(description = "Note text, at most a few sentences") String text) {
        if (notes.size() >= 50) {
            return "Note limit reached (50).";
        }
        notes.add(title + ": " + text);
        return "Saved note '" + title + "'. Total notes: " + notes.size();
    }

    @Tool(description = "List all saved research notes.")
    public String listNotes() {
        return notes.isEmpty() ? "No notes yet." : String.join("\n", notes);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }
}
