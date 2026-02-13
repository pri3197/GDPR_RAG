package com.gdpr;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class GDPRFetchController {
    private final VectorStore vectorStore;
    private final ChatModel chatModel;

    private String prompt = """
            Your task is to answer the questions based on GDPR.Use
             Document section to give appropriate answers. 
             If unsure or if you don't know th answer or info not found in Document Section, say you do not know it.
            
            QUESTION:
            {input}
            
            DOCUMENTS:
            {documents}
            
            """;
    public GDPRFetchController(ChatModel  chatModel, VectorStore vectorStore) {
        this.chatModel = chatModel;
        this.vectorStore = vectorStore;
    }

    @GetMapping("/")
    public String getChatModel(@RequestParam(value = "question", defaultValue = "What is GDPR?") String question) {
        PromptTemplate promptTemplate = new PromptTemplate(prompt);
        Map<String, Object> promptsParams = new HashMap<>();
        promptsParams.put("input", question);
        promptsParams.put("documents", findSimilarData(question));

        // Correct way to extract just the text response
        return chatModel.call(promptTemplate.create(promptsParams))
                .getResult()
                .getOutput()
                .getText();
    }

    private String findSimilarData(String question) {
        // 1. Use the Builder for SearchRequest
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(1) // Recommended for context window size
                .build();

        // 2. Perform the search
        List<Document> documentList = vectorStore.similaritySearch(searchRequest);

        // 3. Use getText() to extract content
        return documentList.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));
    }
}
