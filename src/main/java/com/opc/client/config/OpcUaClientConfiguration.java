////package com.opc.client.config;
////
////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
////import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
////import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
////import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
////import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
////import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
////import org.eclipse.milo.opcua.stack.core.types.builtin.*;
////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
////import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
////import org.eclipse.milo.opcua.stack.client.DiscoveryClient;
////import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateBuilder;
////import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateGenerator;
////import org.eclipse.milo.opcua.stack.core.util.validation.ValidationCheck;
////import org.eclipse.milo.opcua.stack.client.security.DefaultClientCertificateValidator;
////import org.eclipse.milo.opcua.stack.core.security.DefaultTrustListManager;
////import org.eclipse.milo.opcua.stack.core.security.TrustListManager;
////
////import org.slf4j.Logger;
////import org.slf4j.LoggerFactory;
////import org.springframework.beans.factory.annotation.Autowired;
////import org.springframework.beans.factory.annotation.Value;
////import org.springframework.boot.context.event.ApplicationReadyEvent;
////import org.springframework.context.annotation.Bean;
////import org.springframework.context.annotation.Configuration;
////import org.springframework.context.annotation.Lazy;
////import org.springframework.context.annotation.Primary;
////import org.springframework.context.event.EventListener;
////import org.springframework.stereotype.Component;
////
////import com.google.common.collect.ImmutableSet;
////import com.opc.client.service.OpcUaBrowseService;
////import com.opc.client.handler.OpcUaWebSocketHandler;
////
////import jakarta.annotation.PreDestroy;
////
////import java.security.KeyPair;
////import java.security.PrivateKey;
////import java.security.PublicKey;
////import java.security.KeyFactory;
////import java.security.spec.PKCS8EncodedKeySpec;
////import java.security.spec.X509EncodedKeySpec;
////import java.security.cert.X509Certificate;
////import java.security.cert.CertificateFactory;
////import java.net.InetAddress;
////import java.net.NetworkInterface;
////import java.nio.file.Files;
////import java.nio.file.Path;
////import java.nio.file.Paths;
////import java.util.*;
////import java.util.concurrent.*;
////import java.util.concurrent.atomic.AtomicInteger;
////import java.util.stream.Collectors;
////
////import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;
////
////@Component
////@Configuration
////public class OpcUaClientConfiguration {
////    
////    private static final Logger logger = LoggerFactory.getLogger(OpcUaClientConfiguration.class);
////    
////    // Configuration from your OLD code
////    @Value("${opcua.server.url:opc.tcp://DESKTOP-8JPLV5H:49320}")
////    private String serverUrl;
////    
////    @Value("${opcua.server.url.file:./config/server-url.txt}")
////    private String serverUrlFile;
////    
////    @Value("${opcua.security.policy:Basic256Sha256}")
////    private String securityPolicy;
////    
////    @Value("${opcua.application.name:icontrolifyOPCClient}")
////    private String applicationName;
////    
////    @Value("${opcua.application.uri:urn:icontrolify:opcua:client}")
////    private String applicationUri;
////    
////    @Value("${opcua.security.base.dir:./security}")
////    private String securityBaseDir;
////    
////    @Value("${opcua.connection.retry.delay:30}")
////    private int retryDelaySeconds;
////    
////    @Value("${opcua.connection.max.retries:999}")
////    private int maxRetries;
////    
////    // NEW: Multi-server support
////    private final Map<String, OpcUaClient> serverClients = new ConcurrentHashMap<>();
////    private final Map<String, ServerInfo> serverInfos = new ConcurrentHashMap<>();
////    private final AtomicInteger serverIdCounter = new AtomicInteger(1);
////    
////    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor();
////    private final ScheduledExecutorService healthScheduler = Executors.newSingleThreadScheduledExecutor();
////    
////    // MongoDB from your existing setup
////    @Autowired
////    private com.mongodb.client.MongoDatabase mongoDatabase;
////    
////    // Services from your OLD code
////    @Autowired
////    @Lazy
////    private OpcUaBrowseService browseService;
////    
////    @Autowired
////    private ErrorHandlerConfiguration.ErrorReportService errorReportService;
////    
////    @Autowired(required = false)
////    @Lazy
////    private OpcUaWebSocketHandler webSocketHandler;
////    
////    // =========================================================================
////    // BACKWARD COMPATIBILITY - Your existing single client (Optional)
////    // =========================================================================
////    @Bean
////    @Primary
////    public OpcUaClient opcUaClient() {
////        try {
////            logger.info("Creating main OPC UA client bean...");
////            
////            String resolvedServerUrl = resolveServerUrl();
////            if (resolvedServerUrl == null) {
////                logger.warn("Could not resolve OPC UA server URL, client creation deferred");
////                return null;
////            }
////            
////            // Create a server info for the main client
////            ServerInfo mainServer = new ServerInfo();
////            mainServer.setId("MAIN");
////            mainServer.setName("Main OPC UA Server");
////            mainServer.setEndpointUrl(resolvedServerUrl);
////            mainServer.setSecurityPolicy(securityPolicy);
////            mainServer.setAutoConnect(true);
////            
////            OpcUaClient client = createClient(mainServer);
////            
////            // Store in multi-server maps for consistency
////            serverClients.put("MAIN", client);
////            serverInfos.put("MAIN", mainServer);
////            
////            return client;
////            
////        } catch (Exception e) {
////            errorReportService.logError("OpcUaClientConfiguration", "CLIENT_CREATION_FAILED", 
////                "Failed to create OPC UA client bean", e, null);
////            logger.error("Failed to create OPC UA client bean: {}", e.getMessage());
////            return null;
////        }
////    }
////    
////    // =========================================================================
////    // NEW: Server Discovery Methods
////    // =========================================================================
////    
////    public List<Map<String, Object>> discoverLocalServers() {
////        List<Map<String, Object>> discovered = new ArrayList<>();
////        
////        try {
////            // Check localhost and common ports
////            String[] hosts = {"localhost", "127.0.0.1"};
////            int[] ports = {4840, 49320, 62541};
////            
////            for (String host : hosts) {
////                for (int port : ports) {
////                    String endpointUrl = String.format("opc.tcp://%s:%d", host, port);
////                    
////                    try {
////                        List<EndpointDescription> endpoints = DiscoveryClient
////                            .getEndpoints(endpointUrl)
////                            .get(3000, TimeUnit.MILLISECONDS);
////                        
////                        if (!endpoints.isEmpty()) {
////                            Map<String, Object> serverInfo = new HashMap<>();
////                            serverInfo.put("host", host);
////                            serverInfo.put("port", port);
////                            serverInfo.put("endpointUrl", endpointUrl);
////                            serverInfo.put("available", true);
////                            discovered.add(serverInfo);
////                            
////                            logger.info("Discovered server at {}", endpointUrl);
////                        }
////                    } catch (Exception e) {
////                        // No server at this endpoint - normal
////                    }
////                }
////            }
////            
////        } catch (Exception e) {
////            logger.error("Error discovering servers: {}", e.getMessage());
////        }
////        
////        return discovered;
////    }
////    
////    // =========================================================================
////    // NEW: Server Management Methods (SIMPLIFIED)
////    // =========================================================================
////    
////    public Map<String, Object> addServer(Map<String, Object> serverData) {
////        Map<String, Object> result = new HashMap<>();
////        
////        try {
////            // Generate server ID
////            String serverId = "SERVER_" + serverIdCounter.getAndIncrement();
////            
////            // Create server info
////            ServerInfo serverInfo = new ServerInfo();
////            serverInfo.setId(serverId);
////            serverInfo.setName((String) serverData.get("name"));
////            serverInfo.setEndpointUrl((String) serverData.get("endpointUrl"));
////            serverInfo.setSecurityPolicy((String) serverData.getOrDefault("securityPolicy", "None"));
////            serverInfo.setAutoConnect((Boolean) serverData.getOrDefault("autoConnect", false));
////            
////            // Save to database
////            saveServerToDatabase(serverInfo);
////            
////            // Store in memory
////            serverInfos.put(serverId, serverInfo);
////            
////            result.put("success", true);
////            result.put("serverId", serverId);
////            result.put("name", serverInfo.getName());
////            result.put("autoConnect", serverInfo.isAutoConnect());
////            
////            // Auto-connect if requested
////            if (serverInfo.isAutoConnect()) {
////                connectServer(serverInfo);
////            }
////            
////        } catch (Exception e) {
////            String errorMsg = "Failed to add server: " + e.getMessage();
////            logger.error(errorMsg);
////            
////            errorReportService.logError(
////                "OpcUaClientConfiguration",
////                "ADD_SERVER_ERROR",
////                errorMsg,
////                e,
////                serverData
////            );
////            
////            result.put("success", false);
////            result.put("error", errorMsg);
////        }
////        
////        return result;
////    }
////    
////    public Map<String, Object> connectToServer(String serverId) {
////        Map<String, Object> result = new HashMap<>();
////        
////        try {
////            ServerInfo serverInfo = serverInfos.get(serverId);
////            if (serverInfo == null) {
////                result.put("success", false);
////                result.put("error", "Server not found: " + serverId);
////                return result;
////            }
////            
////            boolean connected = connectServer(serverInfo);
////            
////            result.put("success", connected);
////            result.put("serverId", serverId);
////            result.put("connected", connected);
////            
////            if (!connected) {
////                result.put("message", "Failed to connect to server");
////            }
////            
////        } catch (Exception e) {
////            String errorMsg = "Error connecting to server: " + e.getMessage();
////            logger.error(errorMsg);
////            
////            errorReportService.logError(
////                "OpcUaClientConfiguration",
////                "CONNECT_SERVER_ERROR",
////                errorMsg,
////                e,
////                Map.of("serverId", serverId)
////            );
////            
////            result.put("success", false);
////            result.put("error", errorMsg);
////        }
////        
////        return result;
////    }
////    
////    public Map<String, Object> disconnectFromServer(String serverId) {
////        Map<String, Object> result = new HashMap<>();
////        
////        try {
////            OpcUaClient client = serverClients.get(serverId);
////            
////            if (client != null) {
////                client.disconnect().get(10, TimeUnit.SECONDS);
////                serverClients.remove(serverId);
////                
////                // Update database status
////                updateServerStatus(serverId, "DISCONNECTED", "Manually disconnected");
////                
////                result.put("success", true);
////                result.put("message", "Disconnected successfully");
////            } else {
////                result.put("success", true);
////                result.put("message", "Server was not connected");
////            }
////            
////            result.put("serverId", serverId);
////            
////        } catch (Exception e) {
////            String errorMsg = "Error disconnecting from server: " + e.getMessage();
////            logger.error(errorMsg);
////            
////            errorReportService.logError(
////                "OpcUaClientConfiguration",
////                "DISCONNECT_SERVER_ERROR",
////                errorMsg,
////                e,
////                Map.of("serverId", serverId)
////            );
////            
////            result.put("success", false);
////            result.put("error", errorMsg);
////        }
////        
////        return result;
////    }
////    
////    // =========================================================================
////    // NEW: SIMPLE Health Check (Optional - Add if needed)
////    // =========================================================================
////    
////    public Map<String, Object> checkServerHealth(String serverId) {
////        Map<String, Object> result = new HashMap<>();
////        
////        try {
////            OpcUaClient client = serverClients.get(serverId);
////            
////            if (client == null) {
////                result.put("healthy", false);
////                result.put("status", "NOT_CONNECTED");
////                result.put("message", "Server is not connected");
////                return result;
////            }
////            
////            // Try to read a simple value (Root folder)
////            try {
////                client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
////                    .get(5, TimeUnit.SECONDS);
////                
////                result.put("healthy", true);
////                result.put("status", "CONNECTED");
////                result.put("message", "Server is responding");
////                
////            } catch (Exception e) {
////                result.put("healthy", false);
////                result.put("status", "READ_ERROR");
////                result.put("message", "Failed to read from server: " + e.getMessage());
////                
////                // Update status in database
////                updateServerStatus(serverId, "HEALTH_CHECK_FAILED", e.getMessage());
////            }
////            
////        } catch (Exception e) {
////            result.put("healthy", false);
////            result.put("status", "CHECK_ERROR");
////            result.put("message", "Health check failed: " + e.getMessage());
////        }
////        
////        return result;
////    }
////    
////    // =========================================================================
////    // PRIVATE HELPER METHODS
////    // =========================================================================
////    
////    private boolean connectServer(ServerInfo serverInfo) {
////        String serverId = serverInfo.getId();
////        
////        try {
////            logger.info("Connecting to server: {}", serverId);
////            
////            updateServerStatus(serverId, "CONNECTING", null);
////            
////            OpcUaClient client = createClient(serverInfo);
////            client.connect().get(30, TimeUnit.SECONDS);
////            
////            serverClients.put(serverId, client);
////            updateServerStatus(serverId, "CONNECTED", null);
////            
////            logger.info("Successfully connected to server: {}", serverId);
////            return true;
////            
////        } catch (Exception e) {
////            String errorMsg = "Failed to connect to server: " + e.getMessage();
////            logger.error("{}: {}", serverId, errorMsg);
////            
////            updateServerStatus(serverId, "ERROR", errorMsg);
////            
////            errorReportService.logError(
////                "OpcUaClientConfiguration",
////                "SERVER_CONNECT_FAILED",
////                errorMsg,
////                e,
////                Map.of("serverId", serverId, "endpointUrl", serverInfo.getEndpointUrl())
////            );
////            
////            // Schedule retry if autoConnect is true
////            if (serverInfo.isAutoConnect()) {
////                scheduleServerRetry(serverId);
////            }
////            
////            return false;
////        }
////    }
////    
////    private void scheduleServerRetry(String serverId) {
////        retryScheduler.schedule(() -> {
////            try {
////                logger.info("Retrying connection to server: {}", serverId);
////                connectToServer(serverId);
////            } catch (Exception e) {
////                logger.error("Retry failed for server {}: {}", serverId, e.getMessage());
////            }
////        }, retryDelaySeconds, TimeUnit.SECONDS);
////    }
////    
////    // =========================================================================
////    // DATABASE METHODS
////    // =========================================================================
////    
////    private void saveServerToDatabase(ServerInfo serverInfo) {
////        try {
////            var collection = mongoDatabase.getCollection("servers");
////            var doc = new org.bson.Document();
////            
////            doc.append("id", serverInfo.getId());
////            doc.append("name", serverInfo.getName());
////            doc.append("endpointUrl", serverInfo.getEndpointUrl());
////            doc.append("securityPolicy", serverInfo.getSecurityPolicy());
////            doc.append("autoConnect", serverInfo.isAutoConnect());
////            doc.append("status", "DISCONNECTED");
////            doc.append("createdAt", new Date());
////            doc.append("updatedAt", new Date());
////            
////            collection.insertOne(doc);
////            
////        } catch (Exception e) {
////            logger.error("Error saving server to database: {}", e.getMessage());
////        }
////    }
////    
////    private void updateServerStatus(String serverId, String status, String error) {
////        try {
////            var collection = mongoDatabase.getCollection("servers");
////            var update = new org.bson.Document("$set", 
////                new org.bson.Document()
////                    .append("status", status)
////                    .append("lastError", error)
////                    .append("updatedAt", new Date())
////            );
////            
////            collection.updateOne(
////                new org.bson.Document("id", serverId),
////                update
////            );
////            
////        } catch (Exception e) {
////            logger.error("Error updating server status: {}", e.getMessage());
////        }
////    }
////    
////    // =========================================================================
////    // CLIENT CREATION (From your OLD code)
////    // =========================================================================
////    
////    private OpcUaClient createClient(ServerInfo serverInfo) throws Exception {
////        String serverId = serverInfo.getId();
////        
////        // Get endpoint
////        List<EndpointDescription> endpoints = DiscoveryClient.getEndpoints(serverInfo.getEndpointUrl()).get();
////        
////        SecurityPolicy policy = mapSecurityPolicy(serverInfo.getSecurityPolicy());
////        EndpointDescription selectedEndpoint = endpoints.stream()
////            .filter(e -> e.getSecurityPolicyUri().equals(policy.getUri()))
////            .findFirst()
////            .orElseThrow(() -> new RuntimeException("No suitable endpoint found"));
////        
////        // Create identity provider
////        IdentityProvider identityProvider = new AnonymousProvider();
////        
////        // Generate or load certificate (from your OLD code)
////        KeyPair keyPair = loadOrGenerateKeyPair(serverId);
////        X509Certificate certificate = loadOrGenerateCertificate(keyPair, serverId);
////        
////        // Create certificate validator
////        DefaultClientCertificateValidator certificateValidator = createCertificateValidator();
////        
////        // Build config
////        OpcUaClientConfig config = OpcUaClientConfig.builder()
////            .setEndpoint(selectedEndpoint)
////            .setKeyPair(keyPair)
////            .setCertificate(certificate)
////            .setCertificateValidator(certificateValidator)
////            .setIdentityProvider(identityProvider)
////            .setApplicationName(LocalizedText.english(applicationName + "-" + serverId))
////            .setApplicationUri(applicationUri + "-" + serverId)
////            .setRequestTimeout(uint(120000))
////            .build();
////            
////        return OpcUaClient.create(config);
////    }
////    
////    // =========================================================================
////    // YOUR EXISTING METHODS (Keep as-is from OLD code)
////    // =========================================================================
////    
////    private String resolveServerUrl() {
////        // Your existing implementation
////        if (serverUrl != null && !serverUrl.trim().isEmpty() && !serverUrl.trim().equals("opc.tcp://Dhruv-PC:49320")) {
////            return serverUrl.trim();
////        }
////        
////        try {
////            Path urlFilePath = Paths.get(serverUrlFile);
////            if (Files.exists(urlFilePath)) {
////                String fileUrl = Files.readString(urlFilePath).trim();
////                if (!fileUrl.isEmpty()) {
////                    return fileUrl;
////                }
////            }
////        } catch (Exception e) {
////            logger.warn("Failed to read server URL from file: {}", e.getMessage());
////        }
////        
////        return waitForServerUrl();
////    }
////    
////    private String waitForServerUrl() {
////        // Your existing implementation
////        int maxWaitAttempts = 300;
////        int waitTimeSeconds = 5;
////        
////        for (int attempt = 0; attempt < maxWaitAttempts; attempt++) {
////            try {
////                Path urlFilePath = Paths.get(serverUrlFile);
////                if (Files.exists(urlFilePath)) {
////                    String fileUrl = Files.readString(urlFilePath).trim();
////                    if (!fileUrl.isEmpty() && !fileUrl.startsWith("#")) {
////                        String[] lines = fileUrl.split("\n");
////                        for (String line : lines) {
////                            line = line.trim();
////                            if (!line.isEmpty() && !line.startsWith("#") && line.startsWith("opc.tcp://")) {
////                                return line;
////                            }
////                        }
////                    }
////                }
////                
////                Thread.sleep(waitTimeSeconds * 1000);
////                
////            } catch (InterruptedException e) {
////                Thread.currentThread().interrupt();
////                break;
////            } catch (Exception e) {
////                // Continue
////            }
////        }
////        
////        return null;
////    }
////    
////    private KeyPair loadOrGenerateKeyPair(String serverId) throws Exception {
////        // Your existing implementation
////        Path privateKeyPath = Paths.get(securityBaseDir, "private", "key.pem");
////        Path publicKeyPath = Paths.get(securityBaseDir, "public", "key.pem");
////        
////        Files.createDirectories(privateKeyPath.getParent());
////        Files.createDirectories(publicKeyPath.getParent());
////        
////        if (Files.exists(privateKeyPath) && Files.exists(publicKeyPath)) {
////            try {
////                byte[] privateKeyBytes = Files.readAllBytes(privateKeyPath);
////                PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
////                PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(privateKeySpec);
////                
////                byte[] publicKeyBytes = Files.readAllBytes(publicKeyPath);
////                X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(publicKeyBytes);
////                PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(publicKeySpec);
////                
////                return new KeyPair(publicKey, privateKey);
////            } catch (Exception e) {
////                logger.warn("Failed to load existing key pair, generating new one", e);
////            }
////        }
////        
////        KeyPair keyPair = SelfSignedCertificateGenerator.generateRsaKeyPair(2048);
////        saveKeyPair(keyPair);
////        return keyPair;
////    }
////    
////    private X509Certificate loadOrGenerateCertificate(KeyPair keyPair, String serverId) throws Exception {
////        // Your existing implementation
////        Path certPath = Paths.get(securityBaseDir, "certs", "client_certificate.der");
////        Files.createDirectories(certPath.getParent());
////        
////        if (Files.exists(certPath)) {
////            try {
////                byte[] certBytes = Files.readAllBytes(certPath);
////                CertificateFactory factory = CertificateFactory.getInstance("X.509");
////                return (X509Certificate) factory.generateCertificate(
////                    new java.io.ByteArrayInputStream(certBytes)
////                );
////            } catch (Exception e) {
////                logger.warn("Failed to load existing certificate, generating new one", e);
////            }
////        }
////        
////        X509Certificate certificate = generateCertificate(keyPair);
////        saveCertificate(certificate);
////        return certificate;
////    }
////    
////    private void saveKeyPair(KeyPair keyPair) throws Exception {
////        // Your existing implementation
////        Path privateKeyPath = Paths.get(securityBaseDir, "private", "key.pem");
////        Path publicKeyPath = Paths.get(securityBaseDir, "public", "key.pem");
////        
////        PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(keyPair.getPrivate().getEncoded());
////        Files.write(privateKeyPath, privateKeySpec.getEncoded());
////        
////        X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(keyPair.getPublic().getEncoded());
////        Files.write(publicKeyPath, publicKeySpec.getEncoded());
////    }
////    
////    private X509Certificate generateCertificate(KeyPair keyPair) throws Exception {
////        // Your existing implementation
////        SelfSignedCertificateBuilder builder = new SelfSignedCertificateBuilder(keyPair)
////            .setCommonName(applicationName)
////            .setOrganization("icontrolify technologies pvt ltd OPC UA Client")
////            .setOrganizationalUnit("OPC UA")
////            .setLocalityName("Pune")
////            .setStateName("Maharashtra")
////            .setCountryCode("IN")
////            .setApplicationUri(applicationUri)
////            .addDnsName("localhost")
////            .addIpAddress("127.0.0.1");
////        
////        return builder.build();
////    }
////    
////    private void saveCertificate(X509Certificate certificate) throws Exception {
////        // Your existing implementation
////        Path certDir = Paths.get(securityBaseDir, "certs");
////        Files.createDirectories(certDir);
////        
////        Path certPath = certDir.resolve("client_certificate.der");
////        Files.write(certPath, certificate.getEncoded());
////        
////        Path pemPath = certDir.resolve("client_certificate.pem");
////        String pemContent = "-----BEGIN CERTIFICATE-----\n" +
////            java.util.Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(certificate.getEncoded()) +
////            "\n-----END CERTIFICATE-----\n";
////        Files.write(pemPath, pemContent.getBytes());
////    }
////    
////    private DefaultClientCertificateValidator createCertificateValidator() throws Exception {
////        // Your existing implementation
////        Path pkiDir = Paths.get(securityBaseDir, "pki");
////        Files.createDirectories(pkiDir);
////
////        TrustListManager trustListManager = new DefaultTrustListManager(pkiDir.toFile());
////        
////        if (securityPolicy.equalsIgnoreCase("None")) {
////            return new DefaultClientCertificateValidator(trustListManager);
////        } else {
////            Set<ValidationCheck> validationChecks = ImmutableSet.of(
////                ValidationCheck.APPLICATION_URI,
////                ValidationCheck.HOSTNAME
////            );
////            return new DefaultClientCertificateValidator(trustListManager, validationChecks);
////        }
////    }
////    
////    private SecurityPolicy mapSecurityPolicy(String policyString) {
////        // Your existing implementation
////        switch (policyString.toLowerCase()) {
////            case "none": return SecurityPolicy.None;
////            case "basic128rsa15": return SecurityPolicy.Basic128Rsa15;
////            case "basic256": return SecurityPolicy.Basic256;
////            case "basic256sha256": return SecurityPolicy.Basic256Sha256;
////            case "aes128_sha256_rsaoaep": return SecurityPolicy.Aes128_Sha256_RsaOaep;
////            case "aes256_sha256_rsapss": return SecurityPolicy.Aes256_Sha256_RsaPss;
////            default:
////                try {
////                    return SecurityPolicy.fromUri(policyString);
////                } catch (Exception e) {
////                    return SecurityPolicy.Basic256Sha256;
////                }
////        }
////    }
////    
////    @EventListener(ApplicationReadyEvent.class)
////    public void connect() {
////        // Your existing implementation for main client
////        try {
////            OpcUaClient client = opcUaClient();
////            if (client != null) {
////                client.connect().get(30, TimeUnit.SECONDS);
////                logger.info("Connected to main OPC UA server");
////            }
////        } catch (Exception e) {
////            logger.error("Failed to connect to main server: {}", e.getMessage());
////        }
////    }
////    
////    @PreDestroy
////    public void disconnect() {
////        try {
////            // Disconnect all servers
////            for (OpcUaClient client : serverClients.values()) {
////                try {
////                    client.disconnect().get(10, TimeUnit.SECONDS);
////                } catch (Exception e) {
////                    logger.error("Error disconnecting client", e);
////                }
////            }
////            
////            // Shutdown schedulers
////            retryScheduler.shutdown();
////            healthScheduler.shutdown();
////            
////            logger.info("Disconnected all OPC UA clients");
////            
////        } catch (Exception e) {
////            logger.error("Error during shutdown: {}", e.getMessage());
////        }
////    }
////    
////    // =========================================================================
////    // DATA CLASS
////    // =========================================================================
////    
////    public static class ServerInfo {
////        private String id;
////        private String name;
////        private String endpointUrl;
////        private String securityPolicy = "None";
////        private boolean autoConnect = false;
////        
////        // Getters and setters
////        public String getId() { return id; }
////        public void setId(String id) { this.id = id; }
////        
////        public String getName() { return name; }
////        public void setName(String name) { this.name = name; }
////        
////        public String getEndpointUrl() { return endpointUrl; }
////        public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
////        
////        public String getSecurityPolicy() { return securityPolicy; }
////        public void setSecurityPolicy(String securityPolicy) { this.securityPolicy = securityPolicy; }
////        
////        public boolean isAutoConnect() { return autoConnect; }
////        public void setAutoConnect(boolean autoConnect) { this.autoConnect = autoConnect; }
////    }
////}
//package com.opc.client.config;
//
//import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
//import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
//import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
//import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
//import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
//import org.eclipse.milo.opcua.stack.core.types.builtin.*;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
//import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
//import org.eclipse.milo.opcua.stack.client.DiscoveryClient;
//import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateBuilder;
//import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateGenerator;
//import org.eclipse.milo.opcua.stack.core.util.validation.ValidationCheck;
//import org.eclipse.milo.opcua.stack.client.security.DefaultClientCertificateValidator;
//import org.eclipse.milo.opcua.stack.core.security.DefaultTrustListManager;
//import org.eclipse.milo.opcua.stack.core.security.TrustListManager;
//
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.boot.context.event.ApplicationReadyEvent;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.event.EventListener;
//import org.springframework.stereotype.Component;
//
//import com.google.common.collect.ImmutableSet;
//
//import jakarta.annotation.PreDestroy;
//
//import java.net.InetAddress;
//import java.net.NetworkInterface;
//import java.security.KeyPair;
//import java.security.PrivateKey;
//import java.security.PublicKey;
//import java.security.KeyFactory;
//import java.security.spec.PKCS8EncodedKeySpec;
//import java.security.spec.X509EncodedKeySpec;
//import java.security.cert.X509Certificate;
//import java.security.cert.CertificateFactory;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.util.*;
//import java.util.concurrent.*;
//import java.util.concurrent.atomic.AtomicInteger;
//import java.util.stream.Collectors;
//
//import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;
//
//@Component
//@Configuration
//public class OpcUaClientConfiguration {
//    
//    private static final Logger logger = LoggerFactory.getLogger(OpcUaClientConfiguration.class);
//    
//    // Application configuration (not server-specific)
//    @Value("${opcua.application.name:icontrolifyOPCClient}")
//    private String applicationName;
//    
//    @Value("${opcua.application.uri:urn:icontrolify:opcua:client}")
//    private String applicationUri;
//    
//    @Value("${opcua.security.base.dir:./security}")
//    private String securityBaseDir;
//    
//    @Value("${opcua.connection.retry.delay:30}")
//    private int retryDelaySeconds;
//    
//    @Value("${opcua.connection.max.retries:999}")
//    private int maxRetries;
//    
//    // Multi-server support
//    private final Map<String, OpcUaClient> connectedClients = new ConcurrentHashMap<>();
//    private final Map<String, ServerInfo> registeredServers = new ConcurrentHashMap<>();
//    private final AtomicInteger serverIdCounter = new AtomicInteger(1);
//    
//    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor();
//    private final ScheduledExecutorService healthScheduler = Executors.newSingleThreadScheduledExecutor();
//    
//    // MongoDB
//    @Autowired
//    private com.mongodb.client.MongoDatabase mongoDatabase;
//    
//    // =========================================================================
//    // OLD METHODS (Backward Compatibility - For WebSocket Handler)
//    // =========================================================================
//    
//    /**
//     * OLD METHOD: Discover local servers (backward compatibility)
//     * Returns List<Map<String, Object>> format
//     */
//    public List<Map<String, Object>> discoverLocalServers() {
//        try {
//            List<ServerInfo> discoveredServers = discoverServers();
//            
//            // Convert to old format for backward compatibility
//            List<Map<String, Object>> result = new ArrayList<>();
//            for (ServerInfo server : discoveredServers) {
//                Map<String, Object> serverMap = new HashMap<>();
//                serverMap.put("host", extractHostFromUrl(server.getEndpointUrl()));
//                serverMap.put("port", extractPortFromUrl(server.getEndpointUrl()));
//                serverMap.put("endpointUrl", server.getEndpointUrl());
//                serverMap.put("available", server.isAvailable());
//                serverMap.put("name", server.getName());
//                serverMap.put("securityPolicy", server.getSecurityPolicy());
//                serverMap.put("discovered", server.isDiscovered());
//                result.add(serverMap);
//            }
//            
//            return result;
//            
//        } catch (Exception e) {
//            logger.error("Error in discoverLocalServers: {}", e.getMessage(), e);
//            return new ArrayList<>();
//        }
//    }
//    
//    /**
//     * OLD METHOD: Add server (backward compatibility)
//     * Accepts Map<String, Object> and returns Map<String, Object>
//     */
//    public Map<String, Object> addServer(Map<String, Object> serverData) {
//        try {
//            String name = (String) serverData.get("name");
//            String endpointUrl = (String) serverData.get("endpointUrl");
//            String securityPolicy = (String) serverData.getOrDefault("securityPolicy", "None");
//            boolean autoConnect = (Boolean) serverData.getOrDefault("autoConnect", false);
//            
//            // Validate input
//            if (name == null || name.trim().isEmpty()) {
//                throw new IllegalArgumentException("Server name is required");
//            }
//            if (endpointUrl == null || endpointUrl.trim().isEmpty()) {
//                throw new IllegalArgumentException("Endpoint URL is required");
//            }
//            
//            // Use the new registerServer method
//            ServerInfo serverInfo = registerServer(name, endpointUrl, securityPolicy);
//            
//            // Set auto-connect if requested
//            serverInfo.setAutoConnect(autoConnect);
//            
//            // Auto-connect if requested
//            Map<String, Object> result = new HashMap<>();
//            result.put("success", true);
//            result.put("serverId", serverInfo.getId());
//            result.put("name", serverInfo.getName());
//            result.put("endpointUrl", serverInfo.getEndpointUrl());
//            result.put("securityPolicy", serverInfo.getSecurityPolicy());
//            result.put("autoConnect", autoConnect);
//            
//            if (autoConnect) {
//                try {
//                    ConnectionResult connectionResult = connectToServerInternal(serverInfo.getId());
//                    result.put("connected", connectionResult.isSuccess());
//                    result.put("connectionMessage", connectionResult.getMessage());
//                } catch (Exception e) {
//                    result.put("connected", false);
//                    result.put("connectionError", e.getMessage());
//                }
//            } else {
//                result.put("connected", false);
//                result.put("connectionMessage", "Server registered but not connected");
//            }
//            
//            return result;
//            
//        } catch (Exception e) {
//            String errorMsg = "Failed to add server: " + e.getMessage();
//            logger.error(errorMsg);
//            
//            Map<String, Object> result = new HashMap<>();
//            result.put("success", false);
//            result.put("error", errorMsg);
//            return result;
//        }
//    }
//    
//    /**
//     * OLD METHOD: Connect to server (backward compatibility)
//     * Returns Map<String, Object> format
//     */
//    public Map<String, Object> connectToServer(String serverId) {
//        try {
//            // Use the new connectToServerInternal method
//            ConnectionResult result = connectToServerInternal(serverId);
//            
//            Map<String, Object> response = new HashMap<>();
//            response.put("success", result.isSuccess());
//            response.put("serverId", serverId);
//            response.put("connected", result.isSuccess());
//            response.put("message", result.getMessage());
//            
//            if (result.isSuccess()) {
//                response.put("serverName", result.getServerInfo().getName());
//                response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
//            } else {
//                response.put("error", result.getMessage());
//            }
//            
//            return response;
//            
//        } catch (Exception e) {
//            String errorMsg = "Error connecting to server: " + e.getMessage();
//            logger.error(errorMsg);
//            
//            Map<String, Object> response = new HashMap<>();
//            response.put("success", false);
//            response.put("error", errorMsg);
//            return response;
//        }
//    }
//    
//    /**
//     * OLD METHOD: Disconnect from server (backward compatibility)
//     * Returns Map<String, Object> format
//     */
//    public Map<String, Object> disconnectFromServer(String serverId) {
//        try {
//            boolean success = disconnectFromServerInternal(serverId);
//            
//            Map<String, Object> result = new HashMap<>();
//            result.put("success", success);
//            result.put("serverId", serverId);
//            
//            if (success) {
//                result.put("message", "Disconnected successfully");
//            } else {
//                result.put("message", "Server was not connected");
//            }
//            
//            return result;
//            
//        } catch (Exception e) {
//            String errorMsg = "Error disconnecting from server: " + e.getMessage();
//            logger.error(errorMsg);
//            
//            Map<String, Object> result = new HashMap<>();
//            result.put("success", false);
//            result.put("error", errorMsg);
//            return result;
//        }
//    }
//    
//    /**
//     * Check server health (used by WebSocket handler)
//     */
//    public Map<String, Object> checkServerHealth(String serverId) {
//        Map<String, Object> result = new HashMap<>();
//        
//        try {
//            OpcUaClient client = connectedClients.get(serverId);
//            
//            if (client == null) {
//                result.put("healthy", false);
//                result.put("status", "NOT_CONNECTED");
//                result.put("message", "Server is not connected");
//                return result;
//            }
//            
//            // Try to read a simple value (Root folder)
//            try {
//                client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
//                    .get(5, TimeUnit.SECONDS);
//                
//                result.put("healthy", true);
//                result.put("status", "CONNECTED");
//                result.put("message", "Server is responding");
//                result.put("serverId", serverId);
//                
//            } catch (Exception e) {
//                result.put("healthy", false);
//                result.put("status", "READ_ERROR");
//                result.put("message", "Failed to read from server: " + e.getMessage());
//                result.put("serverId", serverId);
//                
//                // Update status in database
//                updateServerStatus(serverId, "HEALTH_CHECK_FAILED", e.getMessage());
//            }
//            
//        } catch (Exception e) {
//            result.put("healthy", false);
//            result.put("status", "CHECK_ERROR");
//            result.put("message", "Health check failed: " + e.getMessage());
//            result.put("serverId", serverId);
//        }
//        
//        return result;
//    }
//    
//    // =========================================================================
//    // NEW METHODS (Multi-Server Approach)
//    // =========================================================================
//    
//    /**
//     * NEW METHOD: Discover servers on the network
//     */
//    public List<ServerInfo> discoverServers() {
//        List<ServerInfo> discovered = new ArrayList<>();
//        
//        try {
//            // Get local IP addresses for discovery
//            List<String> localIps = new ArrayList<>();
//            localIps.add("localhost");
//            localIps.add("127.0.0.1");
//            
//            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
//            while (interfaces.hasMoreElements()) {
//                NetworkInterface iface = interfaces.nextElement();
//                if (iface.isUp() && !iface.isLoopback()) {
//                    Enumeration<InetAddress> addresses = iface.getInetAddresses();
//                    while (addresses.hasMoreElements()) {
//                        InetAddress addr = addresses.nextElement();
//                        localIps.add(addr.getHostAddress());
//                    }
//                }
//            }
//            
//            // Common OPC UA ports
//            int[] ports = {4840, 49320, 62541, 4334, 51110};
//            
//            // Try discovery on each IP and port combination
//            for (String ip : localIps) {
//                for (int port : ports) {
//                    String endpointUrl = String.format("opc.tcp://%s:%d", ip, port);
//                    
//                    try {
//                        List<EndpointDescription> endpoints = DiscoveryClient
//                            .getEndpoints(endpointUrl)
//                            .get(2000, TimeUnit.MILLISECONDS); // Short timeout
//                        
//                        if (!endpoints.isEmpty()) {
//                            ServerInfo server = new ServerInfo();
//                            server.setId("DISCOVERED_" + UUID.randomUUID().toString().substring(0, 8));
//                            server.setName("OPC UA Server at " + ip + ":" + port);
//                            server.setEndpointUrl(endpointUrl);
//                            server.setDiscovered(true);
//                            server.setAvailable(true);
//                            
//                            // Get security policies available
//                            Set<String> policies = endpoints.stream()
//                                .map(EndpointDescription::getSecurityPolicyUri)
//                                .collect(Collectors.toSet());
//                            server.setAvailableSecurityPolicies(new ArrayList<>(policies));
//                            
//                            discovered.add(server);
//                            
//                            logger.info("Discovered server: {} - {}", endpointUrl, policies);
//                        }
//                    } catch (Exception e) {
//                        // Expected - no server at this endpoint
//                    }
//                }
//            }
//            
//        } catch (Exception e) {
//            logger.error("Error discovering servers: {}", e.getMessage(), e);
//        }
//        
//        return discovered;
//    }
//    
//    /**
//     * NEW METHOD: Register a new server (does not connect automatically)
//     */
//    public ServerInfo registerServer(String name, String endpointUrl, String securityPolicy) {
//        String serverId = "SRV_" + serverIdCounter.getAndIncrement();
//        
//        ServerInfo serverInfo = new ServerInfo();
//        serverInfo.setId(serverId);
//        serverInfo.setName(name);
//        serverInfo.setEndpointUrl(endpointUrl);
//        serverInfo.setSecurityPolicy(securityPolicy);
//        serverInfo.setAutoConnect(true);
//        serverInfo.setRegisteredAt(new Date());
//        
//        // Save to database
//        saveServerToDatabase(serverInfo);
//        
//        // Store in memory
//        registeredServers.put(serverId, serverInfo);
//        
//        logger.info("Registered server: {} - {}", serverId, name);
//        return serverInfo;
//    }
//    
//    /**
//     * NEW METHOD: Connect to a registered server (returns ConnectionResult)
//     */
//    public ConnectionResult connectToServerInternal(String serverId) {
//        ServerInfo serverInfo = registeredServers.get(serverId);
//        if (serverInfo == null) {
//            return ConnectionResult.error("Server not found: " + serverId);
//        }
//        
//        try {
//            logger.info("Connecting to server: {} - {}", serverId, serverInfo.getName());
//            
//            updateServerStatus(serverId, "CONNECTING", null);
//            
//            // Create and connect client
//            OpcUaClient client = createClient(serverInfo);
//            client.connect().get(30, TimeUnit.SECONDS);
//            
//            // Store connected client
//            connectedClients.put(serverId, client);
//            updateServerStatus(serverId, "CONNECTED", null);
//            
//            logger.info("Successfully connected to server: {}", serverId);
//            
//            // Start health monitoring for this server
//            startHealthMonitoring(serverId, client);
//            
//            return ConnectionResult.success(serverInfo, client);
//            
//        } catch (Exception e) {
//            String errorMsg = "Failed to connect to server: " + e.getMessage();
//            logger.error("Connection failed for {}: {}", serverId, errorMsg, e);
//            
//            updateServerStatus(serverId, "ERROR", errorMsg);
//            
//            // Schedule retry if server is configured for auto-retry
//            if (serverInfo.isAutoRetry()) {
//                scheduleConnectionRetry(serverId);
//            }
//            
//            return ConnectionResult.error(errorMsg);
//        }
//    }
//    
//    /**
//     * NEW METHOD: Disconnect from a server
//     */
//    public boolean disconnectFromServerInternal(String serverId) {
//        try {
//            OpcUaClient client = connectedClients.get(serverId);
//            
//            if (client != null) {
//                client.disconnect().get(10, TimeUnit.SECONDS);
//                connectedClients.remove(serverId);
//                updateServerStatus(serverId, "DISCONNECTED", "Manually disconnected");
//                logger.info("Disconnected from server: {}", serverId);
//                return true;
//            }
//            
//            return false;
//            
//        } catch (Exception e) {
//            logger.error("Error disconnecting from server {}: {}", serverId, e.getMessage(), e);
//            return false;
//        }
//    }
//    
//    /**
//     * Get client for a specific server
//     */
//    public OpcUaClient getClient(String serverId) {
//        return connectedClients.get(serverId);
//    }
//    
//    /**
//     * Get all connected clients
//     */
//    public Map<String, OpcUaClient> getConnectedClients() {
//        return new HashMap<>(connectedClients);
//    }
//    
//    /**
//     * Get server information
//     */
//    public ServerInfo getServerInfo(String serverId) {
//        return registeredServers.get(serverId);
//    }
//    
//    /**
//     * Get all registered servers
//     */
//    public List<ServerInfo> getAllServers() {
//        return new ArrayList<>(registeredServers.values());
//    }
//    
//    // =========================================================================
//    // PRIVATE HELPER METHODS
//    // =========================================================================
//    
//    private void startHealthMonitoring(String serverId, OpcUaClient client) {
//        healthScheduler.scheduleAtFixedRate(() -> {
//            try {
//                checkServerHealthInternal(serverId, client);
//            } catch (Exception e) {
//                logger.debug("Health check error for {}: {}", serverId, e.getMessage());
//            }
//        }, 60, 60, TimeUnit.SECONDS); // Check every 60 seconds
//    }
//    
//    private void checkServerHealthInternal(String serverId, OpcUaClient client) {
//        try {
//            // Simple read to check connection
//            client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
//                .get(5, TimeUnit.SECONDS);
//            
//            updateServerStatus(serverId, "CONNECTED", "Healthy");
//            
//        } catch (Exception e) {
//            logger.warn("Server {} health check failed: {}", serverId, e.getMessage());
//            updateServerStatus(serverId, "CONNECTION_LOST", e.getMessage());
//            
//            // Try to reconnect
//            if (registeredServers.get(serverId).isAutoRetry()) {
//                scheduleConnectionRetry(serverId);
//            }
//        }
//    }
//    
//    private void scheduleConnectionRetry(String serverId) {
//        retryScheduler.schedule(() -> {
//            logger.info("Retrying connection to server: {}", serverId);
//            connectToServerInternal(serverId);
//        }, retryDelaySeconds, TimeUnit.SECONDS);
//    }
//    
//    private OpcUaClient createClient(ServerInfo serverInfo) throws Exception {
//        String serverId = serverInfo.getId();
//        
//        // Discover endpoints
//        List<EndpointDescription> endpoints = DiscoveryClient.getEndpoints(serverInfo.getEndpointUrl()).get();
//        
//        SecurityPolicy policy = mapSecurityPolicy(serverInfo.getSecurityPolicy());
//        EndpointDescription selectedEndpoint = endpoints.stream()
//            .filter(e -> e.getSecurityPolicyUri().equals(policy.getUri()))
//            .findFirst()
//            .orElseThrow(() -> new RuntimeException("No suitable endpoint found for policy: " + policy));
//        
//        // Create identity provider (anonymous for now)
//        IdentityProvider identityProvider = new AnonymousProvider();
//        
//        // Generate or load certificate
//        KeyPair keyPair = loadOrGenerateKeyPair(serverId);
//        X509Certificate certificate = loadOrGenerateCertificate(keyPair, serverId);
//        
//        // Create certificate validator
//        DefaultClientCertificateValidator certificateValidator = createCertificateValidator();
//        
//        // Build config with server-specific application info
//        OpcUaClientConfig config = OpcUaClientConfig.builder()
//            .setEndpoint(selectedEndpoint)
//            .setKeyPair(keyPair)
//            .setCertificate(certificate)
//            .setCertificateValidator(certificateValidator)
//            .setIdentityProvider(identityProvider)
//            .setApplicationName(LocalizedText.english(applicationName + "-" + serverId))
//            .setApplicationUri(applicationUri + "-" + serverId)
//            .setRequestTimeout(uint(120000))
//            .build();
//            
//        return OpcUaClient.create(config);
//    }
//    
//    // =========================================================================
//    // DATABASE METHODS
//    // =========================================================================
//    
//    private void saveServerToDatabase(ServerInfo serverInfo) {
//        try {
//            var collection = mongoDatabase.getCollection("servers");
//            var doc = new org.bson.Document();
//            
//            doc.append("id", serverInfo.getId());
//            doc.append("name", serverInfo.getName());
//            doc.append("endpointUrl", serverInfo.getEndpointUrl());
//            doc.append("securityPolicy", serverInfo.getSecurityPolicy());
//            doc.append("autoConnect", serverInfo.isAutoConnect());
//            doc.append("autoRetry", serverInfo.isAutoRetry());
//            doc.append("discovered", serverInfo.isDiscovered());
//            doc.append("available", serverInfo.isAvailable());
//            doc.append("availableSecurityPolicies", serverInfo.getAvailableSecurityPolicies());
//            doc.append("status", "REGISTERED");
//            doc.append("registeredAt", serverInfo.getRegisteredAt());
//            doc.append("createdAt", new Date());
//            doc.append("updatedAt", new Date());
//            
//            collection.insertOne(doc);
//            
//        } catch (Exception e) {
//            logger.error("Error saving server to database: {}", e.getMessage(), e);
//        }
//    }
//    
//    private void updateServerStatus(String serverId, String status, String message) {
//        try {
//            var collection = mongoDatabase.getCollection("servers");
//            var update = new org.bson.Document("$set", 
//                new org.bson.Document()
//                    .append("status", status)
//                    .append("lastMessage", message)
//                    .append("lastStatusUpdate", new Date())
//                    .append("updatedAt", new Date())
//            );
//            
//            collection.updateOne(
//                new org.bson.Document("id", serverId),
//                update
//            );
//            
//        } catch (Exception e) {
//            logger.error("Error updating server status: {}", e.getMessage(), e);
//        }
//    }
//    
//    // =========================================================================
//    // HELPER METHODS FOR BACKWARD COMPATIBILITY
//    // =========================================================================
//    
//    private String extractHostFromUrl(String endpointUrl) {
//        try {
//            // Extract host from opc.tcp://host:port
//            String withoutProtocol = endpointUrl.replace("opc.tcp://", "");
//            String[] parts = withoutProtocol.split(":");
//            if (parts.length > 0) {
//                return parts[0];
//            }
//            return "unknown";
//        } catch (Exception e) {
//            return "unknown";
//        }
//    }
//    
//    private int extractPortFromUrl(String endpointUrl) {
//        try {
//            // Extract port from opc.tcp://host:port
//            String withoutProtocol = endpointUrl.replace("opc.tcp://", "");
//            String[] parts = withoutProtocol.split(":");
//            if (parts.length > 1) {
//                return Integer.parseInt(parts[1]);
//            }
//            return 4840; // Default OPC UA port
//        } catch (Exception e) {
//            return 4840;
//        }
//    }
//    
//    // =========================================================================
//    // SECURITY & CERTIFICATE METHODS
//    // =========================================================================
//    
//    private KeyPair loadOrGenerateKeyPair(String serverId) throws Exception {
//        Path serverSecurityDir = Paths.get(securityBaseDir, "servers", serverId);
//        Path privateKeyPath = serverSecurityDir.resolve("private_key.pem");
//        Path publicKeyPath = serverSecurityDir.resolve("public_key.pem");
//        
//        Files.createDirectories(privateKeyPath.getParent());
//        
//        if (Files.exists(privateKeyPath) && Files.exists(publicKeyPath)) {
//            try {
//                // Load existing keys
//                byte[] privateKeyBytes = Files.readAllBytes(privateKeyPath);
//                PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
//                PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(privateKeySpec);
//                
//                byte[] publicKeyBytes = Files.readAllBytes(publicKeyPath);
//                X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(publicKeyBytes);
//                PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(publicKeySpec);
//                
//                return new KeyPair(publicKey, privateKey);
//            } catch (Exception e) {
//                logger.warn("Failed to load existing key pair for server {}, generating new one", serverId, e);
//            }
//        }
//        
//        // Generate new key pair
//        KeyPair keyPair = SelfSignedCertificateGenerator.generateRsaKeyPair(2048);
//        
//        // Save for future use
//        PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(keyPair.getPrivate().getEncoded());
//        Files.write(privateKeyPath, privateKeySpec.getEncoded());
//        
//        X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(keyPair.getPublic().getEncoded());
//        Files.write(publicKeyPath, publicKeySpec.getEncoded());
//        
//        return keyPair;
//    }
//    
//    private X509Certificate loadOrGenerateCertificate(KeyPair keyPair, String serverId) throws Exception {
//        Path serverSecurityDir = Paths.get(securityBaseDir, "servers", serverId);
//        Path certPath = serverSecurityDir.resolve("client_certificate.der");
//        Files.createDirectories(certPath.getParent());
//        
//        if (Files.exists(certPath)) {
//            try {
//                byte[] certBytes = Files.readAllBytes(certPath);
//                CertificateFactory factory = CertificateFactory.getInstance("X.509");
//                return (X509Certificate) factory.generateCertificate(
//                    new java.io.ByteArrayInputStream(certBytes)
//                );
//            } catch (Exception e) {
//                logger.warn("Failed to load existing certificate for server {}, generating new one", serverId, e);
//            }
//        }
//        
//        // Generate new certificate
//        SelfSignedCertificateBuilder builder = new SelfSignedCertificateBuilder(keyPair)
//            .setCommonName(applicationName + "-" + serverId)
//            .setOrganization("icontrolify technologies pvt ltd OPC UA Client")
//            .setOrganizationalUnit("OPC UA")
//            .setLocalityName("Pune")
//            .setStateName("Maharashtra")
//            .setCountryCode("IN")
//            .setApplicationUri(applicationUri + "-" + serverId)
//            .addDnsName("localhost")
//            .addIpAddress("127.0.0.1");
//        
//        X509Certificate certificate = builder.build();
//        
//        // Save certificate
//        Files.write(certPath, certificate.getEncoded());
//        
//        // Also save as PEM
//        Path pemPath = serverSecurityDir.resolve("client_certificate.pem");
//        String pemContent = "-----BEGIN CERTIFICATE-----\n" +
//            java.util.Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(certificate.getEncoded()) +
//            "\n-----END CERTIFICATE-----\n";
//        Files.write(pemPath, pemContent.getBytes());
//        
//        return certificate;
//    }
//    
//    private DefaultClientCertificateValidator createCertificateValidator() throws Exception {
//        Path pkiDir = Paths.get(securityBaseDir, "pki");
//        Files.createDirectories(pkiDir);
//
//        TrustListManager trustListManager = new DefaultTrustListManager(pkiDir.toFile());
//        
//        // Always do basic validation
//        Set<ValidationCheck> validationChecks = ImmutableSet.of(
//            ValidationCheck.APPLICATION_URI,
//            ValidationCheck.HOSTNAME
//        );
//        
//        return new DefaultClientCertificateValidator(trustListManager, validationChecks);
//    }
//    
//    private SecurityPolicy mapSecurityPolicy(String policyString) {
//        if (policyString == null || "None".equalsIgnoreCase(policyString)) {
//            return SecurityPolicy.None;
//        }
//        
//        switch (policyString.toLowerCase()) {
//            case "basic128rsa15": return SecurityPolicy.Basic128Rsa15;
//            case "basic256": return SecurityPolicy.Basic256;
//            case "basic256sha256": return SecurityPolicy.Basic256Sha256;
//            case "aes128_sha256_rsaoaep": return SecurityPolicy.Aes128_Sha256_RsaOaep;
//            case "aes256_sha256_rsapss": return SecurityPolicy.Aes256_Sha256_RsaPss;
//            default:
//                try {
//                    return SecurityPolicy.fromUri(policyString);
//                } catch (Exception e) {
//                    logger.warn("Unknown security policy {}, defaulting to None", policyString);
//                    return SecurityPolicy.None;
//                }
//        }
//    }
//    
//    @PreDestroy
//    public void cleanup() {
//        try {
//            // Disconnect all clients
//            for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
//                try {
//                    entry.getValue().disconnect().get(5, TimeUnit.SECONDS);
//                    logger.info("Disconnected client for server: {}", entry.getKey());
//                } catch (Exception e) {
//                    logger.error("Error disconnecting client for server {}: {}", entry.getKey(), e.getMessage());
//                }
//            }
//            
//            // Shutdown schedulers
//            retryScheduler.shutdownNow();
//            healthScheduler.shutdownNow();
//            
//            logger.info("OPC UA configuration cleaned up");
//            
//        } catch (Exception e) {
//            logger.error("Error during cleanup: {}", e.getMessage(), e);
//        }
//    }
//    
//    // =========================================================================
//    // DATA CLASSES
//    // =========================================================================
//    
//    public static class ServerInfo {
//        private String id;
//        private String name;
//        private String endpointUrl;
//        private String securityPolicy = "None";
//        private boolean autoConnect = false;
//        private boolean autoRetry = true;
//        private boolean discovered = false;
//        private boolean available = false;
//        private List<String> availableSecurityPolicies = new ArrayList<>();
//        private Date registeredAt;
//        
//        // Getters and setters
//        public String getId() { return id; }
//        public void setId(String id) { this.id = id; }
//        
//        public String getName() { return name; }
//        public void setName(String name) { this.name = name; }
//        
//        public String getEndpointUrl() { return endpointUrl; }
//        public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
//        
//        public String getSecurityPolicy() { return securityPolicy; }
//        public void setSecurityPolicy(String securityPolicy) { this.securityPolicy = securityPolicy; }
//        
//        public boolean isAutoConnect() { return autoConnect; }
//        public void setAutoConnect(boolean autoConnect) { this.autoConnect = autoConnect; }
//        
//        public boolean isAutoRetry() { return autoRetry; }
//        public void setAutoRetry(boolean autoRetry) { this.autoRetry = autoRetry; }
//        
//        public boolean isDiscovered() { return discovered; }
//        public void setDiscovered(boolean discovered) { this.discovered = discovered; }
//        
//        public boolean isAvailable() { return available; }
//        public void setAvailable(boolean available) { this.available = available; }
//        
//        public List<String> getAvailableSecurityPolicies() { return availableSecurityPolicies; }
//        public void setAvailableSecurityPolicies(List<String> availableSecurityPolicies) { 
//            this.availableSecurityPolicies = availableSecurityPolicies; 
//        }
//        
//        public Date getRegisteredAt() { return registeredAt; }
//        public void setRegisteredAt(Date registeredAt) { this.registeredAt = registeredAt; }
//    }
//    
//    public static class ConnectionResult {
//        private boolean success;
//        private String message;
//        private ServerInfo serverInfo;
//        private OpcUaClient client;
//        
//        private ConnectionResult(boolean success, String message, ServerInfo serverInfo, OpcUaClient client) {
//            this.success = success;
//            this.message = message;
//            this.serverInfo = serverInfo;
//            this.client = client;
//        }
//        
//        public static ConnectionResult success(ServerInfo serverInfo, OpcUaClient client) {
//            return new ConnectionResult(true, "Connected successfully", serverInfo, client);
//        }
//        
//        public static ConnectionResult error(String message) {
//            return new ConnectionResult(false, message, null, null);
//        }
//        
//        // Getters
//        public boolean isSuccess() { return success; }
//        public String getMessage() { return message; }
//        public ServerInfo getServerInfo() { return serverInfo; }
//        public OpcUaClient getClient() { return client; }
//    }
//}

package com.opc.client.config;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.*;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;
import org.eclipse.milo.opcua.stack.client.DiscoveryClient;
import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateBuilder;
import org.eclipse.milo.opcua.stack.core.util.SelfSignedCertificateGenerator;
import org.eclipse.milo.opcua.stack.core.util.validation.ValidationCheck;
import org.eclipse.milo.opcua.stack.client.security.DefaultClientCertificateValidator;
import org.eclipse.milo.opcua.stack.core.security.DefaultTrustListManager;
import org.eclipse.milo.opcua.stack.core.security.TrustListManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.google.common.collect.ImmutableSet;
import com.opc.client.service.ConnectionStatusNotifier;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.KeyFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.cert.X509Certificate;
import java.security.cert.CertificateFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;

import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;

@Component
@Configuration
public class OpcUaClientConfiguration {

	private static final Logger logger = LoggerFactory.getLogger(OpcUaClientConfiguration.class);

	// Application configuration (not server-specific)
	@Value("${opcua.application.name:icontrolifyOPCClient}")
	private String applicationName;

	@Value("${opcua.application.uri:urn:icontrolify:opcua:client}")
	private String applicationUri;

	@Value("${opcua.security.base.dir:./security}")
	private String securityBaseDir;

	@Value("${opcua.connection.retry.delay:30}")
	private int retryDelaySeconds;

	@Value("${opcua.connection.max.retries:6}")
	private int maxRetries;

	// Multi-server support
	private final Map<String, OpcUaClient> connectedClients = new ConcurrentHashMap<>();
	private final Map<String, ServerInfo> registeredServers = new ConcurrentHashMap<>();
	private final Map<String, Integer> connectionRetryCounts = new ConcurrentHashMap<>();
	private final AtomicInteger serverIdCounter = new AtomicInteger(1);

	private final ScheduledExecutorService retryScheduler = Executors.newScheduledThreadPool(5);
	private final ScheduledExecutorService healthScheduler = Executors.newScheduledThreadPool(5);
	private final ScheduledExecutorService certificateMonitorScheduler = Executors.newScheduledThreadPool(2);

	@Autowired
	@Lazy
	private ConnectionStatusNotifier statusNotifier;

	// MongoDB
	@Autowired
	private com.mongodb.client.MongoDatabase mongoDatabase;

	@PostConstruct
	public void init() {
		logger.info("Initializing OPC UA Client Configuration with multi-server support");
		loadExistingServersFromDatabase();
		startCertificateMonitor();
	}

	// =========================================================================
	// OLD METHODS (Backward Compatibility - For WebSocket Handler)
	// =========================================================================

	/**
	 * OLD METHOD: Discover local servers (backward compatibility)
	 * Returns List<Map<String, Object>> format
	 */
	public List<Map<String, Object>> discoverLocalServers() {
		try {
			List<ServerInfo> discoveredServers = discoverServers();

			// Convert to old format for backward compatibility
			List<Map<String, Object>> result = new ArrayList<>();
			for (ServerInfo server : discoveredServers) {
				Map<String, Object> serverMap = new HashMap<>();
				serverMap.put("type", "localServers_discovery");
				serverMap.put("host", extractHostFromUrl(server.getEndpointUrl()));
				serverMap.put("port", extractPortFromUrl(server.getEndpointUrl()));
				serverMap.put("endpointUrl", server.getEndpointUrl());
				serverMap.put("available", server.isAvailable());
				serverMap.put("name", server.getName());
				serverMap.put("securityPolicy", server.getSecurityPolicy());
				serverMap.put("discovered", server.isDiscovered());
				result.add(serverMap);
			}

			return result;

		} catch (Exception e) {
			logger.error("Error in discoverLocalServers: {}", e.getMessage(), e);
			return new ArrayList<>();
		}
	}

	/**
	 * OLD METHOD: Add server (backward compatibility)
	 * Accepts Map<String, Object> and returns Map<String, Object>
	 */
	public Map<String, Object> addServer(Map<String, Object> serverData) {
		try {
			String name = (String) serverData.get("name");
			int identifier = (int) serverData.get("identifier");
			String endpointUrl = (String) serverData.get("endpointUrl");
			String securityPolicy = (String) serverData.getOrDefault("securityPolicy", "None");
			boolean autoConnect = (Boolean) serverData.getOrDefault("autoConnect", false);

			// Validate input
			if (name == null || name.trim().isEmpty()) {
				throw new IllegalArgumentException("Server name is required");
			}
			if (endpointUrl == null || endpointUrl.trim().isEmpty()) {
				throw new IllegalArgumentException("Endpoint URL is required");
			}

			// Use the new registerServer method
			ServerInfo serverInfo = registerServer(identifier ,name, endpointUrl, securityPolicy);

			// Set auto-connect if requested
			serverInfo.setAutoConnect(autoConnect);

			// Auto-connect if requested
			Map<String, Object> result = new HashMap<>();
			result.put("type", "addServer");
			result.put("success", true);
			result.put("serverId", serverInfo.getId());
			result.put("name", serverInfo.getName());
			result.put("endpointUrl", serverInfo.getEndpointUrl());
			result.put("securityPolicy", serverInfo.getSecurityPolicy());
			result.put("autoConnect", autoConnect);

			if (autoConnect) {
				try {
					ConnectionResult connectionResult = connectToServerInternal(serverInfo.getId());
					result.put("connected", connectionResult.isSuccess());
					result.put("connectionMessage", connectionResult.getMessage());

					if (!connectionResult.isSuccess() && isCertificateValidationError(connectionResult.getMessage())) {
						result.put("certificateError", true);
						result.put("certificateInstructions", getCertificateInstructions(serverInfo));
					}
				} catch (Exception e) {
					result.put("connected", false);
					result.put("connectionError", e.getMessage());

					if (isCertificateValidationError(e)) {
						result.put("certificateError", true);
						result.put("certificateInstructions", getCertificateInstructions(serverInfo));
					}
				}
			} else {
				result.put("connected", false);
				result.put("connectionMessage", "Server registered but not connected");
			}

			return result;

		} catch (Exception e) {
			String errorMsg = "Failed to add server: " + e.getMessage();
			logger.error(errorMsg);

			Map<String, Object> result = new HashMap<>();
			result.put("type", "addServer");
			result.put("success", false);
			result.put("error", errorMsg);
			return result;
		}
	}

	/**
	 * OLD METHOD: Connect to server (backward compatibility)
	 * Returns Map<String, Object> format
	 */
	public Map<String, Object> connectToServer(String serverId) {
		try {
			// Use the new connectToServerInternal method
			ConnectionResult result = connectToServerInternal(serverId);

			Map<String, Object> response = new HashMap<>();
			response.put("type", "connectServer");
			response.put("success", result.isSuccess());
			response.put("serverId", serverId);
			response.put("connected", result.isSuccess());
			response.put("message", result.getMessage());

			if (result.isSuccess()) {
				response.put("serverName", result.getServerInfo().getName());
				response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
			} else {
				response.put("error", result.getMessage());

				// Add certificate error details if applicable
				if (isCertificateValidationError(result.getMessage())) {
					ServerInfo serverInfo = registeredServers.get(serverId);
					if (serverInfo != null) {
						response.put("certificateError", true);
						response.put("certificateInstructions", getCertificateInstructions(serverInfo));
					}
				}
			}

			return response;

		} catch (Exception e) {
			String errorMsg = "Error connecting to server: " + e.getMessage();
			logger.error(errorMsg);

			Map<String, Object> response = new HashMap<>();
			response.put("type", "connectServer");
			response.put("success", false);
			response.put("error", errorMsg);

			if (isCertificateValidationError(e)) {
				ServerInfo serverInfo = registeredServers.get(serverId);
				if (serverInfo != null) {
					response.put("certificateError", true);
					response.put("certificateInstructions", getCertificateInstructions(serverInfo));
				}
			}

			return response;
		}
	}

	/**
	 * OLD METHOD: Disconnect from server (backward compatibility)
	 * Returns Map<String, Object> format
	 */
	public Map<String, Object> disconnectFromServer(String serverId) {
		try {
			boolean success = disconnectFromServerInternal(serverId);

			Map<String, Object> result = new HashMap<>();
			result.put("type", "disconnectServer");
			result.put("success", success);
			result.put("serverId", serverId);

			if (success) {
				result.put("message", "Disconnected successfully");
			} else {
				result.put("message", "Server was not connected");
			}

			return result;

		} catch (Exception e) {
			String errorMsg = "Error disconnecting from server: " + e.getMessage();
			logger.error(errorMsg);

			Map<String, Object> result = new HashMap<>();
			result.put("success", false);
			result.put("error", errorMsg);
			return result;
		}
	}

	/**
	 * Check server health (used by WebSocket handler)
	 */
	public Map<String, Object> checkServerHealth(String serverId) {
		Map<String, Object> result = new HashMap<>();

		try {
			OpcUaClient client = connectedClients.get(serverId);

			if (client == null) {
				result.put("healthy", false);
				result.put("status", "NOT_CONNECTED");
				result.put("message", "Server is not connected");
				return result;
			}

			// Try to read a simple value (Root folder)
			try {
				client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
				.get(5, TimeUnit.SECONDS);

				result.put("healthy", true);
				result.put("status", "CONNECTED");
				result.put("message", "Server is responding");
				result.put("serverId", serverId);

			} catch (Exception e) {
				result.put("healthy", false);
				result.put("status", "READ_ERROR");
				result.put("message", "Failed to read from server: " + e.getMessage());
				result.put("serverId", serverId);

				// Update status in database
				updateServerStatus(serverId, "HEALTH_CHECK_FAILED", e.getMessage());

				// Try to reconnect if it's a connection issue
				if (isConnectionLostError(e)) {
					scheduleConnectionRetry(serverId);
				}
			}

		} catch (Exception e) {
			result.put("healthy", false);
			result.put("status", "CHECK_ERROR");
			result.put("message", "Health check failed: " + e.getMessage());
			result.put("serverId", serverId);
		}

		return result;
	}

	// =========================================================================
	// NEW METHODS (Multi-Server Approach)
	// =========================================================================

	/**
	 * NEW METHOD: Discover servers on the network
	 */
	public List<ServerInfo> discoverServers() {
		List<ServerInfo> discovered = new ArrayList<>();

		try {
			// Get local IP addresses for discovery
			List<String> localIps = new ArrayList<>();
			localIps.add("localhost");
			localIps.add("127.0.0.1");

			Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
			while (interfaces.hasMoreElements()) {
				NetworkInterface iface = interfaces.nextElement();
				if (iface.isUp() && !iface.isLoopback()) {
					Enumeration<InetAddress> addresses = iface.getInetAddresses();
					while (addresses.hasMoreElements()) {
						InetAddress addr = addresses.nextElement();
						localIps.add(addr.getHostAddress());
					}
				}
			}

			// Common OPC UA ports
			int[] ports = {4840, 49320, 62541, 4334, 51110};

			// Try discovery on each IP and port combination
			for (String ip : localIps) {
				for (int port : ports) {
					String endpointUrl = String.format("opc.tcp://%s:%d", ip, port);

					try {
						List<EndpointDescription> endpoints = DiscoveryClient
								.getEndpoints(endpointUrl)
								.get(2000, TimeUnit.MILLISECONDS); // Short timeout

						if (!endpoints.isEmpty()) {
							ServerInfo server = new ServerInfo();
							server.setId("DISCOVERED_" + UUID.randomUUID().toString().substring(0, 8));
							server.setName("OPC UA Server at " + ip + ":" + port);
							server.setEndpointUrl(endpointUrl);
							server.setDiscovered(true);
							server.setAvailable(true);

							// Get security policies available
							Set<String> policies = endpoints.stream()
									.map(EndpointDescription::getSecurityPolicyUri)
									.collect(Collectors.toSet());
							server.setAvailableSecurityPolicies(new ArrayList<>(policies));

							discovered.add(server);

							logger.info("Discovered server: {} - {}", endpointUrl, policies);
						}
					} catch (Exception e) {
						// Expected - no server at this endpoint
					}
				}
			}

		} catch (Exception e) {
			logger.error("Error discovering servers: {}", e.getMessage(), e);
		}

		return discovered;
	}

	/**
	 * NEW METHOD: Register a new server (does not connect automatically)
	 */
	//    public ServerInfo registerServer(int identifier ,String name, String endpointUrl, String securityPolicy) {
	//        String serverId = "SRV_" + serverIdCounter.getAndIncrement();
	//        
	//        ServerInfo serverInfo = new ServerInfo();
	//        serverInfo.setId(serverId);
	//        serverInfo.setName(name);
	//        serverInfo.setIdentifier(identifier);
	//        serverInfo.setEndpointUrl(endpointUrl);
	//        serverInfo.setSecurityPolicy(securityPolicy);
	//        serverInfo.setAutoConnect(true);
	//        serverInfo.setAutoRetry(true);
	//        serverInfo.setDiscovered(false);
	//        serverInfo.setAvailable(false);
	//        serverInfo.setRegisteredAt(new Date());
	//        
	//        // Initialize retry count
	//        connectionRetryCounts.put(serverId, 0);
	//        
	//        // Create server-specific security directory
	//        createServerSecurityDirectory(serverId);
	//        
	//        // Save to database
	//        saveServerToDatabase(serverInfo);
	//        
	//        // Store in memory
	//        registeredServers.put(serverId, serverInfo);
	//        
	//        logger.info("Registered server: {} - {}", serverId, name);
	//        return serverInfo;
	//    }

	/**
	 * NEW METHOD: Register a new server (does not connect automatically)
	 */
	public ServerInfo registerServer(int identifier, String name, String endpointUrl, String securityPolicy) {
		String serverId = "SRV_" + serverIdCounter.getAndIncrement();

		ServerInfo serverInfo = new ServerInfo();
		serverInfo.setId(serverId);
		serverInfo.setIdentifier(identifier);
		serverInfo.setName(name);
		serverInfo.setEndpointUrl(endpointUrl);
		serverInfo.setSecurityPolicy(securityPolicy);
		serverInfo.setAutoConnect(true);
		serverInfo.setAutoRetry(true);
		serverInfo.setDiscovered(false);
		serverInfo.setAvailable(false);
		serverInfo.setRegisteredAt(new Date());
		serverInfo.setOrigin("NEW");

		// Initialize retry count
		connectionRetryCounts.put(serverId, 0);

		// Create server-specific security directory
		createServerSecurityDirectory(serverId);

		// Save to database
		saveServerToDatabase(serverInfo);

		// Store in memory
		registeredServers.put(serverId, serverInfo);

		logger.info("Registered server: {} (identifier={}) - {}", 
				serverId, identifier, name);
		return serverInfo;
	}

	/**
	 * NEW METHOD: Connect to a registered server (returns ConnectionResult)
	 */
	public ConnectionResult connectToServerInternal(String serverId) {
		ServerInfo serverInfo = registeredServers.get(serverId);
		if (serverInfo == null) {
			return ConnectionResult.error("Server not found: " + serverId);
		}

		OpcUaClient client = null;

		try {
			logger.info("Connecting to server: {} - {}", serverId, serverInfo.getName());

			// NOTIFY: Connection starting - ONLY ONE NOTIFICATION
			statusNotifier.notifyConnecting(serverId, serverInfo);

			updateServerStatus(serverId, "CONNECTING", null);

			// Handle certificate requirements
			handleCertificateRequirements(serverId);

			// connect client
			client = createClient(serverInfo);
			client.connect().get(30, TimeUnit.SECONDS);

			// Store connected client
			connectedClients.put(serverId, client);
			updateServerStatus(serverId, "CONNECTED", null);

			// Reset retry count on successful connection
			connectionRetryCounts.put(serverId, 0);

			logger.info("Successfully connected to server: {}", serverId);

			// Start health monitoring for this server
			startHealthMonitoring(serverId, client);

			// NOTIFY: Connection successful - ONLY ONE NOTIFICATION
			statusNotifier.notifyConnected(serverId, serverInfo);

			return ConnectionResult.success(serverInfo, client);
			//		}catch (Exception e) {
			//
			//		    Throwable root = getRootCause(e);
			//		    String msg = root.getMessage() != null ? root.getMessage().toLowerCase() : "";
			//
			//		    // CERTIFICATE ERRORS (NO RETRY)
			//		    if (isCertificateValidationError(msg)) {
			//
			//		        updateServerStatus(serverId, "CERTIFICATE_ERROR", root.getMessage());
			//
			//		        statusNotifier.notifyCertificateError(
			//		            serverId, serverInfo.getName(), root.getMessage()
			//		        );
			//
			//		        logger.error("CERTIFICATE ERROR → Waiting for user action: {}", root.getMessage());
			//
			//		        return ConnectionResult.error("CERTIFICATE_ERROR");
			//
			//		    }
			//
			//		    // NETWORK ERRORS (RETRY)
			//		    else if (isNetworkError(root)) {
			//
			//		        updateServerStatus(serverId, "NETWORK_ERROR", root.getMessage());
			//
			//		        statusNotifier.notifyConnectionFailed(
			//		            serverId, serverInfo.getName(), root.getMessage(),
			//		            connectionRetryCounts.getOrDefault(serverId, 0)
			//		        );
			//
			//		        if (serverInfo.isAutoRetry()) {
			//		            scheduleConnectionRetry(serverId);
			//		        }
			//
			//		        return ConnectionResult.error("NETWORK_ERROR");
			//
			//		    }
			//
			//		    // TIMEOUT ERRORS (RETRY)
			//		    else if (isTimeoutError(root)) {
			//
			//		        updateServerStatus(serverId, "TIMEOUT", root.getMessage());
			//
			//		        statusNotifier.notifyConnectionFailed(
			//		            serverId, serverInfo.getName(), "Connection timeout",
			//		            connectionRetryCounts.getOrDefault(serverId, 0)
			//		        );
			//
			//		        scheduleConnectionRetry(serverId);
			//
			//		        return ConnectionResult.error("TIMEOUT");
			//
			//		    }
			//
			//		    // FATAL CONFIG / INTERNAL ERRORS (NO RETRY)
			//		    else {
			//
			//		        updateServerStatus(serverId, "FATAL_ERROR", root.getMessage());
			//
			//		        statusNotifier.notifyStatus(
			//		            serverId, "FATAL_ERROR", root.getMessage(), false, Map.of()
			//		        );
			//
			//		        logger.error("FATAL OPC ERROR → NOT RETRYING", e);
			//		        
			//		        if (serverInfo.isAutoRetry() && !hasExceededMaxRetries(serverId)) {
			//					scheduleConnectionRetry(serverId);
			//				}
			//
			//		        return ConnectionResult.error("FATAL_ERROR");
			//
			//		    }
			//		}finally {
			//
			//		    // CLEANUP ONLY IF NOT CONNECTED
			//		    if (client != null && !connectedClients.containsKey(serverId)) {
			//		        try {
			//		            client.disconnect();
			//		        } catch (Exception ignored) {}
			//		    }
			//		}

		}catch (Exception e) {
			String errorMsg = "Failed to connect to server: " + e.getMessage();
			logger.error("Connection failed for {}: {}", serverId, errorMsg, e);

			updateServerStatus(serverId, "ERROR", errorMsg);

			// NOTIFY: Connection failed - ONLY ONE NOTIFICATION
			int retryCount = connectionRetryCounts.getOrDefault(serverId, 0);
			statusNotifier.notifyConnectionFailed(serverId, serverInfo, errorMsg, retryCount);

			// Handle certificate validation errors specially
			if (isCertificateValidationError(e)) {
				handleCertificateError(serverId, e);

				// NOTIFY: Certificate error - ONLY ONE NOTIFICATION
				statusNotifier.notifyCertificateError(serverId, serverInfo, errorMsg);

				if (serverInfo.isAutoRetry() && !hasExceededMaxRetries(serverId)) {
					scheduleConnectionRetry(serverId);
				}

				// Don't retry immediately for certificate errors
				// Wait for user to add certificate
				return ConnectionResult.error("Certificate validation failed: " + e.getMessage());
			} else {
				// Schedule retry if server is configured for auto-retry
				if (serverInfo.isAutoRetry() && !hasExceededMaxRetries(serverId)) {
					scheduleConnectionRetry(serverId);
				}
			}

			return ConnectionResult.error(errorMsg);
		}
	}

	private Throwable getRootCause(Throwable t) {
		Throwable cause = t;
		while (cause.getCause() != null && cause.getCause() != cause) {
			cause = cause.getCause();
		}
		return cause;
	}

	private boolean isNetworkError(Throwable t) {
		return t instanceof java.net.ConnectException
				|| t instanceof java.net.SocketException
				|| t instanceof java.net.NoRouteToHostException
				|| t instanceof java.net.UnknownHostException
				|| (t.getMessage() != null && (
						t.getMessage().toLowerCase().contains("connection refused") ||
						t.getMessage().toLowerCase().contains("broken pipe")
						));
	}

	private boolean isTimeoutError(Throwable t) {
		return t instanceof TimeoutException
				|| (t.getMessage() != null && 
				t.getMessage().toLowerCase().contains("timeout"));
	}



	/**
	 * Send initial status for all servers when WebSocket connects
	 * Uses existing notification system
	 */
	//	public void sendInitialStatusForAllServers() {
	//		if (registeredServers.isEmpty() || statusNotifier == null) {
	//			logger.debug("No registered servers or notifier unavailable");
	//			return;
	//		}
	//
	//		int count = 0;
	//		for (ServerInfo serverInfo : registeredServers.values()) {
	//			try {
	//				String serverId = serverInfo.getId();
	//				OpcUaClient client = connectedClients.get(serverId);
	//
	//				String status;
	//				String message;
	//				boolean success;
	//
	//				if (client != null) {
	//					status = "CONNECTED";
	//					message = "Server is connected";
	//					success = true;
	//				} else {
	//					status = "DISCONNECTED";
	//					message = "Server is not connected";
	//					success = false;
	//				}
	//
	//				// Create data with consistent format
	//				Map<String, Object> data = new HashMap<>();
	//				data.put("serverName", serverInfo.getName());
	//				data.put("endpointUrl", serverInfo.getEndpointUrl());
	//				data.put("event", "initial_status");
	//				data.put("timestamp", System.currentTimeMillis());
	//				data.put("identifier", serverInfo.getIdentifier());
	//
	//				// Use existing notification system
	//				statusNotifier.notifyStatus(serverId, status, message, success, data);
	//
	//				count++;
	//				Thread.sleep(50); // Small delay
	//
	//			} catch (Exception e) {
	//				logger.error("Error sending initial status for server {}: {}", 
	//						serverInfo.getId(), e.getMessage());
	//			}
	//		}
	//
	//		logger.info("Sent initial status for {} servers", count);
	//	}

	public void sendInitialStatusForAllServers() {
		if (registeredServers.isEmpty() || statusNotifier == null) return;

		for (ServerInfo serverInfo : registeredServers.values()) {
			try {
				String serverId = serverInfo.getId();
				OpcUaClient client = connectedClients.get(serverId);

				String status = (client != null) ? "CONNECTED" : "DISCONNECTED";
				String message = (client != null) ? "Server is connected" : "Server is not connected";
				boolean success = (client != null);

				Map<String, Object> data = new HashMap<>();
				data.put("event", "initial_status");
				data.put("timestamp", System.currentTimeMillis());

				data.put("serverName", serverInfo.getName());
				data.put("endpointUrl", serverInfo.getEndpointUrl());

				// these two were your problem areas
				data.put("identifier", serverInfo.getIdentifier());
				data.put("origin", serverInfo.getOrigin());

				// optional (handy for frontend)
				data.put("serverInfo", serverInfo);

				statusNotifier.notifyStatus(serverId, status, message, success, data);

				Thread.sleep(30);
			} catch (Exception e) {
				logger.error("Error sending initial status for server {}: {}", serverInfo.getId(), e.getMessage());
			}
		}
	}


	/**
	 * NEW METHOD: Disconnect from a server
	 */
	public boolean disconnectFromServerInternal(String serverId) {
		try {

			ServerInfo serverInfo = registeredServers.get(serverId);

			OpcUaClient client = connectedClients.get(serverId);

			if (client != null) {
				client.disconnect().get(10, TimeUnit.SECONDS);
				connectedClients.remove(serverId);
				updateServerStatus(serverId, "DISCONNECTED", "Manually disconnected");
				logger.info("Disconnected from server: {}", serverId);

				// Send disconnected notification
				Map<String, Object> data = new HashMap<>();
				data.put("type", "disconnectServerManually");
				data.put("serverName", serverInfo.getName());
				data.put("endpointUrl", serverInfo.getEndpointUrl());
				data.put("event", "manual_disconnect");
				data.put("timestamp", System.currentTimeMillis());

				statusNotifier.notifyStatus(serverId, "DISCONNECTED", 
						"Manually disconnected", false, data);

				return true;
			}

			return false;

		} catch (Exception e) {
			logger.error("Error disconnecting from server {}: {}", serverId, e.getMessage(), e);
			return false;
		}
	}

	/**
	 * Get client for a specific server
	 */
	public OpcUaClient getClient(String serverId) {
		return connectedClients.get(serverId);
	}

	/**
	 * Get all connected clients
	 */
	public Map<String, OpcUaClient> getConnectedClients() {
		return new HashMap<>(connectedClients);
	}

	/**
	 * Get server information
	 */
	public ServerInfo getServerInfo(String serverId) {
		return registeredServers.get(serverId);
	}

	/**
	 * Get all registered servers
	 */
	public List<ServerInfo> getAllServers() {
		return new ArrayList<>(registeredServers.values());
	}

	// =========================================================================
	// PRIVATE HELPER METHODS
	// =========================================================================

	//    private void loadExistingServersFromDatabase() {
	//        try {
	//            var collection = mongoDatabase.getCollection("servers");
	//            var cursor = collection.find().iterator();
	//            
	//            int count = 0;
	//            while (cursor.hasNext()) {
	//                var doc = cursor.next();
	//                ServerInfo serverInfo = new ServerInfo();
	//                
	//                serverInfo.setId(doc.getString("id"));
	//                serverInfo.setName(doc.getString("name"));
	//                serverInfo.setEndpointUrl(doc.getString("endpointUrl"));
	//                serverInfo.setSecurityPolicy(doc.getString("securityPolicy"));
	//                serverInfo.setAutoConnect(doc.getBoolean("autoConnect", true));
	//                serverInfo.setAutoRetry(doc.getBoolean("autoRetry", true));
	//                serverInfo.setDiscovered(doc.getBoolean("discovered", false));
	//                serverInfo.setAvailable(doc.getBoolean("available", false));
	//                
	//                if (doc.get("registeredAt") != null) {
	//                    serverInfo.setRegisteredAt(doc.getDate("registeredAt"));
	//                }
	//                
	//                registeredServers.put(serverInfo.getId(), serverInfo);
	//                connectionRetryCounts.put(serverInfo.getId(), 0);
	//                count++;
	//            }
	//            
	//            logger.info("Loaded {} servers from database", count);
	//            
	//            // Auto-connect to servers configured for auto-connect
	//            for (ServerInfo server : registeredServers.values()) {
	//                if (server.isAutoConnect()) {
	//                    retryScheduler.schedule(() -> {
	//                        try {
	//                            connectToServerInternal(server.getId());
	//                        } catch (Exception e) {
	//                            logger.error("Failed to auto-connect to server {}: {}", 
	//                                server.getId(), e.getMessage());
	//                        }
	//                    }, 5, TimeUnit.SECONDS); // Stagger connections
	//                }
	//            }
	//            
	//        } catch (Exception e) {
	//            logger.error("Error loading servers from database: {}", e.getMessage(), e);
	//        }
	//    }

	//	private void loadExistingServersFromDatabase() {
	//		try {
	//			var collection = mongoDatabase.getCollection("machine_db");
	//			var cursor = collection.find().iterator();
	//
	//			int maxId = 0;
	//			int count = 0;
	//			while (cursor.hasNext()) {
	//				var doc = cursor.next();
	//				ServerInfo serverInfo = new ServerInfo();
	//
	//				serverInfo.setId(doc.getString("id"));
	//				serverInfo.setName(doc.getString("name"));
	//				serverInfo.setEndpointUrl(doc.getString("endpointUrl"));
	//				serverInfo.setSecurityPolicy(doc.getString("securityPolicy"));
	//				serverInfo.setAutoConnect(doc.getBoolean("autoConnect", true));
	//				serverInfo.setAutoRetry(doc.getBoolean("autoRetry", true));
	//				serverInfo.setDiscovered(doc.getBoolean("discovered", false));
	//				serverInfo.setAvailable(doc.getBoolean("available", false));
	//				serverInfo.setOrigin("EXISTING");
	//				serverInfo.setIdentifier(doc.getString("identifier"));
	//
	//				if (doc.get("registeredAt") != null) {
	//					serverInfo.setRegisteredAt(doc.getDate("registeredAt"));
	//				}
	//
	//				registeredServers.put(serverInfo.getId(), serverInfo);
	//				connectionRetryCounts.put(serverInfo.getId(), 0);
	//				count++;
	//
	//				// Extract numeric ID part to find the maximum
	//				String id = serverInfo.getId();
	//				if (id != null && id.startsWith("SRV_")) {
	//					try {
	//						int numId = Integer.parseInt(id.substring(4));
	//						if (numId > maxId) {
	//							maxId = numId;
	//						}
	//					} catch (NumberFormatException e) {
	//						// Ignore if ID format is not numeric
	//					}
	//				}
	//			}
	//
	//			// Set the counter to maxId + 1
	//			serverIdCounter.set(maxId + 1);
	//
	//			logger.info("Loaded {} servers from database, next server ID will be: SRV_{}", 
	//					count, serverIdCounter.get());
	//
	//			// Auto-connect to servers configured for auto-connect
	//			for (ServerInfo server : registeredServers.values()) {
	//				if (server.isAutoConnect()) {
	//					retryScheduler.schedule(() -> {
	//						try {
	//							connectToServerInternal(server.getId());
	//						} catch (Exception e) {
	//							logger.error("Failed to auto-connect to server {}: {}", 
	//									server.getId(), e.getMessage());
	//						}
	//					}, 5, TimeUnit.SECONDS); // Stagger connections
	//				}
	//			}
	//
	//		} catch (Exception e) {
	//			logger.error("Error loading servers from database: {}", e.getMessage(), e);
	//		}
	//	}

	//	private void loadExistingServersFromDatabase() {
	//	    try {
	//	        var collection = mongoDatabase.getCollection("machine_db");
	//	        var cursor = collection.find().iterator();
	//
	//	        int maxId = 0;
	//	        int count = 0;
	//
	//	        while (cursor.hasNext()) {
	//	            var doc = cursor.next();
	//
	//	            // Canonical key in your "correct" docs is "id"
	//	            String id = doc.getString("id");
	//
	//	            // If you want to IGNORE wrong docs completely:
	//	            if (id == null || id.isBlank()) {
	//	                // Optionally: you can try fallback to "serverId" for older wrong docs,
	//	                // but it's better to skip them and clean DB via migration.
	//	                // String fallback = doc.getString("serverId");
	//	                // if (fallback == null || fallback.isBlank()) continue;
	//	                // id = fallback;
	//	                continue;
	//	            }
	//
	//	            ServerInfo serverInfo = new ServerInfo();
	//	            serverInfo.setId(id);
	//	            serverInfo.setName(doc.getString("name"));
	//	            serverInfo.setEndpointUrl(doc.getString("endpointUrl"));
	//	            serverInfo.setSecurityPolicy(doc.getString("securityPolicy"));
	//	            serverInfo.setAutoConnect(doc.getBoolean("autoConnect", true));
	//	            serverInfo.setAutoRetry(doc.getBoolean("autoRetry", true));
	//	            serverInfo.setDiscovered(doc.getBoolean("discovered", false));
	//	            serverInfo.setAvailable(doc.getBoolean("available", false));
	//
	//	            // IMPORTANT: identifier
	//	            Object identifierObj = doc.get("identifier");
	//	            int identifier = 0;
	//	            if (identifierObj instanceof Number) {
	//	                identifier = ((Number) identifierObj).intValue();
	//	            } else if (identifierObj instanceof String) {
	//	                try { identifier = Integer.parseInt((String) identifierObj); } catch (Exception ignored) {}
	//	            }
	//	            serverInfo.setIdentifier(identifier);
	//
	//	            // IMPORTANT: origin (default EXISTING)
	//	            String origin = doc.getString("origin");
	//	            serverInfo.setOrigin(origin != null ? origin : "EXISTING");
	//
	//	            if (doc.get("registeredAt") != null) {
	//	                serverInfo.setRegisteredAt(doc.getDate("registeredAt"));
	//	            }
	//
	//	            registeredServers.put(serverInfo.getId(), serverInfo);
	//	            connectionRetryCounts.put(serverInfo.getId(), 0);
	//	            count++;
	//
	//	            // Extract numeric part for counter
	//	            if (id.startsWith("SRV_")) {
	//	                try {
	//	                    int numId = Integer.parseInt(id.substring(4));
	//	                    if (numId > maxId) maxId = numId;
	//	                } catch (NumberFormatException ignored) {}
	//	            }
	//	        }
	//
	//	        serverIdCounter.set(maxId + 1);
	//
	//	        logger.info("Loaded {} servers from database, next server ID will be: SRV_{}",
	//	                count, serverIdCounter.get());
	//
	//	        for (ServerInfo server : registeredServers.values()) {
	//	            if (server.isAutoConnect()) {
	//	                retryScheduler.schedule(() -> {
	//	                    try {
	//	                        connectToServerInternal(server.getId());
	//	                    } catch (Exception e) {
	//	                        logger.error("Failed to auto-connect to server {}: {}", server.getId(), e.getMessage());
	//	                    }
	//	                }, 5, TimeUnit.SECONDS);
	//	            }
	//	        }
	//
	//	    } catch (Exception e) {
	//	        logger.error("Error loading servers from database: {}", e.getMessage(), e);
	//	    }
	//	}

	private void loadExistingServersFromDatabase() {
		try {
			var collection = mongoDatabase.getCollection("machine_db");
			var cursor = collection.find().iterator();

			int maxId = 0;
			int count = 0;

			while (cursor.hasNext()) {
				var doc = cursor.next();

				// Canonical key in your "correct" docs is "id"
				String id = doc.getString("id");

				// If you want to IGNORE wrong docs completely:
				if (id == null || id.isBlank()) {
					continue;
				}

				ServerInfo serverInfo = new ServerInfo();
				serverInfo.setId(id);
				serverInfo.setName(doc.getString("name"));
				serverInfo.setEndpointUrl(doc.getString("endpointUrl"));
				serverInfo.setSecurityPolicy(doc.getString("securityPolicy"));
				serverInfo.setAutoConnect(doc.getBoolean("autoConnect", true));
				serverInfo.setAutoRetry(doc.getBoolean("autoRetry", true));
				serverInfo.setDiscovered(doc.getBoolean("discovered", false));
				serverInfo.setAvailable(doc.getBoolean("available", false));

				// IMPORTANT: identifier
				Object identifierObj = doc.get("identifier");
				int identifier = 0;
				if (identifierObj instanceof Number) {
					identifier = ((Number) identifierObj).intValue();
				} else if (identifierObj instanceof String) {
					try { identifier = Integer.parseInt((String) identifierObj); } catch (Exception ignored) {}
				}
				serverInfo.setIdentifier(identifier);

				// IMPORTANT: origin (default EXISTING)
				String origin = doc.getString("origin");
				serverInfo.setOrigin(origin != null ? origin : "EXISTING");

				// FIXED: Handle registeredAt field which might be stored as Long
				Object registeredAtObj = doc.get("registeredAt");
				if (registeredAtObj != null) {
					if (registeredAtObj instanceof Date) {
						// Already a Date object
						serverInfo.setRegisteredAt((Date) registeredAtObj);
					} else if (registeredAtObj instanceof Long) {
						// Convert milliseconds to Date
						serverInfo.setRegisteredAt(new Date((Long) registeredAtObj));
					} else if (registeredAtObj instanceof String) {
						// Try to parse from string
						try {
							// Try ISO format first
							serverInfo.setRegisteredAt(java.util.Date.from(
									java.time.Instant.parse((String) registeredAtObj)
									));
						} catch (Exception e) {
							// If parsing fails, use current date
							serverInfo.setRegisteredAt(new Date());
						}
					}
				}

				registeredServers.put(serverInfo.getId(), serverInfo);
				connectionRetryCounts.put(serverInfo.getId(), 0);
				count++;

				// Extract numeric part for counter
				if (id.startsWith("SRV_")) {
					try {
						int numId = Integer.parseInt(id.substring(4));
						if (numId > maxId) maxId = numId;
					} catch (NumberFormatException ignored) {}
				}
			}

			serverIdCounter.set(maxId + 1);

			logger.info("Loaded {} servers from database, next server ID will be: SRV_{}",
					count, serverIdCounter.get());

			for (ServerInfo server : registeredServers.values()) {
				if (server.isAutoConnect()) {
					retryScheduler.schedule(() -> {
						try {
							connectToServerInternal(server.getId());
						} catch (Exception e) {
							logger.error("Failed to auto-connect to server {}: {}", server.getId(), e.getMessage());
						}
					}, 5, TimeUnit.SECONDS);
				}
			}

		} catch (Exception e) {
			logger.error("Error loading servers from database: {}", e.getMessage(), e);
		}
	}


	private void startHealthMonitoring(String serverId, OpcUaClient client) {
		healthScheduler.scheduleAtFixedRate(() -> {
			try {
				checkServerHealthInternal(serverId, client);
			} catch (Exception e) {
				logger.debug("Health check error for {}: {}", serverId, e.getMessage());
			}
		}, 60, 60, TimeUnit.SECONDS); // Check every 60 seconds
	}

	private void checkServerHealthInternal(String serverId, OpcUaClient client) {

		ServerInfo serverInfo = registeredServers.get(serverId);
		if (serverInfo == null) return;


		try {
			// Simple read to check connection
			client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
			.get(5, TimeUnit.SECONDS);

			// Server is healthy - use existing notifier
			statusNotifier.notifyStatus(serverId, "CONNECTED", "Server is responding", true, 
					createHealthData(serverInfo, "HEALTHY", null));

			updateServerStatus(serverId, "CONNECTED", "Healthy");

		} catch (Exception e) {
			logger.warn("Server {} health check failed: {}", serverId, e.getMessage());
			updateServerStatus(serverId, "CONNECTION_LOST", e.getMessage());

			// Connection lost - use existing notifier
			Map<String, Object> data = createHealthData(serverInfo, "UNHEALTHY", e.getMessage());
			data.put("error", e.getMessage());
			statusNotifier.notifyStatus(serverId, "ERROR", 
					"Health check failed: " + e.getMessage(), false, data);

			// Try to reconnect
			//            ServerInfo serverInfo = registeredServers.get(serverId);
			if (serverInfo != null && serverInfo.isAutoRetry() && !hasExceededMaxRetries(serverId)) {
				scheduleConnectionRetry(serverId);
			}
		}
	}

	/**
	 * Helper to create consistent health check data
	 */
	private Map<String, Object> createHealthData(ServerInfo serverInfo, String healthStatus, String error) {
		Map<String, Object> data = new HashMap<>();
		data.put("serverName", serverInfo.getName());
		data.put("endpointUrl", serverInfo.getEndpointUrl());
		data.put("healthStatus", healthStatus);
		data.put("event", "health_check");
		data.put("timestamp", System.currentTimeMillis());
		data.put("identifier", serverInfo.getIdentifier());

		if (error != null) {
			data.put("error", error);
		}

		return data;
	}

	private void scheduleConnectionRetry(String serverId) {
		int currentRetryCount = connectionRetryCounts.getOrDefault(serverId, 0) + 1;
		connectionRetryCounts.put(serverId, currentRetryCount);

		if (currentRetryCount > maxRetries) {
			logger.error("Maximum connection retries ({}) exceeded for server {}", maxRetries, serverId);

			ServerInfo serverInfo = registeredServers.get(serverId);
			if (serverInfo != null && statusNotifier != null) {
				Map<String, Object> data = new HashMap<>();
				data.put("serverName", serverInfo.getName());
				data.put("retryCount", currentRetryCount);
				data.put("maxRetries", maxRetries);
				data.put("event", "max_retries_exceeded");

				statusNotifier.notifyStatus(serverId, "MAX_RETRIES_EXCEEDED", 
						"Maximum connection retries (" + maxRetries + ") exceeded", false, data);
			}

			updateServerStatus(serverId, "MAX_RETRIES_EXCEEDED", 
					"Maximum connection retries (" + maxRetries + ") exceeded");
			return;
		}

		int delaySeconds = calculateExponentialBackoffDelay(currentRetryCount);

		logger.info("Scheduling connection retry {} for server {} in {} seconds", 
				currentRetryCount, serverId, delaySeconds);

		// Send retry scheduled notification
		ServerInfo serverInfo = registeredServers.get(serverId);
		if (serverInfo != null && statusNotifier != null) {
			statusNotifier.notifyRetryScheduled(serverId, serverInfo, currentRetryCount, delaySeconds);
		}

		retryScheduler.schedule(() -> {
			logger.info("Executing connection retry {} for server: {}", currentRetryCount, serverId);
			connectToServerInternal(serverId);
		}, delaySeconds, TimeUnit.SECONDS);
	}

	private int calculateExponentialBackoffDelay(int retryCount) {
		// Exponential backoff with jitter
		int baseDelay = retryDelaySeconds;
		int maxDelay = 300; // 5 minutes
		int exponentialDelay = (int) Math.min(baseDelay * Math.pow(2, retryCount - 1), maxDelay);

		// Add jitter (±20%)
		Random random = new Random();
		int jitter = (int) (exponentialDelay * 0.2 * random.nextDouble());
		boolean addJitter = random.nextBoolean();

		return addJitter ? exponentialDelay + jitter : exponentialDelay - jitter;
	}

	private boolean hasExceededMaxRetries(String serverId) {
		return connectionRetryCounts.getOrDefault(serverId, 0) >= maxRetries;
	}

	private void startCertificateMonitor() {
		certificateMonitorScheduler.scheduleAtFixedRate(() -> {
			try {
				monitorAndRetryCertificateErrors();
			} catch (Exception e) {
				logger.error("Error in certificate monitor: {}", e.getMessage());
			}
		}, 30, 30, TimeUnit.SECONDS); // Check every 30 seconds
	}

	private void monitorAndRetryCertificateErrors() {
		for (ServerInfo serverInfo : registeredServers.values()) {
			String serverId = serverInfo.getId();
			String status = getServerStatusFromDatabase(serverId);

			if ("CERTIFICATE_ERROR".equals(status)) {
				// Check if certificates have been added
				File trustedCertDir = getServerTrustedCertDir(serverId);
				File[] certificateFiles = trustedCertDir.listFiles((dir, name) -> 
				name.endsWith(".der") || name.endsWith(".crt") || name.endsWith(".pem"));

				if (certificateFiles != null && certificateFiles.length > 0) {
					logger.info("Certificates found for server {}, attempting to reconnect", serverId);
					retryScheduler.schedule(() -> {
						connectToServerInternal(serverId);
					}, 2, TimeUnit.SECONDS);
				}
			}
		}
	}

	private OpcUaClient createClient(ServerInfo serverInfo) throws Exception {
		String serverId = serverInfo.getId();

		// Discover endpoints
		List<EndpointDescription> endpoints = DiscoveryClient.getEndpoints(serverInfo.getEndpointUrl()).get();

		SecurityPolicy policy = mapSecurityPolicy(serverInfo.getSecurityPolicy());
		EndpointDescription selectedEndpoint = endpoints.stream()
				.filter(e -> e.getSecurityPolicyUri().equals(policy.getUri()))
				.findFirst()
				.orElseThrow(() -> new RuntimeException("No suitable endpoint found for policy: " + policy));

		// Create identity provider (anonymous for now)
		IdentityProvider identityProvider = new AnonymousProvider();

		// Generate or load certificate
		KeyPair keyPair = loadOrGenerateKeyPair(serverId);
		X509Certificate certificate = loadOrGenerateCertificate(keyPair, serverId);

		// Create certificate validator with server-specific trust list
		DefaultClientCertificateValidator certificateValidator = createCertificateValidator(serverId);

		// Build config with server-specific application info
		OpcUaClientConfig config = OpcUaClientConfig.builder()
				.setEndpoint(selectedEndpoint)
				.setKeyPair(keyPair)
				.setCertificate(certificate)
				.setCertificateValidator(certificateValidator)
				.setIdentityProvider(identityProvider)
				.setApplicationName(LocalizedText.english(applicationName + "-" + serverId))
				.setApplicationUri(applicationUri + "-" + serverId)
				.setRequestTimeout(uint(120000))
				.build();

		return OpcUaClient.create(config);
	}

	private void handleCertificateRequirements(String serverId) {
		try {
			File trustedCertDir = getServerTrustedCertDir(serverId);

			if (!trustedCertDir.exists()) {
				trustedCertDir.mkdirs();
				logger.info("Created trusted certificates directory for server {}: {}", 
						serverId, trustedCertDir.getAbsolutePath());

				// Create certificate instructions
				createCertificateInstructions(serverId, trustedCertDir);
			}

			File[] certificateFiles = trustedCertDir.listFiles((dir, name) -> 
			name.endsWith(".der") || name.endsWith(".crt") || name.endsWith(".pem"));

			if (certificateFiles == null || certificateFiles.length == 0) {
				logger.warn("No trusted certificates found for server {} in: {}", 
						serverId, trustedCertDir.getAbsolutePath());
				logger.info("The application will attempt to connect without trusted certificates");
				logger.info("Certificate validation may fail. Add server certificates to the trusted folder.");
			} else {
				logger.info("Found {} trusted certificate(s) for server {}", certificateFiles.length, serverId);
			}
		} catch (Exception e) {
			logger.warn("Error handling certificate requirements for server {}: {}", serverId, e.getMessage());
		}
	}

	private void createCertificateInstructions(String serverId, File certDir) {
		try {
			File readme = new File(certDir.getParent(), "README-CERTIFICATES-" + serverId + ".txt");
			try (PrintWriter writer = new PrintWriter(new FileWriter(readme))) {
				ServerInfo serverInfo = registeredServers.get(serverId);

				writer.println("OPC UA Client Certificate Setup Instructions");
				writer.println("============================================");
				writer.println("Server: " + (serverInfo != null ? serverInfo.getName() : serverId));
				writer.println("Endpoint: " + (serverInfo != null ? serverInfo.getEndpointUrl() : ""));
				writer.println();
				writer.println("1. Place server certificates in this folder:");
				writer.println("   " + certDir.getAbsolutePath());
				writer.println();
				writer.println("2. Supported formats:");
				writer.println("   - .der (Binary DER encoded)");
				writer.println("   - .crt (PEM encoded)");
				writer.println("   - .pem (PEM encoded)");
				writer.println();
				writer.println("3. Getting server certificate:");
				writer.println("   - Connect to the server using another client");
				writer.println("   - Export the server certificate from server configuration");
				writer.println("   - Copy to the above folder");
				writer.println();
				writer.println("4. For testing without certificates:");
				writer.println("   - Set securityPolicy=None when registering the server");
				writer.println("   - Use anonymous authentication");
				writer.println();
				writer.println("Current security policy: " + (serverInfo != null ? serverInfo.getSecurityPolicy() : "Unknown"));
				writer.println();
				writer.println("5. After adding certificate:");
				writer.println("   - The system will automatically detect and retry connection");
				writer.println("   - Check application logs for connection status");
			}
			logger.info("Certificate instructions created for server {}: {}", 
					serverId, readme.getAbsolutePath());
		} catch (Exception e) {
			logger.warn("Failed to create certificate instructions for server {}: {}", serverId, e.getMessage());
		}
	}

	private void handleCertificateError(String serverId, Exception e) {
		logger.error("==================================================");
		logger.error("CERTIFICATE VALIDATION ERROR - Server: {}", serverId);
		logger.error("==================================================");
		logger.error("Error: {}", e.getMessage());
		logger.error("==================================================");
		logger.error("The application will continue monitoring for certificates...");
		logger.error("To resolve:");
		logger.error("1. Add server certificate to: {}/servers/{}/pki/trusted/certs", 
				securityBaseDir, serverId);
		logger.error("2. Or change security policy to None in server configuration");
		logger.error("==================================================");

		// Update status to indicate certificate error
		updateServerStatus(serverId, "CERTIFICATE_ERROR", e.getMessage());
	}

	private boolean isCertificateValidationError(Exception e) {
		return isCertificateValidationError(e.getMessage());
	}

	private boolean isCertificateValidationError(String message) {
		if (message == null) return false;
		String msg = message.toLowerCase();
		return msg.contains("certificate") || 
				msg.contains("validation") || 
				msg.contains("trust") ||
				msg.contains("signature") ||
				msg.contains("chain") ||
				msg.contains("hostname");
	}

	//	private boolean isCertificateValidationError(String msg) {
	//		if (msg == null) return false;
	//		String messageg = msg.toLowerCase();
	//	    return messageg.contains("certificate")
	//	        || messageg.contains("trust")
	//	        || messageg.contains("securitychecksfailed")
	//	        || messageg.contains("bad_security")
	//	        || messageg.contains("signature")
	//	        || messageg.contains("chain")
	//	        || messageg.contains("hostname")
	//	        || messageg.contains("validation");
	//	}

	private boolean isConnectionLostError(Exception e) {
		if (e.getMessage() == null) return false;
		String msg = e.getMessage().toLowerCase();
		return msg.contains("connection") || 
				msg.contains("timeout") ||
				msg.contains("closed") ||
				msg.contains("broken") ||
				e instanceof TimeoutException ||
				e instanceof java.net.ConnectException;
	}

	private String getCertificateInstructions(ServerInfo serverInfo) {
		File trustedCertDir = getServerTrustedCertDir(serverInfo.getId());
		return String.format(
				"Certificate validation failed. Please add server certificate to:\n%s\n\n" +
						"Supported formats: .der, .crt, .pem\n" +
						"After adding certificate, connection will be retried automatically.",
						trustedCertDir.getAbsolutePath()
				);
	}

	private File getServerTrustedCertDir(String serverId) {
		return new File(securityBaseDir, "servers/" + serverId + "/pki/trusted/certs");
	}

	private void createServerSecurityDirectory(String serverId) {
		try {
			Path serverDir = Paths.get(securityBaseDir, "servers", serverId);
			Files.createDirectories(serverDir);

			// Create subdirectories
			Files.createDirectories(serverDir.resolve("private"));
			Files.createDirectories(serverDir.resolve("public"));
			Files.createDirectories(serverDir.resolve("certs"));
			Files.createDirectories(serverDir.resolve("pki/trusted/certs"));
			Files.createDirectories(serverDir.resolve("pki/rejected"));

			logger.info("Created security directory for server {}: {}", serverId, serverDir);
		} catch (Exception e) {
			logger.error("Failed to create security directory for server {}: {}", serverId, e.getMessage());
		}
	}

	// =========================================================================
	// DATABASE METHODS
	// =========================================================================

	//	private void saveServerToDatabase(ServerInfo serverInfo) {
	//		try {
	//			var collection = mongoDatabase.getCollection("machine_db");
	//			var doc = new org.bson.Document();
	//
	//			doc.append("id", serverInfo.getId());
	//			doc.append("identifier", serverInfo.getIdentifier());
	//			doc.append("name", serverInfo.getName());
	//			doc.append("endpointUrl", serverInfo.getEndpointUrl());
	//			doc.append("securityPolicy", serverInfo.getSecurityPolicy());
	//			doc.append("autoConnect", serverInfo.isAutoConnect());
	//			doc.append("autoRetry", serverInfo.isAutoRetry());
	//			//            doc.append("discovered", serverInfo.isDiscovered());
	//			//            doc.append("available", serverInfo.isAvailable());
	//			//            doc.append("availableSecurityPolicies", serverInfo.getAvailableSecurityPolicies());
	//			doc.append("status", "REGISTERED");
	//			doc.append("registeredAt", serverInfo.getRegisteredAt());
	//			doc.append("createdAt", new Date());
	//			doc.append("updatedAt", new Date());
	//			doc.append("connectionRetryCount", 0);
	//
	//			collection.insertOne(doc);
	//
	//		} catch (Exception e) {
	//			logger.error("Error saving server to database: {}", e.getMessage(), e);
	//		}
	//	}
	//
	//	private void updateServerStatus(String serverId, String status, String message) {
	//		try {
	//			var collection = mongoDatabase.getCollection("machine_db");
	//			var update = new org.bson.Document("$set", 
	//					new org.bson.Document()
	//					.append("status", status)
	//					.append("lastMessage", message)
	//					.append("lastStatusUpdate", new Date())
	//					.append("updatedAt", new Date())
	//					.append("connectionRetryCount", connectionRetryCounts.getOrDefault(serverId, 0))
	//					);
	//
	//			collection.updateOne(
	//					new org.bson.Document("id", serverId),
	//					update
	//					);
	//
	//		} catch (Exception e) {
	//			logger.error("Error updating server status: {}", e.getMessage(), e);
	//		}
	//	}

	private void saveServerToDatabase(ServerInfo serverInfo) {
		try {
			var collection = mongoDatabase.getCollection("machine_db");

			org.bson.Document doc = buildServerInsertDoc(serverInfo);

			// SEND BEFORE INSERT
			publishDbObjectToWs(
					serverInfo.getId(),
					"REGISTERED",
					"Server registered (about to insert into DB)",
					true,
					doc,
					"db_before_insert"
					);

			//	        collection.insertOne(doc);

		} catch (Exception e) {
			logger.error("Error saving server to database: {}", e.getMessage(), e);
		}
	}

	private void updateServerStatus(String serverId, String status, String message) {
		try {
			var collection = mongoDatabase.getCollection("machine_db");

			org.bson.Document setDoc = buildServerStatusUpdateSetDoc(serverId, status, message);

			// Build the full "expected DB object" shape (optional)
			// If you want the *exact full object*, you must read current doc and merge.
			// But if you only want what your update will write, send setDoc.
			org.bson.Document dbObject = new org.bson.Document("id", serverId).append("$set", setDoc);

			// SEND BEFORE UPDATE
			publishDbObjectToWs(
					serverId,
					status,
					message != null ? message : "",
							"CONNECTED".equals(status), // your logic, adjust if needed
							dbObject,
							"db_before_update"
					);

			var update = new org.bson.Document("$set", setDoc);

			collection.updateOne(new org.bson.Document("id", serverId), update);

		} catch (Exception e) {
			logger.error("Error updating server status: {}", e.getMessage(), e);
		}
	}



	private String getServerStatusFromDatabase(String serverId) {
		try {
			var collection = mongoDatabase.getCollection("machine_db");
			var doc = collection.find(new org.bson.Document("id", serverId)).first();

			if (doc != null && doc.getString("status") != null) {
				return doc.getString("status");
			}
		} catch (Exception e) {
			logger.error("Error getting server status from database: {}", e.getMessage());
		}
		return "UNKNOWN";
	}

	// =========================================================================
	// HELPER METHODS FOR BACKWARD COMPATIBILITY
	// =========================================================================

	private String extractHostFromUrl(String endpointUrl) {
		try {
			// Extract host from opc.tcp://host:port
			String withoutProtocol = endpointUrl.replace("opc.tcp://", "");
			String[] parts = withoutProtocol.split(":");
			if (parts.length > 0) {
				return parts[0];
			}
			return "unknown";
		} catch (Exception e) {
			return "unknown";
		}
	}

	private int extractPortFromUrl(String endpointUrl) {
		try {
			// Extract port from opc.tcp://host:port
			String withoutProtocol = endpointUrl.replace("opc.tcp://", "");
			String[] parts = withoutProtocol.split(":");
			if (parts.length > 1) {
				return Integer.parseInt(parts[1]);
			}
			return 4840; // Default OPC UA port
		} catch (Exception e) {
			return 4840;
		}
	}

	// =========================================================================
	// SECURITY & CERTIFICATE METHODS
	// =========================================================================

	private KeyPair loadOrGenerateKeyPair(String serverId) throws Exception {
		Path serverSecurityDir = Paths.get(securityBaseDir, "servers", serverId);
		Path privateKeyPath = serverSecurityDir.resolve("private_key.pem");
		Path publicKeyPath = serverSecurityDir.resolve("public_key.pem");

		Files.createDirectories(privateKeyPath.getParent());

		if (Files.exists(privateKeyPath) && Files.exists(publicKeyPath)) {
			try {
				// Load existing keys
				byte[] privateKeyBytes = Files.readAllBytes(privateKeyPath);
				PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
				PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(privateKeySpec);

				byte[] publicKeyBytes = Files.readAllBytes(publicKeyPath);
				X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(publicKeyBytes);
				PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(publicKeySpec);

				return new KeyPair(publicKey, privateKey);
			} catch (Exception e) {
				logger.warn("Failed to load existing key pair for server {}, generating new one", serverId, e);
			}
		}

		// Generate new key pair
		KeyPair keyPair = SelfSignedCertificateGenerator.generateRsaKeyPair(2048);

		// Save for future use
		PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(keyPair.getPrivate().getEncoded());
		Files.write(privateKeyPath, privateKeySpec.getEncoded());

		X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(keyPair.getPublic().getEncoded());
		Files.write(publicKeyPath, publicKeySpec.getEncoded());

		return keyPair;
	}

	private X509Certificate loadOrGenerateCertificate(KeyPair keyPair, String serverId) throws Exception {
		Path serverSecurityDir = Paths.get(securityBaseDir, "servers", serverId);
		Path certPath = serverSecurityDir.resolve("client_certificate.der");
		Files.createDirectories(certPath.getParent());

		if (Files.exists(certPath)) {
			try {
				byte[] certBytes = Files.readAllBytes(certPath);
				CertificateFactory factory = CertificateFactory.getInstance("X.509");
				return (X509Certificate) factory.generateCertificate(
						new java.io.ByteArrayInputStream(certBytes)
						);
			} catch (Exception e) {
				logger.warn("Failed to load existing certificate for server {}, generating new one", serverId, e);
			}
		}

		// Generate new certificate
		SelfSignedCertificateBuilder builder = new SelfSignedCertificateBuilder(keyPair)
				.setCommonName(applicationName + "-" + serverId)
				.setOrganization("icontrolify technologies pvt ltd OPC UA Client")
				.setOrganizationalUnit("OPC UA")
				.setLocalityName("Pune")
				.setStateName("Maharashtra")
				.setCountryCode("IN")
				.setApplicationUri(applicationUri + "-" + serverId)
				.addDnsName("localhost")
				.addIpAddress("127.0.0.1");

		X509Certificate certificate = builder.build();

		// Save certificate
		Files.write(certPath, certificate.getEncoded());

		// Also save as PEM
		Path pemPath = serverSecurityDir.resolve("client_certificate.pem");
		String pemContent = "-----BEGIN CERTIFICATE-----\n" +
				java.util.Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(certificate.getEncoded()) +
				"\n-----END CERTIFICATE-----\n";
		Files.write(pemPath, pemContent.getBytes());

		return certificate;
	}

	private DefaultClientCertificateValidator createCertificateValidator(String serverId) throws Exception {
		Path pkiDir = Paths.get(securityBaseDir, "servers", serverId, "pki");
		Files.createDirectories(pkiDir);

		TrustListManager trustListManager = new DefaultTrustListManager(pkiDir.toFile());

		ServerInfo serverInfo = registeredServers.get(serverId);
		if (serverInfo != null && "None".equalsIgnoreCase(serverInfo.getSecurityPolicy())) {
			// No validation for None policy
			return new DefaultClientCertificateValidator(trustListManager);
		} else {
			// Standard validation for secure policies
			Set<ValidationCheck> validationChecks = ImmutableSet.of(
					ValidationCheck.APPLICATION_URI,
					ValidationCheck.HOSTNAME
					);
			return new DefaultClientCertificateValidator(trustListManager, validationChecks);
		}
	}

	private SecurityPolicy mapSecurityPolicy(String policyString) {
		if (policyString == null || "None".equalsIgnoreCase(policyString)) {
			return SecurityPolicy.None;
		}

		switch (policyString.toLowerCase()) {
		case "basic128rsa15": return SecurityPolicy.Basic128Rsa15;
		case "basic256": return SecurityPolicy.Basic256;
		case "basic256sha256": return SecurityPolicy.Basic256Sha256;
		case "aes128_sha256_rsaoaep": return SecurityPolicy.Aes128_Sha256_RsaOaep;
		case "aes256_sha256_rsapss": return SecurityPolicy.Aes256_Sha256_RsaPss;
		default:
			try {
				return SecurityPolicy.fromUri(policyString);
			} catch (Exception e) {
				logger.warn("Unknown security policy {}, defaulting to None", policyString);
				return SecurityPolicy.None;
			}
		}
	}

	@PreDestroy
	public void cleanup() {
		try {
			logger.info("Starting OPC UA configuration cleanup...");

			// Disconnect all clients
			for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
				try {
					entry.getValue().disconnect().get(5, TimeUnit.SECONDS);
					logger.info("Disconnected client for server: {}", entry.getKey());
				} catch (Exception e) {
					logger.error("Error disconnecting client for server {}: {}", entry.getKey(), e.getMessage());
				}
			}

			// Shutdown schedulers gracefully
			shutdownScheduler(retryScheduler, "retryScheduler");
			shutdownScheduler(healthScheduler, "healthScheduler");
			shutdownScheduler(certificateMonitorScheduler, "certificateMonitorScheduler");

			logger.info("OPC UA configuration cleaned up successfully");

		} catch (Exception e) {
			logger.error("Error during cleanup: {}", e.getMessage(), e);
		}
	}

	private void shutdownScheduler(ScheduledExecutorService scheduler, String schedulerName) {
		try {
			scheduler.shutdown();
			if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
				logger.warn("{} did not terminate gracefully, forcing shutdown", schedulerName);
				scheduler.shutdownNow();
				if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
					logger.error("{} failed to terminate", schedulerName);
				}
			} else {
				logger.info("{} terminated successfully", schedulerName);
			}
		} catch (InterruptedException e) {
			logger.warn("Interrupted while shutting down {}", schedulerName);
			scheduler.shutdownNow();
			Thread.currentThread().interrupt();
		}
	}

	// =========================================================================
	// DATA CLASSES
	// =========================================================================

	public static class ServerInfo {
		private String id;
		private int identifier;
		private String name;
		private String endpointUrl;
		private String securityPolicy = "None";
		private boolean autoConnect = true;
		private boolean autoRetry = true;
		private boolean discovered = false;
		private boolean available = false;
		private List<String> availableSecurityPolicies = new ArrayList<>();
		private Date registeredAt;
		private String origin;

		// Getters and setters
		public String getId() { return id; }
		public void setId(String id) { this.id = id; }

		public int getIdentifier() { return identifier; }
		public void setIdentifier(int identifier) { this.identifier = identifier; }

		public String getName() { return name; }
		public void setName(String name) { this.name = name; }

		public String getEndpointUrl() { return endpointUrl; }
		public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }

		public String getSecurityPolicy() { return securityPolicy; }
		public void setSecurityPolicy(String securityPolicy) { this.securityPolicy = securityPolicy; }

		public boolean isAutoConnect() { return autoConnect; }
		public void setAutoConnect(boolean autoConnect) { this.autoConnect = autoConnect; }

		public boolean isAutoRetry() { return autoRetry; }
		public void setAutoRetry(boolean autoRetry) { this.autoRetry = autoRetry; }

		public boolean isDiscovered() { return discovered; }
		public void setDiscovered(boolean discovered) { this.discovered = discovered; }

		public boolean isAvailable() { return available; }
		public void setAvailable(boolean available) { this.available = available; }

		public List<String> getAvailableSecurityPolicies() { return availableSecurityPolicies; }
		public void setAvailableSecurityPolicies(List<String> availableSecurityPolicies) { 
			this.availableSecurityPolicies = availableSecurityPolicies; 
		}

		public Date getRegisteredAt() { return registeredAt; }
		public void setRegisteredAt(Date registeredAt) { this.registeredAt = registeredAt; }

		public String getOrigin() {
			return origin;
		}
		public void setOrigin(String origin) {
			this.origin = origin;
		}
	}

	public static class ConnectionResult {
		private boolean success;
		private String message;
		private ServerInfo serverInfo;
		private OpcUaClient client;

		private ConnectionResult(boolean success, String message, ServerInfo serverInfo, OpcUaClient client) {
			this.success = success;
			this.message = message;
			this.serverInfo = serverInfo;
			this.client = client;
		}

		public static ConnectionResult success(ServerInfo serverInfo, OpcUaClient client) {
			return new ConnectionResult(true, "Connected successfully", serverInfo, client);
		}

		public static ConnectionResult error(String message) {
			return new ConnectionResult(false, message, null, null);
		}

		// Getters
		public boolean isSuccess() { return success; }
		public String getMessage() { return message; }
		public ServerInfo getServerInfo() { return serverInfo; }
		public OpcUaClient getClient() { return client; }
	}

	private org.bson.Document buildServerInsertDoc(ServerInfo serverInfo) {
		return new org.bson.Document()
				.append("id", serverInfo.getId())
				.append("identifier", serverInfo.getIdentifier())
				.append("name", serverInfo.getName())
				.append("endpointUrl", serverInfo.getEndpointUrl())
				.append("securityPolicy", serverInfo.getSecurityPolicy())
				.append("autoConnect", serverInfo.isAutoConnect())
				.append("autoRetry", serverInfo.isAutoRetry())
				.append("status", "REGISTERED")
				.append("registeredAt", serverInfo.getRegisteredAt())
				.append("createdAt", new Date())
				.append("updatedAt", new Date())
				.append("connectionRetryCount", 0)
				.append("origin", serverInfo.getOrigin());
	}

	private org.bson.Document buildServerStatusUpdateSetDoc(String serverId, String status, String message) {
		return new org.bson.Document()
				.append("status", status)
				.append("lastMessage", message)
				.append("lastStatusUpdate", new Date())
				.append("updatedAt", new Date())
				.append("connectionRetryCount", connectionRetryCounts.getOrDefault(serverId, 0));
	}

	private void publishDbObjectToWs(String serverId, String status, String message, boolean success,
			org.bson.Document dbObject, String event) {
		if (statusNotifier == null) return;

		Map<String, Object> data = new HashMap<>();
		data.put("event", event);
		data.put("timestamp", System.currentTimeMillis());

		// IMPORTANT: exact DB object
		data.put("dbObject", dbObject);

		// Also keep common fields (optional but useful)
		data.put("serverName", registeredServers.get(serverId) != null ? registeredServers.get(serverId).getName() : null);
		data.put("endpointUrl", registeredServers.get(serverId) != null ? registeredServers.get(serverId).getEndpointUrl() : null);
		data.put("identifier", registeredServers.get(serverId) != null ? registeredServers.get(serverId).getIdentifier() : null);

		statusNotifier.notifyStatus(serverId, status, message, success, data);
	}

}