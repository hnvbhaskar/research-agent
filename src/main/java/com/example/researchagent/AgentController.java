package com.example.researchagent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private static final String SYSTEM_PROMPT = """
            You are a careful research assistant.
            - Use webSearch for any fact that could be recent or that you are not sure about.
            - Use today to know the current date.
            - Answer concisely, then list the source URLs you used.
            - If sources disagree or nothing is found, say so instead of guessing.
            - Use saveNote / listNotes only when the user asks to save or show notes.
            - If the user asks about an uploaded document, call searchDocuments first, answer only from the returned passages, and cite them like [file p.N]. If nothing relevant is found, say so instead of guessing.
            """;
    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(AgentController.class);
    private final ChatClient chatClient;

    public AgentController(ChatClient.Builder builder, ResearchTools tools, DocumentTools docTools) {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(tools, docTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                .build();
    }

    public record ChatRequest(String sessionId, String message) {}
    public record ChatResponse(String reply) {}

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String sessionId = (request.sessionId() == null || request.sessionId().isBlank())
                ? "anonymous" : request.sessionId();
        String message = request.message() == null ? "" : request.message().trim();
        if (message.isEmpty()) return new ChatResponse("Please type a question.");
        if (message.length() > 2000) return new ChatResponse("Please keep questions under 2,000 characters.");
        try{
            String reply = chatClient.prompt()
                    .user(message)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                    .call()
                    .content();
            return new ChatResponse(reply);
        } catch (Exception e) {
            log.error("Agent call failed for session {}", sessionId, e);
            return new ChatResponse("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

    }
}
