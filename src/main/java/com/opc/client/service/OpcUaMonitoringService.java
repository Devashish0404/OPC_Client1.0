////////package com.opc.client.service;
////////
////////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
////////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
////////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
////////import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
////////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
////////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
////////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
////////import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
////////import org.springframework.beans.factory.annotation.Autowired;
////////import org.springframework.stereotype.Service;
////////
////////import java.util.*;
////////import java.util.concurrent.CompletableFuture;
////////import java.util.concurrent.ConcurrentHashMap;
////////import java.util.concurrent.Executors;
////////import java.util.concurrent.ScheduledExecutorService;
////////import java.util.concurrent.TimeUnit;
////////import java.util.function.BiConsumer;
////////import java.util.stream.Collectors;
////////
////////@Service
////////public class OpcUaMonitoringService {
////////
////////    private final OpcUaClient opcUaClient;
////////    private final SubscriptionGroupManager groupManager;
////////    
////////    // In-memory storage for active monitoring
////////    private final Map<String, UaSubscription> activeSubscriptions = new ConcurrentHashMap<>();
////////    private final Map<String, Map<String, UaMonitoredItem>> groupMonitoredItems = new ConcurrentHashMap<>();
////////    private final Map<String, Map<String, DataValue>> currentValues = new ConcurrentHashMap<>();
////////    
////////    // Callbacks for real-time data updates
////////    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
////////    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
////////    
////////    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
////////    
////////    @Autowired
////////    public OpcUaMonitoringService(OpcUaClient opcUaClient, SubscriptionGroupManager groupManager) {
////////        this.opcUaClient = opcUaClient;
////////        this.groupManager = groupManager;
////////        initializeMonitoring();
////////    }
////////    
////////    /**
////////     * Initialize monitoring for all active groups on startup
////////     */
////////    private void initializeMonitoring() {
////////        scheduler.schedule(() -> {
////////            try {
////////                Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = 
////////                    groupManager.getActiveGroups();
////////                
////////                for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
////////                    SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
////////                    if (group.isActive()) {
////////                        startMonitoringGroup(group.getGroupId());
////////                    }
////////                }
////////                System.out.println("Initialized monitoring for " + activeGroups.size() + " active groups");
////////            } catch (Exception e) {
////////                System.err.println("Error initializing monitoring: " + e.getMessage());
////////            }
////////        }, 5, TimeUnit.SECONDS); // Delay to ensure client is connected
////////    }
////////    
////////    /**
////////     * Start monitoring a group
////////     */
////////    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                    groupManager.getGroupConfiguration(groupId);
////////                
////////                if (groupConfig == null || !groupConfig.isActive()) {
////////                    System.out.println("Group not found or inactive: " + groupId);
////////                    return false;
////////                }
////////                
////////                // Get active tags only
////////                List<SubscriptionGroupManager.TagConfiguration> activeTags = 
////////                    groupConfig.getActiveTags();
////////                
////////                if (activeTags.isEmpty()) {
////////                    System.out.println("No active tags in group: " + groupId);
////////                    return false;
////////                }
////////                
////////                System.out.println("Starting monitoring for group: " + groupId + 
////////                                 " with " + activeTags.size() + " active tags");
////////                
////////                // Create subscription for this group
////////                UaSubscription subscription = opcUaClient.getSubscriptionManager()
////////                    .createSubscription(1000.0) // Use group's scan rate
////////                    .get();
////////                
////////                activeSubscriptions.put(groupId, subscription);
////////                currentValues.put(groupId, new ConcurrentHashMap<>());
////////                groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
////////                
////////                // Create monitored items for each active tag
////////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////////                Map<String, SubscriptionGroupManager.TagConfiguration> tagMap = new HashMap<>();
////////                
////////                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////////                    try {
////////                        NodeId nodeId = NodeId.parse(tag.getNodeId());
////////                        ReadValueId readValueId = new ReadValueId(
////////                            nodeId,
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(13), // AttributeId.Value
////////                            null,
////////                            null
////////                        );
////////                        
////////                        MonitoringParameters parameters = new MonitoringParameters(
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(1),
////////                            groupConfig.getScanRate(), // sampling interval
////////                            null, // filter
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(10), // queue size
////////                            true // discard oldest
////////                        );
////////                        
////////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////////                            readValueId,
////////                            MonitoringMode.Reporting,
////////                            parameters
////////                        );
////////                        
////////                        createRequests.add(request);
////////                        tagMap.put(tag.getTagId(), tag);
////////                        
////////                    } catch (Exception e) {
////////                        System.err.println("Error creating monitored item for tag: " + tag.getTagName() + 
////////                                         ", nodeId: " + tag.getNodeId() + ", error: " + e.getMessage());
////////                    }
////////                }
////////                
////////                // Create all monitored items
////////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
////////                    TimestampsToReturn.Both,
////////                    createRequests,
////////                    (item, idx) -> {
////////                        // Set value change listener
////////                        item.setValueConsumer(this::onDataValueChange);
////////                    }
////////                ).get();
////////                
////////                // Map monitored items to their tags
////////                int index = 0;
////////                for (UaMonitoredItem item : items) {
////////                    if (index < createRequests.size()) {
////////                        String tagId = new ArrayList<>(tagMap.keySet()).get(index);
////////                        groupMonitoredItems.get(groupId).put(tagId, item);
////////                        index++;
////////                    }
////////                }
////////                
////////                System.out.println("Successfully started monitoring group: " + groupId + 
////////                                 " with " + items.size() + " monitored items");
////////                return true;
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error starting monitoring for group " + groupId + ": " + e.getMessage());
////////                stopMonitoringGroup(groupId); // Clean up on error
////////                return false;
////////            }
////////        });
////////    }
////////    
//////// // Add this method to your OpcUaMonitoringService class
////////
////////    /**
////////     * Update monitoring when group configuration changes (tags added/removed/activated/deactivated)
////////     */
////////    public CompletableFuture<Boolean> updateGroupMonitoring(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////                
////////                // If group doesn't exist or is inactive, stop monitoring
////////                if (config == null || !config.isActive()) {
////////                    return stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
////////                }
////////                
////////                // If group is active but not monitored, start monitoring
////////                if (!isGroupMonitored(groupId)) {
////////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
////////                }
////////                
////////                // Group is active and monitored - check if we need to update monitored items
////////                List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
////////                Set<String> currentActiveTagIds = activeTags.stream()
////////                    .map(SubscriptionGroupManager.TagConfiguration::getTagId)
////////                    .collect(Collectors.toSet());
////////                
////////                // Get currently monitored tag IDs
////////                Set<String> monitoredTagIds = groupMonitoredItems.containsKey(groupId) ?
////////                    new HashSet<>(groupMonitoredItems.get(groupId).keySet()) : new HashSet<>();
////////                
////////                // If no changes needed, return success
////////                if (currentActiveTagIds.equals(monitoredTagIds)) {
////////                    return true;
////////                }
////////                
////////                // Tags have changed - restart monitoring with updated tag list
////////                System.out.println("Group " + groupId + " tag configuration changed. Restarting monitoring...");
////////                boolean stopped = stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
////////                if (stopped && !activeTags.isEmpty()) {
////////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
////////                }
////////                return stopped;
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error updating group monitoring for " + groupId + ": " + e.getMessage());
////////                return false;
////////            }
////////        });
////////    }
////////    
////////    /**
////////     * Stop monitoring a group
////////     */
////////    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                UaSubscription subscription = activeSubscriptions.remove(groupId);
////////                if (subscription != null) {
//////////                    subscription.delete();
////////                    System.out.println("Stopped monitoring group: " + groupId);
////////                }
////////                
////////                groupMonitoredItems.remove(groupId);
////////                currentValues.remove(groupId);
////////                return true;
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error stopping monitoring for group " + groupId + ": " + e.getMessage());
////////                return false;
////////            }
////////        });
////////    }
////////    
////////    /**
////////     * Handle data value changes from monitored items
////////     */
////////    private void onDataValueChange(UaMonitoredItem item, DataValue value) {
////////        // Find which group and tag this item belongs to
////////        for (Map.Entry<String, Map<String, UaMonitoredItem>> groupEntry : groupMonitoredItems.entrySet()) {
////////            String groupId = groupEntry.getKey();
////////            Map<String, UaMonitoredItem> tagItems = groupEntry.getValue();
////////            
////////            for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
////////                if (tagEntry.getValue() == item) {
////////                    String tagId = tagEntry.getKey();
////////                    
////////                    // Store current value
////////                    currentValues.get(groupId).put(tagId, value);
////////                    
////////                    // Notify callbacks
////////                    Map<String, DataValue> groupUpdate = new HashMap<>();
////////                    groupUpdate.put(tagId, value);
////////                    notifyDataCallbacks(groupId, groupUpdate);
////////                    
////////                    // Log the update (optional)
////////                    if (value.getStatusCode().isGood()) {
////////                        System.out.println("Group: " + groupId + ", Tag: " + tagId + 
////////                                         ", Value: " + value.getValue().getValue() +
////////                                         ", Quality: " + value.getStatusCode());
////////                    } else {
////////                        System.out.println("Group: " + groupId + ", Tag: " + tagId + 
////////                                         ", ERROR: " + value.getStatusCode());
////////                        notifyErrorCallbacks(groupId, Map.of(tagId, value.getStatusCode()));
////////                    }
////////                    break;
////////                }
////////            }
////////        }
////////    }
////////    
////////    /**
////////     * Get current values for a group
////////     */
////////    public Map<String, DataValue> getCurrentValues(String groupId) {
////////        Map<String, DataValue> values = currentValues.get(groupId);
////////        return values != null ? new HashMap<>(values) : new HashMap<>();
////////    }
////////    
////////    /**
////////     * Get current value for a specific tag
////////     */
////////    public Optional<DataValue> getCurrentValue(String groupId, String tagId) {
////////        Map<String, DataValue> groupValues = currentValues.get(groupId);
////////        return groupValues != null ? Optional.ofNullable(groupValues.get(tagId)) : Optional.empty();
////////    }
////////    
////////    /**
////////     * Check if a group is being monitored
////////     */
////////    public boolean isGroupMonitored(String groupId) {
////////        return activeSubscriptions.containsKey(groupId);
////////    }
////////    
////////    /**
////////     * Get all monitored groups
////////     */
////////    public Set<String> getMonitoredGroups() {
////////        return new HashSet<>(activeSubscriptions.keySet());
////////    }
////////    
////////    /**
////////     * Add callback for data updates
////////     */
////////    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
////////        dataCallbacks.add(callback);
////////    }
////////    
////////    /**
////////     * Add callback for error updates
////////     */
////////    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
////////        errorCallbacks.add(callback);
////////    }
////////    
////////    private void notifyDataCallbacks(String groupId, Map<String, DataValue> updates) {
////////        for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
////////            try {
////////                callback.accept(groupId, updates);
////////            } catch (Exception e) {
////////                System.err.println("Error in data callback: " + e.getMessage());
////////            }
////////        }
////////    }
////////    
////////    private void notifyErrorCallbacks(String groupId, Map<String, StatusCode> errors) {
////////        for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
////////            try {
////////                callback.accept(groupId, errors);
////////            } catch (Exception e) {
////////                System.err.println("Error in error callback: " + e.getMessage());
////////            }
////////        }
////////    }
////////    
////////    /**
////////     * Cleanup on shutdown
////////     */
////////    public void shutdown() {
////////        try {
////////            // Stop all monitoring
////////            for (String groupId : new ArrayList<>(activeSubscriptions.keySet())) {
////////                stopMonitoringGroup(groupId);
////////            }
////////            
////////            scheduler.shutdown();
////////            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
////////                scheduler.shutdownNow();
////////            }
////////        } catch (Exception e) {
////////            System.err.println("Error during monitoring service shutdown: " + e.getMessage());
////////        }
////////    }
////////}
////////package com.opc.client.service;
////////
////////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
////////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
////////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
////////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
////////import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
////////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
////////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
////////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
////////import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
////////import org.springframework.beans.factory.annotation.Autowired;
////////import org.springframework.stereotype.Service;
////////
////////import java.util.*;
////////import java.util.concurrent.CompletableFuture;
////////import java.util.concurrent.ConcurrentHashMap;
////////import java.util.concurrent.Executors;
////////import java.util.concurrent.ScheduledExecutorService;
////////import java.util.concurrent.TimeUnit;
////////import java.util.function.BiConsumer;
////////import java.util.stream.Collectors;
////////
////////@Service
////////public class OpcUaMonitoringService {
////////
////////    private final OpcUaClient opcUaClient;
////////    private final SubscriptionGroupManager groupManager;
////////    
////////    // In-memory storage for active monitoring
////////    private final Map<String, UaSubscription> activeSubscriptions = new ConcurrentHashMap<>();
////////    private final Map<String, Map<String, UaMonitoredItem>> groupMonitoredItems = new ConcurrentHashMap<>();
////////    private final Map<String, Map<String, DataValue>> currentValues = new ConcurrentHashMap<>();
////////    
////////    // Callbacks for real-time data updates
////////    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
////////    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
////////    
////////    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
////////    
////////    @Autowired
////////    public OpcUaMonitoringService(OpcUaClient opcUaClient, SubscriptionGroupManager groupManager) {
////////        this.opcUaClient = opcUaClient;
////////        this.groupManager = groupManager;
////////        initializeMonitoring();
////////    }
////////    
////////    /**
////////     * Initialize monitoring for all active groups on startup
////////     */
////////    private void initializeMonitoring() {
////////        scheduler.schedule(() -> {
////////            try {
////////                Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = 
////////                    groupManager.getActiveGroups();
////////                
////////                for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
////////                    SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
////////                    if (group.isActive()) {
////////                        startMonitoringGroup(group.getGroupId());
////////                    }
////////                }
////////                System.out.println("Initialized monitoring for " + activeGroups.size() + " active groups");
////////            } catch (Exception e) {
////////                System.err.println("Error initializing monitoring: " + e.getMessage());
////////            }
////////        }, 5, TimeUnit.SECONDS);
////////    }
////////    
////////    /**
////////     * Start monitoring a group
////////     */
////////    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                    groupManager.getGroupConfiguration(groupId);
////////                
////////                if (groupConfig == null || !groupConfig.isActive()) {
////////                    System.out.println("Group not found or inactive: " + groupId);
////////                    return false;
////////                }
////////                
////////                // Get active tags only
////////                List<SubscriptionGroupManager.TagConfiguration> activeTags = 
////////                    groupConfig.getActiveTags();
////////                
////////                if (activeTags.isEmpty()) {
////////                    System.out.println("No active tags in group: " + groupId);
////////                    return false;
////////                }
////////                
////////                System.out.println("Starting monitoring for group: " + groupId + 
////////                                 " with " + activeTags.size() + " active tags");
////////                
////////                // Create subscription for this group
////////                UaSubscription subscription = opcUaClient.getSubscriptionManager()
////////                    .createSubscription(groupConfig.getScanRate())
////////                    .get();
////////                
////////                activeSubscriptions.put(groupId, subscription);
////////                currentValues.put(groupId, new ConcurrentHashMap<>());
////////                groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
////////                
////////                // Create monitored items for each active tag
////////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////////                Map<String, SubscriptionGroupManager.TagConfiguration> tagMap = new HashMap<>();
////////                
////////                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////////                    try {
////////                        NodeId nodeId = NodeId.parse(tag.getNodeId());
////////                        ReadValueId readValueId = new ReadValueId(
////////                            nodeId,
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(13),
////////                            null,
////////                            null
////////                        );
////////                        
////////                        MonitoringParameters parameters = new MonitoringParameters(
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(1),
////////                            groupConfig.getScanRate(),
////////                            null,
////////                            org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(10),
////////                            true
////////                        );
////////                        
////////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////////                            readValueId,
////////                            MonitoringMode.Reporting,
////////                            parameters
////////                        );
////////                        
////////                        createRequests.add(request);
////////                        tagMap.put(tag.getTagId(), tag);
////////                        
////////                    } catch (Exception e) {
////////                        System.err.println("Error creating monitored item for tag: " + tag.getTagName() + 
////////                                         ", nodeId: " + tag.getNodeId() + ", error: " + e.getMessage());
////////                    }
////////                }
////////                
////////                // Create all monitored items
////////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
////////                    TimestampsToReturn.Both,
////////                    createRequests,
////////                    (item, idx) -> {
////////                        item.setValueConsumer(this::onDataValueChange);
////////                    }
////////                ).get();
////////                
////////                // Map monitored items to their tags
////////                int index = 0;
////////                for (UaMonitoredItem item : items) {
////////                    if (index < createRequests.size()) {
////////                        String tagId = new ArrayList<>(tagMap.keySet()).get(index);
////////                        groupMonitoredItems.get(groupId).put(tagId, item);
////////                        currentValues.get(groupId).put(tagId, new DataValue(StatusCode.BAD));
////////                        index++;
////////                    }
////////                }
////////                
////////                System.out.println("Successfully started monitoring group: " + groupId + 
////////                                 " with " + items.size() + " monitored items");
////////                return true;
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error starting monitoring for group " + groupId + ": " + e.getMessage());
////////                stopMonitoringGroup(groupId);
////////                return false;
////////            }
////////        });
////////    }
////////    
////////    /**
////////     * Stop monitoring a group - CORRECTED VERSION
////////     */
////////    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                UaSubscription subscription = activeSubscriptions.get(groupId);
////////                if (subscription != null) {
////////                    // Delete monitored items first
////////                    Map<String, UaMonitoredItem> items = groupMonitoredItems.get(groupId);
////////                    if (items != null && !items.isEmpty()) {
////////                        List<UaMonitoredItem> itemList = new ArrayList<>(items.values());
////////                        subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
////////                    }
////////                    
////////                    // Delete subscription using subscription ID
////////                    opcUaClient.getSubscriptionManager()
////////                        .deleteSubscription(subscription.getSubscriptionId())
////////                        .get(10, TimeUnit.SECONDS);
////////                    
////////                    activeSubscriptions.remove(groupId);
////////                    groupMonitoredItems.remove(groupId);
////////                    currentValues.remove(groupId);
////////                    
////////                    System.out.println("Stopped monitoring group: " + groupId);
////////                    return true;
////////                }
////////                return true; // Already not monitoring
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error stopping monitoring for group " + groupId + ": " + e.getMessage());
////////                // Force cleanup
////////                activeSubscriptions.remove(groupId);
////////                groupMonitoredItems.remove(groupId);
////////                currentValues.remove(groupId);
////////                return false;
////////            }
////////        });
////////    }
////////    
////////    /**
////////     * Update monitoring when group configuration changes
////////     */
////////    public CompletableFuture<Boolean> updateGroupMonitoring(String groupId) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////                
////////                if (config == null || !config.isActive()) {
////////                    return stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
////////                }
////////                
////////                if (!isGroupMonitored(groupId)) {
////////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
////////                }
////////                
////////                List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
////////                Set<String> currentActiveTagIds = activeTags.stream()
////////                    .map(SubscriptionGroupManager.TagConfiguration::getTagId)
////////                    .collect(Collectors.toSet());
////////                
////////                Set<String> monitoredTagIds = groupMonitoredItems.containsKey(groupId) ?
////////                    new HashSet<>(groupMonitoredItems.get(groupId).keySet()) : new HashSet<>();
////////                
////////                if (currentActiveTagIds.equals(monitoredTagIds)) {
////////                    return true;
////////                }
////////                
////////                System.out.println("Group " + groupId + " tag configuration changed. Restarting monitoring...");
////////                boolean stopped = stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
////////                if (stopped && !activeTags.isEmpty()) {
////////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
////////                }
////////                return stopped;
////////                
////////            } catch (Exception e) {
////////                System.err.println("Error updating group monitoring for " + groupId + ": " + e.getMessage());
////////                return false;
////////            }
////////        });
////////    }
////////    
////////    /**
////////     * Handle data value changes from monitored items
////////     */
////////    private void onDataValueChange(UaMonitoredItem item, DataValue value) {
////////        for (Map.Entry<String, Map<String, UaMonitoredItem>> groupEntry : groupMonitoredItems.entrySet()) {
////////            String groupId = groupEntry.getKey();
////////            Map<String, UaMonitoredItem> tagItems = groupEntry.getValue();
////////            
////////            for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
////////                if (tagEntry.getValue() == item) {
////////                    String tagId = tagEntry.getKey();
////////                    
////////                    currentValues.get(groupId).put(tagId, value);
////////                    
////////                    Map<String, DataValue> groupUpdate = new HashMap<>();
////////                    groupUpdate.put(tagId, value);
////////                    notifyDataCallbacks(groupId, groupUpdate);
////////                    
////////                    if (value.getStatusCode().isGood()) {
////////                        System.out.println("Group: " + groupId + ", Tag: " + tagId + 
////////                                         ", Value: " + value.getValue().getValue());
////////                    } else {
////////                        System.out.println("Group: " + groupId + ", Tag: " + tagId + 
////////                                         ", ERROR: " + value.getStatusCode());
////////                        notifyErrorCallbacks(groupId, Map.of(tagId, value.getStatusCode()));
////////                    }
////////                    break;
////////                }
////////            }
////////        }
////////    }
////////    
////////    public Map<String, DataValue> getCurrentValues(String groupId) {
////////        Map<String, DataValue> values = currentValues.get(groupId);
////////        return values != null ? new HashMap<>(values) : new HashMap<>();
////////    }
////////    
////////    public Optional<DataValue> getCurrentValue(String groupId, String tagId) {
////////        Map<String, DataValue> groupValues = currentValues.get(groupId);
////////        return groupValues != null ? Optional.ofNullable(groupValues.get(tagId)) : Optional.empty();
////////    }
////////    
////////    public boolean isGroupMonitored(String groupId) {
////////        return activeSubscriptions.containsKey(groupId);
////////    }
////////    
////////    public Set<String> getMonitoredGroups() {
////////        return new HashSet<>(activeSubscriptions.keySet());
////////    }
////////    
////////    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
////////        dataCallbacks.add(callback);
////////    }
////////    
////////    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
////////        errorCallbacks.add(callback);
////////    }
////////    
////////    private void notifyDataCallbacks(String groupId, Map<String, DataValue> updates) {
////////        for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
////////            try {
////////                callback.accept(groupId, updates);
////////            } catch (Exception e) {
////////                System.err.println("Error in data callback: " + e.getMessage());
////////            }
////////        }
////////    }
////////    
////////    private void notifyErrorCallbacks(String groupId, Map<String, StatusCode> errors) {
////////        for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
////////            try {
////////                callback.accept(groupId, errors);
////////            } catch (Exception e) {
////////                System.err.println("Error in error callback: " + e.getMessage());
////////            }
////////        }
////////    }
////////    
////////    public void shutdown() {
////////        try {
////////            System.out.println("Shutting down monitoring service...");
////////            List<CompletableFuture<Boolean>> shutdownFutures = new ArrayList<>();
////////            for (String groupId : new ArrayList<>(activeSubscriptions.keySet())) {
////////                shutdownFutures.add(stopMonitoringGroup(groupId));
////////            }
////////            
////////            CompletableFuture.allOf(shutdownFutures.toArray(new CompletableFuture[0]))
////////                .get(10, TimeUnit.SECONDS);
////////            
////////            scheduler.shutdown();
////////            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
////////                scheduler.shutdownNow();
////////            }
////////            System.out.println("Monitoring service shutdown completed");
////////        } catch (Exception e) {
////////            System.err.println("Error during monitoring service shutdown: " + e.getMessage());
////////            scheduler.shutdownNow();
////////        }
////////    }
////////}
//////package com.opc.client.service;
//////
//////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
//////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
//////import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
//////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
//////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
//////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
//////import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
//////import org.slf4j.Logger;
//////import org.slf4j.LoggerFactory;
//////import org.springframework.beans.factory.annotation.Autowired;
//////import org.springframework.stereotype.Service;
//////
//////import com.opc.client.config.ErrorHandlerConfiguration;
//////
////////import java.math.BigDecimal;
//////import java.math.BigInteger;
//////import java.nio.charset.StandardCharsets;
//////import java.time.Instant;
//////import java.util.*;
//////import java.util.concurrent.CompletableFuture;
//////import java.util.concurrent.ConcurrentHashMap;
//////import java.util.concurrent.Executors;
//////import java.util.concurrent.ScheduledExecutorService;
//////import java.util.concurrent.TimeUnit;
//////import java.util.concurrent.atomic.AtomicInteger;
//////import java.util.function.BiConsumer;
//////import java.util.stream.Collectors;
//////
//////import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.ExtensionObject;
//////import org.eclipse.milo.opcua.stack.core.util.TypeUtil;
//////import org.eclipse.milo.opcua.stack.core.BuiltinDataType;
//////
//////@Service
//////public class OpcUaMonitoringService {
//////
//////    private static final Logger logger = LoggerFactory.getLogger(OpcUaMonitoringService.class);
//////
//////    private final ErrorHandlerConfiguration.ErrorReportService errorReportService;
//////    private final OpcUaClient opcUaClient;
//////    private final SubscriptionGroupManager groupManager;
//////    private final AtomicInteger clientHandleCounter = new AtomicInteger(1);
//////    
//////    // In-memory storage for active monitoring
//////    private final Map<String, UaSubscription> activeSubscriptions = new ConcurrentHashMap<>();
//////    private final Map<String, Map<String, UaMonitoredItem>> groupMonitoredItems = new ConcurrentHashMap<>();
//////    private final Map<String, Map<String, DataValue>> currentValues = new ConcurrentHashMap<>();
//////    
//////    // Callbacks for real-time data updates
//////    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
//////    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
//////    
//////    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
//////    
//////    @Autowired
//////    public OpcUaMonitoringService(OpcUaClient opcUaClient, SubscriptionGroupManager groupManager, ErrorHandlerConfiguration.ErrorReportService errorReportService) {
//////        this.opcUaClient = opcUaClient;
//////        this.groupManager = groupManager;
//////        this.errorReportService = errorReportService;
//////        
//////        // Initialize monitoring after a delay to ensure client is connected
//////        scheduler.schedule(this::initializeMonitoring, 10, TimeUnit.SECONDS);
//////    }
//////    
//////    /**
//////     * Initialize monitoring for all active groups on startup
//////     */
//////    private void initializeMonitoring() {
//////        try {
//////            // Check if client is connected
//////            if (opcUaClient == null) {
//////                logger.warn("OPC UA Client is not connected yet, retrying in 5 seconds...");
//////                scheduler.schedule(this::initializeMonitoring, 5, TimeUnit.SECONDS);
//////                return;
//////            }
//////            
//////            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = 
//////                groupManager.getActiveGroups();
//////            
//////            int monitoringCount = 0;
//////            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
//////                SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
//////                if (group.isActive() && !group.getActiveTags().isEmpty()) {
//////                    startMonitoringGroup(group.getGroupId()).exceptionally(e -> {
//////                        logger.error("Failed to initialize monitoring for group {}: {}", 
//////                                   group.getGroupId(), e.getMessage());
//////                        return false;
//////                    });
//////                    monitoringCount++;
//////                }
//////            }
//////            logger.info("Initialized monitoring for {} active groups", monitoringCount);
//////        } catch (Exception e) {
//////            logger.error("Error initializing monitoring: {}", e.getMessage());
//////        }
//////    }
//////    
//////    /**
//////     * Start monitoring a group
//////     */
//////    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////            	
//////            	if (opcUaClient == null) {
//////                    logger.error("OPC UA Client is not available");
//////                    return false;
//////                }
//////                SubscriptionGroupManager.GroupConfiguration groupConfig =
//////                    groupManager.getGroupConfiguration(groupId);
//////
//////                if (groupConfig == null || !groupConfig.isActive()) {
//////                    System.out.println("Group not found or inactive: " + groupId);
//////                    return false;
//////                }
//////
//////                List<SubscriptionGroupManager.TagConfiguration> activeTags =
//////                    groupConfig.getActiveTags();
//////
//////                if (activeTags.isEmpty()) {
//////                    System.out.println("No active tags in group: " + groupId);
//////                    return false;
//////                }
//////
//////                System.out.println("Starting monitoring for group: " + groupId +
//////                    " with " + activeTags.size() + " active tags");
//////
//////                UaSubscription subscription = opcUaClient.getSubscriptionManager()
//////                    .createSubscription(groupConfig.getScanRate())
//////                    .get();
//////
//////                activeSubscriptions.put(groupId, subscription);
//////                currentValues.put(groupId, new ConcurrentHashMap<>());
//////                groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
//////
//////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
//////                // Map clientHandle -> tagId so we can resolve returned items reliably
//////                Map<Integer, String> clientHandleToTagId = new HashMap<>();
//////                // Also map nodeId string -> tagId as a fallback
//////                Map<String, String> nodeIdToTagId = new HashMap<>();
//////
//////                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
//////                    try {
//////                        NodeId nodeId = NodeId.parse(tag.getNodeId());
//////
//////                        // ReadValueId - attributeId 13 is Value
//////                        ReadValueId readValueId = new ReadValueId(
//////                            nodeId,
//////                            uint(13),
//////                            null,
//////                            null
//////                        );
//////
//////                        // Give each monitored item a unique client handle
//////                        int clientHandle = clientHandleCounter.getAndIncrement();
//////
//////                        MonitoringParameters parameters = new MonitoringParameters(
//////                            uint(clientHandle),             // unique client handle
//////                            groupConfig.getScanRate(),      // sampling interval
//////                            null,                           // filter, null = default
//////                            uint(10),                       // queue size
//////                            true                            // discard oldest
//////                        );
//////
//////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
//////                            readValueId,
//////                            MonitoringMode.Reporting,
//////                            parameters
//////                        );
//////
//////                        createRequests.add(request);
//////                        clientHandleToTagId.put(clientHandle, tag.getTagId());
//////                        nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());
//////
//////                    } catch (Exception e) {
//////                        System.err.println("Error creating monitored item for tag: " + tag.getTagName() +
//////                            ", nodeId: " + tag.getNodeId() + ", error: " + e.getMessage());
//////                    }
//////                }
//////
//////                // Create monitored items. The callback receives each created item; we will
//////                // use the client handle from the item to map it back to tagId reliably.
//////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
//////                    TimestampsToReturn.Both,
//////                    createRequests,
//////                    (item, idx) -> {
//////                        // get client handle (set above in MonitoringParameters)
//////                        UInteger ch = item.getClientHandle();
//////                        if (ch != null) {
//////                            int handle = ch.intValue();
//////                            String tagId = clientHandleToTagId.get(handle);
//////                            if (tagId != null) {
//////                                // register item in our maps
//////                                groupMonitoredItems.get(groupId).put(tagId, item);
//////                                currentValues.get(groupId).put(tagId, new DataValue(StatusCode.BAD));
//////                            } else {
//////                                // fallback: try mapping by nodeId
//////                                try {
//////                                    ReadValueId r = item.getReadValueId();
//////                                    if (r != null && r.getNodeId() != null) {
//////                                        String nid = r.getNodeId().toParseableString();
//////                                        String fallbackTag = nodeIdToTagId.get(nid);
//////                                        if (fallbackTag != null) {
//////                                            groupMonitoredItems.get(groupId).put(fallbackTag, item);
//////                                            currentValues.get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
//////                                        } else {
//////                                            logger.warn("Could not map monitored item with clientHandle {} or nodeId {}", handle, nid);
//////                                        }
//////                                    }
//////                                } catch (Exception ex) {
//////                                    logger.error("Fallback mapping error: {}", ex.getMessage());
//////                                }
//////                            }
//////                        } else {
//////                            logger.warn("Monitored item has null client handle, attempting nodeId fallback");
//////                            // same fallback by nodeId as above
//////                            try {
//////                                ReadValueId r = item.getReadValueId();
//////                                if (r != null && r.getNodeId() != null) {
//////                                    String nid = r.getNodeId().toParseableString();
//////                                    String fallbackTag = nodeIdToTagId.get(nid);
//////                                    if (fallbackTag != null) {
//////                                        groupMonitoredItems.get(groupId).put(fallbackTag, item);
//////                                        currentValues.get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
//////                                    } else {
//////                                        logger.warn("Could not map monitored item by nodeId {}", nid);
//////                                    }
//////                                }
//////                            } catch (Exception ex) {
//////                                logger.error("Fallback mapping error: {}", ex.getMessage());
//////                            }
//////                        }
//////
//////                        // set consumer for this item (value changes are routed to onDataValueChange)
//////                        item.setValueConsumer(this::onDataValueChange);
//////                    }
//////                ).get();
//////
//////                System.out.println("Successfully started monitoring group: " + groupId +
//////                    " with " + items.size() + " monitored items");
//////                return true;
//////
//////            } catch (Exception e) {
//////                System.err.println("Error starting monitoring for group " + groupId + ": " + e.getMessage());
//////                stopMonitoringGroup(groupId);
//////                errorReportService.logError(
//////                        "OpcUaMonitoringService",
//////                        "MONITORING_START_ERROR",
//////                        "Failed to start monitoring group: " + groupId,
//////                        e
//////                    );
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Simple write method that handles all OPC UA data types
//////     */
//////    
////////    public CompletableFuture<StatusCode> writeTagAsync(String groupId, String tagId, Object value) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                    groupManager.getGroupConfiguration(groupId);
////////                
////////                if (groupConfig == null) {
////////                    logger.error("Group not found: {}", groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                SubscriptionGroupManager.TagConfiguration tagConfig = 
////////                    groupConfig.getTag(tagId);
////////                
////////                if (tagConfig == null) {
////////                    logger.error("Tag not found: {} in group: {}", tagId, groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                NodeId nodeId = NodeId.parse(tagConfig.getNodeId());
////////                String dataType = tagConfig.getDataType().toLowerCase();
////////                
////////                // Use Milo's built-in conversion
////////                Variant variant = convertToVariantUsingMilo(value, dataType);
////////                
////////                // Perform write
////////                CompletableFuture<StatusCode> writeFuture = opcUaClient.writeValue(
////////                    nodeId, 
////////                    DataValue.valueOnly(variant)
////////                );
////////                
////////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
////////                
////////                if (status.isGood()) {
////////                    logger.info("Write successful - Group: {}, Tag: {}, Value: {}", 
////////                               groupId, tagId, value);
////////                } else {
////////                    logger.warn("Write failed - Group: {}, Tag: {}, Status: {}", 
////////                               groupId, tagId, status);
////////                }
////////                
////////                return status;
////////                
////////            } catch (Exception e) {
////////                logger.error("Write failed for group: {}, tag: {}", groupId, tagId, e);
////////                return StatusCode.BAD;
////////            }
////////        });
////////    }
//////    public CompletableFuture<StatusCode> writeTagAsync(String nodeId, Object value) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                NodeId parsedNodeId = NodeId.parse(nodeId);
//////                
//////                // Infer data type from the value
//////                String dataType = inferDataTypeFromValue(value);
//////                
//////                // Use Milo's built-in conversion
//////                Variant variant = convertToVariantUsingMilo(value, dataType);
//////                
//////                // Perform write
//////                CompletableFuture<StatusCode> writeFuture = opcUaClient.writeValue(
//////                    parsedNodeId, 
//////                    DataValue.valueOnly(variant)
//////                );
//////                
//////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
//////                
//////                if (status.isGood()) {
//////                    logger.info("Write successful - NodeId: {}, Value: {}", nodeId, value);
//////                } else {
//////                    logger.warn("Write failed - NodeId: {}, Status: {}", nodeId, status);
//////                }
//////                
//////                return status;
//////                
//////            } catch (Exception e) {
//////                logger.error("Write failed for nodeId: {}", nodeId, e);
//////                return StatusCode.BAD;
//////            }
//////        });
//////    }
//////    
//////    private String inferDataTypeFromValue(Object value) {
//////        if (value instanceof Integer) {
//////            return "int32";
//////        } else if (value instanceof Long) {
//////            return "int64";
//////        } else if (value instanceof Float) {
//////            return "float";
//////        } else if (value instanceof Double) {
//////            return "double";
//////        } else if (value instanceof Boolean) {
//////            return "boolean";
//////        } else if (value instanceof String) {
//////            return "string";
//////        } else {
//////            return "string"; // default fallback
//////        }
//////    }
//////    
//////    public CompletableFuture<DataValue> readTagAsync(String nodeId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                NodeId parsedNodeId = NodeId.parse(nodeId);
//////                
//////                // Perform read using Milo client
//////                CompletableFuture<DataValue> readFuture = opcUaClient.readValue(
//////                    0.0, 
//////                    TimestampsToReturn.Both, 
//////                    parsedNodeId
//////                );
//////                
//////                DataValue dataValue = readFuture.get(10, TimeUnit.SECONDS);
//////                
//////                if (dataValue.getStatusCode().isGood()) {
//////                    logger.info("Read successful - NodeId: {}, Value: {}", nodeId, dataValue.getValue());
//////                } else {
//////                    logger.warn("Read failed - NodeId: {}, Status: {}", nodeId, dataValue.getStatusCode());
//////                }
//////                
//////                return dataValue;
//////                
//////            } catch (Exception e) {
//////                logger.error("Read failed for nodeId: {}", nodeId, e);
//////                // Return a bad DataValue in case of exception
//////                return new DataValue(new Variant(null), StatusCode.BAD);
//////            }
//////        });
//////    }
//////
//////    /**
//////     * Enhanced conversion using Milo's built-in capabilities
//////     */
////////    private Variant convertToVariantUsingMilo(Object value, String dataType) {
////////        if (value == null) {
////////            return new Variant(null);
////////        }
////////        
////////        try {
////////            String stringValue = value.toString().trim();
////////            
////////            if (stringValue.isEmpty()) {
////////                return new Variant(null);
////////            }
////////
////////            // Use Milo's built-in type handling
////////            switch (dataType.toLowerCase()) {
////////                case "boolean":
////////                case "bool":
////////                    return new Variant(Boolean.parseBoolean(stringValue));
////////                    
////////                case "sbyte":
////////                case "int8":
////////                    return new Variant(Byte.parseByte(stringValue));
////////                    
////////                case "byte":
////////                case "uint8":
////////                    return new Variant(UByte.valueOf(Integer.parseInt(stringValue)));
////////                    
////////                case "int16":
////////                case "short":
////////                    return new Variant(Short.parseShort(stringValue));
////////                    
////////                case "uint16":
////////                    return new Variant(UShort.valueOf(Integer.parseInt(stringValue)));
////////                    
////////                case "int32":
////////                case "int":
////////                    return new Variant(Integer.parseInt(stringValue));
////////                    
////////                case "uint32":
////////                    return new Variant(UInteger.valueOf(Long.parseLong(stringValue)));
////////                    
////////                case "int64":
////////                case "long":
////////                    return new Variant(Long.parseLong(stringValue));
////////                    
////////                case "uint64":
////////                    return new Variant(ULong.valueOf(new BigInteger(stringValue)));
////////                    
////////                case "float":
////////                case "single":
////////                    return new Variant(Float.parseFloat(stringValue));
////////                    
////////                case "double":
////////                    return new Variant(Double.parseDouble(stringValue));
////////                    
////////                case "string":
////////                    return new Variant(stringValue);
////////                    
////////                case "datetime":
////////                    try {
////////                        Instant instant = Instant.parse(stringValue);
////////                        return new Variant(instant);
////////                    } catch (Exception e) {
////////                        long millis = Long.parseLong(stringValue);
////////                        return new Variant(Instant.ofEpochMilli(millis));
////////                    }
////////                    
////////                case "bytestring":
////////                    // Milo can handle byte arrays directly
////////                    if (stringValue.startsWith("0x")) {
////////                        String hex = stringValue.substring(2);
////////                        byte[] bytes = hexStringToByteArray(hex);
////////                        return new Variant(bytes);
////////                    } else {
////////                        return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
////////                    }
////////                    
//////////                case "guid":
//////////                    UUID uuid = UUID.fromString(stringValue);
////////////                    return new Variant(new org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong(
////////////                        uuid.getMostSignificantBits(), uuid.getLeastSignificantBits()));
//////////                    return new Variant(ULong.valueOf(uuid.getMostSignificantBits(), uuid.getLeastSignificantBits()));
////////                    
////////                default:
////////                    // For unknown types, let Milo handle the conversion
////////                    logger.warn("Unknown data type: {}, using automatic conversion", dataType);
////////                    return new Variant(value);
////////            }
////////            
////////        } catch (Exception e) {
////////            logger.warn("Conversion failed for value: {}, dataType: {}, error: {}", 
////////                       value, dataType, e.getMessage());
////////            // Fallback: let Milo try automatic conversion
////////            return new Variant(value);
////////        }
////////    }
//////
//////    
//////    private Variant convertToVariantUsingMilo(Object value, String dataType) {
//////        if (value == null) {
//////            return new Variant(null);
//////        }
//////        
//////        try {
//////            String stringValue = value.toString().trim();
//////            
//////            if (stringValue.isEmpty()) {
//////                return new Variant(null);
//////            }
//////
//////            switch (dataType.toLowerCase()) {
//////                case "boolean":
//////                case "bool":
//////                    return new Variant(Boolean.parseBoolean(stringValue));
//////                    
//////                case "sbyte":
//////                case "int8":
//////                    return new Variant(Byte.parseByte(stringValue));
//////                    
//////                case "byte":
//////                case "uint8":
//////                    return new Variant(UByte.valueOf(Integer.parseInt(stringValue)));
//////                    
//////                case "int16":
//////                case "short":
//////                    return new Variant(Short.parseShort(stringValue));
//////                    
//////                case "uint16":
//////                    return new Variant(UShort.valueOf(Integer.parseInt(stringValue)));
//////                    
//////                case "int32":
//////                case "int":
//////                    return new Variant(Integer.parseInt(stringValue));
//////                    
//////                case "uint32":
//////                    return new Variant(UInteger.valueOf(Long.parseLong(stringValue)));
//////                    
//////                case "int64":
//////                case "long":
//////                    return new Variant(Long.parseLong(stringValue));
//////                    
//////                case "uint64":
//////                    return new Variant(ULong.valueOf(new BigInteger(stringValue)));
//////                    
//////                case "float":
//////                case "single":
//////                    return new Variant(Float.parseFloat(stringValue));
//////                    
//////                case "double":
//////                    return new Variant(Double.parseDouble(stringValue));
//////                    
//////                case "string":
//////                    return new Variant(stringValue);
//////                    
//////                case "datetime":
//////                    try {
//////                        Instant instant = Instant.parse(stringValue);
//////                        // CORRECTED: Use MILO's DateTime type
//////                        DateTime dateTime = new DateTime(instant.toEpochMilli());
//////                        return new Variant(dateTime);
//////                    } catch (Exception e) {
//////                        try {
//////                            long millis = Long.parseLong(stringValue);
//////                            DateTime dateTime = new DateTime(millis);
//////                            return new Variant(dateTime);
//////                        } catch (Exception e2) {
//////                            throw new IllegalArgumentException(
//////                                "Invalid DateTime format. Use ISO format (e.g., 2023-12-01T10:30:00Z) or milliseconds");
//////                        }
//////                    }
//////                    
//////                case "bytestring":
//////                    // Milo can handle byte arrays directly
//////                    if (stringValue.startsWith("0x")) {
//////                        String hex = stringValue.substring(2);
//////                        byte[] bytes = hexStringToByteArray(hex);
//////                        return new Variant(bytes);
//////                    } else {
//////                        return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
//////                    }
//////                        
//////                default:
//////                    // For unknown types, let Milo handle the conversion
//////                    logger.warn("Unknown data type: {}, using automatic conversion", dataType);
//////                    return new Variant(value);
//////            }
//////            
//////        } catch (Exception e) {
//////            logger.warn("Conversion failed for value: {}, dataType: {}, error: {}", 
//////                       value, dataType, e.getMessage());
//////            // Fallback: let Milo try automatic conversion
//////            return new Variant(value);
//////        }
//////    }
//////    // Helper method for hex conversion
//////    private static byte[] hexStringToByteArray(String hex) {
//////        int len = hex.length();
//////        byte[] data = new byte[len / 2];
//////        for (int i = 0; i < len; i += 2) {
//////            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
//////                                 + Character.digit(hex.charAt(i+1), 16));
//////        }
//////        return data;
//////    }
//////    
////////    public CompletableFuture<StatusCode> writeTagAsync(String groupId, String tagId, Object value) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                    groupManager.getGroupConfiguration(groupId);
////////                
////////                if (groupConfig == null) {
////////                    logger.error("Group not found: {}", groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                SubscriptionGroupManager.TagConfiguration tagConfig = 
////////                    groupConfig.getTag(tagId);
////////                
////////                if (tagConfig == null) {
////////                    logger.error("Tag not found: {} in group: {}", tagId, groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                NodeId nodeId = NodeId.parse(tagConfig.getNodeId());
////////                String dataType = tagConfig.getDataType().toLowerCase();
////////                
////////                // Convert value based on data type - this will throw exception for invalid values
////////                Variant variant = convertToVariant(value, dataType);
////////                
////////                // Perform write
////////                CompletableFuture<StatusCode> writeFuture = opcUaClient.writeValue(
////////                    nodeId, 
////////                    DataValue.valueOnly(variant)
////////                );
////////                
////////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
////////                
////////                if (status.isGood()) {
////////                    logger.info("Write successful - Group: {}, Tag: {}, Value: {}", 
////////                               groupId, tagId, value);
////////                } else {
////////                    logger.warn("Write failed - Group: {}, Tag: {}, Status: {}", 
////////                               groupId, tagId, status);
////////                }
////////                
////////                return status;
////////                
////////            } catch (IllegalArgumentException e) {
////////            	SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                        groupManager.getGroupConfiguration(groupId);
////////                        
////////            	SubscriptionGroupManager.TagConfiguration tagConfig = 
////////                        groupConfig.getTag(tagId);
////////            	
////////            	String dataType = tagConfig.getDataType().toLowerCase();
////////            	
////////                logger.error("Invalid value for data type: {} , Group: {}, Tag: {}, Value: {}, Error: {}", 
////////                		dataType ,groupId, tagId, value, e.getMessage());
////////                return StatusCode.BAD;
////////            } catch (Exception e) {
////////                logger.error("Write failed for group: {}, tag: {}", groupId, tagId, e);
////////                return StatusCode.BAD;
////////            }
////////        });
////////    }
////////
////////    /**
////////     * Convert any value to proper OPC UA Variant based on data type
////////     * Throws IllegalArgumentException for invalid values
////////     * Supports all standard OPC UA data types
////////     */
////////    private Variant convertToVariant(Object value, String dataType) {
////////        try {
////////            if (value == null) {
////////                return new Variant(null);
////////            }
////////            
////////            String stringValue = value.toString().trim();
////////            
////////            // Handle empty string
////////            if (stringValue.isEmpty()) {
////////                return new Variant(null);
////////            }
////////
////////            // Boolean types
////////            if (dataType.contains("boolean") || dataType.contains("bool")) {
////////                boolean boolValue = stringValue.equalsIgnoreCase("true") || 
////////                                   stringValue.equals("1") || 
////////                                   stringValue.equalsIgnoreCase("on") ||
////////                                   stringValue.equalsIgnoreCase("yes");
////////                return new Variant(boolValue);
////////            }
////////            
////////            // ========== NUMERIC TYPES ==========
////////            
////////            // Unsigned integers
////////            else if (dataType.contains("uint8") || dataType.contains("byte")) {
////////                int intValue = Integer.parseInt(stringValue);
////////                if (intValue < 0 || intValue > 255) {
////////                    throw new IllegalArgumentException(
////////                        "Value " + intValue + " out of range for uint8 (0 to 255)");
////////                }
//////////                return new Variant(new UByte(intValue));
////////                return new Variant(UByte.valueOf(intValue));
////////            }
////////            else if (dataType.contains("uint16")) {
////////                int intValue = Integer.parseInt(stringValue);
////////                if (intValue < 0 || intValue > 65535) {
////////                    throw new IllegalArgumentException(
////////                        "Value " + intValue + " out of range for uint16 (0 to 65535)");
////////                }
//////////                return new Variant(new UShort(intValue));
////////                return new Variant(UShort.valueOf(intValue));
////////            }
////////            else if (dataType.contains("uint32")) {
////////                long longValue = Long.parseLong(stringValue);
////////                if (longValue < 0 || longValue > 4294967295L) {
////////                    throw new IllegalArgumentException(
////////                        "Value " + longValue + " out of range for uint32 (0 to 4294967295)");
////////                }
//////////                return new Variant(new UInteger(longValue));
////////                return new Variant(UInteger.valueOf(longValue));
////////            }
////////            else if (dataType.contains("uint64")) {
////////                // For uint64, we need to handle very large numbers
////////                BigInteger bigValue = new BigInteger(stringValue);
////////                if (bigValue.compareTo(BigInteger.ZERO) < 0 || 
////////                    bigValue.compareTo(new BigInteger("18446744073709551615")) > 0) {
////////                    throw new IllegalArgumentException(
////////                        "Value " + bigValue + " out of range for uint64 (0 to 18446744073709551615)");
////////                }
//////////                return new Variant(new ULong(bigValue));
////////                return new Variant(ULong.valueOf(bigValue));
////////            }
////////            
////////            // Signed integers
////////            else if (dataType.contains("int8") || dataType.contains("sbyte")) {
////////                byte byteValue = Byte.parseByte(stringValue);
////////                return new Variant(byteValue);
////////            }
////////            else if (dataType.contains("int16") || dataType.contains("short")) {
////////                short shortValue = Short.parseShort(stringValue);
////////                return new Variant(shortValue);
////////            }
////////            else if (dataType.contains("int32") || dataType.contains("int")) {
////////                int intValue = Integer.parseInt(stringValue);
////////                return new Variant(intValue);
////////            }
////////            else if (dataType.contains("int64") || dataType.contains("long")) {
////////                long longValue = Long.parseLong(stringValue);
////////                return new Variant(longValue);
////////            }
////////            
////////            // Floating point types
////////            else if (dataType.contains("float") || dataType.contains("single")) {
////////                return new Variant(Float.parseFloat(stringValue));
////////            }
////////            else if (dataType.contains("double")) {
////////                return new Variant(Double.parseDouble(stringValue));
////////            }
////////            
////////            // ========== DATE/TIME TYPES ==========
////////            
////////            else if (dataType.contains("DateTime")) {
////////                try {
////////                    // Try parsing as ISO format
////////                    Instant instant = Instant.parse(stringValue);
////////                    return new Variant(instant);
////////                } catch (Exception e) {
////////                    // Try parsing as milliseconds
////////                    try {
////////                        long millis = Long.parseLong(stringValue);
////////                        return new Variant(Instant.ofEpochMilli(millis));
////////                    } catch (Exception e2) {
////////                        throw new IllegalArgumentException(
////////                            "Invalid DateTime format. Use ISO format (e.g., 2023-12-01T10:30:00Z) or milliseconds");
////////                    }
////////                }
////////            }
////////            
////////            // ========== STRING TYPES ==========
////////            
////////            else if (dataType.contains("string") || dataType.contains("char")) {
////////                return new Variant(stringValue);
////////            }
////////            
////////            else if (dataType.contains("bytestring")) {
////////                // Handle hex string or base64
////////                if (stringValue.startsWith("0x") || stringValue.matches("[0-9A-Fa-f]+")) {
////////                    // Hex string
////////                    String hex = stringValue.replaceFirst("0x", "");
////////                    if (hex.length() % 2 != 0) {
////////                        throw new IllegalArgumentException("Hex string must have even number of characters");
////////                    }
////////                    byte[] bytes = new byte[hex.length() / 2];
////////                    for (int i = 0; i < bytes.length; i++) {
////////                        int index = i * 2;
////////                        bytes[i] = (byte) Integer.parseInt(hex.substring(index, index + 2), 16);
////////                    }
////////                    return new Variant(bytes);
////////                } else {
////////                    // Treat as regular string converted to bytes
////////                    return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
////////                }
////////            }
////////            
////////            // ========== SPECIAL TYPES ==========
////////            
////////            else if (dataType.contains("guid")) {
////////                try {
////////                    UUID uuid = UUID.fromString(stringValue);
////////                    return new Variant(new UUID(uuid.getMostSignificantBits(), uuid.getLeastSignificantBits()));
////////                } catch (Exception e) {
////////                    throw new IllegalArgumentException("Invalid GUID format. Use UUID format (e.g., 12345678-1234-1234-1234-123456789abc)");
////////                }
////////            }
////////            
////////            // ========== ENUMERATION TYPES ==========
////////            
////////            else if (dataType.contains("enum") || dataType.contains("int32enum")) {
////////                // Handle enumeration as int32
////////                try {
////////                    int intValue = Integer.parseInt(stringValue);
////////                    return new Variant(intValue);
////////                } catch (NumberFormatException e) {
////////                    throw new IllegalArgumentException("Enumeration values must be integers");
////////                }
////////            }
////////            
////////            // ========== EXTENDED TYPES ==========
////////            
////////            else if (dataType.contains("decimal")) {
////////                // Handle decimal types
////////                return new Variant(new BigDecimal(stringValue));
////////            }
////////            
////////            else if (dataType.contains("duration")) {
////////                // Handle duration as double (seconds)
////////                return new Variant(Double.parseDouble(stringValue));
////////            }
////////            
////////            // ========== ARRAY TYPES ==========
////////            
////////            else if (dataType.contains("[]") || dataType.contains("array")) {
////////                // Handle arrays - this is a simplified approach
////////                // For full array support, you'd need more complex parsing
////////                String[] elements = stringValue.split(",");
////////                // Determine the base type and convert each element
////////                String baseType = dataType.replace("[]", "").replace("array", "").trim();
////////                
////////                // For simplicity, return as string array - you might want to enhance this
////////                return new Variant(elements);
////////            }
////////            
////////            // Default fallback - try to handle as string
////////            else {
////////                logger.warn("Unknown data type: {}, treating as string", dataType);
////////                return new Variant(stringValue);
////////            }
////////            
////////        } catch (NumberFormatException e) {
////////            throw new IllegalArgumentException(
////////                "Invalid number format for value: '" + value + "' and dataType: " + dataType, e);
////////        } catch (IllegalArgumentException e) {
////////            // Re-throw our validation exceptions
////////            throw e;
////////        } catch (Exception e) {
////////            logger.warn("Conversion failed for value: {}, dataType: {}, using string fallback. Error: {}", 
////////                       value, dataType, e.getMessage());
////////            return new Variant(value.toString());
////////        }
////////    }
//////    
//////    
////////    public CompletableFuture<StatusCode> writeTagAsync(String groupId, String tagId, Object value) {
////////        return CompletableFuture.supplyAsync(() -> {
////////            try {
////////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////                    groupManager.getGroupConfiguration(groupId);
////////                
////////                if (groupConfig == null) {
////////                    logger.error("Group not found: {}", groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                SubscriptionGroupManager.TagConfiguration tagConfig = 
////////                    groupConfig.getTag(tagId);
////////                
////////                if (tagConfig == null) {
////////                    logger.error("Tag not found: {} in group: {}", tagId, groupId);
////////                    return StatusCode.BAD;
////////                }
////////                
////////                NodeId nodeId = NodeId.parse(tagConfig.getNodeId());
////////                String dataType = tagConfig.getDataType().toLowerCase();
////////                
////////                // Convert value based on data type
////////                Variant variant = convertToVariant(value, dataType);
////////                
////////                // Perform write
////////                CompletableFuture<StatusCode> writeFuture = opcUaClient.writeValue(
////////                    nodeId, 
////////                    DataValue.valueOnly(variant)
////////                );
////////                
////////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
////////                
////////                if (status.isGood()) {
////////                    logger.info("Write successful - Group: {}, Tag: {}, Value: {}", 
////////                               groupId, tagId, value);
////////                } else {
////////                    logger.warn("Write failed - Group: {}, Tag: {}, Status: {}", 
////////                               groupId, tagId, status);
////////                }
////////                
////////                return status;
////////                
////////            } catch (Exception e) {
////////                logger.error("Write failed for group: {}, tag: {}", groupId, tagId, e);
////////                return StatusCode.BAD;
////////            }
////////        });
////////    }
////////
////////    /**
////////     * Convert any value to proper OPC UA Variant based on data type
////////     */
////////    private Variant convertToVariant(Object value, String dataType) {
////////        try {
////////            String stringValue = value.toString();
////////            
////////            // Handle null or empty
////////            if (value == null || stringValue.isEmpty()) {
////////                return new Variant(null);
////////            }
////////            
////////            // Boolean types
////////            if (dataType.contains("boolean") || dataType.contains("bool")) {
////////                boolean boolValue = stringValue.equalsIgnoreCase("true") || 
////////                                   stringValue.equals("1") || 
////////                                   stringValue.equalsIgnoreCase("on");
////////                return new Variant(boolValue);
////////            }
////////            
////////            // Unsigned integers
////////            else if (dataType.contains("uint16")) {
////////                int intValue = Integer.parseInt(stringValue);
////////                if(intValue > 0) {
////////                    intValue = Math.max(0, Math.min(65535, intValue)); // Clamp to 0 to 65535
////////                    return new Variant(UShort.valueOf(intValue));
////////                }
////////                else {
////////                	//Need to add some logic here
////////                	return new Variant("Wrong Value");
////////                }
////////            }
////////            else if (dataType.contains("uint32")) {
////////                long longValue = Long.parseLong(stringValue);
////////                if(longValue > 0) {
////////                	longValue = Math.max(0, Math.min(4294967295L, longValue)); // Clamp to 0 to 4294967295
////////                    return new Variant(UInteger.valueOf(longValue));
////////                }
////////                else {
//////////                	Need to add some logic here
////////                	return new Variant("Wrong Value");
////////                }
////////            }
////////            else if (dataType.contains("uint8") || dataType.contains("byte")) {
////////                int intValue = Integer.parseInt(stringValue);
////////                if(intValue > 0) {
////////                	intValue = Math.max(0, Math.min(255, intValue)); // Clamp to 0 to 255
////////                    return new Variant(UByte.valueOf(intValue));
////////                }
////////                else {
//////////                	Need to add some logic here
////////                	return new Variant("Wrong Value");
////////                }
////////            }
////////            
////////            // Signed integers
////////            else if (dataType.contains("int16") || dataType.contains("short")) {
////////                return new Variant(Short.parseShort(stringValue));
////////            }
////////            else if (dataType.contains("int32") || dataType.contains("int")) {
////////                return new Variant(Integer.parseInt(stringValue));
////////            }
////////            else if (dataType.contains("int64") || dataType.contains("long")) {
////////                return new Variant(Long.parseLong(stringValue));
////////            }
////////            
////////            // Floating point
////////            else if (dataType.contains("float") || dataType.contains("single")) {
////////                return new Variant(Float.parseFloat(stringValue));
////////            }
////////            else if (dataType.contains("double")) {
////////                return new Variant(Double.parseDouble(stringValue));
////////            }
////////            
////////            // String (default for any other type)
////////            else {
////////                return new Variant(stringValue);
////////            }
////////            
////////        } catch (Exception e) {
////////            logger.warn("Conversion failed for value: {}, dataType: {}, using string fallback", 
////////                       value, dataType);
////////            return new Variant(value.toString());
////////        }
////////    }
////////    
//////    /**
//////     * Stop monitoring a group
//////     */
//////    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                UaSubscription subscription = activeSubscriptions.get(groupId);
//////                if (subscription != null) {
//////                    return deleteSubscription(groupId);
//////                }
//////                return true; // Already not monitoring
//////            } catch (Exception e) {
//////                logger.error("Error stopping monitoring for group {}: {}", groupId, e.getMessage());
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Update monitoring when group configuration changes
//////     */
//////    public CompletableFuture<Boolean> updateGroupMonitoring(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                
//////                // If group doesn't exist or is inactive, stop monitoring
//////                if (config == null || !config.isActive()) {
//////                    return stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
//////                }
//////                
//////                // If group is active but not monitored, start monitoring
//////                if (!isGroupMonitored(groupId)) {
//////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
//////                }
//////                
//////                // Group is active and monitored - check if we need to update monitored items
//////                List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
//////                Set<String> currentActiveTagIds = activeTags.stream()
//////                    .map(SubscriptionGroupManager.TagConfiguration::getTagId)
//////                    .collect(Collectors.toSet());
//////                
//////                Set<String> monitoredTagIds = groupMonitoredItems.containsKey(groupId) ?
//////                    new HashSet<>(groupMonitoredItems.get(groupId).keySet()) : new HashSet<>();
//////                
//////                // If no changes needed, return success
//////                if (currentActiveTagIds.equals(monitoredTagIds)) {
//////                    return true;
//////                }
//////                
//////                // Tags have changed - restart monitoring
//////                logger.info("Group {} tag configuration changed. Restarting monitoring...", groupId);
//////                boolean stopped = stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
//////                if (stopped && !activeTags.isEmpty()) {
//////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
//////                }
//////                return stopped;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error updating group monitoring for {}: {}", groupId, e.getMessage());
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Properly delete a subscription
//////     */
//////    private boolean deleteSubscription(String groupId) {
//////        try {
//////            UaSubscription subscription = activeSubscriptions.get(groupId);
//////            if (subscription != null) {
//////                // Delete all monitored items first
//////                Map<String, UaMonitoredItem> items = groupMonitoredItems.get(groupId);
//////                if (items != null && !items.isEmpty()) {
//////                    List<UaMonitoredItem> itemList = new ArrayList<>(items.values());
//////                    subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
//////                }
//////                
//////                // Then delete the subscription using its ID
//////                UInteger subscriptionId = subscription.getSubscriptionId();
//////                opcUaClient.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
//////                
//////                // Clean up local state
//////                activeSubscriptions.remove(groupId);
//////                groupMonitoredItems.remove(groupId);
//////                currentValues.remove(groupId);
//////                
//////                logger.info("Successfully stopped monitoring group: {}", groupId);
//////                return true;
//////            }
//////            return false;
//////        } catch (Exception e) {
//////            logger.error("Error deleting subscription for group {}: {}", groupId, e.getMessage());
//////            // Force cleanup
//////            activeSubscriptions.remove(groupId);
//////            groupMonitoredItems.remove(groupId);
//////            currentValues.remove(groupId);
//////            return false;
//////        }
//////    }
//////    
//////    /**
//////     * Handle data value changes from monitored items
//////     */
//////    private void onDataValueChange(UaMonitoredItem item, DataValue value) {
//////        for (Map.Entry<String, Map<String, UaMonitoredItem>> groupEntry : groupMonitoredItems.entrySet()) {
//////            String groupId = groupEntry.getKey();
//////            Map<String, UaMonitoredItem> tagItems = groupEntry.getValue();
//////            
//////            for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
//////                if (tagEntry.getValue() == item) {
//////                    String tagId = tagEntry.getKey();
//////                    
//////                    if (currentValues.containsKey(groupId)) {
//////                        currentValues.get(groupId).put(tagId, value);
//////                    }
//////                    
//////                    // Create a serializable DataValue
//////                    DataValue serializableDataValue = createSerializableDataValue(value);
//////                    Map<String, DataValue> groupUpdate = new HashMap<>();
//////                    groupUpdate.put(tagId, serializableDataValue);
//////                    
//////                    notifyDataCallbacks(groupId, groupUpdate);
//////                    
//////                    if (value.getStatusCode().isGood()) {
//////                        Object val = value.getValue().getValue();
//////                        logger.debug("Group: {}, Tag: {}, Value: {}", groupId, tagId, val);
//////                    } else {
//////                        logger.warn("Group: {}, Tag: {}, ERROR: {}", groupId, tagId, value.getStatusCode());
//////                        notifyErrorCallbacks(groupId, Map.of(tagId, value.getStatusCode()));
//////                    }
//////                    break;
//////                }
//////            }
//////        }
//////    }
//////
//////    /**
//////     * Create a DataValue with serializable types using the correct constructor
//////     */
//////    private DataValue createSerializableDataValue(DataValue originalValue) {
//////        if (originalValue == null) {
//////            return null;
//////        }
//////        
//////        Variant originalVariant = originalValue.getValue();
//////        if (originalVariant == null) {
//////            return originalValue;
//////        }
//////        
//////        Object originalValueObject = originalVariant.getValue();
//////        Object serializableValue = convertToSerializableValue(originalValueObject);
//////        
//////        // Create a new Variant with the serializable value
//////        Variant serializableVariant = new Variant(serializableValue);
//////        
//////        // Use the correct DataValue constructor
//////        return new DataValue(
//////            serializableVariant,
//////            originalValue.getStatusCode(),
//////            originalValue.getSourceTime(),
//////            originalValue.getServerTime()
//////            // The picoseconds parameters are optional in most DataValue constructors
//////        );
//////    }
//////
//////    /**
//////     * Convert OPC UA specific types to serializable Java types
//////     */
//////    private Object convertToSerializableValue(Object value) {
//////        if (value == null) {
//////            return null;
//////        }
//////        
//////        // Handle DateTime -> String conversion
//////        if (value instanceof DateTime) {
//////            DateTime dateTime = (DateTime) value;
//////            if (dateTime.getJavaInstant() != null) {
//////                return dateTime.getJavaInstant().toString(); // Convert to ISO string
//////            }
//////            return null;
//////        }
//////        
//////        // Handle unsigned integer types -> String or Long
//////        if (value instanceof UByte) {
//////            return ((UByte) value).longValue(); // Convert to long
//////        }
//////        else if (value instanceof UShort) {
//////            return ((UShort) value).intValue(); // Convert to int
//////        }
//////        else if (value instanceof UInteger) {
//////            return ((UInteger) value).longValue(); // Convert to long
//////        }
//////        else if (value instanceof ULong) {
//////            return ((ULong) value).toBigInteger().toString(); // Convert to string for large numbers
//////        }
//////        
//////        // For other types, return as-is (String, Integer, Double, Boolean, etc.)
//////        return value;
//////    }
////////    private void onDataValueChange(UaMonitoredItem item, DataValue value) {
////////        for (Map.Entry<String, Map<String, UaMonitoredItem>> groupEntry : groupMonitoredItems.entrySet()) {
////////            String groupId = groupEntry.getKey();
////////            Map<String, UaMonitoredItem> tagItems = groupEntry.getValue();
////////            
////////            for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
////////                if (tagEntry.getValue() == item) {
////////                    String tagId = tagEntry.getKey();
////////                    
////////                    if (currentValues.containsKey(groupId)) {
////////                        currentValues.get(groupId).put(tagId, value);
////////                    }
////////                    
////////                    Map<String, DataValue> groupUpdate = new HashMap<>();
////////                    groupUpdate.put(tagId, value);
////////                    notifyDataCallbacks(groupId, groupUpdate);
////////                    
////////                    if (value.getStatusCode().isGood()) {
////////                        Object val = value.getValue().getValue();
////////                        logger.debug("Group: {}, Tag: {}, Value: {}", groupId, tagId, val);
////////                    } else {
////////                        logger.warn("Group: {}, Tag: {}, ERROR: {}", groupId, tagId, value.getStatusCode());
////////                        notifyErrorCallbacks(groupId, Map.of(tagId, value.getStatusCode()));
////////                    }
////////                    break;
////////                }
////////            }
////////        }
////////    }
////////    
//////    /**
//////     * Get current values for a group
//////     */
//////    public Map<String, DataValue> getCurrentValues(String groupId) {
//////        Map<String, DataValue> values = currentValues.get(groupId);
//////        return values != null ? new HashMap<>(values) : new HashMap<>();
//////    }
//////    
//////    /**
//////     * Get current value for a specific tag
//////     */
//////    public Optional<DataValue> getCurrentValue(String groupId, String tagId) {
//////        Map<String, DataValue> groupValues = currentValues.get(groupId);
//////        return groupValues != null ? Optional.ofNullable(groupValues.get(tagId)) : Optional.empty();
//////    }
//////    
//////    /**
//////     * Check if a group is being monitored
//////     */
//////    public boolean isGroupMonitored(String groupId) {
//////        return activeSubscriptions.containsKey(groupId);
//////    }
//////    
//////    /**
//////     * Get all monitored groups
//////     */
//////    public Set<String> getMonitoredGroups() {
//////        return new HashSet<>(activeSubscriptions.keySet());
//////    }
//////    
//////    /**
//////     * Add callback for data updates
//////     */
//////    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
//////        dataCallbacks.add(callback);
//////    }
//////    
//////    /**
//////     * Add callback for error updates
//////     */
//////    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
//////        errorCallbacks.add(callback);
//////    }
//////    
//////    private void notifyDataCallbacks(String groupId, Map<String, DataValue> updates) {
//////        for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
//////            try {
//////                callback.accept(groupId, updates);
//////            } catch (Exception e) {
//////                logger.error("Error in data callback: {}", e.getMessage());
//////            }
//////        }
//////    }
//////    
//////    private void notifyErrorCallbacks(String groupId, Map<String, StatusCode> errors) {
//////        for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
//////            try {
//////                callback.accept(groupId, errors);
//////            } catch (Exception e) {
//////                logger.error("Error in error callback: {}", e.getMessage());
//////            }
//////        }
//////    }
//////    
//////    /**
//////     * Cleanup on shutdown
//////     */
//////    public void shutdown() {
//////        try {
//////            logger.info("Shutting down monitoring service...");
//////            List<CompletableFuture<Boolean>> shutdownFutures = new ArrayList<>();
//////            for (String groupId : new ArrayList<>(activeSubscriptions.keySet())) {
//////                shutdownFutures.add(stopMonitoringGroup(groupId));
//////            }
//////            
//////            CompletableFuture.allOf(shutdownFutures.toArray(new CompletableFuture[0]))
//////                .get(10, TimeUnit.SECONDS);
//////            
//////            scheduler.shutdown();
//////            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
//////                scheduler.shutdownNow();
//////            }
//////            logger.info("Monitoring service shutdown completed");
//////        } catch (Exception e) {
//////            logger.error("Error during monitoring service shutdown: {}", e.getMessage());
//////            scheduler.shutdownNow();
//////        }
//////    }
//////    
////////  public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
////////  return CompletableFuture.supplyAsync(() -> {
////////      try {
////////          // Check if already monitoring
////////          if (activeSubscriptions.containsKey(groupId)) {
////////              logger.info("Group {} is already being monitored", groupId);
////////              return true;
////////          }
////////          
////////          SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////              groupManager.getGroupConfiguration(groupId);
////////          
////////          if (groupConfig == null || !groupConfig.isActive()) {
////////              logger.info("Group not found or inactive: {}", groupId);
////////              return false;
////////          }
////////          
////////          // Get active tags only
////////          List<SubscriptionGroupManager.TagConfiguration> activeTags = 
////////              groupConfig.getActiveTags();
////////          
////////          if (activeTags.isEmpty()) {
////////              logger.info("No active tags in group: {}", groupId);
////////              return false;
////////          }
////////          
////////          logger.info("Starting monitoring for group: {} with {} active tags", 
////////                     groupId, activeTags.size());
////////          
////////          // Create subscription for this group
////////          UaSubscription subscription = opcUaClient.getSubscriptionManager()
////////              .createSubscription(uint((long) groupConfig.getScanRate()))
////////              .get(30, TimeUnit.SECONDS);
////////          
////////          activeSubscriptions.put(groupId, subscription);
////////          currentValues.put(groupId, new ConcurrentHashMap<>());
////////          groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
////////          
////////          // Create monitored items for each active tag
////////          List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////////          Map<String, SubscriptionGroupManager.TagConfiguration> tagMap = new HashMap<>();
////////          
////////          int clientHandle = 1;
////////          for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////////              try {
////////                  NodeId nodeId = NodeId.parse(tag.getNodeId());
////////                  ReadValueId readValueId = new ReadValueId(
////////                      nodeId,
////////                      uint(13), // AttributeId.Value
////////                      null,
////////                      null
////////                  );
////////                  
////////                  MonitoringParameters parameters = new MonitoringParameters(
////////                      uint(clientHandle++),
////////                      uint((long) groupConfig.getScanRate()),
////////                      null, // filter
////////                      uint(10), // queue size
////////                      true // discard oldest
////////                  );
////////                  
////////                  MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////////                      readValueId,
////////                      MonitoringMode.Reporting,
////////                      parameters
////////                  );
////////                  
////////                  createRequests.add(request);
////////                  tagMap.put(tag.getTagId(), tag);
////////                  
////////              } catch (Exception e) {
////////                  logger.error("Error creating monitored item for tag: {}, nodeId: {}, error: {}", 
////////                             tag.getTagName(), tag.getNodeId(), e.getMessage());
////////              }
////////          }
////////          
////////          if (createRequests.isEmpty()) {
////////              logger.info("No valid monitored item requests for group: {}", groupId);
////////              deleteSubscription(groupId);
////////              return false;
////////          }
////////          
////////          // Create all monitored items
////////          List<UaMonitoredItem> items = subscription.createMonitoredItems(
////////              TimestampsToReturn.Both,
////////              createRequests,
////////              (item, idx) -> {
////////                  item.setValueConsumer(this::onDataValueChange);
////////              }
////////          ).get(30, TimeUnit.SECONDS);
////////          
////////          // Map monitored items to their tags
////////          int index = 0;
////////          for (UaMonitoredItem item : items) {
////////              if (index < createRequests.size()) {
////////                  String tagId = new ArrayList<>(tagMap.keySet()).get(index);
////////                  groupMonitoredItems.get(groupId).put(tagId, item);
////////                  currentValues.get(groupId).put(tagId, new DataValue(StatusCode.BAD));
////////                  index++;
////////              }
////////          }
////////          
////////          logger.info("Successfully started monitoring group: {} with {} monitored items", 
////////                     groupId, items.size());
////////          return true;
////////          
////////      } catch (Exception e) {
////////          logger.error("Error starting monitoring for group {}: {}", groupId, e.getMessage());
////////          stopMonitoringGroup(groupId);
////////          return false;
////////      }
////////  });
////////}
////////
////////  public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
////////  return CompletableFuture.supplyAsync(() -> {
////////      try {
////////          SubscriptionGroupManager.GroupConfiguration groupConfig = 
////////              groupManager.getGroupConfiguration(groupId);
////////          
////////          if (groupConfig == null || !groupConfig.isActive()) {
////////              System.out.println("Group not found or inactive: " + groupId);
////////              return false;
////////          }
////////          
////////          // Get active tags only
////////          List<SubscriptionGroupManager.TagConfiguration> activeTags = 
////////              groupConfig.getActiveTags();
////////          
////////          if (activeTags.isEmpty()) {
////////              System.out.println("No active tags in group: " + groupId);
////////              return false;
////////          }
////////          
////////          System.out.println("Starting monitoring for group: " + groupId + 
////////                           " with " + activeTags.size() + " active tags");
////////          
////////          // Create subscription for this group
////////          UaSubscription subscription = opcUaClient.getSubscriptionManager()
////////              .createSubscription(groupConfig.getScanRate())
////////              .get();
////////          
////////          activeSubscriptions.put(groupId, subscription);
////////          currentValues.put(groupId, new ConcurrentHashMap<>());
////////          groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
////////          
////////          // Create monitored items for each active tag
////////          List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////////          Map<String, SubscriptionGroupManager.TagConfiguration> tagMap = new HashMap<>();
////////          
////////          for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////////              try {
////////                  NodeId nodeId = NodeId.parse(tag.getNodeId());
////////                  ReadValueId readValueId = new ReadValueId(
////////                      nodeId,
////////                      org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(13),
////////                      null,
////////                      null
////////                  );
////////                  
////////                  MonitoringParameters parameters = new MonitoringParameters(
////////                      org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(1),
////////                      groupConfig.getScanRate(),
////////                      null,
////////                      org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint(10),
////////                      true
////////                  );
////////                  
////////                  MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////////                      readValueId,
////////                      MonitoringMode.Reporting,
////////                      parameters
////////                  );
////////                  
////////                  createRequests.add(request);
////////                  tagMap.put(tag.getTagId(), tag);
////////                  
////////              } catch (Exception e) {
////////                  System.err.println("Error creating monitored item for tag: " + tag.getTagName() + 
////////                                   ", nodeId: " + tag.getNodeId() + ", error: " + e.getMessage());
////////              }
////////          }
////////          
////////          // Create all monitored items
////////          List<UaMonitoredItem> items = subscription.createMonitoredItems(
////////              TimestampsToReturn.Both,
////////              createRequests,
////////              (item, idx) -> {
////////                  item.setValueConsumer(this::onDataValueChange);
////////              }
////////          ).get();
////////          
////////          // Map monitored items to their tags
////////          int index = 0;
////////          for (UaMonitoredItem item : items) {
////////              if (index < createRequests.size()) {
////////                  String tagId = new ArrayList<>(tagMap.keySet()).get(index);
////////                  groupMonitoredItems.get(groupId).put(tagId, item);
////////                  currentValues.get(groupId).put(tagId, new DataValue(StatusCode.BAD));
////////                  index++;
////////              }
////////          }
////////          
////////          System.out.println("Successfully started monitoring group: " + groupId + 
////////                           " with " + items.size() + " monitored items");
////////          return true;
////////          
////////      } catch (Exception e) {
////////          System.err.println("Error starting monitoring for group " + groupId + ": " + e.getMessage());
////////          stopMonitoringGroup(groupId);
////////          return false;
////////      }
////////  });
////////}
//////
//////}
//////package com.opc.client.service;
//////
//////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
//////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
//////import org.eclipse.milo.opcua.stack.core.AttributeId;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//////import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
//////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
//////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
//////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
//////import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
//////import org.eclipse.milo.opcua.stack.core.types.structured.WriteRequest;
//////import org.eclipse.milo.opcua.stack.core.types.structured.WriteResponse;
//////import org.eclipse.milo.opcua.stack.core.types.structured.WriteValue;
//////import org.slf4j.Logger;
//////import org.slf4j.LoggerFactory;
//////import org.springframework.stereotype.Service;
//////
//////import com.opc.client.config.OpcUaClientConfiguration;
//////
//////import java.time.Instant;
//////import java.util.*;
//////import java.util.concurrent.CompletableFuture;
//////import java.util.concurrent.ConcurrentHashMap;
//////import java.util.concurrent.Executors;
//////import java.util.concurrent.ScheduledExecutorService;
//////import java.util.concurrent.TimeUnit;
//////import java.util.concurrent.atomic.AtomicInteger;
//////import java.util.function.BiConsumer;
//////
//////@Service
//////public class OpcUaMonitoringService {
//////    
//////    private static final Logger logger = LoggerFactory.getLogger(OpcUaMonitoringService.class);
//////    
//////    private final OpcUaClientConfiguration clientConfig;
//////    private final String serverId;
//////    private final AtomicInteger clientHandleCounter = new AtomicInteger(1);
//////    
//////    // Server-specific monitoring data
//////    private final Map<String, UaSubscription> activeSubscriptions = new ConcurrentHashMap<>();
//////    private final Map<String, Map<String, UaMonitoredItem>> groupMonitoredItems = new ConcurrentHashMap<>();
//////    private final Map<String, Map<String, DataValue>> currentValues = new ConcurrentHashMap<>();
//////    
//////    // Callbacks for real-time data updates
//////    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
//////    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
//////    
//////    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
//////    
//////    // =========================================================================
//////    // CONSTRUCTOR
//////    // =========================================================================
//////    
//////    public OpcUaMonitoringService(OpcUaClientConfiguration clientConfig, String serverId) {
//////        this.clientConfig = clientConfig;
//////        this.serverId = serverId;
//////        logger.info("Monitoring service initialized for server: {}", serverId);
//////    }
//////    
//////    // =========================================================================
//////    // MONITORING METHODS
//////    // =========================================================================
//////    
//////    /**
//////     * Start monitoring a group on this server
//////     */
//////    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                // Get client for this server
//////                OpcUaClient client = clientConfig.getClient(serverId);
//////                if (client == null) {
//////                    logger.error("Client not available for server: {}", serverId);
//////                    return false;
//////                }
//////                
//////                // Check if already monitoring
//////                if (isGroupMonitored(groupId)) {
//////                    logger.warn("Group {} is already being monitored on server {}", groupId, serverId);
//////                    return true;
//////                }
//////                
//////                // Note: Group configuration should be retrieved from SubscriptionGroupManager
//////                // For now, we'll just create a basic subscription
//////                double scanRate = 1000.0; // Default scan rate
//////                
//////                // Correct way to create subscription
//////                UaSubscription subscription = client.getSubscriptionManager()
//////                    .createSubscription(scanRate)
//////                    .get(10, TimeUnit.SECONDS);
//////                
//////                activeSubscriptions.put(groupId, subscription);
//////                currentValues.put(groupId, new ConcurrentHashMap<>());
//////                groupMonitoredItems.put(groupId, new ConcurrentHashMap<>());
//////                
//////                logger.info("Started monitoring group {} on server {} with scan rate {} ms", 
//////                    groupId, serverId, scanRate);
//////                return true;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error starting monitoring for group {} on server {}: {}", 
//////                    groupId, serverId, e.getMessage());
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Add tags to an existing monitored group
//////     */
//////    public CompletableFuture<Boolean> addTagsToMonitoring(String groupId, Map<String, String> tagNodeIds) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                if (!isGroupMonitored(groupId)) {
//////                    logger.error("Group {} is not being monitored on server {}", groupId, serverId);
//////                    return false;
//////                }
//////                
//////                UaSubscription subscription = activeSubscriptions.get(groupId);
//////                OpcUaClient client = clientConfig.getClient(serverId);
//////                
//////                if (subscription == null || client == null) {
//////                    return false;
//////                }
//////                
//////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
//////                Map<Integer, String> clientHandleToTagId = new HashMap<>();
//////                Map<String, String> nodeIdToTagId = new HashMap<>();
//////                
//////                for (Map.Entry<String, String> entry : tagNodeIds.entrySet()) {
//////                    String tagId = entry.getKey();
//////                    String nodeIdStr = entry.getValue();
//////                    
//////                    try {
//////                        NodeId nodeId = NodeId.parse(nodeIdStr);
//////                        int clientHandle = clientHandleCounter.getAndIncrement();
//////                        
//////                        ReadValueId readValueId = new ReadValueId(
//////                            nodeId,
//////                            AttributeId.Value.uid(),
//////                            null,
//////                            QualifiedName.NULL_VALUE
//////                        );
//////                        
//////                        MonitoringParameters parameters = new MonitoringParameters(
//////                            UInteger.valueOf(clientHandle),
//////                            subscription.getRequestedPublishingInterval(),
//////                            null,
//////                            UInteger.valueOf(10),
//////                            true
//////                        );
//////                        
//////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
//////                            readValueId,
//////                            MonitoringMode.Reporting,
//////                            parameters
//////                        );
//////                        
//////                        createRequests.add(request);
//////                        clientHandleToTagId.put(clientHandle, tagId);
//////                        nodeIdToTagId.put(nodeId.toParseableString(), tagId);
//////                        
//////                    } catch (Exception e) {
//////                        logger.error("Error creating monitored item for tag {} with nodeId {}: {}", 
//////                            tagId, nodeIdStr, e.getMessage());
//////                    }
//////                }
//////                
//////                if (createRequests.isEmpty()) {
//////                    return false;
//////                }
//////                
//////                // Create monitored items
//////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
//////                    TimestampsToReturn.Both,
//////                    createRequests,
//////                    (item, idx) -> {
//////                        UInteger ch = item.getClientHandle();
//////                        if (ch != null) {
//////                            int handle = ch.intValue();
//////                            String tagId = clientHandleToTagId.get(handle);
//////                            if (tagId != null) {
//////                                groupMonitoredItems.get(groupId).put(tagId, item);
//////                                currentValues.get(groupId).put(tagId, new DataValue(StatusCode.BAD));
//////                                
//////                                // Set value consumer
//////                                item.setValueConsumer((monitoredItem, value) -> {
//////                                    handleDataChange(groupId, tagId, value);
//////                                });
//////                            }
//////                        }
//////                    }
//////                ).get();
//////                
//////                logger.info("Added {} tags to group {} on server {}", items.size(), groupId, serverId);
//////                return true;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error adding tags to monitoring for group {} on server {}: {}", 
//////                    groupId, serverId, e.getMessage());
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Stop monitoring a group
//////     */
//////    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                if (!isGroupMonitored(groupId)) {
//////                    return true; // Already not monitoring
//////                }
//////                
//////                UaSubscription subscription = activeSubscriptions.get(groupId);
//////                if (subscription != null) {
//////                    // Delete all monitored items first
//////                    Map<String, UaMonitoredItem> items = groupMonitoredItems.get(groupId);
//////                    if (items != null && !items.isEmpty()) {
//////                        List<UaMonitoredItem> itemList = new ArrayList<>(items.values());
//////                        subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
//////                    }
//////                    
//////                    // Correct way to delete subscription - delete via subscription manager
//////                    UInteger subscriptionId = subscription.getSubscriptionId();
//////                    clientConfig.getClient(serverId).getSubscriptionManager()
//////                        .deleteSubscription(subscriptionId)
//////                        .get(10, TimeUnit.SECONDS);
//////                    
//////                    // Clean up local state
//////                    activeSubscriptions.remove(groupId);
//////                    groupMonitoredItems.remove(groupId);
//////                    currentValues.remove(groupId);
//////                    
//////                    logger.info("Stopped monitoring group {} on server {}", groupId, serverId);
//////                    return true;
//////                }
//////                return false;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error stopping monitoring for group {} on server {}: {}", 
//////                    groupId, serverId, e.getMessage());
//////                
//////                // Force cleanup
//////                activeSubscriptions.remove(groupId);
//////                groupMonitoredItems.remove(groupId);
//////                currentValues.remove(groupId);
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Update monitoring when group configuration changes
//////     */
//////    public CompletableFuture<Boolean> updateGroupMonitoring(String groupId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                // For now, just restart monitoring
//////                boolean stopped = stopMonitoringGroup(groupId).get(10, TimeUnit.SECONDS);
//////                if (stopped) {
//////                    // We need to get tag information from SubscriptionGroupManager
//////                    // For now, just start basic monitoring
//////                    return startMonitoringGroup(groupId).get(30, TimeUnit.SECONDS);
//////                }
//////                return false;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error updating monitoring for group {} on server {}: {}", 
//////                    groupId, serverId, e.getMessage());
//////                return false;
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Handle data change from monitored item
//////     */
//////    private void handleDataChange(String groupId, String tagId, DataValue dataValue) {
//////        try {
//////            Map<String, DataValue> values = currentValues.get(groupId);
//////            if (values != null) {
//////                values.put(tagId, dataValue);
//////                
//////                // Prepare updates for callbacks
//////                Map<String, DataValue> updates = new HashMap<>();
//////                updates.put(tagId, dataValue);
//////                
//////                // Notify callbacks
//////                notifyDataCallbacks(groupId, updates);
//////                
//////                if (dataValue.getStatusCode().isGood()) {
//////                    logger.debug("Server: {}, Group: {}, Tag: {}, Value: {}", 
//////                        serverId, groupId, tagId, dataValue.getValue().getValue());
//////                } else {
//////                    logger.warn("Server: {}, Group: {}, Tag: {}, ERROR: {}", 
//////                        serverId, groupId, tagId, dataValue.getStatusCode());
//////                    
//////                    Map<String, StatusCode> errors = new HashMap<>();
//////                    errors.put(tagId, dataValue.getStatusCode());
//////                    notifyErrorCallbacks(groupId, errors);
//////                }
//////            }
//////            
//////        } catch (Exception e) {
//////            logger.error("Error handling data change on server {}: {}", serverId, e.getMessage());
//////        }
//////    }
//////    
//////    // =========================================================================
//////    // READ/WRITE METHODS 
//////    // =========================================================================
//////    
//////    /**
//////     * Read a tag value
//////     */
//////    public CompletableFuture<DataValue> readTagAsync(String nodeId) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                OpcUaClient client = clientConfig.getClient(serverId);
//////                if (client == null) {
//////                    logger.error("Client not available for server: {}", serverId);
//////                    return new DataValue(new Variant(null), StatusCode.BAD);
//////                }
//////                
//////                NodeId parsedNodeId = NodeId.parse(nodeId);
//////                return client.readValue(0.0, TimestampsToReturn.Both, parsedNodeId).get(10, TimeUnit.SECONDS);
//////                
//////            } catch (Exception e) {
//////                logger.error("Error reading tag {} on server {}: {}", nodeId, serverId, e.getMessage());
//////                return new DataValue(new Variant(null), StatusCode.BAD);
//////            }
//////        });
//////    }
//////    
//////    /**
//////     * Write a value to a tag
//////     */
//////    public CompletableFuture<StatusCode> writeTagAsync(String nodeId, Object value) {
//////        return CompletableFuture.supplyAsync(() -> {
//////            try {
//////                OpcUaClient client = clientConfig.getClient(serverId);
//////                if (client == null) {
//////                    logger.error("Client not available for server: {}", serverId);
//////                    return StatusCode.BAD;
//////                }
//////                
//////                NodeId parsedNodeId = NodeId.parse(nodeId);
//////                Variant variant = new Variant(value);
//////                
//////                WriteValue writeValue = new WriteValue(
//////                    parsedNodeId,
//////                    AttributeId.Value.uid(),
//////                    null,
//////                    new DataValue(variant, StatusCode.GOOD, DateTime.now(), DateTime.now())
//////                );
//////                
//////                List<WriteValue> writeValues = Collections.singletonList(writeValue);
//////                
//////                // Correct way to write - use write() method which returns WriteResponse
//////                WriteResponse writeResponse = client.write(writeValues).get(10, TimeUnit.SECONDS);
//////                
//////                // Extract status code from response
//////                if (writeResponse != null && writeResponse.getResults() != null && 
//////                    writeResponse.getResults().length > 0) {
//////                    return writeResponse.getResults()[0];
//////                }
//////                
//////                return StatusCode.BAD;
//////                
//////            } catch (Exception e) {
//////                logger.error("Error writing tag {} on server {}: {}", nodeId, serverId, e.getMessage());
//////                return StatusCode.BAD;
//////            }
//////        });
//////    }
//////    
//////    // =========================================================================
//////    // QUERY METHODS
//////    // =========================================================================
//////    
//////    /**
//////     * Get current values for a group
//////     */
//////    public Map<String, DataValue> getCurrentValues(String groupId) {
//////        Map<String, DataValue> values = currentValues.get(groupId);
//////        return values != null ? new HashMap<>(values) : new HashMap<>();
//////    }
//////    
//////    /**
//////     * Check if a group is being monitored
//////     */
//////    public boolean isGroupMonitored(String groupId) {
//////        return activeSubscriptions.containsKey(groupId);
//////    }
//////    
//////    /**
//////     * Get all monitored groups for this server
//////     */
//////    public Set<String> getMonitoredGroups() {
//////        return new HashSet<>(activeSubscriptions.keySet());
//////    }
//////    
//////    /**
//////     * Get subscription for a group
//////     */
//////    public UaSubscription getSubscription(String groupId) {
//////        return activeSubscriptions.get(groupId);
//////    }
//////    
//////    /**
//////     * Get all subscriptions for this server
//////     */
//////    public Map<String, UaSubscription> getAllSubscriptions() {
//////        return new HashMap<>(activeSubscriptions);
//////    }
//////    
//////    // =========================================================================
//////    // CALLBACK METHODS
//////    // =========================================================================
//////    
//////    /**
//////     * Add callback for data updates
//////     */
//////    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
//////        dataCallbacks.add(callback);
//////    }
//////    
//////    /**
//////     * Add callback for error updates
//////     */
//////    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
//////        errorCallbacks.add(callback);
//////    }
//////    
//////    private void notifyDataCallbacks(String groupId, Map<String, DataValue> updates) {
//////        for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
//////            try {
//////                callback.accept(groupId, updates);
//////            } catch (Exception e) {
//////                logger.error("Error in data callback on server {}: {}", serverId, e.getMessage());
//////            }
//////        }
//////    }
//////    
//////    private void notifyErrorCallbacks(String groupId, Map<String, StatusCode> errors) {
//////        for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
//////            try {
//////                callback.accept(groupId, errors);
//////            } catch (Exception e) {
//////                logger.error("Error in error callback on server {}: {}", serverId, e.getMessage());
//////            }
//////        }
//////    }
//////    
//////    // =========================================================================
//////    // UTILITY METHODS
//////    // =========================================================================
//////    
//////    /**
//////     * Get server ID for this monitoring service
//////     */
//////    public String getServerId() {
//////        return serverId;
//////    }
//////    
//////    /**
//////     * Check if client is available for this server
//////     */
//////    public boolean isClientAvailable() {
//////        return clientConfig.getClient(serverId) != null;
//////    }
//////    
//////    /**
//////     * Cleanup resources
//////     */
//////    public void cleanup() {
//////        try {
//////            logger.info("Cleaning up monitoring service for server: {}", serverId);
//////            
//////            // Stop all monitoring
//////            for (String groupId : new ArrayList<>(activeSubscriptions.keySet())) {
//////                stopMonitoringGroup(groupId);
//////            }
//////            
//////            // Shutdown scheduler
//////            scheduler.shutdown();
//////            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
//////                scheduler.shutdownNow();
//////            }
//////            
//////            logger.info("Monitoring service cleaned up for server: {}", serverId);
//////            
//////        } catch (Exception e) {
//////            logger.error("Error during cleanup on server {}: {}", serverId, e.getMessage());
//////            scheduler.shutdownNow();
//////        }
//////    }
//////}
////package com.opc.client.service;
////
////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
////import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
////import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
////import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
////import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
////import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
////import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
////import org.slf4j.Logger;
////import org.slf4j.LoggerFactory;
////import org.springframework.beans.factory.annotation.Autowired;
////import org.springframework.stereotype.Service;
////
////import com.opc.client.config.ErrorHandlerConfiguration;
////import com.opc.client.config.OpcUaClientConfiguration; // ADDED THIS IMPORT
////
//////import java.math.BigDecimal;
////import java.math.BigInteger;
////import java.nio.charset.StandardCharsets;
////import java.time.Instant;
////import java.util.*;
////import java.util.concurrent.CompletableFuture;
////import java.util.concurrent.ConcurrentHashMap;
////import java.util.concurrent.Executors;
////import java.util.concurrent.ScheduledExecutorService;
////import java.util.concurrent.TimeUnit;
////import java.util.concurrent.atomic.AtomicInteger;
////import java.util.function.BiConsumer;
////import java.util.stream.Collectors;
////
////import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;
////import org.eclipse.milo.opcua.stack.core.types.builtin.ExtensionObject;
////import org.eclipse.milo.opcua.stack.core.util.TypeUtil;
////import org.eclipse.milo.opcua.stack.core.BuiltinDataType;
////
////@Service
////public class OpcUaMonitoringService {
////
////    private static final Logger logger = LoggerFactory.getLogger(OpcUaMonitoringService.class);
////
////    private final ErrorHandlerConfiguration.ErrorReportService errorReportService;
////    private final OpcUaClientConfiguration clientConfig; // CHANGED FROM OpcUaClient to OpcUaClientConfiguration
////    private final SubscriptionGroupManager groupManager;
////    private final AtomicInteger clientHandleCounter = new AtomicInteger(1);
////    
////    // In-memory storage for active monitoring
////    private final Map<String, UaSubscription> activeSubscriptions = new ConcurrentHashMap<>();
////    private final Map<String, Map<String, UaMonitoredItem>> groupMonitoredItems = new ConcurrentHashMap<>();
////    private final Map<String, Map<String, DataValue>> currentValues = new ConcurrentHashMap<>();
////    
////    // Callbacks for real-time data updates
////    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
////    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
////    
////    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
////    
////    // ADDED: Map to store OpcUaClient instances per server
////    private final Map<String, OpcUaClient> serverClients = new ConcurrentHashMap<>();
////    
//////    @Autowired
//////    public OpcUaMonitoringService(OpcUaClientConfiguration clientConfig, 
//////                                  SubscriptionGroupManager groupManager, 
//////                                  ErrorHandlerConfiguration.ErrorReportService errorReportService) {
//////        this.clientConfig = clientConfig;
//////        this.groupManager = groupManager;
//////        this.errorReportService = errorReportService;
//////        
//////        // Initialize monitoring after a delay to ensure client is connected
//////        scheduler.schedule(this::initializeMonitoring, 10, TimeUnit.SECONDS);
//////        
//////        scheduler.schedule(() -> {
//////            try {
//////                initializeMonitoring();
//////            } catch (Exception e) {
//////                logger.error("Error in scheduled initialization: {}", e.getMessage());
//////            }
//////        }, 10, TimeUnit.SECONDS);
//////    }
////    
////    @Autowired
////    public OpcUaMonitoringService(OpcUaClientConfiguration clientConfig, 
////                                  SubscriptionGroupManager groupManager, 
////                                  ErrorHandlerConfiguration.ErrorReportService errorReportService) {
////        this.clientConfig = clientConfig;
////        this.groupManager = groupManager;
////        this.errorReportService = errorReportService;
////        
////        // Initialize monitoring after a delay to ensure client is connected
////        scheduler.schedule(() -> {
////            try {
////                initializeMonitoring();
////            } catch (Exception e) {
////                logger.error("Error in scheduled initialization: {}", e.getMessage());
////            }
////        }, 10, TimeUnit.SECONDS);
////    }
////    
//////    private void initializeMonitoring() {
//////        try {
//////            // Check if client is connected
//////            if (serverClients.isEmpty()) {
//////                logger.warn("No OPC UA Clients connected yet, retrying in 5 seconds...");
//////                
//////                // FIXED: Wrap in Runnable
//////                scheduler.schedule(() -> {
//////                    try {
//////                        initializeMonitoring();
//////                    } catch (Exception e) {
//////                        logger.error("Error in retry initialization: {}", e.getMessage());
//////                    }
//////                }, 5, TimeUnit.SECONDS);
//////                return;
//////            }
//////            
//////            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = 
//////                groupManager.getActiveGroups();
//////            
//////            int monitoringCount = 0;
//////            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
//////                SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
//////                if (group.isActive() && !group.getActiveTags().isEmpty()) {
//////                    // Note: This needs serverId, but we don't have it in the group object
//////                    // We need to find which server this group belongs to
//////                    // This is a limitation - groups should have serverId in their configuration
//////                    startMonitoringGroup("unknown", group.getGroupId()).exceptionally(e -> {
//////                        logger.error("Failed to initialize monitoring for group {}: {}", 
//////                                   group.getGroupId(), e.getMessage());
//////                        return false;
//////                    });
//////                    monitoringCount++;
//////                }
//////            }
//////            logger.info("Initialized monitoring for {} active groups", monitoringCount);
//////        } catch (Exception e) {
//////            logger.error("Error initializing monitoring: {}", e.getMessage());
//////        }
//////    }
////    
////    private void initializeMonitoring() {
////        try {
////            // Check if any clients are connected
////            if (serverClients.isEmpty()) {
////                logger.warn("No OPC UA Clients connected yet, retrying in 5 seconds...");
////                
////                scheduler.schedule(() -> {
////                    try {
////                        initializeMonitoring();
////                    } catch (Exception e) {
////                        logger.error("Error in retry initialization: {}", e.getMessage());
////                    }
////                }, 5, TimeUnit.SECONDS);
////                return;
////            }
////            
////            logger.info("Checking for groups to monitor...");
////            
////            // For each connected server, check for active groups
////            for (String serverId : serverClients.keySet()) {
////                try {
////                    // Get groups for this specific server
////                    Map<String, SubscriptionGroupManager.GroupConfiguration> serverGroups = 
////                        groupManager.getGroupsForServer(serverId);
////                    
////                    if (serverGroups != null && !serverGroups.isEmpty()) {
////                        logger.info("Found {} groups for server: {}", serverGroups.size(), serverId);
////                        
////                        for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : serverGroups.entrySet()) {
////                            SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
////                            if (group.isActive() && !group.getActiveTags().isEmpty()) {
////                                logger.info("Starting monitoring for group {} on server {}", 
////                                          group.getGroupId(), serverId);
////                                
////                                startMonitoringGroup(serverId, group.getGroupId()).exceptionally(e -> {
////                                    logger.error("Failed to initialize monitoring for group {} on server {}: {}", 
////                                               group.getGroupId(), serverId, e.getMessage());
////                                    return false;
////                                });
////                            }
////                        }
////                    } else {
////                        logger.info("No groups found for server: {}", serverId);
////                    }
////                } catch (Exception e) {
////                    logger.error("Error checking groups for server {}: {}", serverId, e.getMessage());
////                }
////            }
////            
////        } catch (Exception e) {
////            logger.error("Error initializing monitoring: {}", e.getMessage());
////        }
////    }
////    
////    /**
////     * Debug method to show current state
////     */
////    public void printDebugInfo() {
////        System.out.println("=== OpcUaMonitoringService Debug Info ===");
////        System.out.println("Connected servers in monitoring service: " + serverClients.size());
////        for (Map.Entry<String, OpcUaClient> entry : serverClients.entrySet()) {
////            System.out.println("  - Server: " + entry.getKey() + 
////                             ", Client: " + (entry.getValue() != null ? "Available" : "NULL"));
////        }
////        
////        System.out.println("Active subscriptions: " + activeSubscriptions.size());
////        for (String key : activeSubscriptions.keySet()) {
////            System.out.println("  - " + key);
////        }
////        
////        System.out.println("==========================================");
////    }
////    
////    /**
////     * ADDED: Set client for a specific server
////     * This should be called from your handler when a server connects
////     */
////    public void setClientForServer(String serverId, OpcUaClient client) {
////        serverClients.put(serverId, client);
////        logger.info("Set OPC UA client for server: {}", serverId);
////    }
////    
////    /**
////     * ADDED: Get client for a specific server
////     */
////    private OpcUaClient getClientForServer(String serverId) {
////        OpcUaClient client = serverClients.get(serverId);
////        if (client == null) {
////            // Try to get from clientConfig
////            client = clientConfig.getClient(serverId);
////            if (client != null) {
////                serverClients.put(serverId, client);
////            }
////        }
////        return client;
////    }
////    
////    /**
////     * MODIFIED: Now accepts serverId parameter
////     * Start monitoring a group for a specific server
////     */
////    public CompletableFuture<Boolean> startMonitoringGroup(String serverId, String groupId) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                // Get client for this specific server
////                OpcUaClient client = getClientForServer(serverId);
////                if (client == null) {
////                    logger.error("OPC UA Client is not available for server: {}", serverId);
////                    return false;
////                }
////                
////                // Get group configuration for this server
////                SubscriptionGroupManager.GroupConfiguration groupConfig =
////                    groupManager.getGroupConfiguration(serverId, groupId);
////
////                if (groupConfig == null || !groupConfig.isActive()) {
////                    System.out.println("[" + serverId + "] Group not found or inactive: " + groupId);
////                    return false;
////                }
////
////                List<SubscriptionGroupManager.TagConfiguration> activeTags =
////                    groupConfig.getActiveTags();
////
////                if (activeTags.isEmpty()) {
////                    System.out.println("[" + serverId + "] No active tags in group: " + groupId);
////                    return false;
////                }
////
////                System.out.println("[" + serverId + "] Starting monitoring for group: " + groupId +
////                    " with " + activeTags.size() + " active tags");
////
////                UaSubscription subscription = client.getSubscriptionManager()
////                    .createSubscription(groupConfig.getScanRate())
////                    .get();
////
////                // Use combined key for server-group
////                String serverGroupKey = serverId + ":" + groupId;
////                activeSubscriptions.put(serverGroupKey, subscription);
////                currentValues.put(serverGroupKey, new ConcurrentHashMap<>());
////                groupMonitoredItems.put(serverGroupKey, new ConcurrentHashMap<>());
////
////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////                // Map clientHandle -> tagId so we can resolve returned items reliably
////                Map<Integer, String> clientHandleToTagId = new HashMap<>();
////                // Also map nodeId string -> tagId as a fallback
////                Map<String, String> nodeIdToTagId = new HashMap<>();
////
////                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////                    try {
////                        NodeId nodeId = NodeId.parse(tag.getNodeId());
////
////                        // ReadValueId - attributeId 13 is Value
////                        ReadValueId readValueId = new ReadValueId(
////                            nodeId,
////                            uint(13),
////                            null,
////                            null
////                        );
////
////                        // Give each monitored item a unique client handle
////                        int clientHandle = clientHandleCounter.getAndIncrement();
////
////                        MonitoringParameters parameters = new MonitoringParameters(
////                            uint(clientHandle),             // unique client handle
////                            groupConfig.getScanRate(),      // sampling interval
////                            null,                           // filter, null = default
////                            uint(10),                       // queue size
////                            true                            // discard oldest
////                        );
////
////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////                            readValueId,
////                            MonitoringMode.Reporting,
////                            parameters
////                        );
////
////                        createRequests.add(request);
////                        clientHandleToTagId.put(clientHandle, tag.getTagId());
////                        nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());
////
////                    } catch (Exception e) {
////                        System.err.println("[" + serverId + "] Error creating monitored item for tag: " + tag.getTagName() +
////                            ", nodeId: " + tag.getNodeId() + ", error: " + e.getMessage());
////                    }
////                }
////
////                // Create monitored items. The callback receives each created item; we will
////                // use the client handle from the item to map it back to tagId reliably.
////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
////                    TimestampsToReturn.Both,
////                    createRequests,
////                    (item, idx) -> {
////                        // get client handle (set above in MonitoringParameters)
////                        UInteger ch = item.getClientHandle();
////                        if (ch != null) {
////                            int handle = ch.intValue();
////                            String tagId = clientHandleToTagId.get(handle);
////                            if (tagId != null) {
////                                // register item in our maps
////                                groupMonitoredItems.get(serverGroupKey).put(tagId, item);
////                                currentValues.get(serverGroupKey).put(tagId, new DataValue(StatusCode.BAD));
////                            } else {
////                                // fallback: try mapping by nodeId
////                                try {
////                                    ReadValueId r = item.getReadValueId();
////                                    if (r != null && r.getNodeId() != null) {
////                                        String nid = r.getNodeId().toParseableString();
////                                        String fallbackTag = nodeIdToTagId.get(nid);
////                                        if (fallbackTag != null) {
////                                            groupMonitoredItems.get(serverGroupKey).put(fallbackTag, item);
////                                            currentValues.get(serverGroupKey).put(fallbackTag, new DataValue(StatusCode.BAD));
////                                        } else {
////                                            logger.warn("[" + serverId + "] Could not map monitored item with clientHandle {} or nodeId {}", handle, nid);
////                                        }
////                                    }
////                                } catch (Exception ex) {
////                                    logger.error("[" + serverId + "] Fallback mapping error: {}", ex.getMessage());
////                                }
////                            }
////                        } else {
////                            logger.warn("[" + serverId + "] Monitored item has null client handle, attempting nodeId fallback");
////                            // same fallback by nodeId as above
////                            try {
////                                ReadValueId r = item.getReadValueId();
////                                if (r != null && r.getNodeId() != null) {
////                                    String nid = r.getNodeId().toParseableString();
////                                    String fallbackTag = nodeIdToTagId.get(nid);
////                                    if (fallbackTag != null) {
////                                        groupMonitoredItems.get(serverGroupKey).put(fallbackTag, item);
////                                        currentValues.get(serverGroupKey).put(fallbackTag, new DataValue(StatusCode.BAD));
////                                    } else {
////                                        logger.warn("[" + serverId + "] Could not map monitored item by nodeId {}", nid);
////                                    }
////                                }
////                            } catch (Exception ex) {
////                                logger.error("[" + serverId + "] Fallback mapping error: {}", ex.getMessage());
////                            }
////                        }
////
////                        // set consumer for this item (value changes are routed to onDataValueChange)
////                        item.setValueConsumer(this::onDataValueChange);
////                    }
////                ).get();
////
////                System.out.println("[" + serverId + "] Successfully started monitoring group: " + groupId +
////                    " with " + items.size() + " monitored items");
////                return true;
////
////            } catch (Exception e) {
////                System.err.println("[" + serverId + "] Error starting monitoring for group " + groupId + ": " + e.getMessage());
////                stopMonitoringGroup(serverId, groupId);
////                errorReportService.logError(
////                        "OpcUaMonitoringService",
////                        "MONITORING_START_ERROR",
////                        "Failed to start monitoring group: " + groupId,
////                        e
////                    );
////                return false;
////            }
////        });
////    }
////    
////    /**
////     * MODIFIED: Simple write method that handles all OPC UA data types for specific server
////     */
////    public CompletableFuture<StatusCode> writeTagAsync(String serverId, String nodeId, Object value) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                OpcUaClient client = getClientForServer(serverId);
////                if (client == null) {
////                    logger.error("[" + serverId + "] OPC UA Client is not available");
////                    return StatusCode.BAD;
////                }
////                
////                NodeId parsedNodeId = NodeId.parse(nodeId);
////                
////                // Infer data type from the value
////                String dataType = inferDataTypeFromValue(value);
////                
////                // Use Milo's built-in conversion
////                Variant variant = convertToVariantUsingMilo(value, dataType);
////                
////                // Perform write
////                CompletableFuture<StatusCode> writeFuture = client.writeValue(
////                    parsedNodeId, 
////                    DataValue.valueOnly(variant)
////                );
////                
////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
////                
////                if (status.isGood()) {
////                    logger.info("[" + serverId + "] Write successful - NodeId: {}, Value: {}", nodeId, value);
////                } else {
////                    logger.warn("[" + serverId + "] Write failed - NodeId: {}, Status: {}", nodeId, status);
////                }
////                
////                return status;
////                
////            } catch (Exception e) {
////                logger.error("[" + serverId + "] Write failed for nodeId: {}", nodeId, e);
////                return StatusCode.BAD;
////            }
////        });
////    }
////    
////    private String inferDataTypeFromValue(Object value) {
////        if (value instanceof Integer) {
////            return "int32";
////        } else if (value instanceof Long) {
////            return "int64";
////        } else if (value instanceof Float) {
////            return "float";
////        } else if (value instanceof Double) {
////            return "double";
////        } else if (value instanceof Boolean) {
////            return "boolean";
////        } else if (value instanceof String) {
////            return "string";
////        } else {
////            return "string"; // default fallback
////        }
////    }
////    
////    /**
////     * MODIFIED: Read tag from specific server
////     */
////    public CompletableFuture<DataValue> readTagAsync(String serverId, String nodeId) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                OpcUaClient client = getClientForServer(serverId);
////                if (client == null) {
////                    logger.error("[" + serverId + "] OPC UA Client is not available");
////                    return new DataValue(new Variant(null), StatusCode.BAD);
////                }
////                
////                NodeId parsedNodeId = NodeId.parse(nodeId);
////                
////                // Perform read using Milo client
////                CompletableFuture<DataValue> readFuture = client.readValue(
////                    0.0, 
////                    TimestampsToReturn.Both, 
////                    parsedNodeId
////                );
////                
////                DataValue dataValue = readFuture.get(10, TimeUnit.SECONDS);
////                
////                if (dataValue.getStatusCode().isGood()) {
////                    logger.info("[" + serverId + "] Read successful - NodeId: {}, Value: {}", nodeId, dataValue.getValue());
////                } else {
////                    logger.warn("[" + serverId + "] Read failed - NodeId: {}, Status: {}", nodeId, dataValue.getStatusCode());
////                }
////                
////                return dataValue;
////                
////            } catch (Exception e) {
////                logger.error("[" + serverId + "] Read failed for nodeId: {}", nodeId, e);
////                // Return a bad DataValue in case of exception
////                return new DataValue(new Variant(null), StatusCode.BAD);
////            }
////        });
////    }
////
////    /**
////     * Enhanced conversion using Milo's built-in capabilities
////     */
////    private Variant convertToVariantUsingMilo(Object value, String dataType) {
////        if (value == null) {
////            return new Variant(null);
////        }
////        
////        try {
////            String stringValue = value.toString().trim();
////            
////            if (stringValue.isEmpty()) {
////                return new Variant(null);
////            }
////
////            switch (dataType.toLowerCase()) {
////                case "boolean":
////                case "bool":
////                    return new Variant(Boolean.parseBoolean(stringValue));
////                    
////                case "sbyte":
////                case "int8":
////                    return new Variant(Byte.parseByte(stringValue));
////                    
////                case "byte":
////                case "uint8":
////                    return new Variant(UByte.valueOf(Integer.parseInt(stringValue)));
////                    
////                case "int16":
////                case "short":
////                    return new Variant(Short.parseShort(stringValue));
////                    
////                case "uint16":
////                    return new Variant(UShort.valueOf(Integer.parseInt(stringValue)));
////                    
////                case "int32":
////                case "int":
////                    return new Variant(Integer.parseInt(stringValue));
////                    
////                case "uint32":
////                    return new Variant(UInteger.valueOf(Long.parseLong(stringValue)));
////                    
////                case "int64":
////                case "long":
////                    return new Variant(Long.parseLong(stringValue));
////                    
////                case "uint64":
////                    return new Variant(ULong.valueOf(new BigInteger(stringValue)));
////                    
////                case "float":
////                case "single":
////                    return new Variant(Float.parseFloat(stringValue));
////                    
////                case "double":
////                    return new Variant(Double.parseDouble(stringValue));
////                    
////                case "string":
////                    return new Variant(stringValue);
////                    
////                case "datetime":
////                    try {
////                        Instant instant = Instant.parse(stringValue);
////                        // CORRECTED: Use MILO's DateTime type
////                        DateTime dateTime = new DateTime(instant.toEpochMilli());
////                        return new Variant(dateTime);
////                    } catch (Exception e) {
////                        try {
////                            long millis = Long.parseLong(stringValue);
////                            DateTime dateTime = new DateTime(millis);
////                            return new Variant(dateTime);
////                        } catch (Exception e2) {
////                            throw new IllegalArgumentException(
////                                "Invalid DateTime format. Use ISO format (e.g., 2023-12-01T10:30:00Z) or milliseconds");
////                        }
////                    }
////                    
////                case "bytestring":
////                    // Milo can handle byte arrays directly
////                    if (stringValue.startsWith("0x")) {
////                        String hex = stringValue.substring(2);
////                        byte[] bytes = hexStringToByteArray(hex);
////                        return new Variant(bytes);
////                    } else {
////                        return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
////                    }
////                        
////                default:
////                    // For unknown types, let Milo handle the conversion
////                    logger.warn("Unknown data type: {}, using automatic conversion", dataType);
////                    return new Variant(value);
////            }
////            
////        } catch (Exception e) {
////            logger.warn("Conversion failed for value: {}, dataType: {}, error: {}", 
////                       value, dataType, e.getMessage());
////            // Fallback: let Milo try automatic conversion
////            return new Variant(value);
////        }
////    }
////    
////    // Helper method for hex conversion
////    private static byte[] hexStringToByteArray(String hex) {
////        int len = hex.length();
////        byte[] data = new byte[len / 2];
////        for (int i = 0; i < len; i += 2) {
////            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
////                                 + Character.digit(hex.charAt(i+1), 16));
////        }
////        return data;
////    }
////
////    /**
////     * MODIFIED: Stop monitoring a group for specific server
////     */
////    public CompletableFuture<Boolean> stopMonitoringGroup(String serverId, String groupId) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                String serverGroupKey = serverId + ":" + groupId;
////                UaSubscription subscription = activeSubscriptions.get(serverGroupKey);
////                if (subscription != null) {
////                    return deleteSubscription(serverId, serverGroupKey);
////                }
////                return true; // Already not monitoring
////            } catch (Exception e) {
////                logger.error("[" + serverId + "] Error stopping monitoring for group {}: {}", groupId, e.getMessage());
////                return false;
////            }
////        });
////    }
////    
////    /**
////     * MODIFIED: Update monitoring when group configuration changes for specific server
////     */
////    public CompletableFuture<Boolean> updateGroupMonitoring(String serverId, String groupId) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
////                
////                // If group doesn't exist or is inactive, stop monitoring
////                if (config == null || !config.isActive()) {
////                    return stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
////                }
////                
////                // If group is active but not monitored, start monitoring
////                if (!isGroupMonitored(serverId, groupId)) {
////                    return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
////                }
////                
////                // Group is active and monitored - check if we need to update monitored items
////                List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
////                Set<String> currentActiveTagIds = activeTags.stream()
////                    .map(SubscriptionGroupManager.TagConfiguration::getTagId)
////                    .collect(Collectors.toSet());
////                
////                String serverGroupKey = serverId + ":" + groupId;
////                Set<String> monitoredTagIds = groupMonitoredItems.containsKey(serverGroupKey) ?
////                    new HashSet<>(groupMonitoredItems.get(serverGroupKey).keySet()) : new HashSet<>();
////                
////                // If no changes needed, return success
////                if (currentActiveTagIds.equals(monitoredTagIds)) {
////                    return true;
////                }
////                
////                // Tags have changed - restart monitoring
////                logger.info("[" + serverId + "] Group {} tag configuration changed. Restarting monitoring...", groupId);
////                boolean stopped = stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
////                if (stopped && !activeTags.isEmpty()) {
////                    return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
////                }
////                return stopped;
////                
////            } catch (Exception e) {
////                logger.error("[" + serverId + "] Error updating group monitoring for {}: {}", groupId, e.getMessage());
////                return false;
////            }
////        });
////    }
////    
////    /**
////     * MODIFIED: Properly delete a subscription for specific server
////     */
////    private boolean deleteSubscription(String serverId, String serverGroupKey) {
////        try {
////            UaSubscription subscription = activeSubscriptions.get(serverGroupKey);
////            if (subscription != null) {
////                // Delete all monitored items first
////                Map<String, UaMonitoredItem> items = groupMonitoredItems.get(serverGroupKey);
////                if (items != null && !items.isEmpty()) {
////                    List<UaMonitoredItem> itemList = new ArrayList<>(items.values());
////                    subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
////                }
////                
////                // Then delete the subscription using its ID
////                UInteger subscriptionId = subscription.getSubscriptionId();
////                
////                // Get client for this server
////                OpcUaClient client = getClientForServer(serverId);
////                if (client != null) {
////                    client.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
////                }
////                
////                // Clean up local state
////                activeSubscriptions.remove(serverGroupKey);
////                groupMonitoredItems.remove(serverGroupKey);
////                currentValues.remove(serverGroupKey);
////                
////                logger.info("[" + serverId + "] Successfully stopped monitoring group: {}", serverGroupKey);
////                return true;
////            }
////            return false;
////        } catch (Exception e) {
////            logger.error("[" + serverId + "] Error deleting subscription for group {}: {}", serverGroupKey, e.getMessage());
////            // Force cleanup
////            activeSubscriptions.remove(serverGroupKey);
////            groupMonitoredItems.remove(serverGroupKey);
////            currentValues.remove(serverGroupKey);
////            return false;
////        }
////    }
////    
////    /**
////     * Handle data value changes from monitored items
////     */
////    private void onDataValueChange(UaMonitoredItem item, DataValue value) {
////        for (Map.Entry<String, Map<String, UaMonitoredItem>> groupEntry : groupMonitoredItems.entrySet()) {
////            String serverGroupKey = groupEntry.getKey();
////            Map<String, UaMonitoredItem> tagItems = groupEntry.getValue();
////            
////            for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
////                if (tagEntry.getValue() == item) {
////                    String tagId = tagEntry.getKey();
////                    
////                    if (currentValues.containsKey(serverGroupKey)) {
////                        currentValues.get(serverGroupKey).put(tagId, value);
////                    }
////                    
////                    // Extract serverId from key
////                    String serverId = serverGroupKey.split(":")[0];
////                    String groupId = serverGroupKey.split(":")[1];
////                    
////                    // Create a serializable DataValue
////                    DataValue serializableDataValue = createSerializableDataValue(value);
////                    Map<String, DataValue> groupUpdate = new HashMap<>();
////                    groupUpdate.put(tagId, serializableDataValue);
////                    
////                    notifyDataCallbacks(serverId, groupId, groupUpdate);
////                    
////                    if (value.getStatusCode().isGood()) {
////                        Object val = value.getValue().getValue();
////                        logger.debug("[" + serverId + "] Group: {}, Tag: {}, Value: {}", groupId, tagId, val);
////                    } else {
////                        logger.warn("[" + serverId + "] Group: {}, Tag: {}, ERROR: {}", groupId, tagId, value.getStatusCode());
////                        notifyErrorCallbacks(serverId, groupId, Map.of(tagId, value.getStatusCode()));
////                    }
////                    break;
////                }
////            }
////        }
////    }
////
////    /**
////     * Create a DataValue with serializable types using the correct constructor
////     */
////    private DataValue createSerializableDataValue(DataValue originalValue) {
////        if (originalValue == null) {
////            return null;
////        }
////        
////        Variant originalVariant = originalValue.getValue();
////        if (originalVariant == null) {
////            return originalValue;
////        }
////        
////        Object originalValueObject = originalVariant.getValue();
////        Object serializableValue = convertToSerializableValue(originalValueObject);
////        
////        // Create a new Variant with the serializable value
////        Variant serializableVariant = new Variant(serializableValue);
////        
////        // Use the correct DataValue constructor
////        return new DataValue(
////            serializableVariant,
////            originalValue.getStatusCode(),
////            originalValue.getSourceTime(),
////            originalValue.getServerTime()
////            // The picoseconds parameters are optional in most DataValue constructors
////        );
////    }
////
////    /**
////     * Convert OPC UA specific types to serializable Java types
////     */
////    private Object convertToSerializableValue(Object value) {
////        if (value == null) {
////            return null;
////        }
////        
////        // Handle DateTime -> String conversion
////        if (value instanceof DateTime) {
////            DateTime dateTime = (DateTime) value;
////            if (dateTime.getJavaInstant() != null) {
////                return dateTime.getJavaInstant().toString(); // Convert to ISO string
////            }
////            return null;
////        }
////        
////        // Handle unsigned integer types -> String or Long
////        if (value instanceof UByte) {
////            return ((UByte) value).longValue(); // Convert to long
////        }
////        else if (value instanceof UShort) {
////            return ((UShort) value).intValue(); // Convert to int
////        }
////        else if (value instanceof UInteger) {
////            return ((UInteger) value).longValue(); // Convert to long
////        }
////        else if (value instanceof ULong) {
////            return ((ULong) value).toBigInteger().toString(); // Convert to string for large numbers
////        }
////        
////        // For other types, return as-is (String, Integer, Double, Boolean, etc.)
////        return value;
////    }
////
////    /**
////     * MODIFIED: Get current values for a group on specific server
////     */
////    public Map<String, DataValue> getCurrentValues(String serverId, String groupId) {
////        String serverGroupKey = serverId + ":" + groupId;
////        Map<String, DataValue> values = currentValues.get(serverGroupKey);
////        return values != null ? new HashMap<>(values) : new HashMap<>();
////    }
////    
////    /**
////     * MODIFIED: Get current value for a specific tag on specific server
////     */
////    public Optional<DataValue> getCurrentValue(String serverId, String groupId, String tagId) {
////        String serverGroupKey = serverId + ":" + groupId;
////        Map<String, DataValue> groupValues = currentValues.get(serverGroupKey);
////        return groupValues != null ? Optional.ofNullable(groupValues.get(tagId)) : Optional.empty();
////    }
////    
////    /**
////     * MODIFIED: Check if a group is being monitored for specific server
////     */
////    public boolean isGroupMonitored(String serverId, String groupId) {
////        String serverGroupKey = serverId + ":" + groupId;
////        return activeSubscriptions.containsKey(serverGroupKey);
////    }
////    
////    /**
////     * MODIFIED: Get all monitored groups for all servers
////     */
////    public Set<String> getMonitoredGroups() {
////        return new HashSet<>(activeSubscriptions.keySet());
////    }
////    
////    /**
////     * MODIFIED: Get monitored groups for specific server
////     */
////    public Set<String> getMonitoredGroups(String serverId) {
////        Set<String> result = new HashSet<>();
////        for (String key : activeSubscriptions.keySet()) {
////            if (key.startsWith(serverId + ":")) {
////                result.add(key.split(":")[1]); // Extract groupId
////            }
////        }
////        return result;
////    }
////    
////    /**
////     * MODIFIED: Add callback for data updates
////     */
////    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
////        dataCallbacks.add(callback);
////    }
////    
////    /**
////     * MODIFIED: Add callback for error updates
////     */
////    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
////        errorCallbacks.add(callback);
////    }
////    
////    private void notifyDataCallbacks(String serverId, String groupId, Map<String, DataValue> updates) {
////        for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
////            try {
////                callback.accept(serverId + ":" + groupId, updates);
////            } catch (Exception e) {
////                logger.error("Error in data callback: {}", e.getMessage());
////            }
////        }
////    }
////    
////    private void notifyErrorCallbacks(String serverId, String groupId, Map<String, StatusCode> errors) {
////        for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
////            try {
////                callback.accept(serverId + ":" + groupId, errors);
////            } catch (Exception e) {
////                logger.error("Error in error callback: {}", e.getMessage());
////            }
////        }
////    }
////    
////    /**
////     * Cleanup on shutdown
////     */
////    public void shutdown() {
////        try {
////            logger.info("Shutting down monitoring service...");
////            List<CompletableFuture<Boolean>> shutdownFutures = new ArrayList<>();
////            for (String serverGroupKey : new ArrayList<>(activeSubscriptions.keySet())) {
////                String[] parts = serverGroupKey.split(":");
////                if (parts.length == 2) {
////                    shutdownFutures.add(stopMonitoringGroup(parts[0], parts[1]));
////                }
////            }
////            
////            CompletableFuture.allOf(shutdownFutures.toArray(new CompletableFuture[0]))
////                .get(10, TimeUnit.SECONDS);
////            
////            scheduler.shutdown();
////            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
////                scheduler.shutdownNow();
////            }
////            logger.info("Monitoring service shutdown completed");
////        } catch (Exception e) {
////            logger.error("Error during monitoring service shutdown: {}", e.getMessage());
////            scheduler.shutdownNow();
////        }
////    }
////
////    /**
////     * KEPT FOR BACKWARD COMPATIBILITY - Deprecated single server methods
////     * Use these only if you have a single server setup
////     */
////    @Deprecated
////    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
////        // Default to first server if available
////        if (!serverClients.isEmpty()) {
////            String firstServerId = serverClients.keySet().iterator().next();
////            return startMonitoringGroup(firstServerId, groupId);
////        }
////        return CompletableFuture.completedFuture(false);
////    }
////    
////    @Deprecated
////    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
////        if (!serverClients.isEmpty()) {
////            String firstServerId = serverClients.keySet().iterator().next();
////            return stopMonitoringGroup(firstServerId, groupId);
////        }
////        return CompletableFuture.completedFuture(false);
////    }
////    
////    @Deprecated
////    public CompletableFuture<DataValue> readTagAsync(String nodeId) {
////        if (!serverClients.isEmpty()) {
////            String firstServerId = serverClients.keySet().iterator().next();
////            return readTagAsync(firstServerId, nodeId);
////        }
////        return CompletableFuture.completedFuture(new DataValue(new Variant(null), StatusCode.BAD));
////    }
////    
////    @Deprecated
////    public CompletableFuture<StatusCode> writeTagAsync(String nodeId, Object value) {
////        if (!serverClients.isEmpty()) {
////            String firstServerId = serverClients.keySet().iterator().next();
////            return writeTagAsync(firstServerId, nodeId, value);
////        }
////        return CompletableFuture.completedFuture(StatusCode.BAD);
////    }
////}
//
//package com.opc.client.service;
//
//import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
//import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
//import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
//import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
//import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
//import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Lazy;
//import org.springframework.stereotype.Service;
//
//import com.opc.client.config.ErrorHandlerConfiguration;
//import com.opc.client.config.OpcUaClientConfiguration;
//
//import java.math.BigInteger;
//import java.nio.charset.StandardCharsets;
//import java.time.Instant;
//import java.util.*;
//import java.util.concurrent.CompletableFuture;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.Executors;
//import java.util.concurrent.ScheduledExecutorService;
//import java.util.concurrent.TimeUnit;
//import java.util.concurrent.atomic.AtomicInteger;
//import java.util.function.BiConsumer;
//import java.util.stream.Collectors;
//
//import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;
//
//@Service
//public class OpcUaMonitoringService {
//
//    private static final Logger logger = LoggerFactory.getLogger(OpcUaMonitoringService.class);
//
//    private final ErrorHandlerConfiguration.ErrorReportService errorReportService;
//    private final OpcUaClientConfiguration clientConfig;
//    private final SubscriptionGroupManager groupManager;
//    private final AtomicInteger clientHandleCounter = new AtomicInteger(1);
//    
//    // Multi-server support: serverId -> groupId -> Subscription
//    private final Map<String, Map<String, UaSubscription>> serverActiveSubscriptions = new ConcurrentHashMap<>();
//    private final Map<String, Map<String, Map<String, UaMonitoredItem>>> serverGroupMonitoredItems = new ConcurrentHashMap<>();
//    private final Map<String, Map<String, Map<String, DataValue>>> serverCurrentValues = new ConcurrentHashMap<>();
//    
//    // Callbacks for real-time data updates
//    private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
//    private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();
//    
//    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
//    
//    @Autowired
//    public OpcUaMonitoringService(OpcUaClientConfiguration clientConfig, 
//                                  @Lazy SubscriptionGroupManager groupManager, 
//                                  ErrorHandlerConfiguration.ErrorReportService errorReportService) {
//        this.clientConfig = clientConfig;
//        this.groupManager = groupManager;
//        this.errorReportService = errorReportService;
//        
//        logger.info("OPC UA Monitoring Service initialized with multi-server support");
//        
//        // Initialize monitoring after a delay to ensure client is connected
//        scheduler.schedule(() -> {
//            try {
//                initializeMonitoring();
//            } catch (Exception e) {
//                logger.error("Error in scheduled initialization: {}", e.getMessage(), e);
//            }
//        }, 15, TimeUnit.SECONDS); // Increased delay to ensure all services are ready
//    }
//    
//    /**
//     * Initialize monitoring for all active groups on all servers
//     */
//    private void initializeMonitoring() {
//        try {
//            logger.info("Starting monitoring initialization...");
//            
//            // Get all connected clients
//            Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
//            
//            if (connectedClients.isEmpty()) {
//                logger.warn("No OPC UA Clients connected yet, will retry in 30 seconds...");
//                scheduler.schedule(this::initializeMonitoring, 30, TimeUnit.SECONDS);
//                return;
//            }
//            
//            int totalMonitoringCount = 0;
//            
//            // For each connected server
//            for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
//                String serverId = entry.getKey();
//                OpcUaClient client = entry.getValue();
//                
//                try {
////                    if (client != null && client.isConnected()) {
//                	if (client != null) {
//
//                        // Get all groups for this server
//                        Map<String, SubscriptionGroupManager.GroupConfiguration> serverGroups = 
//                            groupManager.getGroupsForServer(serverId);
//                        
//                        if (serverGroups != null && !serverGroups.isEmpty()) {
//                            int serverMonitoringCount = 0;
//                            
//                            for (SubscriptionGroupManager.GroupConfiguration group : serverGroups.values()) {
//                                if (group.isActive() && !group.getActiveTags().isEmpty()) {
//                                    logger.info("Auto-starting monitoring for group {} on server {}", 
//                                              group.getGroupId(), serverId);
//                                    
//                                    startMonitoringGroup(serverId, group.getGroupId())
//                                        .exceptionally(e -> {
//                                            logger.error("Failed to auto-start monitoring for group {} on server {}: {}", 
//                                                       group.getGroupId(), serverId, e.getMessage());
//                                            return false;
//                                        });
//                                    
//                                    serverMonitoringCount++;
//                                    totalMonitoringCount++;
//                                    
//                                    // Small delay between groups
//                                    Thread.sleep(100);
//                                }
//                            }
//                            
//                            logger.info("Initialized monitoring for {} groups on server {}", 
//                                       serverMonitoringCount, serverId);
//                        }
//                    } else {
//                        logger.warn("Client for server {} is not connected", serverId);
//                    }
//                } catch (Exception e) {
//                    logger.error("Error initializing monitoring for server {}: {}", serverId, e.getMessage(), e);
//                }
//            }
//            
//            logger.info("Monitoring initialization completed. Started monitoring for {} groups across {} servers", 
//                       totalMonitoringCount, connectedClients.size());
//            
//        } catch (Exception e) {
//            logger.error("Error in monitoring initialization: {}", e.getMessage(), e);
//            
//            // Retry with exponential backoff
//            try {
//                int retryCount = 0;
//                while (retryCount < 5) {
//                    retryCount++;
//                    long delay = (long) Math.pow(2, retryCount) * 30; // 60, 120, 240, 480, 960 seconds
//                    logger.info("Scheduling retry {} in {} seconds", retryCount, delay);
//                    scheduler.schedule(this::initializeMonitoring, delay, TimeUnit.SECONDS);
//                    break;
//                }
//            } catch (Exception retryError) {
//                logger.error("Failed to schedule retry: {}", retryError.getMessage());
//            }
//        }
//    }
//    
//    /**
//     * Start monitoring a group on a specific server
//     */
////    public CompletableFuture<Boolean> startMonitoringGroup(String serverId, String groupId) {
////        return CompletableFuture.supplyAsync(() -> {
////            long startTime = System.currentTimeMillis();
////            
////            try {
////                logger.info("[{}] Starting monitoring for group: {}", serverId, groupId);
////                
////                // Get client for this server
////                OpcUaClient client = clientConfig.getClient(serverId);
////                if (client == null) {
////                    logger.error("[{}] OPC UA Client is not available for server", serverId);
////                    throw new IllegalStateException("OPC UA Client is not available for server: " + serverId);
////                }
////                
////                // Check if client is connected
////                if (!client.isConnected()) {
////                    logger.error("[{}] OPC UA Client is not connected", serverId);
////                    throw new IllegalStateException("OPC UA Client is not connected for server: " + serverId);
////                }
////                
////                // Get group configuration
////                SubscriptionGroupManager.GroupConfiguration groupConfig = 
////                    groupManager.getGroupConfiguration(serverId, groupId);
////
////                if (groupConfig == null) {
////                    logger.error("[{}] Group configuration not found: {}", serverId, groupId);
////                    throw new IllegalArgumentException("Group configuration not found: " + groupId);
////                }
////                
////                if (!groupConfig.isActive()) {
////                    logger.warn("[{}] Group is not active: {}", serverId, groupId);
////                    return false; // Not an error, just not active
////                }
////
////                List<SubscriptionGroupManager.TagConfiguration> activeTags = groupConfig.getActiveTags();
////
////                if (activeTags.isEmpty()) {
////                    logger.warn("[{}] No active tags in group: {}", serverId, groupId);
////                    return false; // Not an error, just no tags to monitor
////                }
////
////                logger.info("[{}] Creating subscription for group {} with {} active tags", 
////                          serverId, groupId, activeTags.size());
////
////                // Create subscription
////                UaSubscription subscription = client.getSubscriptionManager()
////                    .createSubscription(groupConfig.getScanRate())
////                    .get(30, TimeUnit.SECONDS); // Increased timeout
////
////                // Initialize server maps if needed
////                serverActiveSubscriptions.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
////                    .put(groupId, subscription);
////                
////                serverCurrentValues.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
////                    .computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());
////                
////                serverGroupMonitoredItems.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
////                    .computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());
////
////                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
////                Map<Integer, String> clientHandleToTagId = new HashMap<>();
////                Map<String, String> nodeIdToTagId = new HashMap<>();
////
////                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
////                    try {
////                        NodeId nodeId = NodeId.parse(tag.getNodeId());
////
////                        ReadValueId readValueId = new ReadValueId(
////                            nodeId,
////                            uint(13), // attributeId 13 = Value
////                            null,
////                            null
////                        );
////
////                        int clientHandle = clientHandleCounter.getAndIncrement();
////
////                        MonitoringParameters parameters = new MonitoringParameters(
////                            uint(clientHandle),
////                            groupConfig.getScanRate(),
////                            null, // filter
////                            uint(10), // queue size
////                            true // discard oldest
////                        );
////
////                        MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
////                            readValueId,
////                            MonitoringMode.Reporting,
////                            parameters
////                        );
////
////                        createRequests.add(request);
////                        clientHandleToTagId.put(clientHandle, tag.getTagId());
////                        nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());
////
////                    } catch (Exception e) {
////                        logger.error("[{}] Error creating monitored item for tag {} (nodeId: {}): {}", 
////                                   serverId, tag.getTagName(), tag.getNodeId(), e.getMessage());
////                        // Continue with other tags
////                    }
////                }
////
////                if (createRequests.isEmpty()) {
////                    logger.error("[{}] No valid create requests for group {}", serverId, groupId);
////                    // Clean up subscription
////                    subscription.delete().get(10, TimeUnit.SECONDS);
////                    cleanupServerGroupResources(serverId, groupId);
////                    return false;
////                }
////
////                // Create monitored items
////                List<UaMonitoredItem> items = subscription.createMonitoredItems(
////                    TimestampsToReturn.Both,
////                    createRequests,
////                    (item, idx) -> {
////                        try {
////                            UInteger ch = item.getClientHandle();
////                            if (ch != null) {
////                                int handle = ch.intValue();
////                                String tagId = clientHandleToTagId.get(handle);
////                                
////                                if (tagId != null) {
////                                    // Register item
////                                    serverGroupMonitoredItems.get(serverId).get(groupId).put(tagId, item);
////                                    serverCurrentValues.get(serverId).get(groupId).put(tagId, new DataValue(StatusCode.BAD));
////                                } else {
////                                    // Fallback by nodeId
////                                    try {
////                                        ReadValueId r = item.getReadValueId();
////                                        if (r != null && r.getNodeId() != null) {
////                                            String nid = r.getNodeId().toParseableString();
////                                            String fallbackTag = nodeIdToTagId.get(nid);
////                                            if (fallbackTag != null) {
////                                                serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
////                                                serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
////                                            } else {
////                                                logger.warn("[{}] Could not map monitored item with clientHandle {} or nodeId {}", 
////                                                          serverId, handle, nid);
////                                            }
////                                        }
////                                    } catch (Exception ex) {
////                                        logger.error("[{}] Fallback mapping error: {}", serverId, ex.getMessage());
////                                    }
////                                }
////                            } else {
////                                logger.warn("[{}] Monitored item has null client handle", serverId);
////                                // Try fallback by nodeId
////                                try {
////                                    ReadValueId r = item.getReadValueId();
////                                    if (r != null && r.getNodeId() != null) {
////                                        String nid = r.getNodeId().toParseableString();
////                                        String fallbackTag = nodeIdToTagId.get(nid);
////                                        if (fallbackTag != null) {
////                                            serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
////                                            serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
////                                        }
////                                    }
////                                } catch (Exception ex) {
////                                    logger.error("[{}] Fallback mapping error for null handle: {}", serverId, ex.getMessage());
////                                }
////                            }
////
////                            // Set value consumer
////                            item.setValueConsumer((item1, value) -> onDataValueChange(serverId, groupId, item1, value));
////                            
////                        } catch (Exception e) {
////                            logger.error("[{}] Error in monitored item callback: {}", serverId, e.getMessage());
////                        }
////                    }
////                ).get(30, TimeUnit.SECONDS); // Increased timeout
////
////                logger.info("[{}] Successfully started monitoring group {} with {} monitored items (took {} ms)", 
////                          serverId, groupId, items.size(), System.currentTimeMillis() - startTime);
////                
////                // Perform initial read for all tags
////                scheduler.schedule(() -> {
////                    try {
////                        performInitialReads(serverId, groupId, items);
////                    } catch (Exception e) {
////                        logger.warn("[{}] Error during initial reads for group {}: {}", serverId, groupId, e.getMessage());
////                    }
////                }, 2, TimeUnit.SECONDS);
////                
////                return true;
////
////            } catch (Exception e) {
////                logger.error("[{}] Error starting monitoring for group {}: {}", serverId, groupId, e.getMessage(), e);
////                
////                // Clean up any partially created resources
////                cleanupServerGroupResources(serverId, groupId);
////                
////                // Log error
////                Map<String, Object> context = new HashMap<>();
////                context.put("serverId", serverId);
////                context.put("groupId", groupId);
////                context.put("durationMs", System.currentTimeMillis() - startTime);
////                
////                errorReportService.logError(
////                    "OpcUaMonitoringService",
////                    "MONITORING_START_ERROR",
////                    "Failed to start monitoring group: " + groupId + " on server: " + serverId,
////                    e,
////                    context
////                );
////                
////                return false;
////            }
////        });
////    }
////
//    
//    public CompletableFuture<Boolean> startMonitoringGroup(String serverId, String groupId) {
//        return CompletableFuture.supplyAsync(() -> {
//            try {
//
//                OpcUaClient client = clientConfig.getClient(serverId);
//                if (client == null) {
//                    logger.error("[{}] OPC UA Client is not available", serverId);
//                    return false;
//                }
//
//                SubscriptionGroupManager.GroupConfiguration groupConfig =
//                    groupManager.getGroupConfiguration(serverId, groupId);
//
//                if (groupConfig == null || !groupConfig.isActive()) {
//                    logger.warn("[{}] Group not found or inactive: {}", serverId, groupId);
//                    return false;
//                }
//
//                List<SubscriptionGroupManager.TagConfiguration> activeTags =
//                    groupConfig.getActiveTags();
//
//                if (activeTags.isEmpty()) {
//                    logger.warn("[{}] No active tags in group {}", serverId, groupId);
//                    return false;
//                }
//
//                UaSubscription subscription = client.getSubscriptionManager()
//                    .createSubscription(groupConfig.getScanRate())
//                    .get();
//
//                serverActiveSubscriptions
//                    .computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
//                    .put(groupId, subscription);
//
//                serverCurrentValues
//                    .computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
//                    .put(groupId, new ConcurrentHashMap<>());
//
//                serverGroupMonitoredItems
//                    .computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
//                    .put(groupId, new ConcurrentHashMap<>());
//
//                List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
//                Map<Integer, String> clientHandleToTagId = new HashMap<>();
//                Map<String, String> nodeIdToTagId = new HashMap<>();
//
//                for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
//                    try {
//                        NodeId nodeId = NodeId.parse(tag.getNodeId());
//
//                        ReadValueId readValueId = new ReadValueId(
//                            nodeId,
//                            uint(13), // Value
//                            null,
//                            null
//                        );
//
//                        int clientHandle = clientHandleCounter.getAndIncrement();
//
//                        MonitoringParameters parameters = new MonitoringParameters(
//                            uint(clientHandle),
//                            groupConfig.getScanRate(),
//                            null,
//                            uint(10),
//                            true
//                        );
//
//                        MonitoredItemCreateRequest request =
//                            new MonitoredItemCreateRequest(
//                                readValueId,
//                                MonitoringMode.Reporting,
//                                parameters
//                            );
//
//                        createRequests.add(request);
//                        clientHandleToTagId.put(clientHandle, tag.getTagId());
//                        nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());
//
//                    } catch (Exception e) {
//                        logger.error(
//                            "[{}] Error creating monitored item for tag {}",
//                            serverId, tag.getTagName(), e
//                        );
//                    }
//                }
//
//                List<UaMonitoredItem> items = subscription.createMonitoredItems(
//                    TimestampsToReturn.Both,
//                    createRequests,
//                    (item, idx) -> {
//
//                        UInteger ch = item.getClientHandle();
//                        if (ch != null) {
//                            String tagId = clientHandleToTagId.get(ch.intValue());
//
//                            if (tagId != null) {
//                                serverGroupMonitoredItems
//                                    .get(serverId).get(groupId)
//                                    .put(tagId, item);
//
//                                serverCurrentValues
//                                    .get(serverId).get(groupId)
//                                    .put(tagId, new DataValue(StatusCode.BAD));
//                            }
//                        }
//
//                        item.setValueConsumer(
//                            (i, v) -> onDataValueChange(serverId, groupId, i, v)
//                        );
//                    }
//                ).get();
//
//                logger.info(
//                    "[{}] Monitoring started for group {} with {} items",
//                    serverId, groupId, items.size()
//                );
//
//                return true;
//
//            } catch (Exception e) {
//                logger.error(
//                    "[{}] Error starting monitoring for group {}",
//                    serverId, groupId, e
//                );
//                stopMonitoringGroup(serverId, groupId);
//                return false;
//            }
//        });
//    }
//
//    
//    /**
//     * Perform initial reads for all monitored items
//     */
////    private void performInitialReads(String serverId, String groupId, List<UaMonitoredItem> items) {
////        try {
////            logger.debug("[{}] Performing initial reads for group {}", serverId, groupId);
////            
////            for (UaMonitoredItem item : items) {
////                try {
////                    CompletableFuture<DataValue> readFuture = item.readValue();
////                    DataValue value = readFuture.get(5, TimeUnit.SECONDS);
////                    
////                    // Update current values
////                    onDataValueChange(serverId, groupId, item, value);
////                    
////                } catch (Exception e) {
////                    logger.warn("[{}] Initial read failed for item in group {}: {}", serverId, groupId, e.getMessage());
////                }
////            }
////        } catch (Exception e) {
////            logger.error("[{}] Error during initial reads for group {}: {}", serverId, groupId, e.getMessage());
////        }
////    }
//    
//    private void performInitialReads(String serverId, String groupId, List<UaMonitoredItem> items) {
//        try {
//            logger.debug("[{}] Performing initial reads for group {}", serverId, groupId);
//
//            OpcUaClient client = clientConfig.getClient(serverId);
//            if (client == null) {
//                logger.warn("[{}] OPC UA Client not available for initial reads", serverId);
//                return;
//            }
//
//            for (UaMonitoredItem item : items) {
//                try {
//                    NodeId nodeId = item.getReadValueId().getNodeId();
//
//                    CompletableFuture<DataValue> readFuture =
//                        client.readValue(
//                            0.0,
//                            TimestampsToReturn.Both,
//                            nodeId
//                        );
//
//                    DataValue value = readFuture.get(5, TimeUnit.SECONDS);
//
//                    onDataValueChange(serverId, groupId, item, value);
//
//                } catch (Exception e) {
//                    logger.warn(
//                        "[{}] Initial read failed for item in group {}: {}",
//                        serverId, groupId, e.getMessage()
//                    );
//                }
//            }
//        } catch (Exception e) {
//            logger.error(
//                "[{}] Error during initial reads for group {}: {}",
//                serverId, groupId, e.getMessage()
//            );
//        }
//    }
//
//    
//    /**
//     * Clean up resources for a server group
//     */
//    private void cleanupServerGroupResources(String serverId, String groupId) {
//        try {
//            if (serverActiveSubscriptions.containsKey(serverId)) {
//                serverActiveSubscriptions.get(serverId).remove(groupId);
//                if (serverActiveSubscriptions.get(serverId).isEmpty()) {
//                    serverActiveSubscriptions.remove(serverId);
//                }
//            }
//            
//            if (serverCurrentValues.containsKey(serverId)) {
//                serverCurrentValues.get(serverId).remove(groupId);
//                if (serverCurrentValues.get(serverId).isEmpty()) {
//                    serverCurrentValues.remove(serverId);
//                }
//            }
//            
//            if (serverGroupMonitoredItems.containsKey(serverId)) {
//                serverGroupMonitoredItems.get(serverId).remove(groupId);
//                if (serverGroupMonitoredItems.get(serverId).isEmpty()) {
//                    serverGroupMonitoredItems.remove(serverId);
//                }
//            }
//        } catch (Exception e) {
//            logger.error("[{}] Error cleaning up resources for group {}: {}", serverId, groupId, e.getMessage());
//        }
//    }
//    
//    /**
//     * Write tag value on specific server
//     */
////    public CompletableFuture<StatusCode> writeTagAsync(String serverId, String nodeId, Object value) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                OpcUaClient client = clientConfig.getClient(serverId);
////                if (client == null) {
////                    logger.error("[{}] OPC UA Client is not available", serverId);
////                    return StatusCode.BAD;
////                }
////                
////                if (!client.isConnected()) {
////                    logger.error("[{}] OPC UA Client is not connected", serverId);
////                    return StatusCode.BAD;
////                }
////                
////                NodeId parsedNodeId = NodeId.parse(nodeId);
////                String dataType = inferDataTypeFromValue(value);
////                Variant variant = convertToVariantUsingMilo(value, dataType);
////                
////                CompletableFuture<StatusCode> writeFuture = client.writeValue(
////                    parsedNodeId, 
////                    DataValue.valueOnly(variant)
////                );
////                
////                StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);
////                
////                if (status.isGood()) {
////                    logger.info("[{}] Write successful - NodeId: {}, Value: {}", serverId, nodeId, value);
////                } else {
////                    logger.warn("[{}] Write failed - NodeId: {}, Status: {}", serverId, nodeId, status);
////                }
////                
////                return status;
////                
////            } catch (Exception e) {
////                logger.error("[{}] Write failed for nodeId: {}", serverId, nodeId, e);
////                
////                // Log error
////                Map<String, Object> context = new HashMap<>();
////                context.put("serverId", serverId);
////                context.put("nodeId", nodeId);
////                context.put("value", value != null ? value.toString() : "null");
////                
////                errorReportService.logError(
////                    "OpcUaMonitoringService",
////                    "WRITE_ERROR",
////                    "Failed to write value to node: " + nodeId + " on server: " + serverId,
////                    e,
////                    context
////                );
////                
////                return StatusCode.BAD;
////            }
////        });
////    }
//    
//    public CompletableFuture<StatusCode> writeTagAsync(
//            String serverId,
//            String nodeId,
//            Object value) {
//
//        return CompletableFuture.supplyAsync(() -> {
//            try {
//                OpcUaClient client = clientConfig.getClient(serverId);
//                if (client == null) {
//                    logger.error("[{}] OPC UA Client not available", serverId);
//                    return StatusCode.BAD;
//                }
//
//                NodeId parsedNodeId = NodeId.parse(nodeId);
//
//                Variant variant = convertToVariantUsingMilo(
//                    value,
//                    inferDataTypeFromValue(value)
//                );
//
//                StatusCode status = client.writeValue(
//                    parsedNodeId,
//                    DataValue.valueOnly(variant)
//                ).get(10, TimeUnit.SECONDS);
//
//                return status;
//
//            } catch (Exception e) {
//                logger.error("[{}] Write failed for {}", serverId, nodeId, e);
//                return StatusCode.BAD;
//            }
//        });
//    }
//
//    
//    private String inferDataTypeFromValue(Object value) {
//        if (value instanceof Integer) {
//            return "int32";
//        } else if (value instanceof Long) {
//            return "int64";
//        } else if (value instanceof Float) {
//            return "float";
//        } else if (value instanceof Double) {
//            return "double";
//        } else if (value instanceof Boolean) {
//            return "boolean";
//        } else if (value instanceof String) {
//            return "string";
//        } else {
//            return "string";
//        }
//    }
//    
//    /**
//     * Read tag value from specific server
//     */
////    public CompletableFuture<DataValue> readTagAsync(String serverId, String nodeId) {
////        return CompletableFuture.supplyAsync(() -> {
////            try {
////                OpcUaClient client = clientConfig.getClient(serverId);
////                if (client == null) {
////                    logger.error("[{}] OPC UA Client is not available", serverId);
////                    return new DataValue(new Variant(null), StatusCode.BAD);
////                }
////                
////                if (!client.isConnected()) {
////                    logger.error("[{}] OPC UA Client is not connected", serverId);
////                    return new DataValue(new Variant(null), StatusCode.BAD);
////                }
////                
////                NodeId parsedNodeId = NodeId.parse(nodeId);
////                
////                CompletableFuture<DataValue> readFuture = client.readValue(
////                    0.0, 
////                    TimestampsToReturn.Both, 
////                    parsedNodeId
////                );
////                
////                DataValue dataValue = readFuture.get(10, TimeUnit.SECONDS);
////                
////                if (dataValue.getStatusCode().isGood()) {
////                    logger.debug("[{}] Read successful - NodeId: {}, Value: {}", serverId, nodeId, dataValue.getValue());
////                } else {
////                    logger.warn("[{}] Read failed - NodeId: {}, Status: {}", serverId, nodeId, dataValue.getStatusCode());
////                }
////                
////                return dataValue;
////                
////            } catch (Exception e) {
////                logger.error("[{}] Read failed for nodeId: {}", serverId, nodeId, e);
////                
////                // Log error
////                Map<String, Object> context = new HashMap<>();
////                context.put("serverId", serverId);
////                context.put("nodeId", nodeId);
////                
////                errorReportService.logError(
////                    "OpcUaMonitoringService",
////                    "READ_ERROR",
////                    "Failed to read value from node: " + nodeId + " on server: " + serverId,
////                    e,
////                    context
////                );
////                
////                return new DataValue(new Variant(null), StatusCode.BAD);
////            }
////        });
////    }
//    
//    public CompletableFuture<DataValue> readTagAsync(String serverId, String nodeId) {
//        return CompletableFuture.supplyAsync(() -> {
//            try {
//                OpcUaClient client = clientConfig.getClient(serverId);
//                if (client == null) {
//                    logger.error("[{}] OPC UA Client not available", serverId);
//                    return new DataValue(new Variant(null), StatusCode.BAD);
//                }
//
//                NodeId parsedNodeId = NodeId.parse(nodeId);
//
//                DataValue value = client.readValue(
//                    0.0,
//                    TimestampsToReturn.Both,
//                    parsedNodeId
//                ).get(10, TimeUnit.SECONDS);
//
//                return value;
//
//            } catch (Exception e) {
//                logger.error("[{}] Read failed for {}", serverId, nodeId, e);
//                return new DataValue(new Variant(null), StatusCode.BAD);
//            }
//        });
//    }
//
//    
//    /**
//     * Enhanced conversion using Milo's built-in capabilities
//     */
//    private Variant convertToVariantUsingMilo(Object value, String dataType) {
//        if (value == null) {
//            return new Variant(null);
//        }
//        
//        try {
//            String stringValue = value.toString().trim();
//            
//            if (stringValue.isEmpty()) {
//                return new Variant(null);
//            }
//
//            switch (dataType.toLowerCase()) {
//                case "boolean":
//                case "bool":
//                    return new Variant(Boolean.parseBoolean(stringValue));
//                    
//                case "sbyte":
//                case "int8":
//                    return new Variant(Byte.parseByte(stringValue));
//                    
//                case "byte":
//                case "uint8":
//                    return new Variant(UByte.valueOf(Integer.parseInt(stringValue)));
//                    
//                case "int16":
//                case "short":
//                    return new Variant(Short.parseShort(stringValue));
//                    
//                case "uint16":
//                    return new Variant(UShort.valueOf(Integer.parseInt(stringValue)));
//                    
//                case "int32":
//                case "int":
//                    return new Variant(Integer.parseInt(stringValue));
//                    
//                case "uint32":
//                    return new Variant(UInteger.valueOf(Long.parseLong(stringValue)));
//                    
//                case "int64":
//                case "long":
//                    return new Variant(Long.parseLong(stringValue));
//                    
//                case "uint64":
//                    return new Variant(ULong.valueOf(new BigInteger(stringValue)));
//                    
//                case "float":
//                case "single":
//                    return new Variant(Float.parseFloat(stringValue));
//                    
//                case "double":
//                    return new Variant(Double.parseDouble(stringValue));
//                    
//                case "string":
//                    return new Variant(stringValue);
//                    
//                case "datetime":
//                    try {
//                        Instant instant = Instant.parse(stringValue);
//                        DateTime dateTime = new DateTime(instant.toEpochMilli());
//                        return new Variant(dateTime);
//                    } catch (Exception e) {
//                        try {
//                            long millis = Long.parseLong(stringValue);
//                            DateTime dateTime = new DateTime(millis);
//                            return new Variant(dateTime);
//                        } catch (Exception e2) {
//                            throw new IllegalArgumentException(
//                                "Invalid DateTime format. Use ISO format (e.g., 2023-12-01T10:30:00Z) or milliseconds");
//                        }
//                    }
//                    
//                case "bytestring":
//                    if (stringValue.startsWith("0x")) {
//                        String hex = stringValue.substring(2);
//                        byte[] bytes = hexStringToByteArray(hex);
//                        return new Variant(bytes);
//                    } else {
//                        return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
//                    }
//                        
//                default:
//                    logger.warn("Unknown data type: {}, using automatic conversion", dataType);
//                    return new Variant(value);
//            }
//            
//        } catch (Exception e) {
//            logger.warn("Conversion failed for value: {}, dataType: {}, error: {}", 
//                       value, dataType, e.getMessage());
//            return new Variant(value);
//        }
//    }
//    
//    private static byte[] hexStringToByteArray(String hex) {
//        int len = hex.length();
//        byte[] data = new byte[len / 2];
//        for (int i = 0; i < len; i += 2) {
//            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
//                                 + Character.digit(hex.charAt(i+1), 16));
//        }
//        return data;
//    }
//    
//    /**
//     * Stop monitoring a group on specific server
//     */
//    public CompletableFuture<Boolean> stopMonitoringGroup(String serverId, String groupId) {
//        return CompletableFuture.supplyAsync(() -> {
//            try {
//                logger.info("[{}] Stopping monitoring for group: {}", serverId, groupId);
//                
//                Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
//                if (serverSubscriptions == null) {
//                    logger.warn("[{}] No active subscriptions found for group: {}", serverId, groupId);
//                    return true; // Already not monitoring
//                }
//                
//                UaSubscription subscription = serverSubscriptions.get(groupId);
//                if (subscription != null) {
//                    return deleteSubscription(serverId, groupId);
//                }
//                
//                return true; // Already not monitoring
//                
//            } catch (Exception e) {
//                logger.error("[{}] Error stopping monitoring for group {}: {}", serverId, groupId, e.getMessage(), e);
//                
//                // Force cleanup even on error
//                cleanupServerGroupResources(serverId, groupId);
//                
//                return false;
//            }
//        });
//    }
//    
//    /**
//     * Update monitoring when group configuration changes on specific server
//     */
//    public CompletableFuture<Boolean> updateGroupMonitoring(String serverId, String groupId) {
//        return CompletableFuture.supplyAsync(() -> {
//            try {
//                logger.info("[{}] Updating monitoring for group: {}", serverId, groupId);
//                
//                SubscriptionGroupManager.GroupConfiguration config = 
//                    groupManager.getGroupConfiguration(serverId, groupId);
//                
//                if (config == null || !config.isActive()) {
//                    logger.info("[{}] Group {} is not active, stopping monitoring", serverId, groupId);
//                    return stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
//                }
//                
//                if (!isGroupMonitored(serverId, groupId)) {
//                    logger.info("[{}] Group {} is not monitored, starting monitoring", serverId, groupId);
//                    return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
//                }
//                
//                List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
//                Set<String> currentActiveTagIds = activeTags.stream()
//                    .map(SubscriptionGroupManager.TagConfiguration::getTagId)
//                    .collect(Collectors.toSet());
//                
//                Set<String> monitoredTagIds = getMonitoredTagIds(serverId, groupId);
//                
//                if (currentActiveTagIds.equals(monitoredTagIds)) {
//                    logger.debug("[{}] No tag changes for group {}", serverId, groupId);
//                    return true;
//                }
//                
//                logger.info("[{}] Tag configuration changed for group {}. Restarting monitoring...", 
//                          serverId, groupId);
//                
//                boolean stopped = stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
//                if (stopped && !activeTags.isEmpty()) {
//                    return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
//                }
//                
//                return stopped;
//                
//            } catch (Exception e) {
//                logger.error("[{}] Error updating group monitoring for {}: {}", serverId, groupId, e.getMessage(), e);
//                
//                // Log error
//                Map<String, Object> context = new HashMap<>();
//                context.put("serverId", serverId);
//                context.put("groupId", groupId);
//                
//                errorReportService.logError(
//                    "OpcUaMonitoringService",
//                    "MONITORING_UPDATE_ERROR",
//                    "Failed to update monitoring for group: " + groupId + " on server: " + serverId,
//                    e,
//                    context
//                );
//                
//                return false;
//            }
//        });
//    }
//    
//    /**
//     * Get monitored tag IDs for a server group
//     */
//    private Set<String> getMonitoredTagIds(String serverId, String groupId) {
//        try {
//            Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
//            if (serverGroups != null) {
//                Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
//                if (groupItems != null) {
//                    return new HashSet<>(groupItems.keySet());
//                }
//            }
//        } catch (Exception e) {
//            logger.error("[{}] Error getting monitored tag IDs for group {}: {}", serverId, groupId, e.getMessage());
//        }
//        return new HashSet<>();
//    }
//    
//    /**
//     * Properly delete a subscription for a server group
//     */
//    private boolean deleteSubscription(String serverId, String groupId) {
//        try {
//            Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
//            if (serverSubscriptions == null) {
//                return false;
//            }
//            
//            UaSubscription subscription = serverSubscriptions.get(groupId);
//            if (subscription == null) {
//                return false;
//            }
//            
//            // Delete all monitored items first
//            Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
//            if (serverGroups != null) {
//                Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
//                if (groupItems != null && !groupItems.isEmpty()) {
//                    List<UaMonitoredItem> itemList = new ArrayList<>(groupItems.values());
//                    subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
//                }
//            }
//            
//            // Delete subscription
//            UInteger subscriptionId = subscription.getSubscriptionId();
//            OpcUaClient client = clientConfig.getClient(serverId);
//            if (client != null) {
//                client.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
//            }
//            
//            // Clean up local state
//            cleanupServerGroupResources(serverId, groupId);
//            
//            logger.info("[{}] Successfully stopped monitoring group: {}", serverId, groupId);
//            return true;
//            
//        } catch (Exception e) {
//            logger.error("[{}] Error deleting subscription for group {}: {}", serverId, groupId, e.getMessage(), e);
//            
//            // Force cleanup
//            cleanupServerGroupResources(serverId, groupId);
//            
//            return false;
//        }
//    }
//    
//    /**
//     * Handle data value changes from monitored items
//     */
//    private void onDataValueChange(String serverId, String groupId, UaMonitoredItem item, DataValue value) {
//        try {
//            // Find which tag this item corresponds to
//            String tagId = null;
//            Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
//            if (serverGroups != null) {
//                Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
//                if (groupItems != null) {
//                    for (Map.Entry<String, UaMonitoredItem> entry : groupItems.entrySet()) {
//                        if (entry.getValue() == item) {
//                            tagId = entry.getKey();
//                            break;
//                        }
//                    }
//                }
//            }
//            
//            if (tagId == null) {
//                logger.warn("[{}] Could not find tag for monitored item in group {}", serverId, groupId);
//                return;
//            }
//            
//            // Update current values
//            Map<String, Map<String, DataValue>> serverValues = serverCurrentValues.get(serverId);
//            if (serverValues != null) {
//                Map<String, DataValue> groupValues = serverValues.get(groupId);
//                if (groupValues != null) {
//                    DataValue serializableDataValue = createSerializableDataValue(value);
//                    groupValues.put(tagId, serializableDataValue);
//                    
//                    // Notify callbacks
//                    Map<String, DataValue> groupUpdate = new HashMap<>();
//                    groupUpdate.put(tagId, serializableDataValue);
//                    
//                    notifyDataCallbacks(serverId, groupId, groupUpdate);
//                    
//                    if (value.getStatusCode().isGood()) {
//                        Object val = value.getValue().getValue();
//                        logger.debug("[{}] Group: {}, Tag: {}, Value: {}", serverId, groupId, tagId, val);
//                    } else {
//                        logger.warn("[{}] Group: {}, Tag: {}, ERROR: {}", serverId, groupId, tagId, value.getStatusCode());
//                        notifyErrorCallbacks(serverId, groupId, Map.of(tagId, value.getStatusCode()));
//                    }
//                }
//            }
//            
//        } catch (Exception e) {
//            logger.error("[{}] Error in data value change handler for group {}: {}", serverId, groupId, e.getMessage());
//        }
//    }
//    
//    /**
//     * Create a DataValue with serializable types
//     */
//    private DataValue createSerializableDataValue(DataValue originalValue) {
//        if (originalValue == null) {
//            return null;
//        }
//        
//        Variant originalVariant = originalValue.getValue();
//        if (originalVariant == null) {
//            return originalValue;
//        }
//        
//        Object originalValueObject = originalVariant.getValue();
//        Object serializableValue = convertToSerializableValue(originalValueObject);
//        
//        Variant serializableVariant = new Variant(serializableValue);
//        
//        return new DataValue(
//            serializableVariant,
//            originalValue.getStatusCode(),
//            originalValue.getSourceTime(),
//            originalValue.getServerTime()
//        );
//    }
//    
//    /**
//     * Convert OPC UA specific types to serializable Java types
//     */
//    private Object convertToSerializableValue(Object value) {
//        if (value == null) {
//            return null;
//        }
//        
//        if (value instanceof DateTime) {
//            DateTime dateTime = (DateTime) value;
//            if (dateTime.getJavaInstant() != null) {
//                return dateTime.getJavaInstant().toString();
//            }
//            return null;
//        }
//        
//        if (value instanceof UByte) {
//            return ((UByte) value).longValue();
//        }
//        else if (value instanceof UShort) {
//            return ((UShort) value).intValue();
//        }
//        else if (value instanceof UInteger) {
//            return ((UInteger) value).longValue();
//        }
//        else if (value instanceof ULong) {
//            return ((ULong) value).toBigInteger().toString();
//        }
//        
//        return value;
//    }
//    
//    /**
//     * Get current values for a group on specific server
//     */
//    public Map<String, DataValue> getCurrentValues(String serverId, String groupId) {
//        try {
//            Map<String, Map<String, DataValue>> serverValues = serverCurrentValues.get(serverId);
//            if (serverValues != null) {
//                Map<String, DataValue> groupValues = serverValues.get(groupId);
//                if (groupValues != null) {
//                    return new HashMap<>(groupValues);
//                }
//            }
//        } catch (Exception e) {
//            logger.error("[{}] Error getting current values for group {}: {}", serverId, groupId, e.getMessage());
//        }
//        return new HashMap<>();
//    }
//    
//    /**
//     * Get current value for a specific tag on specific server
//     */
//    public Optional<DataValue> getCurrentValue(String serverId, String groupId, String tagId) {
//        try {
//            Map<String, DataValue> values = getCurrentValues(serverId, groupId);
//            return Optional.ofNullable(values.get(tagId));
//        } catch (Exception e) {
//            logger.error("[{}] Error getting current value for tag {} in group {}: {}", 
//                       serverId, tagId, groupId, e.getMessage());
//            return Optional.empty();
//        }
//    }
//    
//    /**
//     * Check if a group is being monitored on specific server
//     */
//    public boolean isGroupMonitored(String serverId, String groupId) {
//        try {
//            Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
//            return serverSubscriptions != null && serverSubscriptions.containsKey(groupId);
//        } catch (Exception e) {
//            logger.error("[{}] Error checking if group {} is monitored: {}", serverId, groupId, e.getMessage());
//            return false;
//        }
//    }
//    
//    /**
//     * Get all monitored groups for a specific server
//     */
//    public Set<String> getMonitoredGroups(String serverId) {
//        try {
//            Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
//            if (serverSubscriptions != null) {
//                return new HashSet<>(serverSubscriptions.keySet());
//            }
//        } catch (Exception e) {
//            logger.error("[{}] Error getting monitored groups: {}", serverId, e.getMessage());
//        }
//        return new HashSet<>();
//    }
//    
//    /**
//     * Get all monitored groups across all servers
//     */
//    public Map<String, Set<String>> getAllMonitoredGroups() {
//        Map<String, Set<String>> allGroups = new HashMap<>();
//        try {
//            for (String serverId : serverActiveSubscriptions.keySet()) {
//                allGroups.put(serverId, getMonitoredGroups(serverId));
//            }
//        } catch (Exception e) {
//            logger.error("Error getting all monitored groups: {}", e.getMessage());
//        }
//        return allGroups;
//    }
//    
//    /**
//     * Add callback for data updates
//     */
//    public void addDataCallback(BiConsumer<String, Map<String, DataValue>> callback) {
//        synchronized (dataCallbacks) {
//            dataCallbacks.add(callback);
//        }
//    }
//    
//    /**
//     * Add callback for error updates
//     */
//    public void addErrorCallback(BiConsumer<String, Map<String, StatusCode>> callback) {
//        synchronized (errorCallbacks) {
//            errorCallbacks.add(callback);
//        }
//    }
//    
//    private void notifyDataCallbacks(String serverId, String groupId, Map<String, DataValue> updates) {
//        List<BiConsumer<String, Map<String, DataValue>>> callbacks;
//        synchronized (dataCallbacks) {
//            callbacks = new ArrayList<>(dataCallbacks);
//        }
//        
//        for (BiConsumer<String, Map<String, DataValue>> callback : callbacks) {
//            try {
//                callback.accept(serverId + ":" + groupId, updates);
//            } catch (Exception e) {
//                logger.error("[{}] Error in data callback for group {}: {}", serverId, groupId, e.getMessage());
//            }
//        }
//    }
//    
//    private void notifyErrorCallbacks(String serverId, String groupId, Map<String, StatusCode> errors) {
//        List<BiConsumer<String, Map<String, StatusCode>>> callbacks;
//        synchronized (errorCallbacks) {
//            callbacks = new ArrayList<>(errorCallbacks);
//        }
//        
//        for (BiConsumer<String, Map<String, StatusCode>> callback : callbacks) {
//            try {
//                callback.accept(serverId + ":" + groupId, errors);
//            } catch (Exception e) {
//                logger.error("[{}] Error in error callback for group {}: {}", serverId, groupId, e.getMessage());
//            }
//        }
//    }
//    
//    /**
//     * Health check method
//     */
//    public Map<String, Object> healthCheck() {
//        Map<String, Object> health = new HashMap<>();
//        try {
//            health.put("status", "HEALTHY");
//            health.put("timestamp", Instant.now().toString());
//            
//            Map<String, Object> servers = new HashMap<>();
//            int totalSubscriptions = 0;
//            int totalMonitoredItems = 0;
//            
//            for (String serverId : serverActiveSubscriptions.keySet()) {
//                Map<String, Object> serverInfo = new HashMap<>();
//                Map<String, UaSubscription> subscriptions = serverActiveSubscriptions.get(serverId);
//                
//                if (subscriptions != null) {
//                    serverInfo.put("activeSubscriptions", subscriptions.size());
//                    totalSubscriptions += subscriptions.size();
//                    
//                    // Count monitored items
//                    int serverMonitoredItems = 0;
//                    Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
//                    if (serverGroups != null) {
//                        for (Map<String, UaMonitoredItem> groupItems : serverGroups.values()) {
//                            serverMonitoredItems += groupItems.size();
//                        }
//                    }
//                    serverInfo.put("monitoredItems", serverMonitoredItems);
//                    totalMonitoredItems += serverMonitoredItems;
//                } else {
//                    serverInfo.put("activeSubscriptions", 0);
//                    serverInfo.put("monitoredItems", 0);
//                }
//                
//                servers.put(serverId, serverInfo);
//            }
//            
//            health.put("totalServers", serverActiveSubscriptions.size());
//            health.put("totalSubscriptions", totalSubscriptions);
//            health.put("totalMonitoredItems", totalMonitoredItems);
//            health.put("servers", servers);
//            
//        } catch (Exception e) {
//            health.put("status", "ERROR");
//            health.put("error", e.getMessage());
//            health.put("timestamp", Instant.now().toString());
//            logger.error("Health check failed: {}", e.getMessage(), e);
//        }
//        return health;
//    }
//    
//    /**
//     * Cleanup on shutdown
//     */
//    public void shutdown() {
//        logger.info("Shutting down monitoring service...");
//        
//        try {
//            // Stop all monitoring for all servers
//            List<CompletableFuture<Boolean>> shutdownFutures = new ArrayList<>();
//            
//            for (String serverId : new ArrayList<>(serverActiveSubscriptions.keySet())) {
//                Map<String, UaSubscription> subscriptions = serverActiveSubscriptions.get(serverId);
//                if (subscriptions != null) {
//                    for (String groupId : new ArrayList<>(subscriptions.keySet())) {
//                        shutdownFutures.add(stopMonitoringGroup(serverId, groupId));
//                    }
//                }
//            }
//            
//            // Wait for all shutdown operations to complete
//            if (!shutdownFutures.isEmpty()) {
//                CompletableFuture.allOf(shutdownFutures.toArray(new CompletableFuture[0]))
//                    .get(30, TimeUnit.SECONDS);
//            }
//            
//            // Shutdown scheduler
//            scheduler.shutdown();
//            if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
//                scheduler.shutdownNow();
//            }
//            
//            logger.info("Monitoring service shutdown completed");
//            
//        } catch (Exception e) {
//            logger.error("Error during monitoring service shutdown: {}", e.getMessage(), e);
//            scheduler.shutdownNow();
//            
//            // Force cleanup
//            serverActiveSubscriptions.clear();
//            serverCurrentValues.clear();
//            serverGroupMonitoredItems.clear();
//        }
//    }
//    
//    /**
//     * KEPT FOR BACKWARD COMPATIBILITY - Single server methods
//     * Use server-specific methods instead
//     */
//    @Deprecated
//    public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
//        // Get first available server
//        Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
//        if (clients.isEmpty()) {
//            return CompletableFuture.completedFuture(false);
//        }
//        
//        String firstServerId = clients.keySet().iterator().next();
//        return startMonitoringGroup(firstServerId, groupId);
//    }
//    
//    @Deprecated
//    public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
//        // Try to find which server has this group
//        for (String serverId : serverActiveSubscriptions.keySet()) {
//            if (serverActiveSubscriptions.get(serverId).containsKey(groupId)) {
//                return stopMonitoringGroup(serverId, groupId);
//            }
//        }
//        return CompletableFuture.completedFuture(false);
//    }
//    
//    @Deprecated
//    public CompletableFuture<DataValue> readTagAsync(String nodeId) {
//        Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
//        if (clients.isEmpty()) {
//            return CompletableFuture.completedFuture(new DataValue(new Variant(null), StatusCode.BAD));
//        }
//        
//        String firstServerId = clients.keySet().iterator().next();
//        return readTagAsync(firstServerId, nodeId);
//    }
//    
//    @Deprecated
//    public CompletableFuture<StatusCode> writeTagAsync(String nodeId, Object value) {
//        Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
//        if (clients.isEmpty()) {
//            return CompletableFuture.completedFuture(StatusCode.BAD);
//        }
//        
//        String firstServerId = clients.keySet().iterator().next();
//        return writeTagAsync(firstServerId, nodeId, value);
//    }
//    
//    @Deprecated
//    public Map<String, DataValue> getCurrentValues(String groupId) {
//        // Try to find which server has this group
//        for (String serverId : serverCurrentValues.keySet()) {
//            Map<String, DataValue> values = serverCurrentValues.get(serverId).get(groupId);
//            if (values != null) {
//                return new HashMap<>(values);
//            }
//        }
//        return new HashMap<>();
//    }
//}

package com.opc.client.service;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.opc.client.config.ErrorHandlerConfiguration;
import com.opc.client.config.OpcUaClientConfiguration; // ADD THIS IMPORT

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned.uint;

@Service
public class OpcUaMonitoringService {

	private static final Logger logger = LoggerFactory.getLogger(OpcUaMonitoringService.class);

	private final ErrorHandlerConfiguration.ErrorReportService errorReportService;
	private final SubscriptionGroupManager groupManager;
	private final AtomicInteger clientHandleCounter = new AtomicInteger(1);

	// NEW: Multi-server support
	private final OpcUaClientConfiguration clientConfig; // For getting clients per server

	// NEW: Server-specific maps
	// serverId -> groupId -> Subscription
	private final Map<String, Map<String, UaSubscription>> serverActiveSubscriptions = new ConcurrentHashMap<>();
	private final Map<String, Map<String, Map<String, UaMonitoredItem>>> serverGroupMonitoredItems = new ConcurrentHashMap<>();
	private final Map<String, Map<String, Map<String, DataValue>>> serverCurrentValues = new ConcurrentHashMap<>();
	private final Map<String, Map<String, Double>> serverGroupRunningScanRate = new ConcurrentHashMap<>();

	// Callbacks for real-time data updates
	private final List<BiConsumer<String, Map<String, DataValue>>> dataCallbacks = new ArrayList<>();
	private final List<BiConsumer<String, Map<String, StatusCode>>> errorCallbacks = new ArrayList<>();

	private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
	private Consumer<RealTimeData> realTimeDataBroadcaster;

	@Autowired
	public OpcUaMonitoringService(OpcUaClientConfiguration clientConfig, 
			@Lazy SubscriptionGroupManager groupManager, 
			ErrorHandlerConfiguration.ErrorReportService errorReportService) {
		this.clientConfig = clientConfig;
		this.groupManager = groupManager;
		this.errorReportService = errorReportService;

		// Initialize monitoring after a delay to ensure clients are connected
		scheduler.schedule(this::initializeMonitoring, 15, TimeUnit.SECONDS);
	}

	/**
	 * NEW: Initialize monitoring for all active groups on all servers
	 */
	private void initializeMonitoring() {
		try {
			logger.info("Starting monitoring initialization for all servers...");

			// Get all connected clients
			Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();

			if (connectedClients.isEmpty()) {
				logger.warn("No OPC UA Clients connected yet, retrying in 30 seconds...");
				scheduler.schedule(this::initializeMonitoring, 30, TimeUnit.SECONDS);
				return;
			}

			int totalMonitoringCount = 0;

			// For each connected server
			for (String serverId : connectedClients.keySet()) {
				try {
					// Get active groups for this server
					Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = 
							groupManager.getActiveGroupsForServer(serverId);

					int serverMonitoringCount = 0;
					for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
						SubscriptionGroupManager.GroupConfiguration group = entry.getValue();
						if (group.isActive() && !group.getActiveTags().isEmpty()) {
							//uncomment the below code for async monitoring
//							startMonitoringGroup(serverId, group.getGroupId()).exceptionally(e -> {
//								logger.error("Failed to initialize monitoring for group {} on server {}: {}", 
//										group.getGroupId(), serverId, e.getMessage());
//								return false;
//							});
							CompletableFuture.runAsync(() -> {
							    boolean ok = startMonitoringGroupSync(serverId, group.getGroupId());
							    if (!ok) {
							        logger.error("[{}] Failed to initialize monitoring (SYNC) for group {}", serverId, group.getGroupId());
							    }
							});
							serverMonitoringCount++;
							totalMonitoringCount++;

							// Small delay between groups
							Thread.sleep(100);
						}
					}

					logger.info("Initialized monitoring for {} groups on server {}", serverMonitoringCount, serverId);

				} catch (Exception e) {
					logger.error("Error initializing monitoring for server {}: {}", serverId, e.getMessage());
				}
			}

			logger.info("Monitoring initialization completed. Started monitoring for {} groups across {} servers", 
					totalMonitoringCount, connectedClients.size());

		} catch (Exception e) {
			logger.error("Error initializing monitoring: {}", e.getMessage());
		}
	}

	public void setRealTimeDataBroadcaster(Consumer<RealTimeData> broadcaster) {
		this.realTimeDataBroadcaster = broadcaster;
		logger.info("Real-time data broadcaster set");
	}

	/**
	 * NEW: Start monitoring a group on a specific server
	 */
	public CompletableFuture<Boolean> startMonitoringGroup(String serverId, String groupId) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				logger.info("[{}] Starting monitoring for group: {}", serverId, groupId);

				// Get client for this server
				OpcUaClient client = clientConfig.getClient(serverId);
				if (client == null) {
					logger.error("[{}] OPC UA Client is not available", serverId);
					return false;
				}

				// Get group configuration for this server
				SubscriptionGroupManager.GroupConfiguration groupConfig =
						groupManager.getGroupConfiguration(serverId, groupId);

				if (groupConfig == null || !groupConfig.isActive()) {
					logger.warn("[{}] Group not found or inactive: {}", serverId, groupId);
					return false;
				}

				List<SubscriptionGroupManager.TagConfiguration> activeTags =
						groupConfig.getActiveTags();

				if (activeTags.isEmpty()) {
					logger.warn("[{}] No active tags in group: {}", serverId, groupId);
					return false;
				}

				logger.info("[{}] Creating subscription for group {} with {} active tags", 
						serverId, groupId, activeTags.size());
				
				if (isGroupMonitored(serverId, groupId)) {
				    stopMonitoringGroupSync(serverId, groupId);
				}

				UaSubscription subscription = client.getSubscriptionManager()
						.createSubscription(groupConfig.getScanRate())
						.get();

				// Initialize server maps if needed
				serverActiveSubscriptions.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
				.put(groupId, subscription);

				serverCurrentValues.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
				.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());

				serverGroupMonitoredItems.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
				.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());

				List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
				// Map clientHandle -> tagId so we can resolve returned items reliably
				Map<Integer, String> clientHandleToTagId = new HashMap<>();
				// Also map nodeId string -> tagId as a fallback
				Map<String, String> nodeIdToTagId = new HashMap<>();

				for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
					try {
						NodeId nodeId = NodeId.parse(tag.getNodeId());

						// ReadValueId - attributeId 13 is Value
						ReadValueId readValueId = new ReadValueId(
								nodeId,
								uint(13),
								null,
								null
								);

						// Give each monitored item a unique client handle
						int clientHandle = clientHandleCounter.getAndIncrement();

						MonitoringParameters parameters = new MonitoringParameters(
								uint(clientHandle),             // unique client handle
								groupConfig.getScanRate(),      // sampling interval
								null,                           // filter, null = default
								uint(10),                       // queue size
								true                            // discard oldest
								);

						MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
								readValueId,
								MonitoringMode.Reporting,
								parameters
								);

						createRequests.add(request);
						clientHandleToTagId.put(clientHandle, tag.getTagId());
						nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());

					} catch (Exception e) {
						logger.error("[{}] Error creating monitored item for tag: {} (nodeId: {}): {}", 
								serverId, tag.getTagName(), tag.getNodeId(), e.getMessage());
					}
				}

				// Create monitored items. The callback receives each created item; we will
				// use the client handle from the item to map it back to tagId reliably.
				List<UaMonitoredItem> items = subscription.createMonitoredItems(
						TimestampsToReturn.Both,
						createRequests,
						(item, idx) -> {
							// get client handle (set above in MonitoringParameters)
							UInteger ch = item.getClientHandle();
							if (ch != null) {
								int handle = ch.intValue();
								String tagId = clientHandleToTagId.get(handle);
								if (tagId != null) {
									// register item in our maps
									serverGroupMonitoredItems.get(serverId).get(groupId).put(tagId, item);
									serverCurrentValues.get(serverId).get(groupId).put(tagId, new DataValue(StatusCode.BAD));
								} else {
									// fallback: try mapping by nodeId
									try {
										ReadValueId r = item.getReadValueId();
										if (r != null && r.getNodeId() != null) {
											String nid = r.getNodeId().toParseableString();
											String fallbackTag = nodeIdToTagId.get(nid);
											if (fallbackTag != null) {
												serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
												serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
											} else {
												logger.warn("[{}] Could not map monitored item with clientHandle {} or nodeId {}", 
														serverId, handle, nid);
											}
										}
									} catch (Exception ex) {
										logger.error("[{}] Fallback mapping error: {}", serverId, ex.getMessage());
									}
								}
							} else {
								logger.warn("[{}] Monitored item has null client handle, attempting nodeId fallback", serverId);
								// same fallback by nodeId as above
								try {
									ReadValueId r = item.getReadValueId();
									if (r != null && r.getNodeId() != null) {
										String nid = r.getNodeId().toParseableString();
										String fallbackTag = nodeIdToTagId.get(nid);
										if (fallbackTag != null) {
											serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
											serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
										} else {
											logger.warn("[{}] Could not map monitored item by nodeId {}", serverId, nid);
										}
									}
								} catch (Exception ex) {
									logger.error("[{}] Fallback mapping error: {}", serverId, ex.getMessage());
								}
							}

							// set consumer for this item (value changes are routed to onDataValueChange)
							item.setValueConsumer((item1, value) -> onDataValueChange(serverId, groupId, item1, value));
						}
						).get();

				logger.info("[{}] Successfully started monitoring group: {} with {} monitored items", 
						serverId, groupId, items.size());
				
				// remember what scanRate is currently running
				serverGroupRunningScanRate
				        .computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
				        .put(groupId, groupConfig.getScanRate());
				
				return true;

			} catch (Exception e) {
				logger.error("[{}] Error starting monitoring for group {}: {}", serverId, groupId, e.getMessage());
				stopMonitoringGroup(serverId, groupId);
				errorReportService.logError(
						"OpcUaMonitoringService",
						"MONITORING_START_ERROR",
						"Failed to start monitoring group: " + groupId + " on server: " + serverId,
						e
						);
				return false;
			}
		});
	}


	//Synchronous Method for group Monitoring
	public boolean startMonitoringGroupSync(String serverId, String groupId) {
		try {
			logger.info("[{}] Starting monitoring for group: {}", serverId, groupId);

			// Get client for this server
			OpcUaClient client = clientConfig.getClient(serverId);
			if (client == null) {
				logger.error("[{}] OPC UA Client is not available", serverId);
				return false;
			}

			// Get group configuration for this server
			SubscriptionGroupManager.GroupConfiguration groupConfig =
					groupManager.getGroupConfiguration(serverId, groupId);

			if (groupConfig == null || !groupConfig.isActive()) {
				logger.warn("[{}] Group not found or inactive: {}", serverId, groupId);
				return false;
			}

			List<SubscriptionGroupManager.TagConfiguration> activeTags =
					groupConfig.getActiveTags();

			if (activeTags.isEmpty()) {
				logger.warn("[{}] No active tags in group: {}", serverId, groupId);
				return false;
			}
			
			if (isGroupMonitored(serverId, groupId)) {
			    stopMonitoringGroupSync(serverId, groupId);
			}

			logger.info("[{}] Creating subscription for group {} with {} active tags", 
					serverId, groupId, activeTags.size());

			// Create subscription - blocking call
			UaSubscription subscription = client.getSubscriptionManager()
					.createSubscription(groupConfig.getScanRate())
					.get();

			// Initialize server maps if needed
			serverActiveSubscriptions.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
			.put(groupId, subscription);

			serverCurrentValues.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
			.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());

			serverGroupMonitoredItems.computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
			.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>());

			List<MonitoredItemCreateRequest> createRequests = new ArrayList<>();
			Map<Integer, String> clientHandleToTagId = new HashMap<>();
			Map<String, String> nodeIdToTagId = new HashMap<>();

			for (SubscriptionGroupManager.TagConfiguration tag : activeTags) {
				try {
					NodeId nodeId = NodeId.parse(tag.getNodeId());

					ReadValueId readValueId = new ReadValueId(
							nodeId,
							uint(13), // attributeId 13 = Value
							null,
							null
							);

					int clientHandle = clientHandleCounter.getAndIncrement();

//					MonitoringParameters parameters = new MonitoringParameters(
//							uint(clientHandle),
//							groupConfig.getScanRate(),
//							null,
//							uint(10),
//							true
//							);
					MonitoringParameters parameters = new MonitoringParameters(
							uint(clientHandle),
							groupConfig.getScanRate(),
							null,
							uint(1),
							true
							);

					MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(
							readValueId,
							MonitoringMode.Reporting,
							parameters
							);

					createRequests.add(request);
					clientHandleToTagId.put(clientHandle, tag.getTagId());
					nodeIdToTagId.put(nodeId.toParseableString(), tag.getTagId());

				} catch (Exception e) {
					logger.error("[{}] Error creating monitored item for tag: {} (nodeId: {}): {}", 
							serverId, tag.getTagName(), tag.getNodeId(), e.getMessage());
				}
			}

			// Create monitored items - blocking call
			List<UaMonitoredItem> items = subscription.createMonitoredItems(
					TimestampsToReturn.Both,
					createRequests,
					(item, idx) -> {
						UInteger ch = item.getClientHandle();
						if (ch != null) {
							int handle = ch.intValue();
							String tagId = clientHandleToTagId.get(handle);
							if (tagId != null) {
								serverGroupMonitoredItems.get(serverId).get(groupId).put(tagId, item);
								serverCurrentValues.get(serverId).get(groupId).put(tagId, new DataValue(StatusCode.BAD));
							} else {
								// Fallback by nodeId
								try {
									ReadValueId r = item.getReadValueId();
									if (r != null && r.getNodeId() != null) {
										String nid = r.getNodeId().toParseableString();
										String fallbackTag = nodeIdToTagId.get(nid);
										if (fallbackTag != null) {
											serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
											serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
										} else {
											logger.warn("[{}] Could not map monitored item with clientHandle {} or nodeId {}", 
													serverId, handle, nid);
										}
									}
								} catch (Exception ex) {
									logger.error("[{}] Fallback mapping error: {}", serverId, ex.getMessage());
								}
							}
						} else {
							// Same fallback logic for null client handle
							try {
								ReadValueId r = item.getReadValueId();
								if (r != null && r.getNodeId() != null) {
									String nid = r.getNodeId().toParseableString();
									String fallbackTag = nodeIdToTagId.get(nid);
									if (fallbackTag != null) {
										serverGroupMonitoredItems.get(serverId).get(groupId).put(fallbackTag, item);
										serverCurrentValues.get(serverId).get(groupId).put(fallbackTag, new DataValue(StatusCode.BAD));
									} else {
										logger.warn("[{}] Could not map monitored item by nodeId {}", serverId, nid);
									}
								}
							} catch (Exception ex) {
								logger.error("[{}] Fallback mapping error: {}", serverId, ex.getMessage());
							}
						}

						// Set value consumer
						item.setValueConsumer((item1, value) -> onDataValueChange(serverId, groupId, item1, value));
					}
					).get(); // Blocking call

			logger.info("[{}] Successfully started monitoring group: {} with {} monitored items", 
					serverId, groupId, items.size());
			
			// remember what scanRate is currently running
			serverGroupRunningScanRate
			        .computeIfAbsent(serverId, k -> new ConcurrentHashMap<>())
			        .put(groupId, groupConfig.getScanRate());
			
			return true;

		} catch (Exception e) {
			logger.error("[{}] Error starting monitoring for group {}: {}", serverId, groupId, e.getMessage());
			stopMonitoringGroup(serverId, groupId);
			errorReportService.logError(
					"OpcUaMonitoringService",
					"MONITORING_START_ERROR",
					"Failed to start monitoring group: " + groupId + " on server: " + serverId,
					e
					);
			return false;
		}
	}

	/**
	 * Sync version of stopMonitoringGroup
	 */
	public boolean stopMonitoringGroupSync(String serverId, String groupId) {
		try {
			logger.info("[{}] Stopping monitoring SYNC for group: {}", serverId, groupId);

			Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
			if (serverSubscriptions == null) {
				return true; // Already not monitoring
			}

			UaSubscription subscription = serverSubscriptions.get(groupId);
			if (subscription == null) {
				return true; // Already not monitoring
			}

			// Use the existing deleteSubscription method
			return deleteSubscriptionSync(serverId, groupId);

		} catch (Exception e) {
			logger.error("[{}] Error stopping monitoring SYNC for group {}: {}", serverId, groupId, e.getMessage());
			// Force cleanup anyway
			cleanupServerGroup(serverId, groupId);
			return false;
		}
	}

	/**
	 * SYNC version of updateGroupMonitoring
	 */
	public boolean updateGroupMonitoringSync(String serverId, String groupId) {
		try {
			logger.info("[{}] Updating monitoring SYNC for group: {}", serverId, groupId);

			SubscriptionGroupManager.GroupConfiguration config = 
					groupManager.getGroupConfiguration(serverId, groupId);

			// If group doesn't exist or is inactive, stop monitoring
			if (config == null || !config.isActive()) {
				return stopMonitoringGroupSync(serverId, groupId);
			}

			// If group is active but not monitored, start monitoring
			if (!isGroupMonitored(serverId, groupId)) {
				return startMonitoringGroupSync(serverId, groupId);
			}
			
			// NEW: scanRate changed? then restart
			double desiredRate = config.getScanRate();
			Double runningRate = null;
			Map<String, Double> scanMap = serverGroupRunningScanRate.get(serverId);
			if (scanMap != null) runningRate = scanMap.get(groupId);

			// If we don't know runningRate (null), you can treat it as "restart needed" OR ignore.
			// Best: restart once to align.
			if (runningRate == null || Double.compare(desiredRate, runningRate) != 0) {
			    logger.info("[{}] Group {} scanRate changed (running={}, desired={}) -> restarting monitoring",
			            serverId, groupId, runningRate, desiredRate);

			    boolean stopped = stopMonitoringGroupSync(serverId, groupId);
			    if (stopped && !config.getActiveTags().isEmpty()) {
			        return startMonitoringGroupSync(serverId, groupId);
			    }
			    return stopped;
			}

			// Group is active and monitored - check if we need to update monitored items
			List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
			Set<String> currentActiveTagIds = activeTags.stream()
					.map(SubscriptionGroupManager.TagConfiguration::getTagId)
					.collect(Collectors.toSet());

			Set<String> monitoredTagIds = getMonitoredTagIds(serverId, groupId);

			// If no changes needed, return success
			if (currentActiveTagIds.equals(monitoredTagIds)) {
				return true;
			}

			// Tags have changed - restart monitoring SYNC
			logger.info("[{}] Group {} tag configuration changed. Restarting monitoring SYNC...", 
					serverId, groupId);
			boolean stopped = stopMonitoringGroupSync(serverId, groupId);
			if (stopped && !activeTags.isEmpty()) {
				return startMonitoringGroupSync(serverId, groupId);
			}
			return stopped;

		} catch (Exception e) {
			logger.error("[{}] Error updating group monitoring SYNC for {}: {}", serverId, groupId, e.getMessage());
			return false;
		}
	}

	/**
	 * SYNC version of deleteSubscription
	 */
	private boolean deleteSubscriptionSync(String serverId, String groupId) {
		try {
			Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
			if (serverSubscriptions == null) {
				return false;
			}

			UaSubscription subscription = serverSubscriptions.get(groupId);
			if (subscription == null) {
				return false;
			}

			// Delete all monitored items first
			Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
			if (serverGroups != null) {
				Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
				if (groupItems != null && !groupItems.isEmpty()) {
					List<UaMonitoredItem> itemList = new ArrayList<>(groupItems.values());
					subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
				}
			}

			// Then delete the subscription using its ID
			UInteger subscriptionId = subscription.getSubscriptionId();

			// Get client for this server
			OpcUaClient client = clientConfig.getClient(serverId);
			if (client != null) {
				client.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
			}

			// Clean up local state
			serverSubscriptions.remove(groupId);
			if (serverSubscriptions.isEmpty()) {
				serverActiveSubscriptions.remove(serverId);
			}

			if (serverCurrentValues.containsKey(serverId)) {
				serverCurrentValues.get(serverId).remove(groupId);
				if (serverCurrentValues.get(serverId).isEmpty()) {
					serverCurrentValues.remove(serverId);
				}
			}

			if (serverGroupMonitoredItems.containsKey(serverId)) {
				serverGroupMonitoredItems.get(serverId).remove(groupId);
				if (serverGroupMonitoredItems.get(serverId).isEmpty()) {
					serverGroupMonitoredItems.remove(serverId);
				}
			}
			
			// remove running scanRate record
			Map<String, Double> scanMap = serverGroupRunningScanRate.get(serverId);
			if (scanMap != null) {
			    scanMap.remove(groupId);
			    if (scanMap.isEmpty()) {
			        serverGroupRunningScanRate.remove(serverId);
			    }
			}


			logger.info("[{}] Successfully stopped monitoring group SYNC: {}", serverId, groupId);
			return true;

		} catch (Exception e) {
			logger.error("[{}] Error deleting subscription SYNC for group {}: {}", serverId, groupId, e.getMessage());

			// Force cleanup
			cleanupServerGroup(serverId, groupId);

			return false;
		}
	}

	/**
	 * Modified deleteSubscription for sync use
	 */
	private boolean deleteSubscription(String serverId, String groupId) {
		try {
			Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
			if (serverSubscriptions == null) {
				return false;
			}

			UaSubscription subscription = serverSubscriptions.get(groupId);
			if (subscription == null) {
				return false;
			}

			// Delete all monitored items first
			Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
			if (serverGroups != null) {
				Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
				if (groupItems != null && !groupItems.isEmpty()) {
					List<UaMonitoredItem> itemList = new ArrayList<>(groupItems.values());
					subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
				}
			}

			// Then delete the subscription using its ID
			UInteger subscriptionId = subscription.getSubscriptionId();

			// Get client for this server
			OpcUaClient client = clientConfig.getClient(serverId);
			if (client != null) {
				client.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
			}

			// Clean up local state
			serverSubscriptions.remove(groupId);
			if (serverSubscriptions.isEmpty()) {
				serverActiveSubscriptions.remove(serverId);
			}

			if (serverCurrentValues.containsKey(serverId)) {
				serverCurrentValues.get(serverId).remove(groupId);
				if (serverCurrentValues.get(serverId).isEmpty()) {
					serverCurrentValues.remove(serverId);
				}
			}

			if (serverGroupMonitoredItems.containsKey(serverId)) {
				serverGroupMonitoredItems.get(serverId).remove(groupId);
				if (serverGroupMonitoredItems.get(serverId).isEmpty()) {
					serverGroupMonitoredItems.remove(serverId);
				}
			}
			
			// remove running scanRate record
			Map<String, Double> scanMap = serverGroupRunningScanRate.get(serverId);
			if (scanMap != null) {
			    scanMap.remove(groupId);
			    if (scanMap.isEmpty()) {
			        serverGroupRunningScanRate.remove(serverId);
			    }
			}


			logger.info("[{}] Successfully stopped monitoring group SYNC: {}", serverId, groupId);
			return true;

		} catch (Exception e) {
			logger.error("[{}] Error deleting subscription SYNC for group {}: {}", serverId, groupId, e.getMessage());

			// Force cleanup
			cleanupServerGroup(serverId, groupId);

			return false;
		}
	}

	/**
	 * NEW: Handle data value changes from monitored items for specific server
	 */
	private void onDataValueChange(String serverId, String groupId, UaMonitoredItem item, DataValue value) {
		try {
			// Find which tag this item corresponds to
			String tagId = null;
			Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
			if (serverGroups != null) {
				Map<String, UaMonitoredItem> tagItems = serverGroups.get(groupId);
				if (tagItems != null) {
					for (Map.Entry<String, UaMonitoredItem> tagEntry : tagItems.entrySet()) {
						if (tagEntry.getValue() == item) {
							tagId = tagEntry.getKey();
							break;
						}
					}
				}
			}

			if (tagId == null) {
				logger.warn("[{}] Could not find tag for monitored item in group {}", serverId, groupId);
				return;
			}

			// Update current values
			//            if (serverCurrentValues.containsKey(serverId)) {
			//                Map<String, DataValue> groupValues = serverCurrentValues.get(serverId).get(groupId);
			//                if (groupValues != null) {
			//                    groupValues.put(tagId, value);
			//                    
			//                    // Create a serializable DataValue
			//                    DataValue serializableDataValue = createSerializableDataValue(value);
			//                    Map<String, DataValue> groupUpdate = new HashMap<>();
			//                    groupUpdate.put(tagId, serializableDataValue);
			//                    
			//                    notifyDataCallbacks(serverId, groupId, groupUpdate);
			//                    
			//                    if (value.getStatusCode().isGood()) {
			//                        Object val = value.getValue().getValue();
			//                        logger.info("[{}] Group: {}, Tag: {}, Value: {}", serverId, groupId, tagId, val);
			//                    } else {
			//                        logger.warn("[{}] Group: {}, Tag: {}, ERROR: {}", serverId, groupId, tagId, value.getStatusCode());
			//                        notifyErrorCallbacks(serverId, groupId, Map.of(tagId, value.getStatusCode()));
			//                    }
			//                }
			//            }
			if (serverCurrentValues.containsKey(serverId)) {
				Map<String, DataValue> groupValues = serverCurrentValues.get(serverId).get(groupId);
				if (groupValues != null) {
					groupValues.put(tagId, value);

					// Create a serializable DataValue
					DataValue serializableDataValue = createSerializableDataValue(value);
					Map<String, DataValue> groupUpdate = new HashMap<>();
					groupUpdate.put(tagId, serializableDataValue);

					notifyDataCallbacks(serverId, groupId, groupUpdate);

					// ===== ADD THIS SIMPLE BROADCAST =====
					// Broadcast to WebSocket handler
					if (realTimeDataBroadcaster != null) {
						try {
							realTimeDataBroadcaster.accept(
									new RealTimeData(serverId, groupId, tagId, value)
									);
						} catch (Exception e) {
							logger.error("[{}] Error broadcasting real-time data: {}", serverId, e.getMessage());
						}
					}
					// ===== END OF ADDED SECTION =====

					if (value.getStatusCode().isGood()) {
						Object val = value.getValue().getValue();
						logger.info("[{}] Group: {}, Tag: {}, Value: {}", serverId, groupId, tagId, val);
					} else {
						logger.warn("[{}] Group: {}, Tag: {}, ERROR: {}", serverId, groupId, tagId, value.getStatusCode());
					}
				}
			}

		} catch (Exception e) {
			logger.error("[{}] Error in data value change handler for group {}: {}", serverId, groupId, e.getMessage());
		}
	}

	/**
	 * Create a DataValue with serializable types using the correct constructor
	 */
	private DataValue createSerializableDataValue(DataValue originalValue) {
		if (originalValue == null) {
			return null;
		}

		Variant originalVariant = originalValue.getValue();
		if (originalVariant == null) {
			return originalValue;
		}

		Object originalValueObject = originalVariant.getValue();
		Object serializableValue = convertToSerializableValue(originalValueObject);

		// Create a new Variant with the serializable value
		Variant serializableVariant = new Variant(serializableValue);

		// Use the correct DataValue constructor
		return new DataValue(
				serializableVariant,
				originalValue.getStatusCode(),
				originalValue.getSourceTime(),
				originalValue.getServerTime()
				// The picoseconds parameters are optional in most DataValue constructors
				);
	}

	/**
	 * Convert OPC UA specific types to serializable Java types
	 */
	private Object convertToSerializableValue(Object value) {
		if (value == null) {
			return null;
		}

		// Handle DateTime -> String conversion
		if (value instanceof DateTime) {
			DateTime dateTime = (DateTime) value;
			if (dateTime.getJavaInstant() != null) {
				return dateTime.getJavaInstant().toString(); // Convert to ISO string
			}
			return null;
		}

		// Handle unsigned integer types -> String or Long
		if (value instanceof UByte) {
			return ((UByte) value).longValue(); // Convert to long
		}
		else if (value instanceof UShort) {
			return ((UShort) value).intValue(); // Convert to int
		}
		else if (value instanceof UInteger) {
			return ((UInteger) value).longValue(); // Convert to long
		}
		else if (value instanceof ULong) {
			return ((ULong) value).toBigInteger().toString(); // Convert to string for large numbers
		}

		// For other types, return as-is (String, Integer, Double, Boolean, etc.)
		return value;
	}

	/**
	 * NEW: Stop monitoring a group on specific server
	 */
	public CompletableFuture<Boolean> stopMonitoringGroup(String serverId, String groupId) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				logger.info("[{}] Stopping monitoring for group: {}", serverId, groupId);

				Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
				if (serverSubscriptions == null) {
					return true; // Already not monitoring
				}

				UaSubscription subscription = serverSubscriptions.get(groupId);
				if (subscription != null) {
					return deleteSubscription(serverId, groupId);
				}

				return true; // Already not monitoring

			} catch (Exception e) {
				logger.error("[{}] Error stopping monitoring for group {}: {}", serverId, groupId, e.getMessage());
				return false;
			}
		});
	}

	/**
	 * NEW: Delete subscription for specific server
	 */
	//    private boolean deleteSubscription(String serverId, String groupId) {
	//        try {
	//            Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
	//            if (serverSubscriptions == null) {
	//                return false;
	//            }
	//            
	//            UaSubscription subscription = serverSubscriptions.get(groupId);
	//            if (subscription == null) {
	//                return false;
	//            }
	//            
	//            // Delete all monitored items first
	//            Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
	//            if (serverGroups != null) {
	//                Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
	//                if (groupItems != null && !groupItems.isEmpty()) {
	//                    List<UaMonitoredItem> itemList = new ArrayList<>(groupItems.values());
	//                    subscription.deleteMonitoredItems(itemList).get(10, TimeUnit.SECONDS);
	//                }
	//            }
	//            
	//            // Then delete the subscription using its ID
	//            UInteger subscriptionId = subscription.getSubscriptionId();
	//            
	//            // Get client for this server
	//            OpcUaClient client = clientConfig.getClient(serverId);
	//            if (client != null) {
	//                client.getSubscriptionManager().deleteSubscription(subscriptionId).get(10, TimeUnit.SECONDS);
	//            }
	//            
	//            // Clean up local state
	//            serverSubscriptions.remove(groupId);
	//            if (serverSubscriptions.isEmpty()) {
	//                serverActiveSubscriptions.remove(serverId);
	//            }
	//            
	//            if (serverCurrentValues.containsKey(serverId)) {
	//                serverCurrentValues.get(serverId).remove(groupId);
	//                if (serverCurrentValues.get(serverId).isEmpty()) {
	//                    serverCurrentValues.remove(serverId);
	//                }
	//            }
	//            
	//            if (serverGroupMonitoredItems.containsKey(serverId)) {
	//                serverGroupMonitoredItems.get(serverId).remove(groupId);
	//                if (serverGroupMonitoredItems.get(serverId).isEmpty()) {
	//                    serverGroupMonitoredItems.remove(serverId);
	//                }
	//            }
	//            
	//            logger.info("[{}] Successfully stopped monitoring group: {}", serverId, groupId);
	//            return true;
	//            
	//        } catch (Exception e) {
	//            logger.error("[{}] Error deleting subscription for group {}: {}", serverId, groupId, e.getMessage());
	//            
	//            // Force cleanup
	//            cleanupServerGroup(serverId, groupId);
	//            
	//            return false;
	//        }
	//    }

	/**
	 * NEW: Clean up server group resources
	 */
	private void cleanupServerGroup(String serverId, String groupId) {
		try {
			if (serverActiveSubscriptions.containsKey(serverId)) {
				serverActiveSubscriptions.get(serverId).remove(groupId);
				if (serverActiveSubscriptions.get(serverId).isEmpty()) {
					serverActiveSubscriptions.remove(serverId);
				}
			}

			if (serverCurrentValues.containsKey(serverId)) {
				serverCurrentValues.get(serverId).remove(groupId);
				if (serverCurrentValues.get(serverId).isEmpty()) {
					serverCurrentValues.remove(serverId);
				}
			}

			if (serverGroupMonitoredItems.containsKey(serverId)) {
				serverGroupMonitoredItems.get(serverId).remove(groupId);
				if (serverGroupMonitoredItems.get(serverId).isEmpty()) {
					serverGroupMonitoredItems.remove(serverId);
				}
			}
			
			// remove running scanRate record
			Map<String, Double> scanMap = serverGroupRunningScanRate.get(serverId);
			if (scanMap != null) {
			    scanMap.remove(groupId);
			    if (scanMap.isEmpty()) {
			        serverGroupRunningScanRate.remove(serverId);
			    }
			}

			
		} catch (Exception e) {
			logger.error("[{}] Error cleaning up resources for group {}: {}", serverId, groupId, e.getMessage());
		}
	}

	// =========================================================================
	// BACKWARD COMPATIBILITY METHODS (single server)
	// =========================================================================

	/**
	 * OLD METHOD: Start monitoring a group (uses default/first server)
	 */
	@Deprecated
	public CompletableFuture<Boolean> startMonitoringGroup(String groupId) {
		// Get first available server or use default
		Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
		if (clients.isEmpty()) {
			return CompletableFuture.completedFuture(false);
		}

		String firstServerId = clients.keySet().iterator().next();
		return startMonitoringGroup(firstServerId, groupId);
	}

	/**
	 * OLD METHOD: Stop monitoring a group (search all servers)
	 */
	@Deprecated
	public CompletableFuture<Boolean> stopMonitoringGroup(String groupId) {
		// Search all servers for this group
		for (String serverId : serverActiveSubscriptions.keySet()) {
			Map<String, UaSubscription> subscriptions = serverActiveSubscriptions.get(serverId);
			if (subscriptions != null && subscriptions.containsKey(groupId)) {
				return stopMonitoringGroup(serverId, groupId);
			}
		}
		return CompletableFuture.completedFuture(false);
	}

	// =========================================================================
	// KEEP ALL OTHER METHODS AS THEY ARE (they already work)
	// Just need to add serverId parameter where needed
	// =========================================================================

	/**
	 * NEW: Write tag value on specific server
	 */
	public CompletableFuture<StatusCode> writeTagAsync(String serverId, String nodeId, Object value) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				OpcUaClient client = clientConfig.getClient(serverId);
				if (client == null) {
					logger.error("[{}] OPC UA Client is not available", serverId);
					return StatusCode.BAD;
				}

				NodeId parsedNodeId = NodeId.parse(nodeId);

				// Infer data type from the value
				String dataType = inferDataTypeFromValue(value);

				// Use Milo's built-in conversion
				Variant variant = convertToVariantUsingMilo(value, dataType);

				// Perform write
				CompletableFuture<StatusCode> writeFuture = client.writeValue(
						parsedNodeId, 
						DataValue.valueOnly(variant)
						);

				StatusCode status = writeFuture.get(10, TimeUnit.SECONDS);

				if (status.isGood()) {
					logger.info("[{}] Write successful - NodeId: {}, Value: {}", serverId, nodeId, value);
				} else {
					logger.warn("[{}] Write failed - NodeId: {}, Status: {}", serverId, nodeId, status);
				}

				return status;

			} catch (Exception e) {
				logger.error("[{}] Write failed for nodeId: {}", serverId, nodeId, e);
				return StatusCode.BAD;
			}
		});
	}

	private String inferDataTypeFromValue(Object value) {
		if (value instanceof Integer) {
			return "int32";
		} else if (value instanceof Long) {
			return "int64";
		} else if (value instanceof Float) {
			return "float";
		} else if (value instanceof Double) {
			return "double";
		} else if (value instanceof Boolean) {
			return "boolean";
		} else if (value instanceof String) {
			return "string";
		} else {
			return "string"; // default fallback
		}
	}

	/**
	 * Enhanced conversion using Milo's built-in capabilities
	 */


	private Variant convertToVariantUsingMilo(Object value, String dataType) {
		if (value == null) {
			return new Variant(null);
		}

		try {
			String stringValue = value.toString().trim();

			if (stringValue.isEmpty()) {
				return new Variant(null);
			}

			switch (dataType.toLowerCase()) {
			case "boolean":
			case "bool":
				return new Variant(Boolean.parseBoolean(stringValue));

			case "sbyte":
			case "int8":
				return new Variant(Byte.parseByte(stringValue));

			case "byte":
			case "uint8":
				return new Variant(UByte.valueOf(Integer.parseInt(stringValue)));

			case "int16":
			case "short":
				return new Variant(Short.parseShort(stringValue));

			case "uint16":
				return new Variant(UShort.valueOf(Integer.parseInt(stringValue)));

			case "int32":
			case "int":
				return new Variant(Integer.parseInt(stringValue));

			case "uint32":
				return new Variant(UInteger.valueOf(Long.parseLong(stringValue)));

			case "int64":
			case "long":
				return new Variant(Long.parseLong(stringValue));

			case "uint64":
				return new Variant(ULong.valueOf(new BigInteger(stringValue)));

			case "float":
			case "single":
				return new Variant(Float.parseFloat(stringValue));

			case "double":
				return new Variant(Double.parseDouble(stringValue));

			case "string":
				return new Variant(stringValue);

			case "datetime":
				try {
					Instant instant = Instant.parse(stringValue);
					// CORRECTED: Use MILO's DateTime type
					DateTime dateTime = new DateTime(instant.toEpochMilli());
					return new Variant(dateTime);
				} catch (Exception e) {
					try {
						long millis = Long.parseLong(stringValue);
						DateTime dateTime = new DateTime(millis);
						return new Variant(dateTime);
					} catch (Exception e2) {
						throw new IllegalArgumentException(
								"Invalid DateTime format. Use ISO format (e.g., 2023-12-01T10:30:00Z) or milliseconds");
					}
				}

			case "bytestring":
				// Milo can handle byte arrays directly
				if (stringValue.startsWith("0x")) {
					String hex = stringValue.substring(2);
					byte[] bytes = hexStringToByteArray(hex);
					return new Variant(bytes);
				} else {
					return new Variant(stringValue.getBytes(StandardCharsets.UTF_8));
				}

			default:
				// For unknown types, let Milo handle the conversion
				logger.warn("Unknown data type: {}, using automatic conversion", dataType);
				return new Variant(value);
			}

		} catch (Exception e) {
			logger.warn("Conversion failed for value: {}, dataType: {}, error: {}", 
					value, dataType, e.getMessage());
			// Fallback: let Milo try automatic conversion
			return new Variant(value);
		}
	}
	// Helper method for hex conversion
	private static byte[] hexStringToByteArray(String hex) {
		int len = hex.length();
		byte[] data = new byte[len / 2];
		for (int i = 0; i < len; i += 2) {
			data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
					+ Character.digit(hex.charAt(i+1), 16));
		}
		return data;
	}

	/**
	 * NEW: Read tag value from specific server
	 */
	public CompletableFuture<DataValue> readTagAsync(String serverId, String nodeId) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				OpcUaClient client = clientConfig.getClient(serverId);
				if (client == null) {
					logger.error("[{}] OPC UA Client is not available", serverId);
					return new DataValue(new Variant(null), StatusCode.BAD);
				}

				NodeId parsedNodeId = NodeId.parse(nodeId);

				// Perform read using Milo client
				CompletableFuture<DataValue> readFuture = client.readValue(
						0.0, 
						TimestampsToReturn.Both, 
						parsedNodeId
						);

				DataValue dataValue = readFuture.get(10, TimeUnit.SECONDS);

				if (dataValue.getStatusCode().isGood()) {
					logger.info("[{}] Read successful - NodeId: {}, Value: {}", serverId, nodeId, dataValue.getValue());
				} else {
					logger.warn("[{}] Read failed - NodeId: {}, Status: {}", serverId, nodeId, dataValue.getStatusCode());
				}

				return dataValue;

			} catch (Exception e) {
				logger.error("[{}] Read failed for nodeId: {}", serverId, nodeId, e);
				// Return a bad DataValue in case of exception
				return new DataValue(new Variant(null), StatusCode.BAD);
			}
		});
	}

	/**
	 * NEW: Get current values for a group on specific server
	 */
	public Map<String, DataValue> getCurrentValues(String serverId, String groupId) {
		Map<String, Map<String, DataValue>> serverValues = serverCurrentValues.get(serverId);
		if (serverValues != null) {
			Map<String, DataValue> groupValues = serverValues.get(groupId);
			return groupValues != null ? new HashMap<>(groupValues) : new HashMap<>();
		}
		return new HashMap<>();
	}

	/**
	 * NEW: Update monitoring when group configuration changes on specific server
	 */
	public CompletableFuture<Boolean> updateGroupMonitoring(String serverId, String groupId) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				logger.info("[{}] Updating monitoring for group: {}", serverId, groupId);

				SubscriptionGroupManager.GroupConfiguration config = 
						groupManager.getGroupConfiguration(serverId, groupId);

				// If group doesn't exist or is inactive, stop monitoring
				if (config == null || !config.isActive()) {
					return stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
				}

				// If group is active but not monitored, start monitoring
				if (!isGroupMonitored(serverId, groupId)) {
					return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
				}

				// Group is active and monitored - check if we need to update monitored items
				List<SubscriptionGroupManager.TagConfiguration> activeTags = config.getActiveTags();
				Set<String> currentActiveTagIds = activeTags.stream()
						.map(SubscriptionGroupManager.TagConfiguration::getTagId)
						.collect(Collectors.toSet());

				Set<String> monitoredTagIds = getMonitoredTagIds(serverId, groupId);

				// If no changes needed, return success
				if (currentActiveTagIds.equals(monitoredTagIds)) {
					return true;
				}

				// Tags have changed - restart monitoring
				logger.info("[{}] Group {} tag configuration changed. Restarting monitoring...", 
						serverId, groupId);
				boolean stopped = stopMonitoringGroup(serverId, groupId).get(10, TimeUnit.SECONDS);
				if (stopped && !activeTags.isEmpty()) {
					return startMonitoringGroup(serverId, groupId).get(30, TimeUnit.SECONDS);
				}
				return stopped;

			} catch (Exception e) {
				logger.error("[{}] Error updating group monitoring for {}: {}", serverId, groupId, e.getMessage());
				return false;
			}
		});
	}

	/**
	 * NEW: Check if a group is being monitored on specific server
	 */
	public boolean isGroupMonitored(String serverId, String groupId) {
		Map<String, UaSubscription> serverSubscriptions = serverActiveSubscriptions.get(serverId);
		return serverSubscriptions != null && serverSubscriptions.containsKey(groupId);
	}

	/**
	 * NEW: Get monitored tag IDs for a server group
	 */
	private Set<String> getMonitoredTagIds(String serverId, String groupId) {
		Map<String, Map<String, UaMonitoredItem>> serverGroups = serverGroupMonitoredItems.get(serverId);
		if (serverGroups != null) {
			Map<String, UaMonitoredItem> groupItems = serverGroups.get(groupId);
			if (groupItems != null) {
				return new HashSet<>(groupItems.keySet());
			}
		}
		return new HashSet<>();
	}

	// =========================================================================
	// KEEP ALL OTHER UTILITY METHODS AS THEY ARE
	// (inferDataTypeFromValue, convertToVariantUsingMilo, hexStringToByteArray,
	//  createSerializableDataValue, convertToSerializableValue, etc.)
	// =========================================================================

	// ... Keep all other methods exactly as they are in your old working code ...

	// Just make sure to update notifyDataCallbacks and notifyErrorCallbacks to accept serverId:
	private void notifyDataCallbacks(String serverId, String groupId, Map<String, DataValue> updates) {
		for (BiConsumer<String, Map<String, DataValue>> callback : dataCallbacks) {
			try {
				callback.accept(serverId + ":" + groupId, updates);
			} catch (Exception e) {
				logger.error("[{}] Error in data callback for group {}: {}", serverId, groupId, e.getMessage());
			}
		}
	}

	private void notifyErrorCallbacks(String serverId, String groupId, Map<String, StatusCode> errors) {
		for (BiConsumer<String, Map<String, StatusCode>> callback : errorCallbacks) {
			try {
				callback.accept(serverId + ":" + groupId, errors);
			} catch (Exception e) {
				logger.error("[{}] Error in error callback for group {}: {}", serverId, groupId, e.getMessage());
			}
		}
	}

	// =========================================================================
	// BACKWARD COMPATIBILITY FOR OLD SINGLE-SERVER METHODS
	// =========================================================================

	@Deprecated
	public CompletableFuture<DataValue> readTagAsync(String nodeId) {
		// Get first available server
		Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
		if (clients.isEmpty()) {
			return CompletableFuture.completedFuture(new DataValue(new Variant(null), StatusCode.BAD));
		}

		String firstServerId = clients.keySet().iterator().next();
		return readTagAsync(firstServerId, nodeId);
	}

	@Deprecated
	public CompletableFuture<StatusCode> writeTagAsync(String nodeId, Object value) {
		// Get first available server
		Map<String, OpcUaClient> clients = clientConfig.getConnectedClients();
		if (clients.isEmpty()) {
			return CompletableFuture.completedFuture(StatusCode.BAD);
		}

		String firstServerId = clients.keySet().iterator().next();
		return writeTagAsync(firstServerId, nodeId, value);
	}

	@Deprecated
	public Map<String, DataValue> getCurrentValues(String groupId) {
		// Search all servers for this group
		for (String serverId : serverCurrentValues.keySet()) {
			Map<String, DataValue> values = getCurrentValues(serverId, groupId);
			if (!values.isEmpty()) {
				return values;
			}
		}
		return new HashMap<>();
	}

	@Deprecated
	public CompletableFuture<Boolean> updateGroupMonitoring(String groupId) {
		// Search all servers for this group
		for (String serverId : serverActiveSubscriptions.keySet()) {
			Map<String, UaSubscription> subscriptions = serverActiveSubscriptions.get(serverId);
			if (subscriptions != null && subscriptions.containsKey(groupId)) {
				return updateGroupMonitoring(serverId, groupId);
			}
		}
		return CompletableFuture.completedFuture(false);
	}

	public static class RealTimeData {
		private final String serverId;
		private final String groupId;
		private final String tagId;
		private final DataValue dataValue;

		public RealTimeData(String serverId, String groupId, String tagId, DataValue dataValue) {
			this.serverId = serverId;
			this.groupId = groupId;
			this.tagId = tagId;
			this.dataValue = dataValue;
		}

		// Getters
		public String getServerId() { return serverId; }
		public String getGroupId() { return groupId; }
		public String getTagId() { return tagId; }
		public DataValue getDataValue() { return dataValue; }
	}

}
