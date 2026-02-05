////////package com.opc.client.service;
////////
////////import org.springframework.stereotype.Service;
////////
////////import java.util.Map;
////////import java.util.concurrent.ConcurrentHashMap;
////////import java.util.concurrent.atomic.AtomicInteger;
////////
////////@Service
////////public class SubscriptionGroupManager {
////////    
////////    private static final AtomicInteger GROUP_ID_COUNTER = new AtomicInteger(1);
////////    
////////    // Store group configurations only - no actual subscriptions yet
////////    private final Map<String, GroupConfiguration> groupConfigurations = new ConcurrentHashMap<>();
////////    
////////    public static class GroupConfiguration {
////////        private String groupId;
////////        private String groupName;
////////        private double scanRate;
////////        private boolean active;
////////        
////////        public GroupConfiguration(String groupId, String groupName, double scanRate) {
////////            this.groupId = groupId;
////////            this.groupName = groupName;
////////            this.scanRate = scanRate;
////////            this.active = false; // Groups start inactive until we add tags
////////        }
////////        
////////        // Getters and setters
////////        public String getGroupId() { return groupId; }
////////        public String getGroupName() { return groupName; }
////////        public double getScanRate() { return scanRate; }
////////        public boolean isActive() { return active; }
////////        public void setScanRate(double scanRate) { this.scanRate = scanRate; }
////////        public void setActive(boolean active) { this.active = active; }
////////    }
////////    
////////    /**
////////     * Create a new subscription group configuration
////////     */
////////    public String createSubscriptionGroup(String groupName, double scanRate) {
////////        // Validate scan rate
////////        if (scanRate < 100) {
////////            throw new IllegalArgumentException("Scan rate must be at least 100ms");
////////        }
////////        
////////        String groupId = "GROUP_" + GROUP_ID_COUNTER.getAndIncrement();
////////        
////////        // Store group configuration only
////////        GroupConfiguration config = new GroupConfiguration(
////////            groupId, 
////////            groupName != null ? groupName : "Group_" + groupId, 
////////            scanRate
////////        );
////////        
////////        groupConfigurations.put(groupId, config);
////////        return groupId;
////////    }
////////    
////////    /**
////////     * Get group configuration
////////     */
////////    public GroupConfiguration getGroupConfiguration(String groupId) {
////////        return groupConfigurations.get(groupId);
////////    }
////////    
////////    /**
////////     * Update scan rate for a group
////////     */
////////    public boolean updateGroupScanRate(String groupId, double newScanRate) {
////////        GroupConfiguration config = groupConfigurations.get(groupId);
////////        if (config != null) {
////////            if (newScanRate < 100) {
////////                throw new IllegalArgumentException("Scan rate must be at least 100ms");
////////            }
////////            config.setScanRate(newScanRate);
////////            return true;
////////        }
////////        return false;
////////    }
////////    
////////    /**
////////     * Remove a subscription group
////////     */
////////    public boolean removeSubscriptionGroup(String groupId) {
////////        return groupConfigurations.remove(groupId) != null;
////////    }
////////    
////////    /**
////////     * Get all group configurations
////////     */
////////    public Map<String, GroupConfiguration> getActiveGroups() {
////////        return new ConcurrentHashMap<>(groupConfigurations);
////////    }
////////    
////////    /**
////////     * Check if group exists
////////     */
////////    public boolean groupExists(String groupId) {
////////        return groupConfigurations.containsKey(groupId);
////////    }
////////    
////////    /**
////////     * Activate/Deactivate group (for future use when we add tags)
////////     */
////////    public boolean setGroupActive(String groupId, boolean active) {
////////        GroupConfiguration config = groupConfigurations.get(groupId);
////////        if (config != null) {
////////            config.setActive(active);
////////            return true;
////////        }
////////        return false;
////////    }
////////}
//////
//////package com.opc.client.service;
//////
//////import com.mongodb.client.MongoDatabase;
//////import com.mongodb.client.MongoCollection;
//////import com.mongodb.client.model.Filters;
//////import com.mongodb.client.model.Updates;
//////import com.mongodb.client.result.InsertOneResult;
//////import com.mongodb.client.result.UpdateResult;
//////import org.bson.Document;
//////import org.bson.types.ObjectId;
//////import org.springframework.beans.factory.annotation.Autowired;
//////import org.springframework.stereotype.Service;
//////
//////import java.time.Instant;
//////import java.util.*;
//////import java.util.concurrent.ConcurrentHashMap;
//////import java.util.concurrent.atomic.AtomicInteger;
//////import java.util.stream.Collectors;
//////
//////@Service
//////public class SubscriptionGroupManager {
//////    
//////    private static final AtomicInteger GROUP_ID_COUNTER = new AtomicInteger(1);
//////    private final MongoDatabase mongoDatabase;
//////    private final Map<String, GroupConfiguration> groupCache = new ConcurrentHashMap<>();
//////    
//////    @Autowired
//////    public SubscriptionGroupManager(MongoDatabase mongoDatabase) {
//////        this.mongoDatabase = mongoDatabase;
//////        initializeFromDatabase();
//////    }
//////    
//////    private void initializeFromDatabase() {
//////        // Load all groups from MongoDB on startup
//////        MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
//////        for (Document doc : groupsCollection.find()) {
//////            GroupConfiguration config = documentToGroupConfig(doc);
//////            groupCache.put(config.getGroupId(), config);
//////            
//////            // Update counter to avoid ID conflicts
//////            String groupId = config.getGroupId();
//////            if (groupId.startsWith("GROUP_")) {
//////                try {
//////                    int idNum = Integer.parseInt(groupId.substring(6));
//////                    if (idNum >= GROUP_ID_COUNTER.get()) {
//////                        GROUP_ID_COUNTER.set(idNum + 1);
//////                    }
//////                } catch (NumberFormatException e) {
//////                    // Ignore, use current counter
//////                }
//////            }
//////        }
//////    }
//////    
//////    public static class TagConfiguration {
//////        private String tagId;
//////        private String nodeId;
//////        private String tagName;
//////        private String dataType;
//////        private boolean active;
//////        private Instant createdAt;
//////        private Instant lastUpdated;
//////        
//////        public TagConfiguration(String tagId, String nodeId, String tagName, String dataType) {
//////            this.tagId = tagId;
//////            this.nodeId = nodeId;
//////            this.tagName = tagName;
//////            this.dataType = dataType;
//////            this.active = false;
//////            this.createdAt = Instant.now();
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Getters and setters
//////        public String getTagId() { return tagId; }
//////        public String getNodeId() { return nodeId; }
//////        public String getTagName() { return tagName; }
//////        public String getDataType() { return dataType; }
//////        public boolean isActive() { return active; }
//////        public Instant getCreatedAt() { return createdAt; }
//////        public Instant getLastUpdated() { return lastUpdated; }
//////        
//////        public void setActive(boolean active) { 
//////            this.active = active; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        public void setTagName(String tagName) { 
//////            this.tagName = tagName; 
//////            this.lastUpdated = Instant.now();
//////        }
//////    }
//////    
//////    public static class GroupConfiguration {
//////        private String groupId;
//////        private String groupName;
//////        private double scanRate;
//////        private boolean active;
//////        private Instant createdAt;
//////        private Instant lastUpdated;
//////        private Map<String, TagConfiguration> tags = new ConcurrentHashMap<>();
//////        
//////        public GroupConfiguration(String groupId, String groupName, double scanRate) {
//////            this.groupId = groupId;
//////            this.groupName = groupName;
//////            this.scanRate = scanRate;
//////            this.active = false;//////
//////            this.createdAt = Instant.now();
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Getters
//////        public String getGroupId() { return groupId; }
//////        public String getGroupName() { return groupName; }
//////        public double getScanRate() { return scanRate; }
//////        public boolean isActive() { return active; }
//////        public Instant getCreatedAt() { return createdAt; }
//////        public Instant getLastUpdated() { return lastUpdated; }
//////        public Map<String, TagConfiguration> getTags() { return tags; }
//////        public List<TagConfiguration> getActiveTags() {
//////            return tags.values().stream()
//////                .filter(TagConfiguration::isActive)
//////                .collect(Collectors.toList());
//////        }
//////        
//////        // Setters
//////        public void setScanRate(double scanRate) { 
//////            this.scanRate = scanRate; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        public void setActive(boolean active) { 
//////            this.active = active; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        public void setGroupName(String groupName) { 
//////            this.groupName = groupName; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Tag management methods
//////        public void addTag(TagConfiguration tag) {
//////            tags.put(tag.getTagId(), tag);
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        public boolean removeTag(String tagId) {
//////            boolean removed = tags.remove(tagId) != null;
//////            if (removed) {
//////                this.lastUpdated = Instant.now();
//////            }
//////            return removed;
//////        }
//////        
//////        public TagConfiguration getTag(String tagId) {
//////            return tags.get(tagId);
//////        }
//////        
//////        public boolean activateTag(String tagId) {
//////            TagConfiguration tag = tags.get(tagId);
//////            if (tag != null) {
//////                tag.setActive(true);
//////                this.lastUpdated = Instant.now();
//////                return true;
//////            }
//////            return false;
//////        }
//////        
//////        public boolean deactivateTag(String tagId) {
//////            TagConfiguration tag = tags.get(tagId);
//////            if (tag != null) {
//////                tag.setActive(false);
//////                this.lastUpdated = Instant.now();
//////                return true;
//////            }
//////            return false;
//////        }
//////    }
//////    
//////    // MongoDB persistence methods
//////    private void saveGroupToDatabase(GroupConfiguration config) {
//////        MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////        Document doc = groupConfigToDocument(config);
//////        
//////        // Upsert operation
//////        collection.updateOne(
//////            Filters.eq("groupId", config.getGroupId()),
//////            new Document("$set", doc),
//////            new com.mongodb.client.model.UpdateOptions().upsert(true)
//////        );
//////    }
//////    
//////    private Document groupConfigToDocument(GroupConfiguration config) {
//////        Document doc = new Document()
//////            .append("groupId", config.getGroupId())
//////            .append("groupName", config.getGroupName())
//////            .append("scanRate", config.getScanRate())
//////            .append("active", config.isActive())
//////            .append("createdAt", config.getCreatedAt().toString())
//////            .append("lastUpdated", config.getLastUpdated().toString());
//////        
//////        // Convert tags to documents
//////        List<Document> tagDocs = config.getTags().values().stream()
//////            .map(tag -> new Document()
//////                .append("tagId", tag.getTagId())
//////                .append("nodeId", tag.getNodeId())
//////                .append("tagName", tag.getTagName())
//////                .append("dataType", tag.getDataType())
//////                .append("active", tag.isActive())
//////                .append("createdAt", tag.getCreatedAt().toString())
//////                .append("lastUpdated", tag.getLastUpdated().toString()))
//////            .collect(Collectors.toList());
//////        
//////        doc.append("tags", tagDocs);
//////        return doc;
//////    }
//////    
//////    private GroupConfiguration documentToGroupConfig(Document doc) {
//////        GroupConfiguration config = new GroupConfiguration(
//////            doc.getString("groupId"),
//////            doc.getString("groupName"),
//////            doc.getDouble("scanRate")
//////        );
//////        
//////        config.setActive(doc.getBoolean("active"));
//////        
//////        // Load tags
//////        List<Document> tagDocs = doc.getList("tags", Document.class, new ArrayList<>());
//////        for (Document tagDoc : tagDocs) {
//////            TagConfiguration tag = new TagConfiguration(
//////                tagDoc.getString("tagId"),
//////                tagDoc.getString("nodeId"),
//////                tagDoc.getString("tagName"),
//////                tagDoc.getString("dataType")
//////            );
//////            tag.setActive(tagDoc.getBoolean("active"));
//////            config.addTag(tag);
//////        }
//////        
//////        return config;
//////    }
//////    
//////    /**
//////     * Create a new subscription group configuration
//////     */
//////    public String createSubscriptionGroup(String groupName, double scanRate) {
//////        if (scanRate < 100) {
//////            throw new IllegalArgumentException("Scan rate must be at least 100ms");
//////        }
//////        
//////        String groupId = "GROUP_" + GROUP_ID_COUNTER.getAndIncrement();
//////        GroupConfiguration config = new GroupConfiguration(groupId, groupName, scanRate);
//////        
//////        groupCache.put(groupId, config);
//////        saveGroupToDatabase(config);
//////        
//////        return groupId;
//////    }
//////    
//////    /**
//////     * Add tag to group
//////     */
//////    public boolean addTagToGroup(String groupId, String nodeId, String tagName, String dataType) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        String tagId = "TAG_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
//////        TagConfiguration tag = new TagConfiguration(tagId, nodeId, tagName, dataType);
//////        config.addTag(tag);
//////        
//////        saveGroupToDatabase(config);
//////        return true;
//////    }
//////    
//////    /**
//////     * Remove tag from group
//////     */
//////    public boolean removeTagFromGroup(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        boolean removed = config.removeTag(tagId);
//////        if (removed) {
//////            saveGroupToDatabase(config);
//////        }
//////        return removed;
//////    }
//////    
//////    /**
//////     * Activate tag
//////     */
//////    public boolean activateTag(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        boolean activated = config.activateTag(tagId);
//////        if (activated) {
//////            saveGroupToDatabase(config);
//////        }
//////        return activated;
//////    }
//////    
//////    /**
//////     * Deactivate tag
//////     */
//////    public boolean deactivateTag(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        boolean deactivated = config.deactivateTag(tagId);
//////        if (deactivated) {
//////            saveGroupToDatabase(config);
//////        }
//////        return deactivated;
//////    }
//////    
//////    /**
//////     * Get all tags in a group
//////     */
//////    public List<TagConfiguration> getGroupTags(String groupId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return new ArrayList<>();
//////        }
//////        return new ArrayList<>(config.getTags().values());
//////    }
//////    
//////    /**
//////     * Get active tags in a group
//////     */
//////    public List<TagConfiguration> getActiveTags(String groupId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return new ArrayList<>();
//////        }
//////        return config.getActiveTags();
//////    }
//////    
//////    // Existing methods with MongoDB persistence
//////    public GroupConfiguration getGroupConfiguration(String groupId) {
//////        return groupCache.get(groupId);
//////    }
//////    
//////    public boolean updateGroupScanRate(String groupId, double newScanRate) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config != null) {
//////            if (newScanRate < 100) {
//////                throw new IllegalArgumentException("Scan rate must be at least 100ms");
//////            }
//////            config.setScanRate(newScanRate);
//////            saveGroupToDatabase(config);
//////            return true;
//////        }
//////        return false;
//////    }
//////    
//////    public boolean removeSubscriptionGroup(String groupId) {
//////        GroupConfiguration removed = groupCache.remove(groupId);
//////        if (removed != null) {
//////            // Remove from database
//////            MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////            collection.deleteOne(Filters.eq("groupId", groupId));
//////            return true;
//////        }
//////        return false;
//////    }
//////    
//////    public Map<String, GroupConfiguration> getActiveGroups() {
//////        return new ConcurrentHashMap<>(groupCache);
//////    }
//////    
//////    public boolean groupExists(String groupId) {
//////        return groupCache.containsKey(groupId);
//////    }
//////    
//////    public boolean setGroupActive(String groupId, boolean active) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config != null) {
//////            config.setActive(active);
//////            saveGroupToDatabase(config);
//////            return true;
//////        }
//////        return false;
//////    }
//////}
////
//////package com.opc.client.service;
//////
//////import com.mongodb.client.MongoDatabase;
//////import com.mongodb.client.MongoCollection;
//////import com.mongodb.client.model.Filters;
//////import com.mongodb.client.model.Updates;
//////import com.mongodb.client.result.InsertOneResult;
//////import com.mongodb.client.result.UpdateResult;
//////import org.bson.Document;
//////import org.bson.types.ObjectId;
//////import org.springframework.beans.factory.annotation.Autowired;
//////import org.springframework.context.annotation.Lazy;
//////import org.springframework.stereotype.Service;
//////
//////import java.time.Instant;
//////import java.util.*;
//////import java.util.concurrent.ConcurrentHashMap;
//////import java.util.concurrent.atomic.AtomicInteger;
//////import java.util.stream.Collectors;
//////
//////@Service
//////public class SubscriptionGroupManager {
//////    
//////    private static final AtomicInteger GROUP_ID_COUNTER = new AtomicInteger(1);
//////    private final MongoDatabase mongoDatabase;
//////    private final Map<String, GroupConfiguration> groupCache = new ConcurrentHashMap<>();
//////    private OpcUaMonitoringService monitoringService;
//////    
//////    @Autowired
////////    public SubscriptionGroupManager(MongoDatabase mongoDatabase, OpcUaMonitoringService monitoringService) {
//////    public SubscriptionGroupManager(MongoDatabase mongoDatabase) {
//////        this.mongoDatabase = mongoDatabase;
////////        this.monitoringService = monitoringService;
//////
//////        initializeFromDatabase();
//////    }
//////    
//////    @Autowired
//////    @Lazy
//////    public void setMonitoringService(OpcUaMonitoringService monitoringService) {
//////        this.monitoringService = monitoringService;
//////    }
//////    
//////    private void initializeFromDatabase() {
//////        // Load all groups from MongoDB on startup
//////        MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
//////        for (Document doc : groupsCollection.find()) {
//////            GroupConfiguration config = documentToGroupConfig(doc);
//////            groupCache.put(config.getGroupId(), config);
//////            
//////            // Update counter to avoid ID conflicts
//////            String groupId = config.getGroupId();
//////            if (groupId.startsWith("GROUP_")) {
//////                try {
//////                    int idNum = Integer.parseInt(groupId.substring(6));
//////                    if (idNum >= GROUP_ID_COUNTER.get()) {
//////                        GROUP_ID_COUNTER.set(idNum + 1);
//////                    }
//////                } catch (NumberFormatException e) {
//////                    // Ignore, use current counter
//////                }
//////            }
//////        }
//////    }
//////    
//////    public static class TagConfiguration {
//////        private String tagId;
//////        private String nodeId;
//////        private String tagName;
//////        private String dataType;
//////        private boolean active;
//////        private boolean inheritedActive; // Track if active status was inherited
//////        private Instant createdAt;
//////        private Instant lastUpdated;
//////        
//////        public TagConfiguration(String tagId, String nodeId, String tagName, String dataType) {
//////            this.tagId = tagId;
//////            this.nodeId = nodeId;
//////            this.tagName = tagName;
//////            this.dataType = dataType;
//////            this.active = false;
//////            this.inheritedActive = true; // Default to inherited until explicitly set
//////            this.createdAt = Instant.now();
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Getters and setters
//////        public String getTagId() { return tagId; }
//////        public String getNodeId() { return nodeId; }
//////        public String getTagName() { return tagName; }
//////        public String getDataType() { return dataType; }
//////        public boolean isActive() { return active; }
//////        public boolean isInheritedActive() { return inheritedActive; }
//////        public Instant getCreatedAt() { return createdAt; }
//////        public Instant getLastUpdated() { return lastUpdated; }
//////        
//////        public void setActive(boolean active) { 
//////            this.active = active; 
//////            this.inheritedActive = false; // Once explicitly set, it's no longer inherited
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        public void setInheritedActive(boolean active) {
//////            this.active = active;
//////            this.inheritedActive = true; // Mark as inherited
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        public void setTagName(String tagName) { 
//////            this.tagName = tagName; 
//////            this.lastUpdated = Instant.now();
//////        }
//////    }
//////    
//////    public static class GroupConfiguration {
//////        private String groupId;
//////        private String groupName;
//////        private double scanRate;
//////        private boolean active;
//////        private Instant createdAt;
//////        private Instant lastUpdated;
//////        private Map<String, TagConfiguration> tags = new ConcurrentHashMap<>();
//////        
//////        public GroupConfiguration(String groupId, String groupName, double scanRate) {
//////            this.groupId = groupId;
//////            this.groupName = groupName;
//////            this.scanRate = scanRate;
//////            this.active = false;
//////            this.createdAt = Instant.now();
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Getters
//////        public String getGroupId() { return groupId; }
//////        public String getGroupName() { return groupName; }
//////        public double getScanRate() { return scanRate; }
//////        public boolean isActive() { return active; }
//////        public Instant getCreatedAt() { return createdAt; }
//////        public Instant getLastUpdated() { return lastUpdated; }
//////        public Map<String, TagConfiguration> getTags() { return tags; }
//////        public List<TagConfiguration> getActiveTags() {
//////            return tags.values().stream()
//////                .filter(TagConfiguration::isActive)
//////                .collect(Collectors.toList());
//////        }
//////        
//////        // Setters
//////        public void setScanRate(double scanRate) { 
//////            this.scanRate = scanRate; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        public void setActive(boolean active) { 
//////            this.active = active; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        public void setGroupName(String groupName) { 
//////            this.groupName = groupName; 
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        // Tag management methods
//////        public void addTag(TagConfiguration tag) {
//////            tags.put(tag.getTagId(), tag);
//////            this.lastUpdated = Instant.now();
//////        }
//////        
//////        public boolean removeTag(String tagId) {
//////            boolean removed = tags.remove(tagId) != null;
//////            if (removed) {
//////                this.lastUpdated = Instant.now();
//////            }
//////            return removed;
//////        }
//////        
//////        public TagConfiguration getTag(String tagId) {
//////            return tags.get(tagId);
//////        }
//////        
//////        public boolean activateTag(String tagId) {
//////            TagConfiguration tag = tags.get(tagId);
//////            if (tag != null) {
//////                tag.setActive(true);
//////                this.lastUpdated = Instant.now();
//////                return true;
//////            }
//////            return false;
//////        }
//////        
//////        public boolean deactivateTag(String tagId) {
//////            TagConfiguration tag = tags.get(tagId);
//////            if (tag != null) {
//////                tag.setActive(false);
//////                this.lastUpdated = Instant.now();
//////                return true;
//////            }
//////            return false;
//////        }
//////        
//////        // Update all tags to match group active status
//////        public void updateAllTagsActiveStatus(boolean active) {
//////            for (TagConfiguration tag : tags.values()) {
//////                tag.setInheritedActive(active);
//////            }
//////            this.lastUpdated = Instant.now();
//////        }
//////    }
//////    
//////    // MongoDB persistence methods
//////    private void saveGroupToDatabase(GroupConfiguration config) {
//////        MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////        Document doc = groupConfigToDocument(config);
//////        
//////        // Upsert operation
//////        collection.updateOne(
//////            Filters.eq("groupId", config.getGroupId()),
//////            new Document("$set", doc),
//////            new com.mongodb.client.model.UpdateOptions().upsert(true)
//////        );
//////    }
//////    
//////    private Document groupConfigToDocument(GroupConfiguration config) {
//////        Document doc = new Document()
//////            .append("groupId", config.getGroupId())
//////            .append("groupName", config.getGroupName())
//////            .append("scanRate", config.getScanRate())
//////            .append("active", config.isActive())
//////            .append("createdAt", config.getCreatedAt().toString())
//////            .append("lastUpdated", config.getLastUpdated().toString());
//////        
//////        // Convert tags to documents
//////        List<Document> tagDocs = config.getTags().values().stream()
//////            .map(tag -> new Document()
//////                .append("tagId", tag.getTagId())
//////                .append("nodeId", tag.getNodeId())
//////                .append("tagName", tag.getTagName())
//////                .append("dataType", tag.getDataType())
//////                .append("active", tag.isActive())
//////                .append("inheritedActive", tag.isInheritedActive())
//////                .append("createdAt", tag.getCreatedAt().toString())
//////                .append("lastUpdated", tag.getLastUpdated().toString()))
//////            .collect(Collectors.toList());
//////        
//////        doc.append("tags", tagDocs);
//////        return doc;
//////    }
//////    
//////    private GroupConfiguration documentToGroupConfig(Document doc) {
//////    	
//////    	 Double scanRate = getDoubleSafe(doc, "scanRate");
//////    	
//////        GroupConfiguration config = new GroupConfiguration(
//////            doc.getString("groupId"),
//////            doc.getString("groupName"),
////////            doc.getDouble("scanRate")
//////            scanRate
//////        );
//////        
//////        config.setActive(doc.getBoolean("active"));
//////        
//////        // Load tags
//////        List<Document> tagDocs = doc.getList("tags", Document.class, new ArrayList<>());
//////        for (Document tagDoc : tagDocs) {
//////            TagConfiguration tag = new TagConfiguration(
//////                tagDoc.getString("tagId"),
//////                tagDoc.getString("nodeId"),
//////                tagDoc.getString("tagName"),
//////                tagDoc.getString("dataType")
//////            );
//////            tag.setActive(tagDoc.getBoolean("active"));
//////            // Handle inheritedActive field - if not present, assume false for backward compatibility
//////            if (tagDoc.containsKey("inheritedActive")) {
//////                boolean inherited = tagDoc.getBoolean("inheritedActive");
//////                if (inherited) {
//////                    tag.setInheritedActive(tag.isActive());
//////                }
//////            }
//////            config.addTag(tag);
//////        }
//////        
//////        return config;
//////    }
//////    
//////    private Double getDoubleSafe(Document doc, String fieldName) {
//////        Object value = doc.get(fieldName);
//////        if (value instanceof Double) {
//////            return (Double) value;
//////        } else if (value instanceof Integer) {
//////            return ((Integer) value).doubleValue();
//////        } else if (value instanceof Long) {
//////            return ((Long) value).doubleValue();
//////        } else if (value instanceof String) {
//////            try {
//////                return Double.parseDouble((String) value);
//////            } catch (NumberFormatException e) {
//////                return 1000.0; // default value
//////            }
//////        }
//////        return 1000.0; // default value if conversion fails
//////    }
//////    
//////    /**
//////     * Create a new subscription group configuration
//////     */
//////    public String createSubscriptionGroup(String groupName, double scanRate) {
//////        if (scanRate < 100) {
//////            throw new IllegalArgumentException("Scan rate must be at least 100ms");
//////        }
//////        
//////        String groupId = "GROUP_" + GROUP_ID_COUNTER.getAndIncrement();
//////        GroupConfiguration config = new GroupConfiguration(groupId, groupName, scanRate);
//////        
//////        groupCache.put(groupId, config);
//////        saveGroupToDatabase(config);
//////        
//////        return groupId;
//////    }
//////    
//////    /**
//////     * Create a new subscription group configuration with active status
//////     */
//////    public String createSubscriptionGroup(String groupName, double scanRate, boolean activate) {
//////        if (scanRate < 100) {
//////            throw new IllegalArgumentException("Scan rate must be at least 100ms");
//////        }
//////        
//////        String groupId = "GROUP_" + GROUP_ID_COUNTER.getAndIncrement();
//////        GroupConfiguration config = new GroupConfiguration(groupId, groupName, scanRate);
//////        
//////        // Set active status if requested
//////        if (activate) {
//////            config.setActive(true);
//////        }
//////        
//////        groupCache.put(groupId, config);
//////        saveGroupToDatabase(config);
//////        
//////        return groupId;
//////    }
//////    
//////    /**
//////     * Add tag to group - tag inherits group's active status by default
//////     */
//////    public boolean addTagToGroup(String groupId, String nodeId, String tagName, String dataType) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        String tagId = generateTagId();
//////        TagConfiguration tag = new TagConfiguration(tagId, nodeId, tagName, dataType);
//////        
//////        // Tag inherits group's active status by default
//////        tag.setInheritedActive(config.isActive());
//////        
//////        config.addTag(tag);
//////        saveGroupToDatabase(config);
//////        return true;
//////    }
//////    
//////    /**
//////     * Add tag to group with explicit active status (override group status)
//////     */
//////    public boolean addTagToGroup(String groupId, String nodeId, String tagName, String dataType, Boolean active) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        String tagId = generateTagId();
//////        TagConfiguration tag = new TagConfiguration(tagId, nodeId, tagName, dataType);
//////        
//////        // If active status is explicitly provided, use it; otherwise inherit from group
//////        if (active != null) {
//////            tag.setActive(active);
//////        } else {
//////            tag.setInheritedActive(config.isActive());
//////        }
//////        
//////        config.addTag(tag);
//////        saveGroupToDatabase(config);
//////        return true;
//////    }
//////    
//////    private String generateTagId() {
//////        return "TAG_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
//////    }
//////    
//////    /**
//////     * Remove tag from group
//////     */
//////    public boolean removeTagFromGroup(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return false;
//////        }
//////        
//////        boolean removed = config.removeTag(tagId);
//////        if (removed) {
//////            saveGroupToDatabase(config);
//////        }
//////        return removed;
//////    }
//////    
//////    /**
//////     * Activate tag
//////     */
////////    public boolean activateTag(String groupId, String tagId) {
////////        GroupConfiguration config = groupCache.get(groupId);
////////        if (config == null) {
////////            return false;
////////        }
////////        
////////        boolean activated = config.activateTag(tagId);
////////        if (activated) {
////////            saveGroupToDatabase(config);
////////        }
////////        return activated;
////////    }
//////    
//////    /**
//////     * Deactivate tag
//////     */
////////    public boolean deactivateTag(String groupId, String tagId) {
////////        GroupConfiguration config = groupCache.get(groupId);
////////        if (config == null) {
////////            return false;
////////        }
////////        
////////        boolean deactivated = config.deactivateTag(tagId);
////////        if (deactivated) {
////////            saveGroupToDatabase(config);
////////        }
////////        return deactivated;
////////    }
//////    
//////    /**
//////     * Get all tags in a group
//////     */
//////    public List<TagConfiguration> getGroupTags(String groupId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return new ArrayList<>();
//////        }
//////        return new ArrayList<>(config.getTags().values());
//////    }
//////    
//////    /**
//////     * Get active tags in a group
//////     */
//////    public List<TagConfiguration> getActiveTags(String groupId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) {
//////            return new ArrayList<>();
//////        }
//////        return config.getActiveTags();
//////    }
//////    
//////
//////    public GroupConfiguration getGroupConfiguration(String groupId) {
//////        return groupCache.get(groupId);
//////    }
//////    
//////    public boolean updateGroupScanRate(String groupId, double newScanRate) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config != null) {
//////            if (newScanRate < 100) {
//////                throw new IllegalArgumentException("Scan rate must be at least 100ms");
//////            }
//////            config.setScanRate(newScanRate);
//////            saveGroupToDatabase(config);
//////            return true;
//////        }
//////        return false;
//////    }
//////    
//////    public boolean removeSubscriptionGroup(String groupId) {
//////        GroupConfiguration removed = groupCache.remove(groupId);
//////        if (removed != null) {
//////            // Remove from database
//////            MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////            collection.deleteOne(Filters.eq("groupId", groupId));
//////            return true;
//////        }
//////        return false;
//////    }
//////    
//////    public Map<String, GroupConfiguration> getActiveGroups() {
//////        return new ConcurrentHashMap<>(groupCache);
//////    }
//////    
//////    public boolean groupExists(String groupId) {
//////        return groupCache.containsKey(groupId);
//////    }
//////    
//////    /**
//////     * Set group active status without updating tags
//////     */
//////    public boolean setGroupActive(String groupId, boolean active) {
//////        return setGroupActive(groupId, active, false);
//////    }
//////    
//////    /**
//////     * Set group active status with option to update all tags
//////     */
////////    public boolean setGroupActive(String groupId, boolean active, boolean updateTags) {
////////        GroupConfiguration config = groupCache.get(groupId);
////////        if (config != null) {
////////            config.setActive(active);
////////            
////////            // If updateTags is true, update all tags in this group to match group status
////////            if (updateTags) {
////////                config.updateAllTagsActiveStatus(active);
////////            }
////////            
////////            saveGroupToDatabase(config);
////////            return true;
////////        }
////////        return false;
////////    }
////// // In SubscriptionGroupManager, update setGroupActive method
////////    public boolean setGroupActive(String groupId, boolean active, boolean updateTags) {
////////        GroupConfiguration config = groupCache.get(groupId);
////////        if (config != null) {
////////            config.setActive(active);
////////            
////////            // If updateTags is true, update all tags in this group to match group status
////////            if (updateTags) {
////////                config.updateAllTagsActiveStatus(active);
////////            }
////////            
////////            saveGroupToDatabase(config);
////////            
////////            // Notify monitoring service about group state change
////////            // You might want to inject monitoring service or use events
////////            notifyGroupStateChange(groupId, active);
////////            
////////            return true;
////////        }
////////        return false;
////////    }
//////    
//////    public boolean setGroupActive(String groupId, boolean active, boolean updateTags) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config != null) {
//////            boolean wasActive = config.isActive();
//////            config.setActive(active);
//////            
//////            if (updateTags) {
//////                config.updateAllTagsActiveStatus(active);
//////            }
//////            
//////            saveGroupToDatabase(config);
//////            
//////            // SYNC WITH MONITORING SERVICE
//////            if (wasActive && !active) {
//////                // Group was deactivated - stop monitoring
//////                monitoringService.stopMonitoringGroup(groupId);
//////            } else if (!wasActive && active) {
//////                // Group was activated - start monitoring (if has active tags)
//////                if (!config.getActiveTags().isEmpty()) {
//////                    monitoringService.startMonitoringGroup(groupId);
//////                }
//////            }
//////            
//////            return true;
//////        }
//////        return false;
//////    }
//////    
//////    // Update tag activation methods
//////    public boolean activateTag(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) return false;
//////        
//////        boolean activated = config.activateTag(tagId);
//////        if (activated) {
//////            saveGroupToDatabase(config);
//////            
//////            // If group is active, update monitoring
//////            if (config.isActive() && monitoringService.isGroupMonitored(groupId)) {
//////                monitoringService.updateGroupMonitoring(groupId);
//////            }
//////        }
//////        return activated;
//////    }
//////    
//////    public boolean deactivateTag(String groupId, String tagId) {
//////        GroupConfiguration config = groupCache.get(groupId);
//////        if (config == null) return false;
//////        
//////        boolean deactivated = config.deactivateTag(tagId);
//////        if (deactivated) {
//////            saveGroupToDatabase(config);
//////            
//////            // If group is active, update monitoring
//////            if (config.isActive() && monitoringService.isGroupMonitored(groupId)) {
//////                monitoringService.updateGroupMonitoring(groupId);
//////            }
//////        }
//////        return deactivated;
//////    }
//////
//////    private void notifyGroupStateChange(String groupId, boolean active) {
//////        // This could be implemented with Spring Events or direct service call
//////        // For now, we'll rely on WebSocket commands to start/stop monitoring
//////        System.out.println("Group " + groupId + " state changed to: " + (active ? "active" : "inactive"));
//////    }
//////}
////
////package com.opc.client.service;
////
//////import com.mongodb.client.MongoDatabase;
//////import com.mongodb.client.MongoCollection;
//////import com.mongodb.client.model.Filters;
//////import com.mongodb.client.model.Updates;
//////import com.mongodb.client.result.InsertOneResult;
//////import com.mongodb.client.result.UpdateResult;
////import org.bson.Document;
//////import org.bson.types.ObjectId;
////import org.springframework.beans.factory.annotation.Autowired;
////import org.springframework.context.annotation.Lazy;
////import org.springframework.stereotype.Service;
////
////import java.time.Instant;
////import java.util.*;
//////import java.util.concurrent.CompletableFuture;
////import java.util.concurrent.ConcurrentHashMap;
////import java.util.concurrent.atomic.AtomicInteger;
////import java.util.stream.Collectors;
////
////@Service
////public class SubscriptionGroupManager {
////    
////    private static final AtomicInteger GROUP_ID_COUNTER = new AtomicInteger(1);
//////    private final MongoDatabase mongoDatabase;
////    private final Map<String, GroupConfiguration> groupCache = new ConcurrentHashMap<>();
////    private OpcUaMonitoringService monitoringService;
////    
//////    @Autowired
//////    public SubscriptionGroupManager(MongoDatabase mongoDatabase) {
////////        this.mongoDatabase = mongoDatabase;
////////        initializeFromDatabase();
//////    }
////    
////    @Autowired
////    @Lazy
////    public void setMonitoringService(OpcUaMonitoringService monitoringService) {
////        this.monitoringService = monitoringService;
////    }
////    
//////    private void initializeFromDatabase() {
//////        // Load all groups from MongoDB on startup
//////        MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
//////        for (Document doc : groupsCollection.find()) {
//////            GroupConfiguration config = documentToGroupConfig(doc);
//////            groupCache.put(config.getGroupId(), config);
//////            
//////            // Update counter to avoid ID conflicts
//////            String groupId = config.getGroupId();
//////            if (groupId.startsWith("GROUP_")) {
//////                try {
//////                    int idNum = Integer.parseInt(groupId.substring(6));
//////                    if (idNum >= GROUP_ID_COUNTER.get()) {
//////                        GROUP_ID_COUNTER.set(idNum + 1);
//////                    }
//////                } catch (NumberFormatException e) {
//////                    // Ignore, use current counter
//////                }
//////            }
//////        }
//////    }
////    
////    public static class TagConfiguration {
////        private String tagId;
////        private String nodeId;
////        private String tagName;
////        private String dataType;
////        private boolean active;
////        private boolean inheritedActive; // Track if active status was inherited
////        private Instant createdAt;
////        private Instant lastUpdated;
////        
////        public TagConfiguration(String tagId, String nodeId, String tagName, String dataType) {
////            this.tagId = tagId;
////            this.nodeId = nodeId;
////            this.tagName = tagName;
////            this.dataType = dataType;
////            this.active = false;
////            this.inheritedActive = true; // Default to inherited until explicitly set
////            this.createdAt = Instant.now();
////            this.lastUpdated = Instant.now();
////        }
////        
////        // Getters and setters
////        public String getTagId() { return tagId; }
////        public String getNodeId() { return nodeId; }
////        public String getTagName() { return tagName; }
////        public String getDataType() { return dataType; }
////        public boolean isActive() { return active; }
////        public boolean isInheritedActive() { return inheritedActive; }
////        public Instant getCreatedAt() { return createdAt; }
////        public Instant getLastUpdated() { return lastUpdated; }
////        
////        public void setActive(boolean active) { 
////            this.active = active; 
////            this.inheritedActive = false; // Once explicitly set, it's no longer inherited
////            this.lastUpdated = Instant.now();
////        }
////        
////        public void setInheritedActive(boolean active) {
////            this.active = active;
////            this.inheritedActive = true; // Mark as inherited
////            this.lastUpdated = Instant.now();
////        }
////        
////        public void setTagName(String tagName) { 
////            this.tagName = tagName; 
////            this.lastUpdated = Instant.now();
////        }
////    }
////    
////    public static class GroupConfiguration {
////        private String groupId;
////        private String groupName;
////        private double scanRate;
////        private boolean active;
////        private Instant createdAt;
////        private Instant lastUpdated;
////        private Map<String, TagConfiguration> tags = new ConcurrentHashMap<>();
////        
////        public GroupConfiguration(String groupId, String groupName, double scanRate) {
////            this.groupId = groupId;
////            this.groupName = groupName;
////            this.scanRate = scanRate;
////            this.active = false;
////            this.createdAt = Instant.now();
////            this.lastUpdated = Instant.now();
////        }
////        
////        // Getters
////        public String getGroupId() { return groupId; }
////        public String getGroupName() { return groupName; }
////        public double getScanRate() { return scanRate; }
////        public boolean isActive() { return active; }
////        public Instant getCreatedAt() { return createdAt; }
////        public Instant getLastUpdated() { return lastUpdated; }
////        public Map<String, TagConfiguration> getTags() { return tags; }
////        public List<TagConfiguration> getActiveTags() {
////            return tags.values().stream()
////                .filter(TagConfiguration::isActive)
////                .collect(Collectors.toList());
////        }
////        
////        // Setters
////        public void setScanRate(double scanRate) { 
////            this.scanRate = scanRate; 
////            this.lastUpdated = Instant.now();
////        }
////        public void setActive(boolean active) { 
////            this.active = active; 
////            this.lastUpdated = Instant.now();
////        }
////        public void setGroupName(String groupName) { 
////            this.groupName = groupName; 
////            this.lastUpdated = Instant.now();
////        }
////        
////        // Tag management methods
////        public void addTag(TagConfiguration tag) {
////            tags.put(tag.getTagId(), tag);
////            this.lastUpdated = Instant.now();
////        }
////        
////        public boolean removeTag(String tagId) {
////            boolean removed = tags.remove(tagId) != null;
////            if (removed) {
////                this.lastUpdated = Instant.now();
////            }
////            return removed;
////        }
////        
////        public TagConfiguration getTag(String tagId) {
////            return tags.get(tagId);
////        }
////        
////        public boolean activateTag(String tagId) {
////            TagConfiguration tag = tags.get(tagId);
////            if (tag != null) {
////                tag.setActive(true);
////                this.lastUpdated = Instant.now();
////                return true;
////            }
////            return false;
////        }
////        
////        public boolean deactivateTag(String tagId) {
////            TagConfiguration tag = tags.get(tagId);
////            if (tag != null) {
////                tag.setActive(false);
////                this.lastUpdated = Instant.now();
////                return true;
////            }
////            return false;
////        }
////        
////        // Update all tags to match group active status
////        public void updateAllTagsActiveStatus(boolean active) {
////            for (TagConfiguration tag : tags.values()) {
////                tag.setInheritedActive(active);
////            }
////            this.lastUpdated = Instant.now();
////        }
////    }
////    
////    // MongoDB persistence methods
//////    private void saveGroupToDatabase(GroupConfiguration config) {
//////        // Save to database asynchronously
//////        CompletableFuture.runAsync(() -> {
//////            try {
//////                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////                Document doc = groupConfigToDocument(config);
//////                
//////                // Upsert operation
//////                collection.updateOne(
//////                    Filters.eq("groupId", config.getGroupId()),
//////                    new Document("$set", doc),
//////                    new com.mongodb.client.model.UpdateOptions().upsert(true)
//////                );
//////                System.out.println(doc);
//////            } catch (Exception e) {
//////                System.err.println("Error saving group to database: " + e.getMessage());
//////            }
//////        });
//////    }
////    
////    private Document groupConfigToDocument(GroupConfiguration config) {
////        Document doc = new Document()
////            .append("groupId", config.getGroupId())
////            .append("groupName", config.getGroupName())
////            .append("scanRate", config.getScanRate())
////            .append("active", config.isActive())
////            .append("createdAt", config.getCreatedAt().toString())
////            .append("lastUpdated", config.getLastUpdated().toString());
////        
////        // Convert tags to documents
////        List<Document> tagDocs = config.getTags().values().stream()
////            .map(tag -> new Document()
////                .append("tagId", tag.getTagId())
////                .append("nodeId", tag.getNodeId())
////                .append("tagName", tag.getTagName())
////                .append("dataType", tag.getDataType())
////                .append("active", tag.isActive())
////                .append("inheritedActive", tag.isInheritedActive())
////                .append("createdAt", tag.getCreatedAt().toString())
////                .append("lastUpdated", tag.getLastUpdated().toString()))
////            .collect(Collectors.toList());
////        
////        doc.append("tags", tagDocs);
////        return doc;
////    }
////    
////    private GroupConfiguration documentToGroupConfig(Document doc) {
////    	
////    	 Double scanRate = getDoubleSafe(doc, "scanRate");
////    	
////        GroupConfiguration config = new GroupConfiguration(
////            doc.getString("groupId"),
////            doc.getString("groupName"),
////            scanRate
////        );
////        
////        config.setActive(doc.getBoolean("active"));
////        
////        // Load tags
////        List<Document> tagDocs = doc.getList("tags", Document.class, new ArrayList<>());
////        for (Document tagDoc : tagDocs) {
////            TagConfiguration tag = new TagConfiguration(
////                tagDoc.getString("tagId"),
////                tagDoc.getString("nodeId"),
////                tagDoc.getString("tagName"),
////                tagDoc.getString("dataType")
////            );
////            tag.setActive(tagDoc.getBoolean("active"));
////            // Handle inheritedActive field - if not present, assume false for backward compatibility
////            if (tagDoc.containsKey("inheritedActive")) {
////                boolean inherited = tagDoc.getBoolean("inheritedActive");
////                if (inherited) {
////                    tag.setInheritedActive(tag.isActive());
////                }
////            }
////            config.addTag(tag);
////        }
////        
////        return config;
////    }
////    
////    private Double getDoubleSafe(Document doc, String fieldName) {
////        Object value = doc.get(fieldName);
////        if (value instanceof Double) {
////            return (Double) value;
////        } else if (value instanceof Integer) {
////            return ((Integer) value).doubleValue();
////        } else if (value instanceof Long) {
////            return ((Long) value).doubleValue();
////        } else if (value instanceof String) {
////            try {
////                return Double.parseDouble((String) value);
////            } catch (NumberFormatException e) {
////                return 1000.0; // default value
////            }
////        }
////        return 1000.0; // default value if conversion fails
////    }
////    
////    /**
////     * Create a new subscription group configuration
////     */
////    public String createSubscriptionGroup(String groupName, double scanRate) {
////        return createSubscriptionGroup(groupName, scanRate, false);
////    }
////    
////    /**
////     * Create a new subscription group configuration with active status
////     */
////    public String createSubscriptionGroup(String groupName, double scanRate, boolean activate) {
////        if (scanRate < 100) {
////            throw new IllegalArgumentException("Scan rate must be at least 100ms");
////        }
////        
////        String groupId = "GROUP_" + GROUP_ID_COUNTER.getAndIncrement();
////        GroupConfiguration config = new GroupConfiguration(groupId, groupName, scanRate);
////        
////        // Set active status if requested
////        if (activate) {
////            config.setActive(true);
////        }
////        
////        // 1. UPDATE CACHE IMMEDIATELY
////        groupCache.put(groupId, config);
////        
////        // 2. SAVE TO DATABASE (async)
//////        saveGroupToDatabase(config);
////        
////        // 3. AUTO-START MONITORING IF ACTIVE
////        if (activate && monitoringService != null) {
////            monitoringService.startMonitoringGroup(groupId).exceptionally(e -> {
////                System.err.println("Failed to auto-start monitoring for new group: " + groupId);
////                return false;
////            });
////        }
////        
////        return groupId;
////    }
////    
////    /**
////     * Add tag to group - tag inherits group's active status by default
////     */
////    public boolean addTagToGroup(String groupId, String nodeId, String tagName, String dataType) {
////        return addTagToGroup(groupId, nodeId, tagName, dataType, null);
////    }
////    
////    /**
////     * Add tag to group with explicit active status (override group status)
////     */
////    public boolean addTagToGroup(String groupId, String nodeId, String tagName, String dataType, Boolean active) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) {
////            return false;
////        }
////        
////        String tagId = generateTagId();
////        TagConfiguration tag = new TagConfiguration(tagId, nodeId, tagName, dataType);
////        
////        // If active status is explicitly provided, use it; otherwise inherit from group
////        if (active != null) {
////            tag.setActive(active);
////        } else {
////            tag.setInheritedActive(config.isActive());
////        }
////        
////        // 1. UPDATE CACHE IMMEDIATELY
////        config.addTag(tag);
////        
////        // 2. SAVE TO DATABASE (async)
//////        saveGroupToDatabase(config);
////        
////        // 3. AUTO-UPDATE MONITORING IF GROUP IS ACTIVE AND TAG IS ACTIVE
////        if (config.isActive() && tag.isActive() && monitoringService != null) {
////            monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                System.err.println("Failed to update monitoring after tag addition");
////                return false;
////            });
////        }
////        
////        return true;
////    }
////    
////    private String generateTagId() {
////        return "TAG_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
////    }
////    
////    /**
////     * Remove tag from group
////     */
////    public boolean removeTagFromGroup(String groupId, String tagId) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) {
////            return false;
////        }
////        
////        boolean removed = config.removeTag(tagId);
////        if (removed) {
////            // SAVE TO DATABASE (async)
//////            saveGroupToDatabase(config);
////            
////            // UPDATE MONITORING IF GROUP IS ACTIVE
////            if (config.isActive() && monitoringService != null) {
////                monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                    System.err.println("Failed to update monitoring after tag removal");
////                    return false;
////                });
////            }
////        }
////        return removed;
////    }
////  
////    /**
////     * Get all tags in a group
////     */
////    public List<TagConfiguration> getGroupTags(String groupId) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) {
////            return new ArrayList<>();
////        }
////        return new ArrayList<>(config.getTags().values());
////    }
////    
////    /**
////     * Get active tags in a group
////     */
////    public List<TagConfiguration> getActiveTags(String groupId) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) {
////            return new ArrayList<>();
////        }
////        return config.getActiveTags();
////    }
////    
////
////    public GroupConfiguration getGroupConfiguration(String groupId) {
////        return groupCache.get(groupId);
////    }
////    
////    public TagConfiguration getTagConfiguration(String groupId, String tagId) {
////        GroupConfiguration groupConfig = groupCache.get(groupId);
////        if (groupConfig != null) {
////            return groupConfig.getTag(tagId);
////        }
////        return null;
////    }
////    
////    public boolean updateGroupScanRate(String groupId, double newScanRate) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config != null) {
////            if (newScanRate < 100) {
////                throw new IllegalArgumentException("Scan rate must be at least 100ms");
////            }
////            config.setScanRate(newScanRate);
////            
////            // SAVE TO DATABASE (async)
//////            saveGroupToDatabase(config);
////            
////            // UPDATE MONITORING IF GROUP IS ACTIVE
////            if (config.isActive() && monitoringService != null) {
////                monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                    System.err.println("Failed to update monitoring after scan rate change");
////                    return false;
////                });
////            }
////            return true;
////        }
////        return false;
////    }
////    
//////    public boolean removeSubscriptionGroup(String groupId) {
//////        GroupConfiguration removed = groupCache.remove(groupId);
//////        if (removed != null) {
//////            // STOP MONITORING
//////            if (monitoringService != null) {
//////                monitoringService.stopMonitoringGroup(groupId).exceptionally(e -> {
//////                    System.err.println("Failed to stop monitoring for removed group");
//////                    return false;
//////                });
//////            }
//////            
//////            // REMOVE FROM DATABASE (async)
//////            CompletableFuture.runAsync(() -> {
//////                try {
//////                    MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//////                    collection.deleteOne(Filters.eq("groupId", groupId));
//////                } catch (Exception e) {
//////                    System.err.println("Error removing group from database: " + e.getMessage());
//////                }
//////            });
//////            
//////            return true;
//////        }
//////        return false;
//////    }
////    
////    public Map<String, GroupConfiguration> getActiveGroups() {
////        return new ConcurrentHashMap<>(groupCache);
////    }
////    
////    public boolean groupExists(String groupId) {
////        return groupCache.containsKey(groupId);
////    }
////    
////    /**
////     * Set group active status without updating tags
////     */
////    public boolean setGroupActive(String groupId, boolean active) {
////        return setGroupActive(groupId, active, false);
////    }
////    
////    public boolean setGroupActive(String groupId, boolean active, boolean updateTags) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config != null) {
////            boolean wasActive = config.isActive();
////            config.setActive(active);
////            
////            if (updateTags) {
////                config.updateAllTagsActiveStatus(active);
////            }
////            
////            // SAVE TO DATABASE (async)
//////            saveGroupToDatabase(config);
////            
////            // SYNC WITH MONITORING SERVICE
////            if (monitoringService != null) {
////                if (wasActive && !active) {
////                    // Group was deactivated - stop monitoring
////                    monitoringService.stopMonitoringGroup(groupId).exceptionally(e -> {
////                        System.err.println("Failed to stop monitoring for deactivated group");
////                        return false;
////                    });
////                } else if (!wasActive && active && !config.getActiveTags().isEmpty()) {
////                    // Group was activated - start monitoring (if has active tags)
////                    monitoringService.startMonitoringGroup(groupId).exceptionally(e -> {
////                        System.err.println("Failed to start monitoring for activated group");
////                        return false;
////                    });
////                } else if (active) {
////                    // Group remains active but configuration changed - update monitoring
////                    monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                        System.err.println("Failed to update monitoring for group");
////                        return false;
////                    });
////                }
////            }
////            
////            return true;
////        }
////        return false;
////    }
////    
////    // Update tag activation methods
////    public boolean activateTag(String groupId, String tagId) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) return false;
////        
////        boolean activated = config.activateTag(tagId);
////        if (activated) {
////            // SAVE TO DATABASE (async)
//////            saveGroupToDatabase(config);
////            
////            // If group is active, update monitoring
////            if (config.isActive() && monitoringService != null) {
////                monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                    System.err.println("Failed to update monitoring after tag activation");
////                    return false;
////                });
////            }
////        }
////        return activated;
////    }
////    
////    public boolean deactivateTag(String groupId, String tagId) {
////        GroupConfiguration config = groupCache.get(groupId);
////        if (config == null) return false;
////        
////        boolean deactivated = config.deactivateTag(tagId);
////        if (deactivated) {
////            // SAVE TO DATABASE (async)
//////            saveGroupToDatabase(config);
////            
////            // If group is active, update monitoring
////            if (config.isActive() && monitoringService != null) {
////                monitoringService.updateGroupMonitoring(groupId).exceptionally(e -> {
////                    System.err.println("Failed to update monitoring after tag deactivation");
////                    return false;
////                });
////            }
////        }
////        return deactivated;
////    }
////
////    private void notifyGroupStateChange(String groupId, boolean active) {
////        System.out.println("Group " + groupId + " state changed to: " + (active ? "active" : "inactive"));
////    }
////}
//
//package com.opc.client.service;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import com.opc.client.config.OpcUaClientConfiguration;
//import com.mongodb.client.MongoDatabase;
//import com.mongodb.client.MongoCollection;
//import com.mongodb.client.model.Filters;
//import com.mongodb.client.model.Updates;
//import com.mongodb.client.result.DeleteResult;
//import org.bson.Document;
//
//import java.time.Instant;
//import java.util.*;
//import java.util.concurrent.CompletableFuture;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.atomic.AtomicInteger;
//import java.util.stream.Collectors;
//
//@Service
//public class SubscriptionGroupManager {
//    
//    // Map: serverId -> (Map: groupId -> GroupConfiguration)
//    private final Map<String, Map<String, GroupConfiguration>> serverGroups = new ConcurrentHashMap<>();
//    private final Map<String, AtomicInteger> serverGroupCounters = new ConcurrentHashMap<>();
//    
//    private final OpcUaClientConfiguration clientConfig;
//    private MongoDatabase mongoDatabase;
//    
//    @Autowired
//    public SubscriptionGroupManager(OpcUaClientConfiguration clientConfig) {
//        this.clientConfig = clientConfig;
//    }
//    
////    @Autowired(required = false)
////    public void setMongoDatabase(MongoDatabase mongoDatabase) {
////        this.mongoDatabase = mongoDatabase;
////        if (mongoDatabase != null) {
////            initializeFromDatabase();
////        }
////    }
//    
//    @Autowired(required = false)
//    public void setMongoDatabase(MongoDatabase mongoDatabase) {
//        this.mongoDatabase = mongoDatabase;
//        if (mongoDatabase != null) {
//            System.out.println("MongoDB connected for SubscriptionGroupManager");
//            initializeFromDatabase();
//        }
//    }
//    
//    
//    
//    // =========================================================================
//    // DATA CLASSES
//    // =========================================================================
//    
//    public static class TagConfiguration {
//        private String tagId;
//        private String serverId;
//        private String groupId;
//        private String nodeId;
//        private String tagName;
//        private String dataType;
//        private boolean active;
//        private boolean inheritedActive;
//        private Instant createdAt;
//        private Instant lastUpdated;
//        
//        public TagConfiguration(String serverId, String groupId, String tagId, 
//                              String nodeId, String tagName, String dataType) {
//            this.serverId = serverId;
//            this.groupId = groupId;
//            this.tagId = tagId;
//            this.nodeId = nodeId;
//            this.tagName = tagName;
//            this.dataType = dataType;
//            this.active = false;
//            this.inheritedActive = true;
//            this.createdAt = Instant.now();
//            this.lastUpdated = Instant.now();
//        }
//        
//        // Getters and setters
//        public String getServerId() { return serverId; }
//        public String getGroupId() { return groupId; }
//        public String getTagId() { return tagId; }
//        public String getNodeId() { return nodeId; }
//        public String getTagName() { return tagName; }
//        public String getDataType() { return dataType; }
//        public boolean isActive() { return active; }
//        public boolean isInheritedActive() { return inheritedActive; }
//        public Instant getCreatedAt() { return createdAt; }
//        public Instant getLastUpdated() { return lastUpdated; }
//        
//        public void setActive(boolean active) { 
//            this.active = active; 
//            this.inheritedActive = false;
//            this.lastUpdated = Instant.now();
//        }
//        
//        public void setInheritedActive(boolean active) {
//            this.active = active;
//            this.inheritedActive = true;
//            this.lastUpdated = Instant.now();
//        }
//        
//        public void setTagName(String tagName) { 
//            this.tagName = tagName; 
//            this.lastUpdated = Instant.now();
//        }
//    }
//    
//    public static class GroupConfiguration {
//        private String serverId;
//        private String groupId;
//        private String groupName;
//        private double scanRate;
//        private boolean active;
//        private Instant createdAt;
//        private Instant lastUpdated;
//        private Map<String, TagConfiguration> tags = new ConcurrentHashMap<>();
//        
//        public GroupConfiguration(String serverId, String groupId, String groupName, double scanRate) {
//            this.serverId = serverId;
//            this.groupId = groupId;
//            this.groupName = groupName;
//            this.scanRate = scanRate;
//            this.active = false;
//            this.createdAt = Instant.now();
//            this.lastUpdated = Instant.now();
//        }
//        
//        // Getters
//        public String getServerId() { return serverId; }
//        public String getGroupId() { return groupId; }
//        public String getGroupName() { return groupName; }
//        public double getScanRate() { return scanRate; }
//        public boolean isActive() { return active; }
//        public Instant getCreatedAt() { return createdAt; }
//        public Instant getLastUpdated() { return lastUpdated; }
//        public Map<String, TagConfiguration> getTags() { return tags; }
//        public List<TagConfiguration> getActiveTags() {
//            return tags.values().stream()
//                .filter(TagConfiguration::isActive)
//                .collect(Collectors.toList());
//        }
//        
//        // Setters
//        public void setScanRate(double scanRate) { 
//            this.scanRate = scanRate; 
//            this.lastUpdated = Instant.now();
//        }
//        public void setActive(boolean active) { 
//            this.active = active; 
//            this.lastUpdated = Instant.now();
//        }
//        public void setGroupName(String groupName) { 
//            this.groupName = groupName; 
//            this.lastUpdated = Instant.now();
//        }
//        
//        // Tag management methods
//        public void addTag(TagConfiguration tag) {
//            tags.put(tag.getTagId(), tag);
//            this.lastUpdated = Instant.now();
//        }
//        
//        public boolean removeTag(String tagId) {
//            boolean removed = tags.remove(tagId) != null;
//            if (removed) {
//                this.lastUpdated = Instant.now();
//            }
//            return removed;
//        }
//        
//        public TagConfiguration getTag(String tagId) {
//            return tags.get(tagId);
//        }
//        
//        public boolean activateTag(String tagId) {
//            TagConfiguration tag = tags.get(tagId);
//            if (tag != null) {
//                tag.setActive(true);
//                this.lastUpdated = Instant.now();
//                return true;
//            }
//            return false;
//        }
//        
//        public boolean deactivateTag(String tagId) {
//            TagConfiguration tag = tags.get(tagId);
//            if (tag != null) {
//                tag.setActive(false);
//                this.lastUpdated = Instant.now();
//                return true;
//            }
//            return false;
//        }
//        
//        public void updateAllTagsActiveStatus(boolean active) {
//            for (TagConfiguration tag : tags.values()) {
//                tag.setInheritedActive(active);
//            }
//            this.lastUpdated = Instant.now();
//        }
//    }
//    
//    // =========================================================================
//    // PRIVATE HELPER METHODS
//    // =========================================================================
//    
//    /**
//     * Get groups map for a specific server
//     */
//    private Map<String, GroupConfiguration> getServerGroups(String serverId) {
//        return serverGroups.computeIfAbsent(serverId, id -> new ConcurrentHashMap<>());
//    }
//    
//    /**
//     * Get group counter for a specific server
//     */
//    private AtomicInteger getGroupCounter(String serverId) {
//        return serverGroupCounters.computeIfAbsent(serverId, id -> new AtomicInteger(1));
//    }
//    
//    // =========================================================================
//    // DATABASE METHODS
//    // =========================================================================
//    
//    /**
//     * Initialize groups from database
//     */
//    private void initializeFromDatabase() {
//        if (mongoDatabase == null) {
//            System.out.println("MongoDatabase is null - skipping initialization");
//            return;
//        }
//        
//        try {
//            System.out.println("Loading groups from database...");
//            
//            // Check if collection exists
//            boolean collectionExists = mongoDatabase.listCollectionNames()
//                .into(new ArrayList<>())
//                .contains("subscription_groups");
//            
//            if (!collectionExists) {
//                System.out.println("Collection 'subscription_groups' does not exist - creating empty structure");
//                return;
//            }
//            
//            MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
//            long totalDocs = groupsCollection.countDocuments();
//            System.out.println("Found " + totalDocs + " groups in database");
//            
//            int loadedCount = 0;
//            for (Document doc : groupsCollection.find()) {
//                try {
//                    GroupConfiguration config = documentToGroupConfig(doc);
//                    String serverId = config.getServerId();
//                    String groupId = config.getGroupId();
//                    
//                    if (serverId != null && groupId != null) {
//                        // Store in memory
//                        getServerGroups(serverId).put(groupId, config);
//                        
//                        // Update server counter
//                        if (groupId.startsWith("GRP_")) {
//                            try {
//                                String[] parts = groupId.split("_");
//                                if (parts.length >= 3) {
//                                    int idNum = Integer.parseInt(parts[parts.length - 1]);
//                                    AtomicInteger counter = getGroupCounter(serverId);
//                                    if (idNum >= counter.get()) {
//                                        counter.set(idNum + 1);
//                                    }
//                                }
//                            } catch (NumberFormatException e) {
//                                System.err.println("Warning: Could not parse group counter from ID: " + groupId);
//                            }
//                        }
//                        loadedCount++;
//                    }
//                } catch (Exception e) {
//                    System.err.println("Error processing document: " + e.getMessage());
//                    e.printStackTrace();
//                }
//            }
//            
//            System.out.println("Successfully loaded " + loadedCount + " groups from database for " + 
//                             serverGroups.size() + " servers");
//            
//        } catch (Exception e) {
//            System.err.println("Error loading groups from database: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//    
////    private void initializeFromDatabase() {
////        if (mongoDatabase == null) return;
////        
////        try {
////            MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
////            
////            for (Document doc : groupsCollection.find()) {
////                GroupConfiguration config = documentToGroupConfig(doc);
////                String serverId = config.getServerId();
////                String groupId = config.getGroupId();
////                
////                // Store in memory
////                getServerGroups(serverId).put(groupId, config);
////                
////                // Update server counter
////                if (groupId.startsWith("GRP_")) {
////                    try {
////                        int idNum = Integer.parseInt(groupId.substring(4));
////                        AtomicInteger counter = getGroupCounter(serverId);
////                        if (idNum >= counter.get()) {
////                            counter.set(idNum + 1);
////                        }
////                    } catch (NumberFormatException e) {
////                        // Ignore
////                    }
////                }
////            }
////            
////            System.out.println("Loaded groups from database for " + serverGroups.size() + " servers");
////            
////        } catch (Exception e) {
////            System.err.println("Error loading groups from database: " + e.getMessage());
////        }
////    }
//    
//    private void saveGroupToDatabase(String serverId, GroupConfiguration config) {
//        if (mongoDatabase == null) return;
//        
//        CompletableFuture.runAsync(() -> {
//            try {
//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//                Document doc = groupConfigToDocument(config);
//                
//                // Use serverId + groupId as unique key
//                Document filter = new Document("serverId", serverId)
//                    .append("groupId", config.getGroupId());
//                
//                collection.updateOne(
//                    filter,
//                    new Document("$set", doc),
//                    new com.mongodb.client.model.UpdateOptions().upsert(true)
//                );
//                
//            } catch (Exception e) {
//                System.err.println("Error saving group to database: " + e.getMessage());
//            }
//        });
//    }
//    
//    private void deleteGroupFromDatabase(String serverId, String groupId) {
//        if (mongoDatabase == null) return;
//        
//        CompletableFuture.runAsync(() -> {
//            try {
//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
//                Document filter = new Document("serverId", serverId)
//                    .append("groupId", groupId);
//                
//                DeleteResult result = collection.deleteOne(filter);
//                System.out.println("Deleted group " + groupId + " from database for server " + serverId);
//                
//            } catch (Exception e) {
//                System.err.println("Error deleting group from database: " + e.getMessage());
//            }
//        });
//    }
//    
//    private Document groupConfigToDocument(GroupConfiguration config) {
//        Document doc = new Document()
//            .append("serverId", config.getServerId())
//            .append("groupId", config.getGroupId())
//            .append("groupName", config.getGroupName())
//            .append("scanRate", config.getScanRate())
//            .append("active", config.isActive())
//            .append("createdAt", config.getCreatedAt().toString())
//            .append("lastUpdated", config.getLastUpdated().toString());
//        
//        // Convert tags to documents
//        List<Document> tagDocs = config.getTags().values().stream()
//            .map(tag -> new Document()
//                .append("serverId", tag.getServerId())
//                .append("groupId", tag.getGroupId())
//                .append("tagId", tag.getTagId())
//                .append("nodeId", tag.getNodeId())
//                .append("tagName", tag.getTagName())
//                .append("dataType", tag.getDataType())
//                .append("active", tag.isActive())
//                .append("inheritedActive", tag.isInheritedActive())
//                .append("createdAt", tag.getCreatedAt().toString())
//                .append("lastUpdated", tag.getLastUpdated().toString()))
//            .collect(Collectors.toList());
//        
//        doc.append("tags", tagDocs);
//        return doc;
//    }
//    
//    private GroupConfiguration documentToGroupConfig(Document doc) {
//        String serverId = doc.getString("serverId");
//        String groupId = doc.getString("groupId");
//        String groupName = doc.getString("groupName");
//        Double scanRate = getDoubleSafe(doc, "scanRate");
//        
//        GroupConfiguration config = new GroupConfiguration(serverId, groupId, groupName, scanRate);
//        config.setActive(doc.getBoolean("active", false));
//        
//        // Load tags
//        List<Document> tagDocs = doc.getList("tags", Document.class, new ArrayList<>());
//        for (Document tagDoc : tagDocs) {
//            TagConfiguration tag = new TagConfiguration(
//                tagDoc.getString("serverId"),
//                tagDoc.getString("groupId"),
//                tagDoc.getString("tagId"),
//                tagDoc.getString("nodeId"),
//                tagDoc.getString("tagName"),
//                tagDoc.getString("dataType")
//            );
//            
//            tag.setActive(tagDoc.getBoolean("active", false));
//            
//            if (tagDoc.containsKey("inheritedActive")) {
//                boolean inherited = tagDoc.getBoolean("inheritedActive");
//                if (inherited) {
//                    tag.setInheritedActive(tag.isActive());
//                }
//            }
//            
//            config.addTag(tag);
//        }
//        
//        return config;
//    }
//    
//    private Double getDoubleSafe(Document doc, String fieldName) {
//        Object value = doc.get(fieldName);
//        if (value instanceof Double) {
//            return (Double) value;
//        } else if (value instanceof Integer) {
//            return ((Integer) value).doubleValue();
//        } else if (value instanceof Long) {
//            return ((Long) value).doubleValue();
//        } else if (value instanceof String) {
//            try {
//                return Double.parseDouble((String) value);
//            } catch (NumberFormatException e) {
//                return 1000.0;
//            }
//        }
//        return 1000.0;
//    }
//    
//    // =========================================================================
//    // PUBLIC API METHODS
//    // =========================================================================
//    
//    /**
//     * Create a new subscription group for a specific server
//     */
//    public String createSubscriptionGroup(String serverId, String groupName, double scanRate) {
//        return createSubscriptionGroup(serverId, groupName, scanRate, false);
//    }
//    
//    /**
//     * Create a new subscription group with active status
//     */
//    public String createSubscriptionGroup(String serverId, String groupName, double scanRate, boolean activate) {
//        // Validate server connection
//        if (clientConfig.getClient(serverId) == null) {
//            throw new IllegalStateException("Server " + serverId + " is not connected");
//        }
//        
//        if (scanRate < 100) {
//            throw new IllegalArgumentException("Scan rate must be at least 100ms");
//        }
//        
//        // Generate unique group ID for this server
//        AtomicInteger counter = getGroupCounter(serverId);
//        String groupId = "GRP_" + serverId + "_" + counter.getAndIncrement();
//        
//        GroupConfiguration config = new GroupConfiguration(serverId, groupId, groupName, scanRate);
//        
//        if (activate) {
//            config.setActive(true);
//        }
//        
//        // Store in memory
//        getServerGroups(serverId).put(groupId, config);
//        
//        // Save to database
//        saveGroupToDatabase(serverId, config);
//        
//        System.out.println("Created group " + groupId + " on server " + serverId);
//        return groupId;
//    }
//    
//    /**
//     * Add tag to group on a specific server
//     */
//    public boolean addTagToGroup(String serverId, String groupId, String nodeId, 
//                                String tagName, String dataType) {
//        return addTagToGroup(serverId, groupId, nodeId, tagName, dataType, null);
//    }
//    
//    /**
//     * Add tag to group with explicit active status
//     */
//    public boolean addTagToGroup(String serverId, String groupId, String nodeId, 
//                                String tagName, String dataType, Boolean active) {
//        Map<String, GroupConfiguration> groups = getServerGroups(serverId);
//        GroupConfiguration config = groups.get(groupId);
//        
//        if (config == null) {
//            return false;
//        }
//        
//        // Generate unique tag ID
//        String tagId = "TAG_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
//        TagConfiguration tag = new TagConfiguration(serverId, groupId, tagId, nodeId, tagName, dataType);
//        
//        if (active != null) {
//            tag.setActive(active);
//        } else {
//            tag.setInheritedActive(config.isActive());
//        }
//        
//        // Add to group
//        config.addTag(tag);
//        
//        // Save to database
//        saveGroupToDatabase(serverId, config);
//        
//        return true;
//    }
//    
//    /**
//     * Remove tag from group
//     */
//    public boolean removeTagFromGroup(String serverId, String groupId, String tagId) {
//        Map<String, GroupConfiguration> groups = getServerGroups(serverId);
//        GroupConfiguration config = groups.get(groupId);
//        
//        if (config == null) {
//            return false;
//        }
//        
//        boolean removed = config.removeTag(tagId);
//        if (removed) {
//            // Save to database
//            saveGroupToDatabase(serverId, config);
//        }
//        
//        return removed;
//    }
//    
//    /**
//     * Get group configuration
//     */
//    public GroupConfiguration getGroupConfiguration(String serverId, String groupId) {
//        Map<String, GroupConfiguration> groups = getServerGroups(serverId);
//        return groups.get(groupId);
//    }
//    
//    /**
//     * Get tag configuration
//     */
//    public TagConfiguration getTagConfiguration(String serverId, String groupId, String tagId) {
//        GroupConfiguration group = getGroupConfiguration(serverId, groupId);
//        return group != null ? group.getTag(tagId) : null;
//    }
//    
//    /**
//     * Update group scan rate
//     */
//    public boolean updateGroupScanRate(String serverId, String groupId, double newScanRate) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config != null) {
//            if (newScanRate < 100) {
//                throw new IllegalArgumentException("Scan rate must be at least 100ms");
//            }
//            
//            config.setScanRate(newScanRate);
//            
//            // Save to database
//            saveGroupToDatabase(serverId, config);
//            
//            return true;
//        }
//        return false;
//    }
//    
//    /**
//     * Remove subscription group
//     */
//    public boolean removeSubscriptionGroup(String serverId, String groupId) {
//        Map<String, GroupConfiguration> groups = getServerGroups(serverId);
//        GroupConfiguration removed = groups.remove(groupId);
//        
//        if (removed != null) {
//            // Remove from database
//            deleteGroupFromDatabase(serverId, groupId);
//            return true;
//        }
//        
//        return false;
//    }
//    
//    /**
//     * Set group active status
//     */
//    public boolean setGroupActive(String serverId, String groupId, boolean active, boolean updateTags) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config != null) {
//            boolean wasActive = config.isActive();
//            config.setActive(active);
//            
//            if (updateTags) {
//                config.updateAllTagsActiveStatus(active);
//            }
//            
//            // Save to database
//            saveGroupToDatabase(serverId, config);
//            
//            return true;
//        }
//        return false;
//    }
//    
//    /**
//     * Activate tag
//     */
//    public boolean activateTag(String serverId, String groupId, String tagId) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config == null) return false;
//        
//        boolean activated = config.activateTag(tagId);
//        if (activated) {
//            // Save to database
//            saveGroupToDatabase(serverId, config);
//        }
//        return activated;
//    }
//    
//    /**
//     * Deactivate tag
//     */
//    public boolean deactivateTag(String serverId, String groupId, String tagId) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config == null) return false;
//        
//        boolean deactivated = config.deactivateTag(tagId);
//        if (deactivated) {
//            // Save to database
//            saveGroupToDatabase(serverId, config);
//        }
//        return deactivated;
//    }
//    
//    /**
//     * Get all groups for a specific server
//     */
//    public Map<String, GroupConfiguration> getGroupsForServer(String serverId) {
//        return new HashMap<>(getServerGroups(serverId));
//    }
//    
//    /**
//     * Get all groups (across all servers)
//     */
//    public Map<String, GroupConfiguration> getActiveGroups() {
//        Map<String, GroupConfiguration> allActiveGroups = new HashMap<>();
//        for (Map<String, GroupConfiguration> serverMap : serverGroups.values()) {
//            for (GroupConfiguration config : serverMap.values()) {
//                if (config.isActive()) {
//                    allActiveGroups.put(config.getGroupId(), config);
//                }
//            }
//        }
//        return allActiveGroups;
//    }
//    
//    /**
//     * Get all tags in a group
//     */
//    public List<TagConfiguration> getGroupTags(String serverId, String groupId) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config == null) {
//            return new ArrayList<>();
//        }
//        return new ArrayList<>(config.getTags().values());
//    }
//    
//    /**
//     * Get active tags in a group
//     */
//    public List<TagConfiguration> getActiveTags(String serverId, String groupId) {
//        GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//        if (config == null) {
//            return new ArrayList<>();
//        }
//        return config.getActiveTags();
//    }
//    
//    /**
//     * Check if group exists
//     */
//    public boolean groupExists(String serverId, String groupId) {
//        Map<String, GroupConfiguration> groups = getServerGroups(serverId);
//        return groups.containsKey(groupId);
//    }
//    
//    /**
//     * Get all servers that have groups
//     */
//    public List<String> getServersWithGroups() {
//        return new ArrayList<>(serverGroups.keySet());
//    }
//}
package com.opc.client.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.opc.client.config.OpcUaClientConfiguration;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import org.bson.Document;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class SubscriptionGroupManager {

	// Map: serverId -> (Map: groupId -> GroupConfiguration)
	private final Map<String, Map<String, GroupConfiguration>> serverGroups = new ConcurrentHashMap<>();
	private final Map<String, AtomicInteger> serverGroupCounters = new ConcurrentHashMap<>();

	private final OpcUaClientConfiguration clientConfig;
	private MongoDatabase mongoDatabase;
	private OpcUaMonitoringService monitoringService;

	private final ExecutorService backgroundExecutor;

	@Lazy
	@Autowired(required = false)
	private ConnectionStatusNotifier statusNotifier;

	@Autowired
	public SubscriptionGroupManager(OpcUaClientConfiguration clientConfig) {
		this.clientConfig = clientConfig;
		this.backgroundExecutor = Executors.newFixedThreadPool(10);
		System.out.println("SubscriptionGroupManager initialized");
	}

	@Autowired(required = false)
	public void setMongoDatabase(MongoDatabase mongoDatabase) {
		this.mongoDatabase = mongoDatabase;
		if (mongoDatabase != null) {
			System.out.println("MongoDB connected for SubscriptionGroupManager");
			initializeFromDatabase();
		} else {
			System.err.println("WARNING: MongoDB is not available for SubscriptionGroupManager");
		}
	}

	//    @Autowired(required = false)
	//    public void setMonitoringService(OpcUaMonitoringService monitoringService) {
	//        this.monitoringService = monitoringService;
	//        System.out.println("Monitoring service connected: " + (monitoringService != null));
	//    }

	@Autowired
	public void setMonitoringService(OpcUaMonitoringService monitoringService) {
		this.monitoringService = monitoringService;
		System.out.println("Monitoring service connected: " + (monitoringService != null));
	}

	// =========================================================================
	// DATA CLASSES
	// =========================================================================

	public static class TagConfiguration {
		private String tagId;
		private String serverId;
		private String groupId;
		private String nodeId;
		private String tagName;
		private String dataType;
		private boolean active;
		private boolean inheritedActive;
		private Instant createdAt;
		private Instant lastUpdated;

		public TagConfiguration(String serverId, String groupId, String tagId, 
				String nodeId, String tagName, String dataType) {
			this.serverId = serverId;
			this.groupId = groupId;
			this.tagId = tagId;
			this.nodeId = nodeId;
			this.tagName = tagName;
			this.dataType = dataType;
			this.active = false;
			this.inheritedActive = true;
			this.createdAt = Instant.now();
			this.lastUpdated = Instant.now();
		}

		// Getters and setters
		public String getServerId() { return serverId; }
		public String getGroupId() { return groupId; }
		public String getTagId() { return tagId; }
		public String getNodeId() { return nodeId; }
		public String getTagName() { return tagName; }
		public String getDataType() { return dataType; }
		public boolean isActive() { return active; }
		public boolean isInheritedActive() { return inheritedActive; }
		public Instant getCreatedAt() { return createdAt; }
		public Instant getLastUpdated() { return lastUpdated; }

		public void setActive(boolean active) { 
			this.active = active; 
			this.inheritedActive = false;
			this.lastUpdated = Instant.now();
		}

		public void setInheritedActive(boolean active) {
			this.active = active;
			this.inheritedActive = true;
			this.lastUpdated = Instant.now();
		}

		public void setTagName(String tagName) { 
			this.tagName = tagName; 
			this.lastUpdated = Instant.now();
		}
	}

	public static class GroupConfiguration {
		private String serverId;
		private String groupId;
		private String groupName;
		private double scanRate;
		private boolean active;
		private Instant createdAt;
		private Instant lastUpdated;
		private Map<String, TagConfiguration> tags = new ConcurrentHashMap<>();

		public GroupConfiguration(String serverId, String groupId, String groupName, double scanRate) {
			this.serverId = serverId;
			this.groupId = groupId;
			this.groupName = groupName;
			this.scanRate = scanRate;
			this.active = false;
			this.createdAt = Instant.now();
			this.lastUpdated = Instant.now();
		}

		// Getters
		public String getServerId() { return serverId; }
		public String getGroupId() { return groupId; }
		public String getGroupName() { return groupName; }
		public double getScanRate() { return scanRate; }
		public boolean isActive() { return active; }
		public Instant getCreatedAt() { return createdAt; }
		public Instant getLastUpdated() { return lastUpdated; }
		public Map<String, TagConfiguration> getTags() { return tags; }
		public List<TagConfiguration> getActiveTags() {
			return tags.values().stream()
					.filter(TagConfiguration::isActive)
					.collect(Collectors.toList());
		}

		// Setters
		public void setScanRate(double scanRate) { 
			this.scanRate = scanRate; 
			this.lastUpdated = Instant.now();
		}
		public void setActive(boolean active) { 
			this.active = active; 
			this.lastUpdated = Instant.now();
		}
		public void setGroupName(String groupName) { 
			this.groupName = groupName; 
			this.lastUpdated = Instant.now();
		}

		// Tag management methods
		public void addTag(TagConfiguration tag) {
			tags.put(tag.getTagId(), tag);
			this.lastUpdated = Instant.now();
		}

		public boolean removeTag(String tagId) {
			boolean removed = tags.remove(tagId) != null;
			if (removed) {
				this.lastUpdated = Instant.now();
			}
			return removed;
		}

		public TagConfiguration getTag(String tagId) {
			return tags.get(tagId);
		}

		public boolean activateTag(String tagId) {
			TagConfiguration tag = tags.get(tagId);
			if (tag != null) {
				tag.setActive(true);
				this.lastUpdated = Instant.now();
				return true;
			}
			return false;
		}

		public boolean deactivateTag(String tagId) {
			TagConfiguration tag = tags.get(tagId);
			if (tag != null) {
				tag.setActive(false);
				this.lastUpdated = Instant.now();
				return true;
			}
			return false;
		}

		public void updateAllTagsActiveStatus(boolean active) {
			for (TagConfiguration tag : tags.values()) {
				tag.setInheritedActive(active);
			}
			this.lastUpdated = Instant.now();
		}
	}

	// =========================================================================
	// PRIVATE HELPER METHODS
	// =========================================================================

	/**
	 * Get groups map for a specific server
	 */
	private Map<String, GroupConfiguration> getServerGroups(String serverId) {
		return serverGroups.computeIfAbsent(serverId, id -> new ConcurrentHashMap<>());
	}

	/**
	 * Get group counter for a specific server
	 */
	private AtomicInteger getGroupCounter(String serverId) {
		return serverGroupCounters.computeIfAbsent(serverId, id -> new AtomicInteger(1));
	}

	// =========================================================================
	// MONITORING SERVICE INTEGRATION (MISSING FROM NEW VERSION)
	// =========================================================================

	/**
	 * Notify monitoring service about group state changes
	 */
//	private void notifyMonitoringService(String serverId, String groupId, boolean active, String operation) {
//		try {
//			if (monitoringService != null) {
//				GroupConfiguration config = getGroupConfiguration(serverId, groupId);
//				if (config != null) {
//					System.out.println("Notifying monitoring service - " + operation + 
//							" for server: " + serverId + ", group: " + groupId + 
//							", active: " + active);
//
//					CompletableFuture.runAsync(() -> {
//						try {
//							switch (operation) {
//							case "START":
//								if (active && !config.getActiveTags().isEmpty()) {
//									monitoringService.startMonitoringGroup(serverId, groupId)
//									.exceptionally(e -> {
//										System.err.println("Failed to start monitoring for group " + 
//												groupId + " on server " + serverId + ": " + e.getMessage());
//										return false;
//									});
//								}
//								break;
//							case "STOP":
//								monitoringService.stopMonitoringGroup(serverId, groupId)
//								.exceptionally(e -> {
//									System.err.println("Failed to stop monitoring for group " + 
//											groupId + " on server " + serverId + ": " + e.getMessage());
//									return false;
//								});
//								break;
//							case "UPDATE":
//								if (active) {
//									monitoringService.updateGroupMonitoring(serverId, groupId)
//									.exceptionally(e -> {
//										System.err.println("Failed to update monitoring for group " + 
//												groupId + " on server " + serverId + ": " + e.getMessage());
//										return false;
//									});
//								}
//								break;
//							}
//						} catch (Exception e) {
//							System.err.println("Error in monitoring service notification: " + e.getMessage());
//						}
//					});
//				}
//			}
//		} catch (Exception e) {
//			System.err.println("Failed to notify monitoring service: " + e.getMessage());
//		}
//	}
	
	//New Function which call sync monitoring here
	private void notifyMonitoringService(String serverId, String groupId, boolean active, String operation) {
	    try {
	        if (monitoringService != null) {
	            GroupConfiguration config = getGroupConfiguration(serverId, groupId);
	            if (config != null) {
	                System.out.println("Notifying monitoring service - " + operation + 
	                                 " for server: " + serverId + ", group: " + groupId + 
	                                 ", active: " + active);

	                // Run in background thread to avoid blocking caller
	                CompletableFuture.runAsync(() -> {
	                    try {
	                        switch (operation) {
	                            case "START":
	                                if (active && !config.getActiveTags().isEmpty()) {
	                                    // SYNC version with timeout
	                                    try {
	                                        boolean started = monitoringService.startMonitoringGroupSync(serverId, groupId);
	                                        if (started) {
	                                            System.out.println("Successfully started monitoring for group " + 
	                                                             groupId + " on server " + serverId);
	                                        } else {
	                                            System.err.println("Failed to start monitoring for group " + 
	                                                             groupId + " on server " + serverId);
	                                        }
	                                    } catch (Exception e) {
	                                        System.err.println("Error starting monitoring for group " + 
	                                                         groupId + " on server " + serverId + ": " + e.getMessage());
	                                    }
	                                }
	                                break;
	                                
	                            case "STOP":
	                                // SYNC version with timeout
	                                try {
	                                    boolean stopped = monitoringService.stopMonitoringGroupSync(serverId, groupId);
	                                    if (stopped) {
	                                        System.out.println("Successfully stopped monitoring for group " + 
	                                                         groupId + " on server " + serverId);
	                                    } else {
	                                        System.err.println("Failed to stop monitoring for group " + 
	                                                         groupId + " on server " + serverId);
	                                    }
	                                } catch (Exception e) {
	                                    System.err.println("Error stopping monitoring for group " + 
	                                                     groupId + " on server " + serverId + ": " + e.getMessage());
	                                }
	                                break;
	                                
	                            case "UPDATE":
	                                if (active) {
	                                    // For updates, we can use async or sync
	                                    // SYNC version ensures update completes
	                                    try {
	                                        boolean updated = monitoringService.updateGroupMonitoringSync(serverId, groupId);
	                                        if (updated) {
	                                            System.out.println("Successfully updated monitoring for group " + 
	                                                             groupId + " on server " + serverId);
	                                        } else {
	                                            System.err.println("Failed to update monitoring for group " + 
	                                                             groupId + " on server " + serverId);
	                                        }
	                                    } catch (Exception e) {
	                                        System.err.println("Error updating monitoring for group " + 
	                                                         groupId + " on server " + serverId + ": " + e.getMessage());
	                                    }
	                                }
	                                break;
	                        }
	                    } catch (Exception e) {
	                        System.err.println("Error in monitoring service notification: " + e.getMessage());
	                    }
	                }, backgroundExecutor);
	            }
	        }
	    } catch (Exception e) {
	        System.err.println("Failed to notify monitoring service: " + e.getMessage());
	    }
	}

	/**
	 * Auto-start monitoring if group is active and has tags
	 */
	private void autoStartMonitoringIfNeeded(String serverId, String groupId) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config != null && config.isActive() && !config.getActiveTags().isEmpty()) {
				notifyMonitoringService(serverId, groupId, true, "START");
			}
		} catch (Exception e) {
			System.err.println("Failed to auto-start monitoring for group " + groupId + 
					" on server " + serverId + ": " + e.getMessage());
		}
	}

	// =========================================================================
	// DATABASE METHODS WITH ERROR HANDLING
	// =========================================================================

	/**
	 * Initialize groups from database with error handling
	 */
	private void initializeFromDatabase() {
		if (mongoDatabase == null) {
			System.out.println("MongoDatabase is null - skipping initialization");
			return;
		}

		try {
			System.out.println("Loading groups from database...");

			// Check if collection exists
			List<String> collections = new ArrayList<>();
			try {
				mongoDatabase.listCollectionNames().into(collections);
			} catch (Exception e) {
				System.err.println("Failed to list collections: " + e.getMessage());
				return;
			}

			if (!collections.contains("subscription_groups")) {
				System.out.println("Collection 'subscription_groups' does not exist - creating empty structure");
				return;
			}

			MongoCollection<Document> groupsCollection = mongoDatabase.getCollection("subscription_groups");
			long totalDocs = 0;
			try {
				totalDocs = groupsCollection.countDocuments();
			} catch (Exception e) {
				System.err.println("Failed to count documents: " + e.getMessage());
				return;
			}

			System.out.println("Found " + totalDocs + " groups in database");

			int loadedCount = 0;
			int errorCount = 0;
			for (Document doc : groupsCollection.find()) {
				try {
					GroupConfiguration config = documentToGroupConfig(doc);
					String serverId = config.getServerId();
					String groupId = config.getGroupId();

					if (serverId != null && groupId != null) {
						// Store in memory
						getServerGroups(serverId).put(groupId, config);

						// Update server counter
						updateGroupCounter(serverId, groupId);

						// Auto-start monitoring for active groups
						//                        if (config.isActive() && !config.getActiveTags().isEmpty()) {
						//                            System.out.println("Auto-starting monitoring for active group: " + groupId);
						//                            autoStartMonitoringIfNeeded(serverId, groupId);
						//                        }
						if (config.isActive() && !config.getActiveTags().isEmpty()) {
							System.out.println("Auto-starting monitoring for active group: " + groupId);

							// Use synchronous call to ensure it starts
							try {
								if (monitoringService != null) {
									boolean started = monitoringService.startMonitoringGroupSync(serverId, groupId);
									System.out.println("Auto-start result for group " + groupId + ": " + started);
								}
							} catch (Exception e) {
								System.err.println("Failed to auto-start monitoring: " + e.getMessage());
							}
						}

						loadedCount++;
					} else {
						System.err.println("Warning: Invalid serverId or groupId in document: " + doc.toJson());
						errorCount++;
					}
				} catch (Exception e) {
					System.err.println("Error processing document: " + e.getMessage());
					errorCount++;
				}
			}

			System.out.println("Successfully loaded " + loadedCount + " groups from database for " + 
					serverGroups.size() + " servers");
			if (errorCount > 0) {
				System.err.println("Failed to load " + errorCount + " groups due to errors");
			}

		} catch (Exception e) {
			System.err.println("Error loading groups from database: " + e.getMessage());
			e.printStackTrace();
		}
	}

	private void updateGroupCounter(String serverId, String groupId) {
		if (groupId.startsWith("GRP_")) {
			try {
				String[] parts = groupId.split("_");
				if (parts.length >= 3) {
					int idNum = Integer.parseInt(parts[parts.length - 1]);
					AtomicInteger counter = getGroupCounter(serverId);
					if (idNum >= counter.get()) {
						counter.set(idNum + 1);
					}
				}
			} catch (NumberFormatException e) {
				System.err.println("Warning: Could not parse group counter from ID: " + groupId);
			}
		}
	}

	//    private void saveGroupToDatabase(String serverId, GroupConfiguration config) {
	//        if (mongoDatabase == null) {
	//            System.err.println("WARNING: Cannot save to database - MongoDB not available");
	//            return;
	//        }
	//        
	//        CompletableFuture.runAsync(() -> {
	//            try {
	//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
	//                Document doc = groupConfigToDocument(config);
	//                
	//                // Use serverId + groupId as unique key
	//                Document filter = new Document("serverId", serverId)
	//                    .append("groupId", config.getGroupId());
	//                
	//                collection.updateOne(
	//                    filter,
	//                    new Document("$set", doc),
	//                    new com.mongodb.client.model.UpdateOptions().upsert(true)
	//                );
	//                
	//                System.out.println("Saved group " + config.getGroupId() + " to database for server " + serverId);
	//                
	//            } catch (Exception e) {
	//                System.err.println("Error saving group to database: " + e.getMessage());
	//                // Optionally retry or queue for later
	//            }
	//        });
	//    }

	private void saveGroupToDatabase(String serverId, GroupConfiguration config) {
		if (mongoDatabase == null) {
			System.err.println("WARNING: Cannot save to database - MongoDB not available");
			return;
		}

		// Build the exact doc that will be stored
		Document doc = groupConfigToDocument(config);

		// Send to WS BEFORE DB write
		publishGroupDbDocBeforeCrud(
				serverId,
				"GROUP_UPDATE",
				"About to save subscription group to DB",
				true,
				"subscription_group_before_save",
				doc
				);

		CompletableFuture.runAsync(() -> {
			//            try {
			//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
			//
			//                Document filter = new Document("serverId", serverId)
			//                    .append("groupId", config.getGroupId());
			//
			//                collection.updateOne(
			//                    filter,
			//                    new Document("$set", doc),
			//                    new com.mongodb.client.model.UpdateOptions().upsert(true)
			//                );
			//
			//                System.out.println("Saved group " + config.getGroupId() + " to database for server " + serverId);
			//
			//            } catch (Exception e) {
			//                System.err.println("Error saving group to database: " + e.getMessage());
			//            }
		});
	}


	//    private void deleteGroupFromDatabase(String serverId, String groupId) {
	//        if (mongoDatabase == null) {
	//            System.err.println("WARNING: Cannot delete from database - MongoDB not available");
	//            return;
	//        }
	//        
	//        CompletableFuture.runAsync(() -> {
	//            try {
	//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
	//                Document filter = new Document("serverId", serverId)
	//                    .append("groupId", groupId);
	//                
	//                DeleteResult result = collection.deleteOne(filter);
	//                System.out.println("Deleted group " + groupId + " from database for server " + serverId + 
	//                                 ", deleted count: " + result.getDeletedCount());
	//                
	//            } catch (Exception e) {
	//                System.err.println("Error deleting group from database: " + e.getMessage());
	//            }
	//        });
	//    }

	private void deleteGroupFromDatabase(String serverId, String groupId) {
		if (mongoDatabase == null) {
			System.err.println("WARNING: Cannot delete from database - MongoDB not available");
			return;
		}

		Document deleteFilter = new Document("serverId", serverId).append("groupId", groupId);

		publishGroupDbDocBeforeCrud(
				serverId,
				"GROUP_DELETE",
				"About to delete subscription group from DB",
				true,
				"subscription_group_before_delete",
				deleteFilter
				);

		CompletableFuture.runAsync(() -> {
			//            try {
			//                MongoCollection<Document> collection = mongoDatabase.getCollection("subscription_groups");
			//                DeleteResult result = collection.deleteOne(deleteFilter);
			//                System.out.println("Deleted group " + groupId + " from database for server " + serverId +
			//                        ", deleted count: " + result.getDeletedCount());
			//            } catch (Exception e) {
			//                System.err.println("Error deleting group from database: " + e.getMessage());
			//            }
		});
	}


	private Document groupConfigToDocument(GroupConfiguration config) {
		try {
			Document doc = new Document()
					.append("serverId", config.getServerId())
					.append("groupId", config.getGroupId())
					.append("groupName", config.getGroupName())
					.append("scanRate", config.getScanRate())
					.append("active", config.isActive())
					.append("createdAt", config.getCreatedAt().toString())
					.append("lastUpdated", config.getLastUpdated().toString());

			// Convert tags to documents
			List<Document> tagDocs = config.getTags().values().stream()
					.map(tag -> {
						try {
							return new Document()
									.append("serverId", tag.getServerId())
									.append("groupId", tag.getGroupId())
									.append("tagId", tag.getTagId())
									.append("nodeId", tag.getNodeId())
									.append("tagName", tag.getTagName())
									.append("dataType", tag.getDataType())
									.append("active", tag.isActive())
									.append("inheritedActive", tag.isInheritedActive())
									.append("createdAt", tag.getCreatedAt().toString())
									.append("lastUpdated", tag.getLastUpdated().toString());
						} catch (Exception e) {
							System.err.println("Error converting tag to document: " + e.getMessage());
							return new Document(); // Return empty document for problematic tags
						}
					})
					.filter(docTag -> !docTag.isEmpty()) // Remove empty documents
					.collect(Collectors.toList());

			doc.append("tags", tagDocs);
			return doc;
		} catch (Exception e) {
			System.err.println("Error converting group config to document: " + e.getMessage());
			throw new RuntimeException("Failed to convert group configuration to document", e);
		}
	}

	private GroupConfiguration documentToGroupConfig(Document doc) {
		try {
			String serverId = doc.getString("serverId");
			String groupId = doc.getString("groupId");
			String groupName = doc.getString("groupName");
			Double scanRate = getDoubleSafe(doc, "scanRate");

			if (serverId == null || groupId == null || groupName == null) {
				throw new IllegalArgumentException("Missing required fields in document");
			}

			GroupConfiguration config = new GroupConfiguration(serverId, groupId, groupName, scanRate);
			config.setActive(doc.getBoolean("active", false));

			// Load tags
			List<Document> tagDocs = doc.getList("tags", Document.class, new ArrayList<>());
			for (Document tagDoc : tagDocs) {
				try {
					TagConfiguration tag = new TagConfiguration(
							tagDoc.getString("serverId"),
							tagDoc.getString("groupId"),
							tagDoc.getString("tagId"),
							tagDoc.getString("nodeId"),
							tagDoc.getString("tagName"),
							tagDoc.getString("dataType")
							);

					tag.setActive(tagDoc.getBoolean("active", false));

					if (tagDoc.containsKey("inheritedActive")) {
						boolean inherited = tagDoc.getBoolean("inheritedActive");
						if (inherited) {
							tag.setInheritedActive(tag.isActive());
						}
					}

					config.addTag(tag);
				} catch (Exception e) {
					System.err.println("Error loading tag from document: " + e.getMessage());
					// Continue loading other tags
				}
			}

			return config;
		} catch (Exception e) {
			System.err.println("Error converting document to group config: " + e.getMessage());
			throw new RuntimeException("Failed to convert document to group configuration", e);
		}
	}

	private Double getDoubleSafe(Document doc, String fieldName) {
		try {
			Object value = doc.get(fieldName);
			if (value instanceof Double) {
				return (Double) value;
			} else if (value instanceof Integer) {
				return ((Integer) value).doubleValue();
			} else if (value instanceof Long) {
				return ((Long) value).doubleValue();
			} else if (value instanceof String) {
				try {
					return Double.parseDouble((String) value);
				} catch (NumberFormatException e) {
					return 1000.0;
				}
			} else if (value == null) {
				return 1000.0;
			}
			return 1000.0;
		} catch (Exception e) {
			System.err.println("Error getting double value for field " + fieldName + ": " + e.getMessage());
			return 1000.0;
		}
	}

	// =========================================================================
	// PUBLIC API METHODS WITH ERROR HANDLING
	// =========================================================================

	/**
	 * Create a new subscription group for a specific server
	 */
	public String createSubscriptionGroup(String serverId, String groupName, double scanRate) {
		return createSubscriptionGroup(serverId, groupName, scanRate, false);
	}

	/**
	 * Create a new subscription group with active status
	 */
	public String createSubscriptionGroup(String serverId, String groupName, double scanRate, boolean activate) {
		try {
			// Validate server connection
			if (clientConfig.getClient(serverId) == null) {
				throw new IllegalStateException("Server " + serverId + " is not connected");
			}

			if (scanRate < 100) {
				throw new IllegalArgumentException("Scan rate must be at least 100ms");
			}

			// Generate unique group ID for this server
			AtomicInteger counter = getGroupCounter(serverId);
			String groupId = "GRP_" + serverId + "_" + counter.getAndIncrement();

			GroupConfiguration config = new GroupConfiguration(serverId, groupId, groupName, scanRate);

			if (activate) {
				config.setActive(true);
			}

			// Store in memory
			getServerGroups(serverId).put(groupId, config);

			// Save to database
			saveGroupToDatabase(serverId, config);

			System.out.println("Created group " + groupId + " on server " + serverId);

			// Auto-start monitoring if active
			if (activate) {
				notifyMonitoringService(serverId, groupId, true, "START");
			}

			return groupId;

		} catch (IllegalArgumentException | IllegalStateException e) {
			System.err.println("Validation error creating group: " + e.getMessage());
			throw e; // Re-throw validation errors
		} catch (Exception e) {
			System.err.println("Error creating subscription group: " + e.getMessage());
			throw new RuntimeException("Failed to create subscription group: " + e.getMessage(), e);
		}
	}

	/**
	 * Add tag to group on a specific server
	 */
	public boolean addTagToGroup(String serverId, String groupId, String nodeId, 
			String tagName, String dataType) {
		return addTagToGroup(serverId, groupId, nodeId, tagName, dataType, null);
	}

	/**
	 * Add tag to group with explicit active status
	 */
	public boolean addTagToGroup(String serverId, String groupId, String nodeId, 
			String tagName, String dataType, Boolean active) {
		try {
			Map<String, GroupConfiguration> groups = getServerGroups(serverId);
			GroupConfiguration config = groups.get(groupId);

			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			// Generate unique tag ID
			String tagId = "TAG_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
			TagConfiguration tag = new TagConfiguration(serverId, groupId, tagId, nodeId, tagName, dataType);

			if (active != null) {
				tag.setActive(active);
			} else {
				tag.setInheritedActive(config.isActive());
			}

			// Add to group
			config.addTag(tag);

			// Save to database
			saveGroupToDatabase(serverId, config);

			System.out.println("Added tag " + tagId + " to group " + groupId + " on server " + serverId);

			// Auto-update monitoring if group is active and tag is active
			if (config.isActive() && tag.isActive()) {
				notifyMonitoringService(serverId, groupId, true, "UPDATE");
			}

			return true;

		} catch (Exception e) {
			System.err.println("Error adding tag to group: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Remove tag from group
	 */
	public boolean removeTagFromGroup(String serverId, String groupId, String tagId) {
		try {
			Map<String, GroupConfiguration> groups = getServerGroups(serverId);
			GroupConfiguration config = groups.get(groupId);

			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			boolean removed = config.removeTag(tagId);
			if (removed) {
				// Save to database
				saveGroupToDatabase(serverId, config);

				System.out.println("Removed tag " + tagId + " from group " + groupId + " on server " + serverId);

				// Update monitoring if group is active
				if (config.isActive()) {
					notifyMonitoringService(serverId, groupId, true, "UPDATE");
				}
			} else {
				System.err.println("Tag not found: " + tagId + " in group " + groupId);
			}

			return removed;

		} catch (Exception e) {
			System.err.println("Error removing tag from group: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Get group configuration
	 */
	public GroupConfiguration getGroupConfiguration(String serverId, String groupId) {
		try {
			Map<String, GroupConfiguration> groups = getServerGroups(serverId);
			return groups.get(groupId);
		} catch (Exception e) {
			System.err.println("Error getting group configuration: " + e.getMessage());
			return null;
		}
	}

	/**
	 * Get tag configuration
	 */
	public TagConfiguration getTagConfiguration(String serverId, String groupId, String tagId) {
		try {
			GroupConfiguration group = getGroupConfiguration(serverId, groupId);
			return group != null ? group.getTag(tagId) : null;
		} catch (Exception e) {
			System.err.println("Error getting tag configuration: " + e.getMessage());
			return null;
		}
	}

	/**
	 * Update group scan rate
	 */
	public boolean updateGroupScanRate(String serverId, String groupId, double newScanRate) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			if (newScanRate < 100) {
				throw new IllegalArgumentException("Scan rate must be at least 100ms");
			}

			config.setScanRate(newScanRate);

			// Save to database
			saveGroupToDatabase(serverId, config);

			System.out.println("Updated scan rate for group " + groupId + " on server " + serverId + " to " + newScanRate);

			// Update monitoring if group is active
			if (config.isActive()) {
				notifyMonitoringService(serverId, groupId, true, "UPDATE");
			}

			return true;

		} catch (IllegalArgumentException e) {
			System.err.println("Validation error updating scan rate: " + e.getMessage());
			throw e;
		} catch (Exception e) {
			System.err.println("Error updating group scan rate: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Remove subscription group
	 */
	public boolean removeSubscriptionGroup(String serverId, String groupId) {
		try {
			Map<String, GroupConfiguration> groups = getServerGroups(serverId);
			GroupConfiguration removed = groups.remove(groupId);

			if (removed != null) {
				// Stop monitoring
				notifyMonitoringService(serverId, groupId, false, "STOP");

				// Remove from database
				deleteGroupFromDatabase(serverId, groupId);

				System.out.println("Removed group " + groupId + " from server " + serverId);
				return true;
			}

			System.err.println("Group not found for removal: " + groupId + " on server " + serverId);
			return false;

		} catch (Exception e) {
			System.err.println("Error removing subscription group: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Set group active status
	 */
	//    public boolean setGroupActive(String serverId, String groupId, boolean active, boolean updateTags) {
	//        try {
	//            GroupConfiguration config = getGroupConfiguration(serverId, groupId);
	//            if (config == null) {
	//                System.err.println("Group not found: " + groupId + " on server " + serverId);
	//                return false;
	//            }
	//            
	//            boolean wasActive = config.isActive();
	//            
	//            // If nothing changes, return success
	//            if (wasActive == active) {
	//                return true;
	//            }
	//            
	//            config.setActive(active);
	//            
	//            if (updateTags) {
	//                config.updateAllTagsActiveStatus(active);
	//            }
	//            
	//            // Save to database
	//            saveGroupToDatabase(serverId, config);
	//            
	//            System.out.println("Set group " + groupId + " on server " + serverId + " to " + 
	//                             (active ? "active" : "inactive"));
	//            
	//            // Sync with monitoring service
	//            if (monitoringService != null) {
	//                if (wasActive && !active) {
	//                    // Group was deactivated - stop monitoring
	//                    notifyMonitoringService(serverId, groupId, false, "STOP");
	//                } else if (!wasActive && active && !config.getActiveTags().isEmpty()) {
	//                    // Group was activated and has active tags - start monitoring
	//                    notifyMonitoringService(serverId, groupId, true, "START");
	//                } else if (active) {
	//                    // Group remains active but configuration changed - update monitoring
	//                    notifyMonitoringService(serverId, groupId, true, "UPDATE");
	//                }
	//            }
	//            
	//            return true;
	//            
	//        } catch (Exception e) {
	//            System.err.println("Error setting group active status: " + e.getMessage());
	//            return false;
	//        }
	//    }
	public boolean setGroupActive(String serverId, String groupId, boolean active, boolean updateTags) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			boolean wasActive = config.isActive();

			// If nothing changes, return success
			if (wasActive == active) {
				return true;
			}

			// If activating, check if monitoring can actually start
			if (active && !wasActive) {
				// Check prerequisites BEFORE setting active
				if (config.getActiveTags().isEmpty()) {
					System.err.println("Warning: Activating group with no active tags: " + groupId);
					// Still allow activation, but monitoring won't start
				}
			}

			// Update the state
			config.setActive(active);

			if (updateTags) {
				config.updateAllTagsActiveStatus(active);
			}

			// Save to database
			saveGroupToDatabase(serverId, config);

			System.out.println("Set group " + groupId + " on server " + serverId + " to " + 
					(active ? "active" : "inactive"));

			// Sync with monitoring service
			if (monitoringService != null) {
				if (wasActive && !active) {
					// Group was deactivated - stop monitoring SYNC
					try {
						boolean stopped = monitoringService.stopMonitoringGroupSync(serverId, groupId);
						if (!stopped) {
							System.err.println("Warning: Failed to stop monitoring for group: " + groupId);
							// Continue anyway - group is marked inactive
						}
					} catch (Exception e) {
						System.err.println("Error stopping monitoring: " + e.getMessage());
					}
				} else if (!wasActive && active) {
					// Group was activated - start monitoring SYNC if there are active tags
					if (!config.getActiveTags().isEmpty()) {
						try {
							boolean started = monitoringService.startMonitoringGroupSync(serverId, groupId);
							if (!started) {
								System.err.println("Failed to start monitoring for group: " + groupId);
								// You can choose to revert active status here if you want
								// config.setActive(false);
								// saveGroupToDatabase(serverId, config);
								// return false;
							}
						} catch (Exception e) {
							System.err.println("Error starting monitoring: " + e.getMessage());
							// Group remains marked active, but monitoring might not be running
						}
					} else {
						System.out.println("Group activated but has no active tags. Monitoring will start when tags are added.");
					}
				} else if (active) {
					// Group remains active but configuration changed - update monitoring
					// Use async for updates (less critical)
					notifyMonitoringService(serverId, groupId, true, "UPDATE");
				}
			}

			return true;

		} catch (Exception e) {
			System.err.println("Error setting group active status: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Activate tag
	 */
	public boolean activateTag(String serverId, String groupId, String tagId) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			boolean activated = config.activateTag(tagId);
			if (activated) {
				// Save to database
				saveGroupToDatabase(serverId, config);

				System.out.println("Activated tag " + tagId + " in group " + groupId + " on server " + serverId);

				// If group is active, update monitoring
				if (config.isActive()) {
					notifyMonitoringService(serverId, groupId, true, "UPDATE");
				}
			} else {
				System.err.println("Tag not found for activation: " + tagId + " in group " + groupId);
			}

			return activated;

		} catch (Exception e) {
			System.err.println("Error activating tag: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Deactivate tag
	 */
	public boolean deactivateTag(String serverId, String groupId, String tagId) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				System.err.println("Group not found: " + groupId + " on server " + serverId);
				return false;
			}

			boolean deactivated = config.deactivateTag(tagId);
			if (deactivated) {
				// Save to database
				saveGroupToDatabase(serverId, config);

				System.out.println("Deactivated tag " + tagId + " in group " + groupId + " on server " + serverId);

				// If group is active, update monitoring
				if (config.isActive()) {
					notifyMonitoringService(serverId, groupId, true, "UPDATE");
				}
			} else {
				System.err.println("Tag not found for deactivation: " + tagId + " in group " + groupId);
			}

			return deactivated;

		} catch (Exception e) {
			System.err.println("Error deactivating tag: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Get all groups for a specific server
	 */
	public Map<String, GroupConfiguration> getGroupsForServer(String serverId) {
		try {
			return new HashMap<>(getServerGroups(serverId));
		} catch (Exception e) {
			System.err.println("Error getting groups for server: " + e.getMessage());
			return new HashMap<>();
		}
	}

	// Add this method to your SubscriptionGroupManager class (around line 500-520):

	/**
	 * NEW: Get all active groups for a specific server
	 */
	public Map<String, GroupConfiguration> getActiveGroupsForServer(String serverId) {
		try {
			Map<String, GroupConfiguration> serverGroups = getServerGroups(serverId);
			if (serverGroups == null) {
				return new HashMap<>();
			}

			Map<String, GroupConfiguration> activeGroups = new HashMap<>();
			for (Map.Entry<String, GroupConfiguration> entry : serverGroups.entrySet()) {
				if (entry.getValue().isActive()) {
					activeGroups.put(entry.getKey(), entry.getValue());
				}
			}

			return activeGroups;

		} catch (Exception e) {
			System.err.println("Error getting active groups for server " + serverId + ": " + e.getMessage());
			return new HashMap<>();
		}
	}

	/**
	 * Get all groups (across all servers)
	 */
	public Map<String, GroupConfiguration> getActiveGroups() {
		try {
			Map<String, GroupConfiguration> allActiveGroups = new HashMap<>();
			for (Map<String, GroupConfiguration> serverMap : serverGroups.values()) {
				for (GroupConfiguration config : serverMap.values()) {
					if (config.isActive()) {
						allActiveGroups.put(config.getGroupId(), config);
					}
				}
			}
			return allActiveGroups;
		} catch (Exception e) {
			System.err.println("Error getting active groups: " + e.getMessage());
			return new HashMap<>();
		}
	}

	/**
	 * Get all tags in a group
	 */
	public List<TagConfiguration> getGroupTags(String serverId, String groupId) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				return new ArrayList<>();
			}
			return new ArrayList<>(config.getTags().values());
		} catch (Exception e) {
			System.err.println("Error getting group tags: " + e.getMessage());
			return new ArrayList<>();
		}
	}

	/**
	 * Get active tags in a group
	 */
	public List<TagConfiguration> getActiveTags(String serverId, String groupId) {
		try {
			GroupConfiguration config = getGroupConfiguration(serverId, groupId);
			if (config == null) {
				return new ArrayList<>();
			}
			return config.getActiveTags();
		} catch (Exception e) {
			System.err.println("Error getting active tags: " + e.getMessage());
			return new ArrayList<>();
		}
	}

	/**
	 * Check if group exists
	 */
	public boolean groupExists(String serverId, String groupId) {
		try {
			Map<String, GroupConfiguration> groups = getServerGroups(serverId);
			return groups.containsKey(groupId);
		} catch (Exception e) {
			System.err.println("Error checking if group exists: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Get all servers that have groups
	 */
	public List<String> getServersWithGroups() {
		try {
			return new ArrayList<>(serverGroups.keySet());
		} catch (Exception e) {
			System.err.println("Error getting servers with groups: " + e.getMessage());
			return new ArrayList<>();
		}
	}

	/**
	 * Get all groups across all servers (new method for backward compatibility)
	 */
	public Map<String, GroupConfiguration> getAllGroups() {
		try {
			Map<String, GroupConfiguration> allGroups = new HashMap<>();
			for (Map<String, GroupConfiguration> serverMap : serverGroups.values()) {
				allGroups.putAll(serverMap);
			}
			return allGroups;
		} catch (Exception e) {
			System.err.println("Error getting all groups: " + e.getMessage());
			return new HashMap<>();
		}
	}

	/**
	 * Health check method
	 */
	public Map<String, Object> healthCheck() {
		Map<String, Object> health = new HashMap<>();
		try {
			health.put("status", "HEALTHY");
			health.put("totalServers", serverGroups.size());
			health.put("totalGroups", serverGroups.values().stream()
					.mapToInt(Map::size)
					.sum());
			health.put("databaseConnected", mongoDatabase != null);
			health.put("monitoringServiceConnected", monitoringService != null);
			health.put("timestamp", Instant.now().toString());
		} catch (Exception e) {
			health.put("status", "ERROR");
			health.put("error", e.getMessage());
			health.put("timestamp", Instant.now().toString());
		}
		return health;
	}

	private void publishGroupDbDocBeforeCrud(String serverId,
			String wsStatus,
			String wsMessage,
			boolean success,
			String event,
			Document dbDoc) {
		try {
			if (statusNotifier == null) return;

			Map<String, Object> data = new HashMap<>();
			data.put("event", event);
			data.put("timestamp", System.currentTimeMillis());

			//exact same DB object (your subscription_groups document)
			data.put("dbObject", dbDoc);

			statusNotifier.notifyStatus(serverId, wsStatus, wsMessage, success, data);
		} catch (Exception e) {
			System.err.println("Failed to publish group db doc: " + e.getMessage());
		}
	}

}