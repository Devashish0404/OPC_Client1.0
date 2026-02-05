package com.opc.client.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Configuration
public class ErrorHandlerConfiguration {
    
    private static final Logger logger = LoggerFactory.getLogger(ErrorHandlerConfiguration.class);
    private static final AtomicBoolean errorReportInitialized = new AtomicBoolean(false);
    private static File errorReportFile;
    
    @Bean
    public ErrorReportService errorReportService() {
        return new ErrorReportService();
    }
    
    public static class ErrorReportService {
        private static final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
        
        public ErrorReportService() {
            initializeErrorReport();
        }
        
        private void initializeErrorReport() {
            if (errorReportInitialized.compareAndSet(false, true)) {
                try {
                    String reportDir = "./error-reports";
                    Files.createDirectories(Paths.get(reportDir));
                    
                    String timestamp = LocalDateTime.now().format(dtf);
                    errorReportFile = new File(reportDir, "opcua-error-report-" + timestamp + ".txt");
                    
                    try (PrintWriter writer = new PrintWriter(new FileWriter(errorReportFile, true))) {
                        writer.println("=".repeat(80));
                        writer.println("OPC UA Client Error Report");
                        writer.println("Generated: " + LocalDateTime.now());
                        writer.println("=".repeat(80));
                        writer.println();
                    }
                    
                    logger.info("Error report initialized: {}", errorReportFile.getAbsolutePath());
                } catch (Exception e) {
                    logger.error("Failed to initialize error report: {}", e.getMessage());
                }
            }
        }
        
        public void logError(String component, String errorType, String message, Throwable throwable) {
            logError(component, errorType, message, throwable, null);
        }
        
        public void logError(String component, String errorType, String message, 
                           Throwable throwable, Map<String, Object> context) {
            try {
                if (errorReportFile == null) {
                    initializeErrorReport();
                }
                
                try (PrintWriter writer = new PrintWriter(new FileWriter(errorReportFile, true))) {
                    writer.println("[ERROR] " + LocalDateTime.now());
                    writer.println("Component: " + component);
                    writer.println("Type: " + errorType);
                    writer.println("Message: " + message);
                    
                    if (context != null && !context.isEmpty()) {
                        writer.println("Context:");
                        for (Map.Entry<String, Object> entry : context.entrySet()) {
                            writer.println("  " + entry.getKey() + ": " + entry.getValue());
                        }
                    }
                    
                    if (throwable != null) {
                        writer.println("Exception:");
                        throwable.printStackTrace(writer);
                    }
                    
                    writer.println("-".repeat(80));
                    writer.println();
                }
                
                logger.error("{} - {}: {}", component, errorType, message, throwable);
            } catch (Exception e) {
                logger.error("Failed to write to error report: {}", e.getMessage());
            }
        }
        
        public File getErrorReportFile() {
            return errorReportFile;
        }
    }
}