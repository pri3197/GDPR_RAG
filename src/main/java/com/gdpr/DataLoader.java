package com.gdpr;

import jakarta.annotation.PostConstruct;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component

public class DataLoader implements CommandLineRunner {
    @Value("classpath:/GDPR.pdf")
    private Resource resourcePdf;

    private final VectorStore vectorStore;
    private final JdbcClient jdbcClient;
    public DataLoader(VectorStore vectorStore, JdbcClient jdbcClient) {
        this.vectorStore = vectorStore;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void run (String... args){
        Integer count = jdbcClient.sql("SELECT COUNT(*) from vector_store")
                .query(Integer.class).single();

        System.out.println("No of records: " + count);

        if(count==0){
            System.out.println("Loading GDPR");
            // Limit to just the first page for testing
            PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                    .withPagesPerDocument(1) // Just 1 page!
                    .build();

            PagePdfDocumentReader reader = new PagePdfDocumentReader(resourcePdf, config);
            var documents = reader.get();
            var limitedDocs = reader.get().stream().limit(3).toList();
            // Split it
            var textSplitter = new TokenTextSplitter();
            var chunks = textSplitter.apply(limitedDocs);

            System.out.println("Processing " + chunks.size() + " chunks...");

            // This is where it was hanging
            vectorStore.accept(chunks);

            System.out.println("App is ready to accept request");
        }
    }



}
