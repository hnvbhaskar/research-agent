package com.example.researchagent;

import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Component
public class DocumentStore {

    public record Chunk(String file, String page, String text) {}

    private static final int MAX_CHUNKS = 400;
    private final List<Chunk> chunks = new CopyOnWriteArrayList<>();

    public int add(String file, List<Chunk> newChunks) {
        chunks.removeIf(c -> c.file().equals(file));   // re-upload replaces the old copy
        int added = 0;
        for (Chunk c : newChunks) {
            if (chunks.size() >= MAX_CHUNKS) break;
            chunks.add(c);
            added++;
        }
        return added;
    }

    public Set<String> files() {
        return chunks.stream().map(Chunk::file).collect(Collectors.toCollection(TreeSet::new));
    }

    /** Keyword retrieval: score = how many query terms appear in the chunk. */
    public List<Chunk> search(String query, int k) {
        Set<String> terms = tokens(query);
        if (terms.isEmpty()) return List.of();
        return chunks.stream()
                .map(c -> Map.entry(c, score(terms, c.text())))
                .filter(e -> e.getValue() > 0)
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(k)
                .map(Map.Entry::getKey)
                .toList();
    }

    private static long score(Set<String> terms, String text) {
        String lower = text.toLowerCase();
        return terms.stream().filter(lower::contains).count();
    }

    private static final Set<String> STOP = Set.of("the", "and", "for", "what", "does", "with",
            "this", "that", "from", "are", "was", "how", "who", "which", "about", "into",
            "your", "have", "has", "can", "its", "document", "according");

    static Set<String> tokens(String s) {
        return Arrays.stream(s.toLowerCase().split("[^a-z0-9]+"))
                .filter(w -> w.length() > 2 && !STOP.contains(w))
                .collect(Collectors.toSet());
    }
}