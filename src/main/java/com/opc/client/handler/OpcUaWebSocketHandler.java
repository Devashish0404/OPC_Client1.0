//////////    @Override
//////////    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
//////////        JsonNode request = objectMapper.readTree(message.getPayload());
//////////        String action = request.path("action").asText();
//////////        Map<String, Object> response;
//////////
//////////        try {
//////////            switch (action) {
//////////                case "browseNode":
//////////                    String nodeId = request.path("nodeId").asText();
//////////                    List<Map<String, Object>> nodeResults = browseService.browseNode(nodeId);
//////////                    response = createSuccessResponse("browseResults", nodeResults);
//////////                    break;
//////////
//////////                case "browseRoot":
//////////                    Map<String, Object> rootStructure = new LinkedHashMap<>();
//////////                    rootStructure.put("objects", browseService.browseNode("i=85"));
//////////                    rootStructure.put("types", browseService.browseNode("i=86"));
//////////                    rootStructure.put("views", browseService.browseNode("i=87"));
//////////                    rootStructure.put("server", browseService.browseNode("i=2253"));
//////////                    rootStructure.put("commonRoots", browseService.getRootNodes());
//////////                    response = createSuccessResponse("rootStructure", rootStructure);
//////////                    break;
//////////
//////////                case "browseRecursive":
//////////                    String recursiveNode = request.path("nodeId").asText();
//////////                    int depth = request.path("depth").asInt(3);
//////////                    List<Map<String, Object>> recursiveResults = browseService.browseRecursive(recursiveNode, depth);
//////////                    response = createSuccessResponse("recursiveResults", recursiveResults);
//////////                    break;
//////////
//////////                case "searchNodes":
//////////                    String pattern = request.path("pattern").asText();
//////////                    List<Map<String, Object>> searchResults = browseService.searchNodes(pattern);
//////////                    response = createSuccessResponse("searchResults", searchResults);
//////////                    break;
//////////
//////////                case "browseFiltered":
//////////                    String filterNode = request.path("nodeId").asText();
//////////                    List<String> nodeClasses = objectMapper.convertValue(
//////////                        request.path("nodeClasses"), objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
//////////                    );
//////////                    List<Map<String, Object>> filteredResults = browseService.browseNodeWithFilter(filterNode, nodeClasses);
//////////                    response = createSuccessResponse("filteredResults", filteredResults);
//////////                    break;
//////////
//////////                case "getNodeAttributes":
//////////                    String attrNode = request.path("nodeId").asText();
//////////                    Map<String, Object> attrs = browseService.getNodeAttributes(attrNode);
//////////                    response = createSuccessResponse("nodeAttributes", attrs);
//////////                    break;
//////////
//////////                case "browseMultiple":
//////////                    List<String> nodeIds = objectMapper.convertValue(
//////////                        request.path("nodeIds"), objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
//////////                    );
//////////                    List<Map<String, Object>> multipleResults = browseService.browseMultipleNodes(nodeIds);
//////////                    response = createSuccessResponse("browseResults", multipleResults);
//////////                    break;
//////////
//////////                default:
//////////                    response = createErrorResponse("Unknown action: " + action);
//////////            }
//////////        } catch (Exception e) {
//////////            response = createErrorResponse("Error executing action " + action + ": " + e.getMessage());
//////////        }
//////////
//////////        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
//////////    }
//////////
//////////package com.opc.client.handler;
//////////
//////////import java.io.IOException;
//////////import java.time.Instant;
//////////import java.util.LinkedHashMap;
//////////import java.util.List;
//////////import java.util.Map;
//////////
//////////import org.springframework.stereotype.Component;
//////////import org.springframework.web.socket.TextMessage;
//////////import org.springframework.web.socket.WebSocketSession;
//////////import org.springframework.web.socket.handler.TextWebSocketHandler;
//////////
//////////import com.fasterxml.jackson.databind.JsonNode;
//////////import com.fasterxml.jackson.databind.ObjectMapper;
//////////import com.opc.client.service.OpcUaBrowseService;
//////////
//////////@Component
//////////public class OpcUaWebSocketHandler extends TextWebSocketHandler {
//////////
//////////    private final OpcUaBrowseService browseService;
//////////    private final ObjectMapper objectMapper = new ObjectMapper();
//////////
//////////    public OpcUaWebSocketHandler(OpcUaBrowseService browseService) {
//////////        this.browseService = browseService;
//////////    }
//////////
//////////
//////////    @Override
//////////    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
//////////        Map<String, Object> response;
//////////        JsonNode request = null;
//////////        String action = null;
//////////
//////////        try {
//////////            request = objectMapper.readTree(message.getPayload());
//////////            action = request.path("action").asText();
//////////
//////////            switch (action) {
//////////                case "browseNode":
//////////                    String nodeId = request.path("nodeId").asText();
//////////                    List<Map<String, Object>> nodeResults = browseService.browseNode(nodeId);
//////////                    response = createSuccessResponse("browseResults", nodeResults);
//////////                    break;
//////////
//////////                case "browseRoot":
//////////                    Map<String, Object> rootStructure = new LinkedHashMap<>();
//////////                    rootStructure.put("objects", browseService.browseNode("i=85"));
//////////                    rootStructure.put("types", browseService.browseNode("i=86"));
//////////                    rootStructure.put("views", browseService.browseNode("i=87"));
//////////                    rootStructure.put("server", browseService.browseNode("i=2253"));
//////////                    rootStructure.put("commonRoots", browseService.getRootNodes());
//////////                    response = createSuccessResponse("rootStructure", rootStructure);
//////////                    break;
//////////
//////////                default:
//////////                    response = createErrorResponse("Unknown action: " + action);
//////////            }
//////////
//////////        } catch (Exception e) {
//////////            response = createErrorResponse("Error processing message: " + e.getMessage());
//////////        }
//////////
//////////        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
//////////    }
//////////
//////////    
//////////    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
//////////        Map<String, Object> response = new LinkedHashMap<>();
//////////        response.put("status", "success");
//////////        response.put("timestamp", Instant.now().toString());
//////////        response.put(dataKey, data);
//////////        return response;
//////////    }
//////////
//////////    private Map<String, Object> createErrorResponse(String errorMessage) {
//////////        Map<String, Object> response = new LinkedHashMap<>();
//////////        response.put("status", "error");
//////////        response.put("timestamp", Instant.now().toString());
//////////        response.put("message", errorMessage);
//////////        return response;
//////////    }
//////////}
////////
////////package com.opc.client.handler;
////////
////////import java.io.IOException;
////////import java.time.Instant;
////////import java.util.LinkedHashMap;
////////import java.util.List;
////////import java.util.Map;
////////import java.util.stream.Collectors;
////////
////////import org.springframework.stereotype.Component;
////////import org.springframework.web.socket.TextMessage;
////////import org.springframework.web.socket.WebSocketSession;
////////import org.springframework.web.socket.handler.TextWebSocketHandler;
////////
////////import com.fasterxml.jackson.databind.JsonNode;
////////import com.fasterxml.jackson.databind.ObjectMapper;
////////import com.opc.client.service.OpcUaBrowseService;
////////import com.opc.client.service.SubscriptionGroupManager;
////////
////////@Component
////////public class OpcUaWebSocketHandler extends TextWebSocketHandler {
////////
////////    private final OpcUaBrowseService browseService;
////////    private final SubscriptionGroupManager groupManager;
////////    private final ObjectMapper objectMapper = new ObjectMapper();
////////
////////    public OpcUaWebSocketHandler(OpcUaBrowseService browseService, SubscriptionGroupManager groupManager) {
////////        this.browseService = browseService;
////////        this.groupManager = groupManager;
////////    }
////////
////////    @Override
////////    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
////////        Map<String, Object> response;
////////        JsonNode request = null;
////////        String action = null;
////////
////////        try {
////////            request = objectMapper.readTree(message.getPayload());
////////            action = request.path("action").asText();
////////
////////            switch (action) {
////////                case "browseNode":
////////                    response = handleBrowseNode(request);
////////                    break;
////////
////////                case "browseRoot":
////////                    response = handleBrowseRoot();
////////                    break;
////////
////////                case "browseRecursive":
////////                    response = handleBrowseRecursive(request);
////////                    break;
////////
////////                case "createSubscriptionGroup":
////////                    response = handleCreateSubscriptionGroup(request);
////////                    break;
////////
////////                case "updateGroupScanRate":
////////                    response = handleUpdateGroupScanRate(request);
////////                    break;
////////
////////                case "removeSubscriptionGroup":
////////                    response = handleRemoveSubscriptionGroup(request);
////////                    break;
////////
////////                case "getSubscriptionGroups":
////////                    response = handleGetSubscriptionGroups();
////////                    break;
////////
////////                case "activateGroup":
////////                    response = handleActivateGroup(request);
////////                    break;
////////
////////                case "deactivateGroup":
////////                    response = handleDeactivateGroup(request);
////////                    break;
////////                
////////                case "addTagToGroup":
////////                    response = handleAddTagToGroup(request);
////////                    break;
////////
////////                case "removeTagFromGroup":
////////                    response = handleRemoveTagFromGroup(request);
////////                    break;
////////
////////                case "activateTag":
////////                    response = handleActivateTag(request);
////////                    break;
////////
////////                case "deactivateTag":
////////                    response = handleDeactivateTag(request);
////////                    break;
////////
////////                case "getGroupTags":
////////                    response = handleGetGroupTags(request);
////////                    break;
////////
////////                case "getActiveTags":
////////                    response = handleGetActiveTags(request);
////////                    break;
////////
////////                default:
////////                    response = createErrorResponse("Unknown action: " + action);
////////            }
////////
////////        } catch (Exception e) {
////////            response = createErrorResponse("Error processing message: " + e.getMessage());
////////        }
////////
////////        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
////////    }
////////    
////////    private Map<String, Object> handleAddTagToGroup(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            String nodeId = request.path("nodeId").asText();
////////            String tagName = request.path("tagName").asText();
////////            String dataType = request.path("dataType").asText("Unknown");
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            if (nodeId == null || nodeId.isEmpty()) {
////////                return createErrorResponse("Node ID is required");
////////            }
////////            if (tagName == null || tagName.isEmpty()) {
////////                return createErrorResponse("Tag name is required");
////////            }
////////            
////////            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
////////            
////////            if (success) {
////////                Map<String, Object> tagInfo = new LinkedHashMap<>();
////////                tagInfo.put("groupId", groupId);
////////                tagInfo.put("nodeId", nodeId);
////////                tagInfo.put("tagName", tagName);
////////                tagInfo.put("dataType", dataType);
////////                tagInfo.put("status", "added");
////////                return createSuccessResponse("tagAdded", tagInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error adding tag: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleRemoveTagFromGroup(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            String tagId = request.path("tagId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            if (tagId == null || tagId.isEmpty()) {
////////                return createErrorResponse("Tag ID is required");
////////            }
////////            
////////            boolean success = groupManager.removeTagFromGroup(groupId, tagId);
////////            
////////            if (success) {
////////                Map<String, Object> removalInfo = new LinkedHashMap<>();
////////                removalInfo.put("groupId", groupId);
////////                removalInfo.put("tagId", tagId);
////////                removalInfo.put("status", "removed");
////////                return createSuccessResponse("tagRemoved", removalInfo);
////////            } else {
////////                return createErrorResponse("Tag or group not found");
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error removing tag: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleActivateTag(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            String tagId = request.path("tagId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            if (tagId == null || tagId.isEmpty()) {
////////                return createErrorResponse("Tag ID is required");
////////            }
////////            
////////            boolean success = groupManager.activateTag(groupId, tagId);
////////            
////////            if (success) {
////////                Map<String, Object> activationInfo = new LinkedHashMap<>();
////////                activationInfo.put("groupId", groupId);
////////                activationInfo.put("tagId", tagId);
////////                activationInfo.put("status", "activated");
////////                return createSuccessResponse("tagActivated", activationInfo);
////////            } else {
////////                return createErrorResponse("Tag or group not found");
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error activating tag: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleDeactivateTag(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            String tagId = request.path("tagId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            if (tagId == null || tagId.isEmpty()) {
////////                return createErrorResponse("Tag ID is required");
////////            }
////////            
////////            boolean success = groupManager.deactivateTag(groupId, tagId);
////////            
////////            if (success) {
////////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
////////                deactivationInfo.put("groupId", groupId);
////////                deactivationInfo.put("tagId", tagId);
////////                deactivationInfo.put("status", "deactivated");
////////                return createSuccessResponse("tagDeactivated", deactivationInfo);
////////            } else {
////////                return createErrorResponse("Tag or group not found");
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error deactivating tag: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleGetGroupTags(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            List<SubscriptionGroupManager.TagConfiguration> tags = groupManager.getGroupTags(groupId);
////////            
////////            // Convert to simple map for response
////////            List<Map<String, Object>> tagsInfo = tags.stream()
////////                .map(tag -> {
////////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
////////                    tagInfo.put("tagId", tag.getTagId());
////////                    tagInfo.put("nodeId", tag.getNodeId());
////////                    tagInfo.put("tagName", tag.getTagName());
////////                    tagInfo.put("dataType", tag.getDataType());
////////                    tagInfo.put("active", tag.isActive());
////////                    tagInfo.put("createdAt", tag.getCreatedAt().toString());
////////                    return tagInfo;
////////                })
////////                .collect(Collectors.toList());
////////            
////////            Map<String, Object> responseData = new LinkedHashMap<>();
////////            responseData.put("groupId", groupId);
////////            responseData.put("tags", tagsInfo);
////////            responseData.put("totalTags", tagsInfo.size());
////////            
////////            return createSuccessResponse("groupTags", responseData);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error getting group tags: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleGetActiveTags(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            List<SubscriptionGroupManager.TagConfiguration> activeTags = groupManager.getActiveTags(groupId);
////////            
////////            // Convert to simple map for response
////////            List<Map<String, Object>> tagsInfo = activeTags.stream()
////////                .map(tag -> {
////////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
////////                    tagInfo.put("tagId", tag.getTagId());
////////                    tagInfo.put("nodeId", tag.getNodeId());
////////                    tagInfo.put("tagName", tag.getTagName());
////////                    tagInfo.put("dataType", tag.getDataType());
////////                    tagInfo.put("active", tag.isActive());
////////                    return tagInfo;
////////                })
////////                .collect(Collectors.toList());
////////            
////////            Map<String, Object> responseData = new LinkedHashMap<>();
////////            responseData.put("groupId", groupId);
////////            responseData.put("activeTags", tagsInfo);
////////            responseData.put("totalActive", tagsInfo.size());
////////            
////////            return createSuccessResponse("activeTags", responseData);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error getting active tags: " + e.getMessage());
////////        }
////////        }
////////
////////    private Map<String, Object> handleBrowseNode(JsonNode request) {
////////        try {
////////            String nodeId = request.path("nodeId").asText();
////////            if (nodeId == null || nodeId.isEmpty()) {
////////                return createErrorResponse("nodeId is required for browseNode action");
////////            }
////////            
////////            List<Map<String, Object>> nodeResults = browseService.browseNode(nodeId);
////////            return createSuccessResponse("browseResults", nodeResults);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error browsing node: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleBrowseRoot() {
////////        try {
////////            Map<String, Object> rootStructure = new LinkedHashMap<>();
////////            rootStructure.put("objects", browseService.browseNode("i=85"));
////////            rootStructure.put("types", browseService.browseNode("i=86"));
////////            rootStructure.put("views", browseService.browseNode("i=87"));
////////            rootStructure.put("server", browseService.browseNode("i=2253"));
////////            rootStructure.put("commonRoots", browseService.getRootNodes());
////////            return createSuccessResponse("rootStructure", rootStructure);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error browsing root: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleBrowseRecursive(JsonNode request) {
////////        try {
////////            String nodeId = request.path("nodeId").asText();
////////            int maxDepth = request.path("maxDepth").asInt(3);
////////            
////////            if (nodeId == null || nodeId.isEmpty()) {
////////                return createErrorResponse("nodeId is required for browseRecursive action");
////////            }
////////            
////////            List<Map<String, Object>> recursiveResults = browseService.browseRecursive(nodeId, maxDepth);
////////            return createSuccessResponse("recursiveBrowse", recursiveResults);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error browsing recursively: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleCreateSubscriptionGroup(JsonNode request) {
////////        try {
////////            String groupName = request.path("groupName").asText();
////////            double scanRate = request.path("scanRate").asDouble(1000.0); // Default 1000ms
////////            
////////            // Validate scan rate
////////            if (scanRate < 100) {
////////                return createErrorResponse("Scan rate must be at least 100ms");
////////            }
////////            
////////            if (groupName == null || groupName.isEmpty()) {
////////                return createErrorResponse("groupName is required");
////////            }
////////            
////////            String groupId = groupManager.createSubscriptionGroup(groupName, scanRate);
////////            SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////            
////////            Map<String, Object> groupInfo = new LinkedHashMap<>();
////////            groupInfo.put("groupId", groupId);
////////            groupInfo.put("groupName", config.getGroupName());
////////            groupInfo.put("scanRate", config.getScanRate());
////////            groupInfo.put("active", config.isActive());
////////            groupInfo.put("status", "configured");
////////            
////////            return createSuccessResponse("subscriptionGroup", groupInfo);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error creating subscription group: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleUpdateGroupScanRate(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            double newScanRate = request.path("newScanRate").asDouble();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            if (newScanRate < 100) {
////////                return createErrorResponse("Scan rate must be at least 100ms");
////////            }
////////            
////////            boolean success = groupManager.updateGroupScanRate(groupId, newScanRate);
////////            
////////            if (success) {
////////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////                Map<String, Object> updateInfo = new LinkedHashMap<>();
////////                updateInfo.put("groupId", groupId);
////////                updateInfo.put("groupName", config.getGroupName());
////////                updateInfo.put("newScanRate", config.getScanRate());
////////                updateInfo.put("active", config.isActive());
////////                updateInfo.put("status", "updated");
////////                return createSuccessResponse("scanRateUpdate", updateInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error updating scan rate: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleRemoveSubscriptionGroup(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            boolean success = groupManager.removeSubscriptionGroup(groupId);
////////            
////////            if (success) {
////////                Map<String, Object> removalInfo = new LinkedHashMap<>();
////////                removalInfo.put("groupId", groupId);
////////                removalInfo.put("status", "removed");
////////                return createSuccessResponse("groupRemoval", removalInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error removing subscription group: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleGetSubscriptionGroups() {
////////        try {
////////            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = groupManager.getActiveGroups();
////////            
////////            // Convert to simple map for response
////////            Map<String, Object> groupsInfo = new LinkedHashMap<>();
////////            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
////////                Map<String, Object> groupInfo = new LinkedHashMap<>();
////////                groupInfo.put("groupName", entry.getValue().getGroupName());
////////                groupInfo.put("scanRate", entry.getValue().getScanRate());
////////                groupInfo.put("active", entry.getValue().isActive());
////////                groupsInfo.put(entry.getKey(), groupInfo);
////////            }
////////            
////////            return createSuccessResponse("subscriptionGroups", groupsInfo);
////////        } catch (Exception e) {
////////            return createErrorResponse("Error getting subscription groups: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleActivateGroup(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            boolean success = groupManager.setGroupActive(groupId, true);
////////            
////////            if (success) {
////////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////                Map<String, Object> activationInfo = new LinkedHashMap<>();
////////                activationInfo.put("groupId", groupId);
////////                activationInfo.put("groupName", config.getGroupName());
////////                activationInfo.put("active", config.isActive());
////////                activationInfo.put("status", "activated");
////////                return createSuccessResponse("groupActivation", activationInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error activating group: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> handleDeactivateGroup(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            
////////            boolean success = groupManager.setGroupActive(groupId, false);
////////            
////////            if (success) {
////////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
////////                deactivationInfo.put("groupId", groupId);
////////                deactivationInfo.put("groupName", config.getGroupName());
////////                deactivationInfo.put("active", config.isActive());
////////                deactivationInfo.put("status", "deactivated");
////////                return createSuccessResponse("groupDeactivation", deactivationInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
////////        } catch (Exception e) {
////////            return createErrorResponse("Error deactivating group: " + e.getMessage());
////////        }
////////    }
////////
////////    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
////////        Map<String, Object> response = new LinkedHashMap<>();
////////        response.put("status", "success");
////////        response.put("timestamp", Instant.now().toString());
////////        response.put(dataKey, data);
////////        return response;
////////    }
////////
////////    private Map<String, Object> createErrorResponse(String errorMessage) {
////////        Map<String, Object> response = new LinkedHashMap<>();
////////        response.put("status", "error");
////////        response.put("timestamp", Instant.now().toString());
////////        response.put("message", errorMessage);
////////        return response;
////////    }
////////}
//////package com.opc.client.handler;
//////
//////import java.io.IOException;
//////import java.time.Instant;
//////import java.util.ArrayList;
//////import java.util.HashMap;
//////import java.util.LinkedHashMap;
//////import java.util.List;
//////import java.util.Map;
//////import java.util.Set;
//////import java.util.concurrent.CompletableFuture;
//////import java.util.concurrent.TimeUnit;
//////import java.util.concurrent.TimeoutException;
//////import java.util.stream.Collectors;
//////
//////import org.springframework.stereotype.Component;
//////import org.springframework.web.socket.TextMessage;
//////import org.springframework.web.socket.WebSocketSession;
//////import org.springframework.web.socket.handler.TextWebSocketHandler;
//////
//////import com.fasterxml.jackson.databind.JsonNode;
//////import com.fasterxml.jackson.databind.ObjectMapper;
//////import com.opc.client.service.OpcUaBrowseService;
//////import com.opc.client.service.SubscriptionGroupManager;
//////import com.opc.client.service.OpcUaMonitoringService;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
//////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
//////import com.opc.client.config.OpcUaClientConfiguration;
//////@Component
//////public class OpcUaWebSocketHandler extends TextWebSocketHandler {
//////
//////    private final OpcUaBrowseService browseService;
//////    private final SubscriptionGroupManager groupManager;
//////    private final OpcUaMonitoringService monitoringService;
//////    private final OpcUaClientConfiguration clientConfig;
//////    private final ObjectMapper objectMapper = new ObjectMapper();
//////
//////    public OpcUaWebSocketHandler(OpcUaBrowseService browseService, SubscriptionGroupManager groupManager, OpcUaMonitoringService monitoringService, OpcUaClientConfiguration clientConfig) {
//////        this.browseService = browseService;
//////        this.groupManager = groupManager;
//////        this.monitoringService = monitoringService;
//////        this.clientConfig = clientConfig;
//////        
//////        // Setup monitoring callbacks for WebSocket notifications
//////        setupMonitoringCallbacks();
//////    }
//////
//////    @Override
//////    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
//////        Map<String, Object> response;
//////        JsonNode request = null;
//////        String action = null;
//////
//////        try {
//////            request = objectMapper.readTree(message.getPayload());
//////            action = request.path("action").asText();
//////
//////            switch (action) {
//////                case "browseNode":
//////                    response = handleBrowseNode(request);
//////                    break;
//////
//////                case "browseRoot":
//////                    response = handleBrowseRoot();
//////                    break;
//////
//////                case "browseRecursive":
//////                    response = handleBrowseRecursive(request);
//////                    break;
//////                    
//////                case "browseForTags":
//////                    response = handleBrowseForTags(request);
//////                    break;
//////                    
//////                case "browseAndAddTag":
//////                    response = handleBrowseAndAddTag(request);
//////                    break;
//////                    
//////                case "batchAddTags":
//////                    response = handleBatchAddTags(request);
//////                    break;
//////
//////                case "createSubscriptionGroup":
//////                    response = handleCreateSubscriptionGroup(request);
//////                    break;
//////
//////                case "updateGroupScanRate":
//////                    response = handleUpdateGroupScanRate(request);
//////                    break;
//////
//////                case "removeSubscriptionGroup":
//////                    response = handleRemoveSubscriptionGroup(request);
//////                    break;
//////
//////                case "getSubscriptionGroups":
//////                    response = handleGetSubscriptionGroups();
//////                    break;
//////
//////                case "activateGroup":
//////                    response = handleActivateGroup(request);
//////                    break;
//////
//////                case "deactivateGroup":
//////                    response = handleDeactivateGroup(request);
//////                    break;
//////                
//////                case "addTagToGroup":
//////                    response = handleAddTagToGroup(request);
//////                    break;
//////
//////                case "removeTagFromGroup":
//////                    response = handleRemoveTagFromGroup(request);
//////                    break;
//////
//////                case "activateTag":
//////                    response = handleActivateTag(request);
//////                    break;
//////
//////                case "deactivateTag":
//////                    response = handleDeactivateTag(request);
//////                    break;
//////
//////                case "getGroupTags":
//////                    response = handleGetGroupTags(request);
//////                    break;
//////
//////                case "getActiveTags":
//////                    response = handleGetActiveTags(request);
//////                    break;
//////                    
//////                 // Monitoring cases to handleTextMessage switch statement
//////                case "startMonitoringGroup":
//////                    response = handleStartMonitoringGroup(request);
//////                    break;
//////
//////                case "stopMonitoringGroup":
//////                    response = handleStopMonitoringGroup(request);
//////                    break;
//////
//////                case "getCurrentValues":
//////                    response = handleGetCurrentValues(request);
//////                    break;
//////
//////                case "getMonitoredGroups":
//////                    response = handleGetMonitoredGroups();
//////                    break;
//////                    
//////                case "writeTag":
//////                    response = handleWriteTag(request);
//////                    break;
//////                    
//////                case "readTag":
//////                    response = handleReadTag(request);
//////                    break;
//////                    
//////                case "discoverServers":
//////                    response = handleDiscoverServers(request);
//////                    break;
//////                    
//////                case "addServer":
//////                    response = handleAddServer(request);
//////                    break;
//////                    
//////                case "connectServer":
//////                    response = handleConnectServer(request);
//////                    break;
//////                    
//////                case "disconnectServer":
//////                    response = handleDisconnectServer(request);
//////                    break;
//////                
//////
//////                default:
//////                    response = createErrorResponse("Unknown action: " + action);
//////            }
//////
//////        } catch (Exception e) {
//////            response = createErrorResponse("Error processing message: " + e.getMessage());
//////        }
//////
//////        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
//////    }
//////    
//////    
//////    private Map<String, Object> handleDiscoverServers(JsonNode request) {
//////        try {
//////            List<Map<String, Object>> servers = clientConfig.discoverLocalServers();
//////            return createSuccessResponse("discoveredServers", servers);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error discovering servers: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleAddServer(JsonNode request) {
//////        try {
//////            Map<String, Object> serverData = new HashMap<>();
//////            serverData.put("name", request.path("name").asText());
//////            serverData.put("endpointUrl", request.path("endpointUrl").asText());
//////            serverData.put("securityPolicy", request.path("securityPolicy").asText("None"));
//////            serverData.put("autoConnect", request.path("autoConnect").asBoolean(false));
//////            
//////            Map<String, Object> result = clientConfig.addServer(serverData);
//////            return createSuccessResponse("serverAdded", result);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error adding server: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleConnectServer(JsonNode request) {
//////        try {
//////            String serverId = request.path("serverId").asText();
//////            Map<String, Object> result = clientConfig.connectToServer(serverId);
//////            
//////            if (Boolean.TRUE.equals(result.get("success"))) {
//////                return createSuccessResponse("serverConnected", result);
//////            } else {
//////                return createErrorResponse((String) result.getOrDefault("error", "Connection failed"));
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error connecting to server: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleDisconnectServer(JsonNode request) {
//////        try {
//////            String serverId = request.path("serverId").asText();
//////            Map<String, Object> result = clientConfig.disconnectFromServer(serverId);
//////            
//////            if (Boolean.TRUE.equals(result.get("success"))) {
//////                return createSuccessResponse("serverDisconnected", result);
//////            } else {
//////                return createErrorResponse((String) result.getOrDefault("error", "Disconnection failed"));
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error disconnecting from server: " + e.getMessage());
//////        }
//////    }
//////    
//////    private Map<String, Object> handleStartMonitoringGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            CompletableFuture<Boolean> result = monitoringService.startMonitoringGroup(groupId);
//////            boolean success = result.get(30, TimeUnit.SECONDS); // Wait with timeout
//////            
//////            if (success) {
//////                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
//////                monitoringInfo.put("groupId", groupId);
//////                monitoringInfo.put("status", "monitoring_started");
//////                monitoringInfo.put("timestamp", Instant.now().toString());
//////                return createSuccessResponse("monitoringStarted", monitoringInfo);
//////            } else {
//////                return createErrorResponse("Failed to start monitoring group: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error starting monitoring: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleStopMonitoringGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            CompletableFuture<Boolean> result = monitoringService.stopMonitoringGroup(groupId);
//////            boolean success = result.get(10, TimeUnit.SECONDS);
//////            
//////            if (success) {
//////                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
//////                monitoringInfo.put("groupId", groupId);
//////                monitoringInfo.put("status", "monitoring_stopped");
//////                monitoringInfo.put("timestamp", Instant.now().toString());
//////                return createSuccessResponse("monitoringStopped", monitoringInfo);
//////            } else {
//////                return createErrorResponse("Failed to stop monitoring group: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error stopping monitoring: " + e.getMessage());
//////        }
//////    }
//////    
////////    private Map<String, Object> handleWriteTag(JsonNode request) {
////////        try {
////////            String groupId = request.path("groupId").asText();
////////            String tagId = request.path("tagId").asText();
////////            JsonNode valueNode = request.path("value");
////////            
////////            if (groupId == null || groupId.isEmpty()) {
////////                return createErrorResponse("Group ID is required");
////////            }
////////            if (tagId == null || tagId.isEmpty()) {
////////                return createErrorResponse("Tag ID is required");
////////            }
////////            if (valueNode.isMissingNode()) {
////////                return createErrorResponse("Value is required");
////////            }
////////            
////////            // Convert JSON value to appropriate Java type
////////            Object value = convertJsonValue(valueNode);
////////            
////////            CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(groupId, tagId, value);
////////            
////////            // Wait for the async write to complete with timeout
////////            StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
////////            
////////            Map<String, Object> writeResult = new LinkedHashMap<>();
////////            writeResult.put("groupId", groupId);
////////            writeResult.put("tagId", tagId);
////////            writeResult.put("value", value);
////////            writeResult.put("statusCode", status.getValue());
////////            writeResult.put("status", status.isGood() ? "success" : "failed");
////////            writeResult.put("timestamp", Instant.now().toString());
////////            
////////            if (status.isGood()) {
////////                return createSuccessResponse("Write Request : ", writeResult);
////////            } else {
////////                writeResult.put("error", "Write operation failed with status: " + status);
////////                return createErrorResponse("Write failed: " + status);
////////            }
////////            
////////        } catch (Exception e) {
////////            return createErrorResponse("Error writing tag: " + e.getMessage());
////////        }
////////    }
//////    private Map<String, Object> handleWriteTag(JsonNode request) {
//////        try {
//////            String nodeId = request.path("nodeId").asText();
//////            JsonNode valueNode = request.path("value");
//////            
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("Node ID is required");
//////            }
//////            if (valueNode.isMissingNode()) {
//////                return createErrorResponse("Value is required");
//////            }
//////            
//////            // Convert JSON value to appropriate Java type
//////            Object value = convertJsonValue(valueNode);
//////            
//////            CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(nodeId, value);
//////            
//////            // Wait for the async write to complete with timeout
//////            StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
//////            
//////            Map<String, Object> writeResult = new LinkedHashMap<>();
//////            writeResult.put("nodeId", nodeId);
//////            writeResult.put("value", value);
//////            writeResult.put("statusCode", status.getValue());
//////            writeResult.put("status", status.isGood() ? "success" : "failed");
//////            writeResult.put("timestamp", Instant.now().toString());
//////            
//////            if (status.isGood()) {
//////                return createSuccessResponse("Write Request : ", writeResult);
//////            } else {
//////                writeResult.put("error", "Write operation failed with status: " + status);
//////                return createErrorResponse("Write failed: " + status);
//////            }
//////            
//////        } catch (Exception e) {
//////            return createErrorResponse("Error writing tag: " + e.getMessage());
//////        }
//////    }
//////    
//////    private Map<String, Object> handleReadTag(JsonNode request) {
//////        try {
//////            String nodeId = request.path("nodeId").asText();
//////            
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("Node ID is required");
//////            }
//////            
//////            // Use the existing monitoringService.readTagAsync method
//////            CompletableFuture<DataValue> readFuture = monitoringService.readTagAsync(nodeId);
//////            
//////            // Wait for the async read to complete with timeout
//////            DataValue dataValue = readFuture.get(15, TimeUnit.SECONDS);
//////            
//////            Map<String, Object> readResult = new LinkedHashMap<>();
//////            readResult.put("nodeId", nodeId);
//////            readResult.put("value", convertVariantToObject(dataValue.getValue()));
//////            readResult.put("statusCode", dataValue.getStatusCode().getValue());
//////            readResult.put("status", dataValue.getStatusCode().isGood() ? "success" : "failed");
//////            readResult.put("timestamp", dataValue.getServerTime() != null ? 
//////                          dataValue.getServerTime().toString() : Instant.now().toString());
//////            readResult.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
//////                          dataValue.getSourceTime().toString() : null);
//////            
//////            if (dataValue.getStatusCode().isGood()) {
//////                return createSuccessResponse("Read Request : ", readResult);
//////            } else {
//////                readResult.put("error", "Read operation failed with status: " + dataValue.getStatusCode());
//////                return createErrorResponse("Read failed: " + dataValue.getStatusCode());
//////            }
//////            
//////        } catch (TimeoutException e) {
//////            return createErrorResponse("Read operation timed out");
//////        } catch (Exception e) {
//////            return createErrorResponse("Error reading tag: " + e.getMessage());
//////        }
//////    }
//////
//////    // Helper method to convert Variant to Java object (keep this in WebSocketHandler)
//////    private Object convertVariantToObject(Variant variant) {
//////        if (variant == null) {
//////            return null;
//////        }
//////        
//////        Object value = variant.getValue();
//////        
//////        // Handle specific OPC UA types
//////        if (value instanceof UByte) {
//////            return ((UByte) value).intValue();
//////        } else if (value instanceof UShort) {
//////            return ((UShort) value).intValue();
//////        } else if (value instanceof UInteger) {
//////            return ((UInteger) value).longValue();
//////        } else if (value instanceof ULong) {
//////            return ((ULong) value).longValue();
//////        } else if (value instanceof DateTime) {
//////            return ((DateTime) value).getJavaDate().toInstant().toString();
//////        } else if (value instanceof LocalizedText) {
//////            return ((LocalizedText) value).getText();
//////        } else if (value instanceof QualifiedName) {
//////            return ((QualifiedName) value).toString();
//////        } else if (value instanceof NodeId) {
//////            return ((NodeId) value).toParseableString();
//////        }
//////        
//////        return value;
//////    }
//////
//////    
//////    /**
//////     * Convert JSON value to appropriate Java type for OPC UA writing
//////     */
//////    private Object convertJsonValue(JsonNode valueNode) {
//////        if (valueNode.isBoolean()) {
//////            return valueNode.asBoolean();
//////        } else if (valueNode.isInt()) {
//////            return valueNode.asInt();
//////        } else if (valueNode.isLong()) {
//////            return valueNode.asLong();
//////        } else if (valueNode.isDouble()) {
//////            return valueNode.asDouble();
//////        } else if (valueNode.isFloat()) {
//////            return valueNode.floatValue();
//////        } else if (valueNode.isTextual()) {
//////            return valueNode.asText();
//////        } else {
//////            // For other types, return as string
//////            return valueNode.toString();
//////        }
//////    }
//////
//////    private Map<String, Object> handleGetCurrentValues(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            Map<String, DataValue> currentValues = monitoringService.getCurrentValues(groupId);
//////            
//////            // Convert DataValue to simple map for response
//////            Map<String, Object> valuesMap = new LinkedHashMap<>();
//////            for (Map.Entry<String, DataValue> entry : currentValues.entrySet()) {
//////                Map<String, Object> valueInfo = new LinkedHashMap<>();
//////                DataValue dataValue = entry.getValue();
//////                
//////                valueInfo.put("value", dataValue.getValue().getValue());
//////                valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
//////                valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
//////                    dataValue.getSourceTime().toString() : null);
//////                valueInfo.put("serverTimestamp", dataValue.getSourceTime() != null ? 
//////                    dataValue.getSourceTime().toString() : null);
//////                
//////                valuesMap.put(entry.getKey(), valueInfo);
//////            }
//////            
//////            Map<String, Object> responseData = new LinkedHashMap<>();
//////            responseData.put("groupId", groupId);
//////            responseData.put("values", valuesMap);
//////            responseData.put("totalValues", valuesMap.size());
//////            responseData.put("timestamp", Instant.now().toString());
//////            
//////            return createSuccessResponse("currentValues", responseData);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error getting current values: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleGetMonitoredGroups() {
//////        try {
//////            Set<String> monitoredGroups = monitoringService.getMonitoredGroups();
//////            
//////            Map<String, Object> groupsInfo = new LinkedHashMap<>();
//////            for (String groupId : monitoredGroups) {
//////                Map<String, Object> groupInfo = new LinkedHashMap<>();
//////                groupInfo.put("monitored", true);
//////                groupInfo.put("totalTags", monitoringService.getCurrentValues(groupId).size());
//////                groupsInfo.put(groupId, groupInfo);
//////            }
//////            
//////            return createSuccessResponse("monitoredGroups", groupsInfo);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error getting monitored groups: " + e.getMessage());
//////        }
//////    }
//////
//////    // Setup WebSocket notifications for real-time data
//////    private void setupMonitoringCallbacks() {
//////        // Data update callback
//////        monitoringService.addDataCallback((groupId, updates) -> {
//////            try {
//////                Map<String, Object> notification = new LinkedHashMap<>();
//////                notification.put("type", "dataUpdate");
//////                notification.put("groupId", groupId);
//////                notification.put("timestamp", Instant.now().toString());
//////                
//////                Map<String, Object> updatesMap = new LinkedHashMap<>();
//////                for (Map.Entry<String, DataValue> entry : updates.entrySet()) {
//////                    Map<String, Object> valueInfo = new LinkedHashMap<>();
//////                    DataValue dataValue = entry.getValue();
//////                    
//////                    valueInfo.put("value", dataValue.getValue().getValue());
//////                    valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
//////                    valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
//////                        dataValue.getSourceTime().toString() : null);
//////                    
//////                    updatesMap.put(entry.getKey(), valueInfo);
//////                }
//////                notification.put("updates", updatesMap);
//////                
//////                // Broadcast to all connected sessions
//////                broadcastMessage(objectMapper.writeValueAsString(notification));
//////                
//////            } catch (Exception e) {
//////                System.err.println("Error sending data update notification: " + e.getMessage());
//////            }
//////        });
//////        
//////        // Error callback
//////        monitoringService.addErrorCallback((groupId, errors) -> {
//////            try {
//////                Map<String, Object> notification = new LinkedHashMap<>();
//////                notification.put("type", "errorUpdate");
//////                notification.put("groupId", groupId);
//////                notification.put("timestamp", Instant.now().toString());
//////                notification.put("errors", errors);
//////                
//////                broadcastMessage(objectMapper.writeValueAsString(notification));
//////                
//////            } catch (Exception e) {
//////                System.err.println("Error sending error notification: " + e.getMessage());
//////            }
//////        });
//////    }
//////
//////    // Helper method to broadcast to all WebSocket sessions
//////    private void broadcastMessage(String message) {
//////        // You'll need to track active WebSocket sessions
//////        // This is a simplified version - you'll need to implement session management
//////        System.out.println("Broadcasting: " + message);
//////        // Implementation depends on how you manage WebSocket sessions
//////    }
//////    
//////    private Map<String, Object> handleAddTagToGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            String nodeId = request.path("nodeId").asText(); // Use EXACT nodeId from browsing
//////            String tagName = request.path("tagName").asText();
//////            String dataType = request.path("dataType").asText("Unknown");
//////            
//////            // Validate that nodeId is in correct format
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("Node ID is required and must be in exact format from browsing");
//////            }
//////            
//////            // Verify nodeId format matches browsing pattern
//////            if (!isValidNodeIdFormat(nodeId)) {
//////                return createErrorResponse("Invalid Node ID format. Use exact Node ID from browsing results");
//////            }
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (tagName == null || tagName.isEmpty()) {
//////                return createErrorResponse("Tag name is required");
//////            }
//////            
//////            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
//////            
//////            if (success) {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                // Find the tag by exact nodeId match
//////                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//////                    .filter(tag -> tag.getNodeId().equals(nodeId)) // Exact match
//////                    .findFirst()
//////                    .orElse(null);
//////                
//////                Map<String, Object> tagInfo = new LinkedHashMap<>();
//////                tagInfo.put("groupId", groupId);
//////                tagInfo.put("nodeId", nodeId); // Return the exact nodeId used
//////                tagInfo.put("tagName", tagName);
//////                tagInfo.put("dataType", dataType);
//////                if (addedTag != null) {
//////                    tagInfo.put("tagId", addedTag.getTagId());
//////                    tagInfo.put("active", addedTag.isActive());
//////                    tagInfo.put("inherited", addedTag.isInheritedActive());
//////                }
//////                tagInfo.put("status", "added");
//////                tagInfo.put("nodeIdFormat", "exact"); // Confirm exact format used
//////                return createSuccessResponse("tagAdded", tagInfo);
//////            } else {
//////                return createErrorResponse("Failed to add tag. Group not found: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error adding tag: " + e.getMessage());
//////        }
//////    }
//////    
//////    private Map<String, Object> handleBrowseForTags(JsonNode request) {
//////        try {
//////            String startingNodeId = request.path("startingNodeId").asText("i=85");
//////            int maxDepth = request.path("maxDepth").asInt(2);
//////            
//////            List<Map<String, Object>> browseResults = browseService.browseRecursive(startingNodeId, maxDepth);
////////            System.out.println("Browse Tags: " + browseResults);
//////            
//////            // Filter for Variable nodes only
//////            List<Map<String, Object>> variableNodes = browseResults.stream()
//////                .filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
//////                .collect(Collectors.toList());
//////            
//////            // Add copy-paste ready nodeId and usage instructions
//////            List<Map<String, Object>> enhancedNodes = new ArrayList<>();
//////            for (Map<String, Object> node : variableNodes) {
//////                Map<String, Object> enhancedNode = new LinkedHashMap<>(node);
//////                
//////                // Add usage instructions
//////                enhancedNode.put("usage", "Use this exact nodeId when adding as tag");
//////                enhancedNode.put("copyReady", true);
//////                
//////                enhancedNodes.add(enhancedNode);
//////            }
//////            
//////            return createSuccessResponse("browseResults", enhancedNodes);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error browsing for tags: " + e.getMessage());
//////        }
//////    }
//////
//////    // Helper method to validate nodeId format
//////    private boolean isValidNodeIdFormat(String nodeId) {
//////        if (nodeId == null) return false;
//////        
//////        // Common OPC UA NodeId formats
//////        return nodeId.startsWith("ns=") || 
//////               nodeId.startsWith("i=") || 
//////               nodeId.startsWith("s=") ||
//////               nodeId.startsWith("g=") ||
//////               nodeId.startsWith("b=");
//////    }
//////    
//////    private Map<String, Object> handleBrowseAndAddTag(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            String nodeId = request.path("nodeId").asText();
//////            String tagName = request.path("tagName").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("Node ID is required");
//////            }
//////            
//////            // Step 1: Get node attributes to determine data type
//////            Map<String, Object> nodeAttributes = browseService.getNodeAttributes(nodeId);
//////            String dataType = (String) nodeAttributes.get("dataType");
//////            String displayName = (String) nodeAttributes.get("displayName");
//////            
//////            // Use displayName as tagName if not provided
//////            if (tagName == null || tagName.isEmpty()) {
//////                tagName = displayName != null ? displayName : "Tag_" + System.currentTimeMillis();
//////            }
//////            
//////            // Step 2: Add tag to group
//////            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, 
//////                dataType != null ? dataType : "Unknown");
//////            
//////            if (success) {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//////                    .filter(tag -> tag.getNodeId().equals(nodeId))
//////                    .findFirst()
//////                    .orElse(null);
//////                
//////                Map<String, Object> tagInfo = new LinkedHashMap<>();
//////                tagInfo.put("groupId", groupId);
//////                tagInfo.put("nodeId", nodeId);
//////                tagInfo.put("tagName", tagName);
//////                tagInfo.put("dataType", dataType);
//////                tagInfo.put("displayName", displayName);
//////                if (addedTag != null) {
//////                    tagInfo.put("tagId", addedTag.getTagId());
//////                    tagInfo.put("active", addedTag.isActive());
//////                    tagInfo.put("inherited", addedTag.isInheritedActive());
//////                }
//////                tagInfo.put("status", "added");
//////                
//////                return createSuccessResponse("tagAddedFromBrowse", tagInfo);
//////            } else {
//////                return createErrorResponse("Failed to add tag to group: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error browsing and adding tag: " + e.getMessage());
//////        }
//////    }
//////
//////
//////    private Map<String, Object> handleBatchAddTags(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            JsonNode tagsArray = request.path("tags");
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (!tagsArray.isArray()) {
//////                return createErrorResponse("Tags must be an array");
//////            }
//////            
//////            List<Map<String, Object>> results = new ArrayList<>();
//////            int successCount = 0;
//////            int failureCount = 0;
//////            
//////            for (JsonNode tagNode : tagsArray) {
//////                try {
//////                    String nodeId = tagNode.path("nodeId").asText();
//////                    String tagName = tagNode.path("tagName").asText();
//////                    String dataType = tagNode.path("dataType").asText("Unknown");
//////                    Boolean active = tagNode.has("active") ? tagNode.path("active").asBoolean() : null;
//////                    
//////                    if (nodeId == null || nodeId.isEmpty()) {
//////                        failureCount++;
//////                        results.add(createTagResult("error", nodeId, "Node ID is required"));
//////                        continue;
//////                    }
//////                    
//////                    boolean success;
//////                    if (active != null) {
//////                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType, active);
//////                    } else {
//////                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
//////                    }
//////                    
//////                    if (success) {
//////                        successCount++;
//////                        SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                        SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//////                            .filter(tag -> tag.getNodeId().equals(nodeId))
//////                            .findFirst()
//////                            .orElse(null);
//////                        
//////                        Map<String, Object> tagInfo = new LinkedHashMap<>();
//////                        tagInfo.put("nodeId", nodeId);
//////                        tagInfo.put("tagName", tagName);
//////                        tagInfo.put("dataType", dataType);
//////                        if (addedTag != null) {
//////                            tagInfo.put("tagId", addedTag.getTagId());
//////                            tagInfo.put("active", addedTag.isActive());
//////                        }
//////                        tagInfo.put("status", "added");
//////                        
//////                        results.add(tagInfo);
//////                    } else {
//////                        failureCount++;
//////                        results.add(createTagResult("error", nodeId, "Failed to add tag"));
//////                    }
//////                } catch (Exception e) {
//////                    failureCount++;
//////                    results.add(createTagResult("error", tagNode.path("nodeId").asText(), e.getMessage()));
//////                }
//////            }
//////            
//////            Map<String, Object> batchResult = new LinkedHashMap<>();
//////            batchResult.put("groupId", groupId);
//////            batchResult.put("results", results);
//////            batchResult.put("successCount", successCount);
//////            batchResult.put("failureCount", failureCount);
//////            batchResult.put("totalProcessed", tagsArray.size());
//////            
//////            return createSuccessResponse("batchTagAdd", batchResult);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error in batch tag addition: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> createTagResult(String status, String nodeId, String message) {
//////        Map<String, Object> result = new LinkedHashMap<>();
//////        result.put("status", status);
//////        result.put("nodeId", nodeId);
//////        result.put("message", message);
//////        return result;
//////    }
//////    
//////
//////
//////    private Map<String, Object> handleRemoveTagFromGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            String tagId = request.path("tagId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (tagId == null || tagId.isEmpty()) {
//////                return createErrorResponse("Tag ID is required");
//////            }
//////            
//////            boolean success = groupManager.removeTagFromGroup(groupId, tagId);
//////            
//////            if (success) {
//////                Map<String, Object> removalInfo = new LinkedHashMap<>();
//////                removalInfo.put("groupId", groupId);
//////                removalInfo.put("tagId", tagId);
//////                removalInfo.put("status", "removed");
//////                return createSuccessResponse("tagRemoved", removalInfo);
//////            } else {
//////                return createErrorResponse("Tag or group not found");
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error removing tag: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleActivateTag(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            String tagId = request.path("tagId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (tagId == null || tagId.isEmpty()) {
//////                return createErrorResponse("Tag ID is required");
//////            }
//////            
//////            boolean success = groupManager.activateTag(groupId, tagId);
//////            
//////            if (success) {
//////                Map<String, Object> activationInfo = new LinkedHashMap<>();
//////                activationInfo.put("groupId", groupId);
//////                activationInfo.put("tagId", tagId);
//////                activationInfo.put("status", "activated");
//////                return createSuccessResponse("tagActivated", activationInfo);
//////            } else {
//////                return createErrorResponse("Tag or group not found");
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error activating tag: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleDeactivateTag(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            String tagId = request.path("tagId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            if (tagId == null || tagId.isEmpty()) {
//////                return createErrorResponse("Tag ID is required");
//////            }
//////            
//////            boolean success = groupManager.deactivateTag(groupId, tagId);
//////            
//////            if (success) {
//////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
//////                deactivationInfo.put("groupId", groupId);
//////                deactivationInfo.put("tagId", tagId);
//////                deactivationInfo.put("status", "deactivated");
//////                return createSuccessResponse("tagDeactivated", deactivationInfo);
//////            } else {
//////                return createErrorResponse("Tag or group not found");
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error deactivating tag: " + e.getMessage());
//////        }
//////    }
//////    
//////    private Map<String, Object> handleGetGroupTags(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            // Fetch the complete group configuration
//////            SubscriptionGroupManager.GroupConfiguration groupConfig = groupManager.getGroupConfiguration(groupId);
//////            if (groupConfig == null) {
//////                return createErrorResponse("Group not found: " + groupId);
//////            }
//////            
//////            // Get tags from the group configuration
//////            Map<String, SubscriptionGroupManager.TagConfiguration> tagsMap = groupConfig.getTags();
//////            List<SubscriptionGroupManager.TagConfiguration> tags = new ArrayList<>(tagsMap.values());
//////            
//////            // Convert tags to simple map for response
//////            List<Map<String, Object>> tagsInfo = tags.stream()
//////                .map(tag -> {
//////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
//////                    tagInfo.put("tagId", tag.getTagId());
//////                    tagInfo.put("nodeId", tag.getNodeId());
//////                    tagInfo.put("tagName", tag.getTagName());
//////                    tagInfo.put("dataType", tag.getDataType());
//////                    tagInfo.put("active", tag.isActive());
//////                    tagInfo.put("inheritedActive", tag.isInheritedActive());
//////                    tagInfo.put("createdAt", tag.getCreatedAt().toString());
//////                    tagInfo.put("lastUpdated", tag.getLastUpdated().toString());
//////                    return tagInfo;
//////                })
//////                .collect(Collectors.toList());
//////            
//////            // Build complete response with group info
//////            Map<String, Object> responseData = new LinkedHashMap<>();
//////            responseData.put("groupId", groupConfig.getGroupId());
//////            responseData.put("groupName", groupConfig.getGroupName());
//////            responseData.put("active", groupConfig.isActive());
//////            responseData.put("scanRate", groupConfig.getScanRate());
//////            responseData.put("createdAt", groupConfig.getCreatedAt().toString());
//////            responseData.put("lastUpdated", groupConfig.getLastUpdated().toString());
//////            responseData.put("tags", tagsInfo);
//////            responseData.put("totalTags", tagsInfo.size());
//////            
//////            return createSuccessResponse("groupTags", responseData);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error getting group tags: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleGetActiveTags(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            List<SubscriptionGroupManager.TagConfiguration> activeTags = groupManager.getActiveTags(groupId);
//////            
//////            // Convert to simple map for response
//////            List<Map<String, Object>> tagsInfo = activeTags.stream()
//////                .map(tag -> {
//////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
//////                    tagInfo.put("tagId", tag.getTagId());
//////                    tagInfo.put("nodeId", tag.getNodeId());
//////                    tagInfo.put("tagName", tag.getTagName());
//////                    tagInfo.put("dataType", tag.getDataType());
//////                    tagInfo.put("active", tag.isActive());
//////                    tagInfo.put("inheritedActive", tag.isInheritedActive());
//////                    return tagInfo;
//////                })
//////                .collect(Collectors.toList());
//////            
//////            Map<String, Object> responseData = new LinkedHashMap<>();
//////            responseData.put("groupId", groupId);
//////            responseData.put("activeTags", tagsInfo);
//////            responseData.put("totalActive", tagsInfo.size());
//////            
//////            return createSuccessResponse("activeTags", responseData);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error getting active tags: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleBrowseNode(JsonNode request) {
//////        try {
//////            String nodeId = request.path("nodeId").asText();
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("nodeId is required for browseNode action");
//////            }
//////            
//////            List<Map<String, Object>> nodeResults = browseService.browseNode(nodeId);
//////            return createSuccessResponse("browseResults", nodeResults);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error browsing node: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleBrowseRoot() {
//////        try {
//////            Map<String, Object> rootStructure = new LinkedHashMap<>();
//////            rootStructure.put("objects", browseService.browseNode("i=85"));
//////            rootStructure.put("types", browseService.browseNode("i=86"));
//////            rootStructure.put("views", browseService.browseNode("i=87"));
//////            rootStructure.put("server", browseService.browseNode("i=2253"));
//////            rootStructure.put("commonRoots", browseService.getRootNodes());
//////            return createSuccessResponse("rootStructure", rootStructure);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error browsing root: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleBrowseRecursive(JsonNode request) {
//////        try {
//////            String nodeId = request.path("nodeId").asText();
//////            int maxDepth = request.path("maxDepth").asInt(3);
//////            
//////            if (nodeId == null || nodeId.isEmpty()) {
//////                return createErrorResponse("nodeId is required for browseRecursive action");
//////            }
//////            
//////            List<Map<String, Object>> recursiveResults = browseService.browseRecursive(nodeId, maxDepth);
//////            return createSuccessResponse("recursiveBrowse", recursiveResults);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error browsing recursively: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleCreateSubscriptionGroup(JsonNode request) {
//////        try {
//////            String groupName = request.path("groupName").asText();
//////            double scanRate = request.path("scanRate").asDouble(1000.0); // Default 1000ms
//////            boolean activate = request.path("activate").asBoolean(false); // New parameter
//////            
//////            // Validate scan rate
//////            if (scanRate < 100) {
//////                return createErrorResponse("Scan rate must be at least 100ms");
//////            }
//////            
//////            if (groupName == null || groupName.isEmpty()) {
//////                return createErrorResponse("groupName is required");
//////            }
//////            
//////            String groupId = groupManager.createSubscriptionGroup(groupName, scanRate, activate);
//////            SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////            
//////            Map<String, Object> groupInfo = new LinkedHashMap<>();
//////            groupInfo.put("groupId", groupId);
//////            groupInfo.put("groupName", config.getGroupName());
//////            groupInfo.put("scanRate", config.getScanRate());
//////            groupInfo.put("active", config.isActive());
//////            groupInfo.put("status", "configured");
//////            
//////            return createSuccessResponse("subscriptionGroup", groupInfo);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error creating subscription group: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleUpdateGroupScanRate(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            double newScanRate = request.path("newScanRate").asDouble();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            if (newScanRate < 100) {
//////                return createErrorResponse("Scan rate must be at least 100ms");
//////            }
//////            
//////            boolean success = groupManager.updateGroupScanRate(groupId, newScanRate);
//////            
//////            if (success) {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                Map<String, Object> updateInfo = new LinkedHashMap<>();
//////                updateInfo.put("groupId", groupId);
//////                updateInfo.put("groupName", config.getGroupName());
//////                updateInfo.put("newScanRate", config.getScanRate());
//////                updateInfo.put("active", config.isActive());
//////                updateInfo.put("status", "updated");
//////                return createSuccessResponse("scanRateUpdate", updateInfo);
//////            } else {
//////                return createErrorResponse("Group not found: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error updating scan rate: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleRemoveSubscriptionGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
////////            boolean success = groupManager.removeSubscriptionGroup(groupId);
//////            
////////            if (success) {
////////                Map<String, Object> removalInfo = new LinkedHashMap<>();
////////                removalInfo.put("groupId", groupId);
////////                removalInfo.put("status", "removed");
////////                return createSuccessResponse("groupRemoval", removalInfo);
////////            } else {
////////                return createErrorResponse("Group not found: " + groupId);
////////            }
//////            
//////            Map<String, Object> removalInfo = new LinkedHashMap<>();
//////            removalInfo.put("groupId", groupId);
//////            return removalInfo;
//////        } catch (Exception e) {
//////            return createErrorResponse("Error removing subscription group: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleGetSubscriptionGroups() {
//////        try {
//////            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = groupManager.getActiveGroups();
//////            
//////            // Convert to simple map for response
//////            Map<String, Object> groupsInfo = new LinkedHashMap<>();
//////            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
//////                SubscriptionGroupManager.GroupConfiguration config = entry.getValue();
//////                Map<String, Object> groupInfo = new LinkedHashMap<>();
//////                groupInfo.put("groupName", config.getGroupName());
//////                groupInfo.put("scanRate", config.getScanRate());
//////                groupInfo.put("active", config.isActive());
//////                groupInfo.put("totalTags", config.getTags().size());
//////                groupInfo.put("activeTags", config.getActiveTags().size());
//////                groupInfo.put("createdAt", config.getCreatedAt().toString());
//////                groupsInfo.put(entry.getKey(), groupInfo);
//////            }
//////            
//////            return createSuccessResponse("subscriptionGroups", groupsInfo);
//////        } catch (Exception e) {
//////            return createErrorResponse("Error getting subscription groups: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleActivateGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            boolean updateTags = request.path("updateTags").asBoolean(false); // New parameter
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            boolean success = groupManager.setGroupActive(groupId, true, updateTags);
//////            
//////            if (success) {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                Map<String, Object> activationInfo = new LinkedHashMap<>();
//////                activationInfo.put("groupId", groupId);
//////                activationInfo.put("groupName", config.getGroupName());
//////                activationInfo.put("active", config.isActive());
//////                activationInfo.put("tagsUpdated", updateTags);
//////                activationInfo.put("totalTags", config.getTags().size());
//////                activationInfo.put("status", "activated");
//////                return createSuccessResponse("groupActivation", activationInfo);
//////            } else {
//////                return createErrorResponse("Group not found: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error activating group: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> handleDeactivateGroup(JsonNode request) {
//////        try {
//////            String groupId = request.path("groupId").asText();
//////            boolean updateTags = request.path("updateTags").asBoolean(false); // New parameter
//////            
//////            if (groupId == null || groupId.isEmpty()) {
//////                return createErrorResponse("Group ID is required");
//////            }
//////            
//////            boolean success = groupManager.setGroupActive(groupId, false, updateTags);
//////            
//////            if (success) {
//////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
//////                deactivationInfo.put("groupId", groupId);
//////                deactivationInfo.put("groupName", config.getGroupName());
//////                deactivationInfo.put("active", config.isActive());
//////                deactivationInfo.put("tagsUpdated", updateTags);
//////                deactivationInfo.put("totalTags", config.getTags().size());
//////                deactivationInfo.put("status", "deactivated");
//////                return createSuccessResponse("groupDeactivation", deactivationInfo);
//////            } else {
//////                return createErrorResponse("Group not found: " + groupId);
//////            }
//////        } catch (Exception e) {
//////            return createErrorResponse("Error deactivating group: " + e.getMessage());
//////        }
//////    }
//////
//////    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
//////        Map<String, Object> response = new LinkedHashMap<>();
//////        response.put("status", "success");
//////        response.put("timestamp", Instant.now().toString());
//////        response.put(dataKey, data);
//////        return response;
//////    }
//////
//////    private Map<String, Object> createErrorResponse(String errorMessage) {
//////        Map<String, Object> response = new LinkedHashMap<>();
//////        response.put("status", "error");
//////        response.put("timestamp", Instant.now().toString());
//////        response.put("message", errorMessage);
//////        return response;
//////    }
//////    
//////
////////  private Map<String, Object> handleGetGroupTags(JsonNode request) {
////////      try {
////////          String groupId = request.path("groupId").asText();
////////          
////////          if (groupId == null || groupId.isEmpty()) {
////////              return createErrorResponse("Group ID is required");
////////          }
////////          
////////          List<SubscriptionGroupManager.TagConfiguration> tags = groupManager.getGroupTags(groupId);
////////          
////////          // Convert to simple map for response
////////          List<Map<String, Object>> tagsInfo = tags.stream()
////////              .map(tag -> {
////////                  Map<String, Object> tagInfo = new LinkedHashMap<>();
////////                  tagInfo.put("tagId", tag.getTagId());
////////                  tagInfo.put("nodeId", tag.getNodeId());
////////                  tagInfo.put("tagName", tag.getTagName());
////////                  tagInfo.put("dataType", tag.getDataType());
////////                  tagInfo.put("active", tag.isActive());
////////                  tagInfo.put("inheritedActive", tag.isInheritedActive());
////////                  tagInfo.put("createdAt", tag.getCreatedAt().toString());
////////                  return tagInfo;
////////              })
////////              .collect(Collectors.toList());
////////          
////////          Map<String, Object> responseData = new LinkedHashMap<>();
////////          responseData.put("groupId", groupId);
////////          responseData.put("tags", tagsInfo);
////////          responseData.put("totalTags", tagsInfo.size());
////////          
////////          return createSuccessResponse("groupTags", responseData);
////////      } catch (Exception e) {
////////          return createErrorResponse("Error getting group tags: " + e.getMessage());
////////      }
////////  }
//////    
////////  private Map<String, Object> handleBrowseForTags(JsonNode request) {
////////  try {
////////      String startingNodeId = request.path("startingNodeId").asText("i=85"); // Default to Objects folder
////////      int maxDepth = request.path("maxDepth").asInt(2);
////////      boolean onlyVariables = request.path("onlyVariables").asBoolean(true);
////////      
////////      // Browse recursively to find potential tags
////////      List<Map<String, Object>> browseResults = browseService.browseRecursive(startingNodeId, maxDepth);
////////      
////////      // Filter for Variable nodes (which can be used as tags)
////////      List<Map<String, Object>> variableNodes = browseResults.stream()
////////          .filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
////////          .collect(Collectors.toList());
////////      
////////      // If we want only variables and found some, get their attributes
////////      if (onlyVariables && !variableNodes.isEmpty()) {
////////          List<Map<String, Object>> enrichedNodes = new ArrayList<>();
////////          for (Map<String, Object> node : variableNodes) {
////////              try {
////////                  String nodeId = (String) node.get("nodeId");
////////                  Map<String, Object> attributes = browseService.getNodeAttributes(nodeId);
////////                  
////////                  Map<String, Object> enrichedNode = new LinkedHashMap<>(node);
////////                  enrichedNode.put("dataType", attributes.get("dataType"));
////////                  enrichedNode.put("description", attributes.get("description"));
////////                  enrichedNode.put("browseName", attributes.get("browseName"));
////////                  
////////                  enrichedNodes.add(enrichedNode);
////////              } catch (Exception e) {
////////                  System.out.println("Failed to get attributes for node {}: {}" + node.get("nodeId") + e.getMessage());
////////                  enrichedNodes.add(node); // Add without attributes
////////              }
////////          }
////////          return createSuccessResponse("browseResults", enrichedNodes);
////////      }
////////      
////////      return createSuccessResponse("browseResults", onlyVariables ? variableNodes : browseResults);
////////  } catch (Exception e) {
////////      return createErrorResponse("Error browsing for tags: " + e.getMessage());
////////  }
////////}
//////
////////private Map<String, Object> handleAddTagToGroup(JsonNode request) {
////////try {
////////String groupId = request.path("groupId").asText();
////////String nodeId = request.path("nodeId").asText();
////////String tagName = request.path("tagName").asText();
////////String dataType = request.path("dataType").asText("Unknown");
////////
////////// Optional: allow explicit active status (null = inherit from group)
////////Boolean active = null;
////////if (request.has("active")) {
////////    active = request.path("active").asBoolean();
////////}
////////
////////if (groupId == null || groupId.isEmpty()) {
////////    return createErrorResponse("Group ID is required");
////////}
////////if (nodeId == null || nodeId.isEmpty()) {
////////    return createErrorResponse("Node ID is required");
////////}
////////if (tagName == null || tagName.isEmpty()) {
////////    return createErrorResponse("Tag name is required");
////////}
////////
////////boolean success;
////////if (active != null) {
////////    success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType, active);
////////} else {
////////    success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
////////}
////////
////////if (success) {
////////    SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////////    // Find the newly added tag
////////    SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
////////        .filter(tag -> tag.getNodeId().equals(nodeId) && tag.getTagName().equals(tagName))
////////        .findFirst()
////////        .orElse(null);
////////    
////////    Map<String, Object> tagInfo = new LinkedHashMap<>();
////////    tagInfo.put("groupId", groupId);
////////    tagInfo.put("nodeId", nodeId);
////////    tagInfo.put("tagName", tagName);
////////    tagInfo.put("dataType", dataType);
////////    if (addedTag != null) {
////////        tagInfo.put("tagId", addedTag.getTagId());
////////        tagInfo.put("active", addedTag.isActive());
////////        tagInfo.put("inherited", addedTag.isInheritedActive());
////////    }
////////    tagInfo.put("status", "added");
////////    return createSuccessResponse("tagAdded", tagInfo);
////////} else {
////////    return createErrorResponse("Group not found: " + groupId);
////////}
////////} catch (Exception e) {
////////return createErrorResponse("Error adding tag: " + e.getMessage());
////////}
////////}
//////}
////
////package com.opc.client.handler;
////
////import java.io.IOException;
////import java.time.Instant;
////import java.util.ArrayList;
////import java.util.HashMap;
////import java.util.LinkedHashMap;
////import java.util.List;
////import java.util.Map;
////import java.util.Set;
////import java.util.concurrent.CompletableFuture;
////import java.util.concurrent.TimeUnit;
////import java.util.concurrent.TimeoutException;
////import java.util.stream.Collectors;
////
////import org.springframework.stereotype.Component;
////import org.springframework.web.socket.TextMessage;
////import org.springframework.web.socket.WebSocketSession;
////import org.springframework.web.socket.handler.TextWebSocketHandler;
////
////import com.fasterxml.jackson.databind.JsonNode;
////import com.fasterxml.jackson.databind.ObjectMapper;
////import com.opc.client.service.OpcUaBrowseService;
////import com.opc.client.service.SubscriptionGroupManager;
////import com.opc.client.service.OpcUaMonitoringService;
////import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
////import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
////import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
////import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
////import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
////import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
////import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
////import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
////import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
////import com.opc.client.config.OpcUaClientConfiguration;
////
////@Component
////public class OpcUaWebSocketHandler extends TextWebSocketHandler {
////
////    private final OpcUaBrowseService browseService;
////    private final SubscriptionGroupManager groupManager;
////    private final OpcUaMonitoringService monitoringService;
////    private final OpcUaClientConfiguration clientConfig;
////    private final ObjectMapper objectMapper = new ObjectMapper();
////
////    public OpcUaWebSocketHandler(OpcUaBrowseService browseService, SubscriptionGroupManager groupManager, 
////                               OpcUaMonitoringService monitoringService, OpcUaClientConfiguration clientConfig) {
////        this.browseService = browseService;
////        this.groupManager = groupManager;
////        this.monitoringService = monitoringService;
////        this.clientConfig = clientConfig;
////        
////        // Setup monitoring callbacks for WebSocket notifications
////        setupMonitoringCallbacks();
////    }
////
////    @Override
////    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
////        Map<String, Object> response;
////        JsonNode request = null;
////        String action = null;
////
////        try {
////            request = objectMapper.readTree(message.getPayload());
////            action = request.path("action").asText();
////
////            switch (action) {
////                case "browseNode":
////                    response = handleBrowseNode(request);
////                    break;
////
////                case "browseRoot":
////                    response = handleBrowseRoot();
////                    break;
////
////                case "browseRecursive":
////                    response = handleBrowseRecursive(request);
////                    break;
////                    
////                case "browseForTags":
////                    response = handleBrowseForTags(request);
////                    break;
////                    
////                case "browseAndAddTag":
////                    response = handleBrowseAndAddTag(request);
////                    break;
////                    
////                case "batchAddTags":
////                    response = handleBatchAddTags(request);
////                    break;
////
////                case "createSubscriptionGroup":
////                    response = handleCreateSubscriptionGroup(request);
////                    break;
////
////                case "updateGroupScanRate":
////                    response = handleUpdateGroupScanRate(request);
////                    break;
////
////                case "removeSubscriptionGroup":
////                    response = handleRemoveSubscriptionGroup(request);
////                    break;
////
////                case "getSubscriptionGroups":
////                    response = handleGetSubscriptionGroups();
////                    break;
////
////                case "activateGroup":
////                    response = handleActivateGroup(request);
////                    break;
////
////                case "deactivateGroup":
////                    response = handleDeactivateGroup(request);
////                    break;
////                
////                case "addTagToGroup":
////                    response = handleAddTagToGroup(request);
////                    break;
////
////                case "removeTagFromGroup":
////                    response = handleRemoveTagFromGroup(request);
////                    break;
////
////                case "activateTag":
////                    response = handleActivateTag(request);
////                    break;
////
////                case "deactivateTag":
////                    response = handleDeactivateTag(request);
////                    break;
////
////                case "getGroupTags":
////                    response = handleGetGroupTags(request);
////                    break;
////
////                case "getActiveTags":
////                    response = handleGetActiveTags(request);
////                    break;
////                    
////                // Monitoring cases
////                case "startMonitoringGroup":
////                    response = handleStartMonitoringGroup(request);
////                    break;
////
////                case "stopMonitoringGroup":
////                    response = handleStopMonitoringGroup(request);
////                    break;
////
////                case "getCurrentValues":
////                    response = handleGetCurrentValues(request);
////                    break;
////
////                case "getMonitoredGroups":
////                    response = handleGetMonitoredGroups();
////                    break;
////                    
////                case "writeTag":
////                    response = handleWriteTag(request);
////                    break;
////                    
////                case "readTag":
////                    response = handleReadTag(request);
////                    break;
////                    
////                // Server Management - Old format (backward compatibility)
////                case "discoverServers":
////                    response = handleDiscoverServers(request);
////                    break;
////                    
////                case "addServer":
////                    response = handleAddServer(request);
////                    break;
////                    
////                case "connectServer":
////                    response = handleConnectServer(request);
////                    break;
////                    
////                case "disconnectServer":
////                    response = handleDisconnectServer(request);
////                    break;
////                
////                // Server Management - New multi-server format
////                case "discoverServersNew":
////                    response = handleDiscoverServersNew(request);
////                    break;
////                    
////                case "registerServer":
////                    response = handleRegisterServer(request);
////                    break;
////                    
////                case "connectServerNew":
////                    response = handleConnectServerNew(request);
////                    break;
////                    
////                case "disconnectServerNew":
////                    response = handleDisconnectServerNew(request);
////                    break;
////                    
////                // Multi-server browsing
////                case "browseNodeOnServer":
////                    response = handleBrowseNodeOnServer(request);
////                    break;
////                    
////                case "browseRootOnServer":
////                    response = handleBrowseRootOnServer(request);
////                    break;
////                    
////                case "browseRecursiveOnServer":
////                    response = handleBrowseRecursiveOnServer(request);
////                    break;
////                    
////                case "browseForTagsOnServer":
////                    response = handleBrowseForTagsOnServer(request);
////                    break;
////                    
////                case "getNodeAttributesOnServer":
////                    response = handleGetNodeAttributesOnServer(request);
////                    break;
////                    
////                case "getConnectedServers":
////                    response = handleGetConnectedServers(request);
////                    break;
////                    
////                case "getRegisteredServers":
////                    response = handleGetRegisteredServers(request);
////                    break;
////                    
////                case "getServerInfo":
////                    response = handleGetServerInfo(request);
////                    break;
////
////                default:
////                    response = createErrorResponse("Unknown action: " + action);
////            }
////
////        } catch (Exception e) {
////            response = createErrorResponse("Error processing message: " + e.getMessage());
////        }
////
////        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
////    }
////    
////    // =========================================================================
////    // OLD SERVER MANAGEMENT METHODS (Backward Compatibility)
////    // =========================================================================
////    
////    private Map<String, Object> handleDiscoverServers(JsonNode request) {
////        try {
////            List<Map<String, Object>> servers = clientConfig.discoverLocalServers();
////            return createSuccessResponse("discoveredServers", servers);
////        } catch (Exception e) {
////            return createErrorResponse("Error discovering servers: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleAddServer(JsonNode request) {
////        try {
////            Map<String, Object> serverData = new HashMap<>();
////            serverData.put("name", request.path("name").asText());
////            serverData.put("endpointUrl", request.path("endpointUrl").asText());
////            serverData.put("securityPolicy", request.path("securityPolicy").asText("None"));
////            serverData.put("autoConnect", request.path("autoConnect").asBoolean(false));
////            
////            Map<String, Object> result = clientConfig.addServer(serverData);
////            return createSuccessResponse("serverAdded", result);
////        } catch (Exception e) {
////            return createErrorResponse("Error adding server: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleConnectServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            Map<String, Object> result = clientConfig.connectToServer(serverId);
////            
////            if (Boolean.TRUE.equals(result.get("success"))) {
////                return createSuccessResponse("serverConnected", result);
////            } else {
////                return createErrorResponse((String) result.getOrDefault("error", "Connection failed"));
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error connecting to server: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleDisconnectServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            Map<String, Object> result = clientConfig.disconnectFromServer(serverId);
////            
////            if (Boolean.TRUE.equals(result.get("success"))) {
////                return createSuccessResponse("serverDisconnected", result);
////            } else {
////                return createErrorResponse((String) result.getOrDefault("error", "Disconnection failed"));
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error disconnecting from server: " + e.getMessage());
////        }
////    }
////    
////    // =========================================================================
////    // NEW SERVER MANAGEMENT METHODS (Multi-Server Support)
////    // =========================================================================
////    
////    private Map<String, Object> handleDiscoverServersNew(JsonNode request) {
////        try {
////            List<OpcUaClientConfiguration.ServerInfo> serverInfos = clientConfig.discoverServers();
////            
////            List<Map<String, Object>> servers = serverInfos.stream()
////                .map(server -> {
////                    Map<String, Object> serverMap = new LinkedHashMap<>();
////                    serverMap.put("id", server.getId());
////                    serverMap.put("name", server.getName());
////                    serverMap.put("endpointUrl", server.getEndpointUrl());
////                    serverMap.put("discovered", server.isDiscovered());
////                    serverMap.put("available", server.isAvailable());
////                    serverMap.put("securityPolicy", server.getSecurityPolicy());
////                    serverMap.put("availableSecurityPolicies", server.getAvailableSecurityPolicies());
////                    serverMap.put("autoConnect", server.isAutoConnect());
////                    serverMap.put("autoRetry", server.isAutoRetry());
////                    serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
////                        server.getRegisteredAt().toString() : null);
////                    return serverMap;
////                })
////                .collect(Collectors.toList());
////            
////            return createSuccessResponse("discoveredServers", servers);
////        } catch (Exception e) {
////            return createErrorResponse("Error discovering servers: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleRegisterServer(JsonNode request) {
////        try {
////            String name = request.path("name").asText();
////            String endpointUrl = request.path("endpointUrl").asText();
////            String securityPolicy = request.path("securityPolicy").asText("None");
////            
////            if (name == null || name.isEmpty()) {
////                return createErrorResponse("Server name is required");
////            }
////            if (endpointUrl == null || endpointUrl.isEmpty()) {
////                return createErrorResponse("Endpoint URL is required");
////            }
////            
////            OpcUaClientConfiguration.ServerInfo serverInfo = 
////                clientConfig.registerServer(name, endpointUrl, securityPolicy);
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("serverId", serverInfo.getId());
////            response.put("name", serverInfo.getName());
////            response.put("endpointUrl", serverInfo.getEndpointUrl());
////            response.put("securityPolicy", serverInfo.getSecurityPolicy());
////            response.put("status", "registered");
////            response.put("registeredAt", serverInfo.getRegisteredAt().toString());
////            
////            return createSuccessResponse("serverRegistered", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error registering server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleConnectServerNew(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("Server ID is required");
////            }
////            
////            OpcUaClientConfiguration.ConnectionResult result = clientConfig.connectToServerInternal(serverId);
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("success", result.isSuccess());
////            response.put("message", result.getMessage());
////            
////            if (result.isSuccess()) {
////                response.put("serverId", result.getServerInfo().getId());
////                response.put("serverName", result.getServerInfo().getName());
////                response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
////                response.put("status", "connected");
////                return createSuccessResponse("serverConnected", response);
////            } else {
////                return createErrorResponse(result.getMessage());
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error connecting to server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleDisconnectServerNew(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("Server ID is required");
////            }
////            
////            boolean success = clientConfig.disconnectFromServerInternal(serverId);
////            
////            if (success) {
////                Map<String, Object> response = new LinkedHashMap<>();
////                response.put("serverId", serverId);
////                response.put("status", "disconnected");
////                response.put("message", "Successfully disconnected");
////                return createSuccessResponse("serverDisconnected", response);
////            } else {
////                return createErrorResponse("Failed to disconnect server: " + serverId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error disconnecting from server: " + e.getMessage());
////        }
////    }
////    
////    // =========================================================================
////    // MULTI-SERVER BROWSING METHODS
////    // =========================================================================
////    
////    private Map<String, Object> handleBrowseNodeOnServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            String nodeId = request.path("nodeId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("nodeId is required");
////            }
////            
////            List<Map<String, Object>> nodeResults = browseService.browseNode(serverId, nodeId);
////            
////            // Add server info to each result
////            for (Map<String, Object> result : nodeResults) {
////                result.put("serverId", serverId);
////            }
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("serverId", serverId);
////            response.put("nodeId", nodeId);
////            response.put("results", nodeResults);
////            response.put("totalResults", nodeResults.size());
////            
////            return createSuccessResponse("browseResults", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing node on server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleBrowseRootOnServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            
////            Map<String, Object> rootStructure = new LinkedHashMap<>();
////            rootStructure.put("serverId", serverId);
////            
////            try {
////                rootStructure.put("objects", browseService.browseNode(serverId, "i=85"));
////            } catch (Exception e) {
////                rootStructure.put("objectsError", e.getMessage());
////            }
////            
////            try {
////                rootStructure.put("types", browseService.browseNode(serverId, "i=86"));
////            } catch (Exception e) {
////                rootStructure.put("typesError", e.getMessage());
////            }
////            
////            try {
////                rootStructure.put("views", browseService.browseNode(serverId, "i=87"));
////            } catch (Exception e) {
////                rootStructure.put("viewsError", e.getMessage());
////            }
////            
////            try {
////                rootStructure.put("server", browseService.browseNode(serverId, "i=2253"));
////            } catch (Exception e) {
////                rootStructure.put("serverError", e.getMessage());
////            }
////            
////            try {
////                rootStructure.put("commonRoots", browseService.getRootNodes(serverId));
////            } catch (Exception e) {
////                rootStructure.put("commonRootsError", e.getMessage());
////            }
////            
////            return createSuccessResponse("rootStructure", rootStructure);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing root on server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleBrowseRecursiveOnServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            String nodeId = request.path("nodeId").asText();
////            int maxDepth = request.path("maxDepth").asInt(3);
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("nodeId is required");
////            }
////            
////            List<Map<String, Object>> recursiveResults = browseService.browseRecursive(serverId, nodeId, maxDepth);
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("serverId", serverId);
////            response.put("startingNodeId", nodeId);
////            response.put("maxDepth", maxDepth);
////            response.put("results", recursiveResults);
////            response.put("totalResults", recursiveResults.size());
////            
////            return createSuccessResponse("recursiveBrowse", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing recursively on server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleBrowseForTagsOnServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            String startingNodeId = request.path("startingNodeId").asText("i=85");
////            int maxDepth = request.path("maxDepth").asInt(2);
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            
////            List<Map<String, Object>> browseResults = browseService.browseRecursive(serverId, startingNodeId, maxDepth);
////            
////            // Filter for Variable nodes only
////            List<Map<String, Object>> variableNodes = browseResults.stream()
////                .filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
////                .collect(Collectors.toList());
////            
////            // Add copy-paste ready nodeId and usage instructions
////            List<Map<String, Object>> enhancedNodes = new ArrayList<>();
////            for (Map<String, Object> node : variableNodes) {
////                Map<String, Object> enhancedNode = new LinkedHashMap<>(node);
////                enhancedNode.put("serverId", serverId);
////                enhancedNode.put("usage", "Use this exact nodeId when adding as tag");
////                enhancedNode.put("copyReady", true);
////                enhancedNodes.add(enhancedNode);
////            }
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("serverId", serverId);
////            response.put("startingNodeId", startingNodeId);
////            response.put("maxDepth", maxDepth);
////            response.put("results", enhancedNodes);
////            response.put("totalVariables", enhancedNodes.size());
////            
////            return createSuccessResponse("browseTagsResults", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing for tags on server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleGetNodeAttributesOnServer(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            String nodeId = request.path("nodeId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("nodeId is required");
////            }
////            
////            Map<String, Object> nodeAttributes = browseService.getNodeAttributes(serverId, nodeId);
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("serverId", serverId);
////            response.put("nodeId", nodeId);
////            response.put("attributes", nodeAttributes);
////            
////            return createSuccessResponse("nodeAttributes", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting node attributes on server: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleGetConnectedServers(JsonNode request) {
////        try {
////            Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
////            
////            List<Map<String, Object>> servers = new ArrayList<>();
////            for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
////                String serverId = entry.getKey();
////                OpcUaClient client = entry.getValue();
////                OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);
////                
////                Map<String, Object> serverMap = new LinkedHashMap<>();
////                serverMap.put("serverId", serverId);
////                serverMap.put("name", serverInfo != null ? serverInfo.getName() : "Unknown");
////                serverMap.put("endpointUrl", serverInfo != null ? serverInfo.getEndpointUrl() : "Unknown");
////                serverMap.put("connected", true);
////                serverMap.put("clientAvailable", client != null);
////                serverMap.put("securityPolicy", serverInfo != null ? serverInfo.getSecurityPolicy() : "Unknown");
////                serverMap.put("autoRetry", serverInfo != null ? serverInfo.isAutoRetry() : false);
////                
////                // Try to get health status
////                try {
////                    Map<String, Object> health = clientConfig.checkServerHealth(serverId);
////                    serverMap.put("health", health);
////                } catch (Exception e) {
////                    serverMap.put("healthError", e.getMessage());
////                }
////                
////                servers.add(serverMap);
////            }
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("connectedServers", servers);
////            response.put("totalConnected", servers.size());
////            
////            return createSuccessResponse("connectedServers", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting connected servers: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleGetRegisteredServers(JsonNode request) {
////        try {
////            List<OpcUaClientConfiguration.ServerInfo> allServers = clientConfig.getAllServers();
////            
////            List<Map<String, Object>> servers = allServers.stream()
////                .map(server -> {
////                    Map<String, Object> serverMap = new LinkedHashMap<>();
////                    serverMap.put("serverId", server.getId());
////                    serverMap.put("name", server.getName());
////                    serverMap.put("endpointUrl", server.getEndpointUrl());
////                    serverMap.put("securityPolicy", server.getSecurityPolicy());
////                    serverMap.put("autoConnect", server.isAutoConnect());
////                    serverMap.put("autoRetry", server.isAutoRetry());
////                    serverMap.put("discovered", server.isDiscovered());
////                    serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
////                        server.getRegisteredAt().toString() : null);
////                    
////                    // Check if connected
////                    boolean isConnected = clientConfig.getClient(server.getId()) != null;
////                    serverMap.put("connected", isConnected);
////                    
////                    return serverMap;
////                })
////                .collect(Collectors.toList());
////            
////            Map<String, Object> response = new LinkedHashMap<>();
////            response.put("registeredServers", servers);
////            response.put("totalRegistered", servers.size());
////            
////            return createSuccessResponse("registeredServers", response);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting registered servers: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleGetServerInfo(JsonNode request) {
////        try {
////            String serverId = request.path("serverId").asText();
////            
////            if (serverId == null || serverId.isEmpty()) {
////                return createErrorResponse("serverId is required");
////            }
////            
////            OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);
////            
////            if (serverInfo == null) {
////                return createErrorResponse("Server not found: " + serverId);
////            }
////            
////            Map<String, Object> serverMap = new LinkedHashMap<>();
////            serverMap.put("serverId", serverInfo.getId());
////            serverMap.put("name", serverInfo.getName());
////            serverMap.put("endpointUrl", serverInfo.getEndpointUrl());
////            serverMap.put("securityPolicy", serverInfo.getSecurityPolicy());
////            serverMap.put("autoConnect", serverInfo.isAutoConnect());
////            serverMap.put("autoRetry", serverInfo.isAutoRetry());
////            serverMap.put("discovered", serverInfo.isDiscovered());
////            serverMap.put("available", serverInfo.isAvailable());
////            serverMap.put("availableSecurityPolicies", serverInfo.getAvailableSecurityPolicies());
////            serverMap.put("registeredAt", serverInfo.getRegisteredAt() != null ? 
////                serverInfo.getRegisteredAt().toString() : null);
////            
////            // Check connection status
////            boolean isConnected = clientConfig.getClient(serverId) != null;
////            serverMap.put("connected", isConnected);
////            
////            // Get health status if connected
////            if (isConnected) {
////                try {
////                    Map<String, Object> health = clientConfig.checkServerHealth(serverId);
////                    serverMap.put("health", health);
////                } catch (Exception e) {
////                    serverMap.put("healthError", e.getMessage());
////                }
////            }
////            
////            return createSuccessResponse("serverInfo", serverMap);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting server info: " + e.getMessage());
////        }
////    }
////    
////    // =========================================================================
////    // MONITORING METHODS
////    // =========================================================================
////    
////    private Map<String, Object> handleStartMonitoringGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            CompletableFuture<Boolean> result = monitoringService.startMonitoringGroup(groupId);
////            boolean success = result.get(30, TimeUnit.SECONDS); // Wait with timeout
////            
////            if (success) {
////                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
////                monitoringInfo.put("groupId", groupId);
////                monitoringInfo.put("status", "monitoring_started");
////                monitoringInfo.put("timestamp", Instant.now().toString());
////                return createSuccessResponse("monitoringStarted", monitoringInfo);
////            } else {
////                return createErrorResponse("Failed to start monitoring group: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error starting monitoring: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleStopMonitoringGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            CompletableFuture<Boolean> result = monitoringService.stopMonitoringGroup(groupId);
////            boolean success = result.get(10, TimeUnit.SECONDS);
////            
////            if (success) {
////                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
////                monitoringInfo.put("groupId", groupId);
////                monitoringInfo.put("status", "monitoring_stopped");
////                monitoringInfo.put("timestamp", Instant.now().toString());
////                return createSuccessResponse("monitoringStopped", monitoringInfo);
////            } else {
////                return createErrorResponse("Failed to stop monitoring group: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error stopping monitoring: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleWriteTag(JsonNode request) {
////        try {
////            String nodeId = request.path("nodeId").asText();
////            JsonNode valueNode = request.path("value");
////            
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("Node ID is required");
////            }
////            if (valueNode.isMissingNode()) {
////                return createErrorResponse("Value is required");
////            }
////            
////            // Convert JSON value to appropriate Java type
////            Object value = convertJsonValue(valueNode);
////            
////            CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(nodeId, value);
////            
////            // Wait for the async write to complete with timeout
////            StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
////            
////            Map<String, Object> writeResult = new LinkedHashMap<>();
////            writeResult.put("nodeId", nodeId);
////            writeResult.put("value", value);
////            writeResult.put("statusCode", status.getValue());
////            writeResult.put("status", status.isGood() ? "success" : "failed");
////            writeResult.put("timestamp", Instant.now().toString());
////            
////            if (status.isGood()) {
////                return createSuccessResponse("Write Request : ", writeResult);
////            } else {
////                writeResult.put("error", "Write operation failed with status: " + status);
////                return createErrorResponse("Write failed: " + status);
////            }
////            
////        } catch (Exception e) {
////            return createErrorResponse("Error writing tag: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleReadTag(JsonNode request) {
////        try {
////            String nodeId = request.path("nodeId").asText();
////            
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("Node ID is required");
////            }
////            
////            // Use the existing monitoringService.readTagAsync method
////            CompletableFuture<DataValue> readFuture = monitoringService.readTagAsync(nodeId);
////            
////            // Wait for the async read to complete with timeout
////            DataValue dataValue = readFuture.get(15, TimeUnit.SECONDS);
////            
////            Map<String, Object> readResult = new LinkedHashMap<>();
////            readResult.put("nodeId", nodeId);
////            readResult.put("value", convertVariantToObject(dataValue.getValue()));
////            readResult.put("statusCode", dataValue.getStatusCode().getValue());
////            readResult.put("status", dataValue.getStatusCode().isGood() ? "success" : "failed");
////            readResult.put("timestamp", dataValue.getServerTime() != null ? 
////                          dataValue.getServerTime().toString() : Instant.now().toString());
////            readResult.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
////                          dataValue.getSourceTime().toString() : null);
////            
////            if (dataValue.getStatusCode().isGood()) {
////                return createSuccessResponse("Read Request : ", readResult);
////            } else {
////                readResult.put("error", "Read operation failed with status: " + dataValue.getStatusCode());
////                return createErrorResponse("Read failed: " + dataValue.getStatusCode());
////            }
////            
////        } catch (TimeoutException e) {
////            return createErrorResponse("Read operation timed out");
////        } catch (Exception e) {
////            return createErrorResponse("Error reading tag: " + e.getMessage());
////        }
////    }
////
////    // Helper method to convert Variant to Java object (keep this in WebSocketHandler)
////    private Object convertVariantToObject(Variant variant) {
////        if (variant == null) {
////            return null;
////        }
////        
////        Object value = variant.getValue();
////        
////        // Handle specific OPC UA types
////        if (value instanceof UByte) {
////            return ((UByte) value).intValue();
////        } else if (value instanceof UShort) {
////            return ((UShort) value).intValue();
////        } else if (value instanceof UInteger) {
////            return ((UInteger) value).longValue();
////        } else if (value instanceof ULong) {
////            return ((ULong) value).longValue();
////        } else if (value instanceof DateTime) {
////            return ((DateTime) value).getJavaDate().toInstant().toString();
////        } else if (value instanceof LocalizedText) {
////            return ((LocalizedText) value).getText();
////        } else if (value instanceof QualifiedName) {
////            return ((QualifiedName) value).toString();
////        } else if (value instanceof NodeId) {
////            return ((NodeId) value).toParseableString();
////        }
////        
////        return value;
////    }
////
////    /**
////     * Convert JSON value to appropriate Java type for OPC UA writing
////     */
////    private Object convertJsonValue(JsonNode valueNode) {
////        if (valueNode.isBoolean()) {
////            return valueNode.asBoolean();
////        } else if (valueNode.isInt()) {
////            return valueNode.asInt();
////        } else if (valueNode.isLong()) {
////            return valueNode.asLong();
////        } else if (valueNode.isDouble()) {
////            return valueNode.asDouble();
////        } else if (valueNode.isFloat()) {
////            return valueNode.floatValue();
////        } else if (valueNode.isTextual()) {
////            return valueNode.asText();
////        } else {
////            // For other types, return as string
////            return valueNode.toString();
////        }
////    }
////
////    private Map<String, Object> handleGetCurrentValues(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            Map<String, DataValue> currentValues = monitoringService.getCurrentValues(groupId);
////            
////            // Convert DataValue to simple map for response
////            Map<String, Object> valuesMap = new LinkedHashMap<>();
////            for (Map.Entry<String, DataValue> entry : currentValues.entrySet()) {
////                Map<String, Object> valueInfo = new LinkedHashMap<>();
////                DataValue dataValue = entry.getValue();
////                
////                valueInfo.put("value", dataValue.getValue().getValue());
////                valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
////                valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
////                    dataValue.getSourceTime().toString() : null);
////                valueInfo.put("serverTimestamp", dataValue.getSourceTime() != null ? 
////                    dataValue.getSourceTime().toString() : null);
////                
////                valuesMap.put(entry.getKey(), valueInfo);
////            }
////            
////            Map<String, Object> responseData = new LinkedHashMap<>();
////            responseData.put("groupId", groupId);
////            responseData.put("values", valuesMap);
////            responseData.put("totalValues", valuesMap.size());
////            responseData.put("timestamp", Instant.now().toString());
////            
////            return createSuccessResponse("currentValues", responseData);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting current values: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleGetMonitoredGroups() {
////        try {
////            Set<String> monitoredGroups = monitoringService.getMonitoredGroups();
////            
////            Map<String, Object> groupsInfo = new LinkedHashMap<>();
////            for (String groupId : monitoredGroups) {
////                Map<String, Object> groupInfo = new LinkedHashMap<>();
////                groupInfo.put("monitored", true);
////                groupInfo.put("totalTags", monitoringService.getCurrentValues(groupId).size());
////                groupsInfo.put(groupId, groupInfo);
////            }
////            
////            return createSuccessResponse("monitoredGroups", groupsInfo);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting monitored groups: " + e.getMessage());
////        }
////    }
////
////    // =========================================================================
////    // BROWSING METHODS (Backward Compatibility - Single Server)
////    // =========================================================================
////    
////    private Map<String, Object> handleAddTagToGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            String nodeId = request.path("nodeId").asText(); // Use EXACT nodeId from browsing
////            String tagName = request.path("tagName").asText();
////            String dataType = request.path("dataType").asText("Unknown");
////            
////            // Validate that nodeId is in correct format
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("Node ID is required and must be in exact format from browsing");
////            }
////            
////            // Verify nodeId format matches browsing pattern
////            if (!isValidNodeIdFormat(nodeId)) {
////                return createErrorResponse("Invalid Node ID format. Use exact Node ID from browsing results");
////            }
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (tagName == null || tagName.isEmpty()) {
////                return createErrorResponse("Tag name is required");
////            }
////            
////            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
////            
////            if (success) {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                // Find the tag by exact nodeId match
////                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
////                    .filter(tag -> tag.getNodeId().equals(nodeId)) // Exact match
////                    .findFirst()
////                    .orElse(null);
////                
////                Map<String, Object> tagInfo = new LinkedHashMap<>();
////                tagInfo.put("groupId", groupId);
////                tagInfo.put("nodeId", nodeId); // Return the exact nodeId used
////                tagInfo.put("tagName", tagName);
////                tagInfo.put("dataType", dataType);
////                if (addedTag != null) {
////                    tagInfo.put("tagId", addedTag.getTagId());
////                    tagInfo.put("active", addedTag.isActive());
////                    tagInfo.put("inherited", addedTag.isInheritedActive());
////                }
////                tagInfo.put("status", "added");
////                tagInfo.put("nodeIdFormat", "exact"); // Confirm exact format used
////                return createSuccessResponse("tagAdded", tagInfo);
////            } else {
////                return createErrorResponse("Failed to add tag. Group not found: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error adding tag: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleBrowseForTags(JsonNode request) {
////        try {
////            String startingNodeId = request.path("startingNodeId").asText("i=85");
////            int maxDepth = request.path("maxDepth").asInt(2);
////            
////            List<Map<String, Object>> browseResults = browseService.browseRecursive(startingNodeId, maxDepth);
////            
////            // Filter for Variable nodes only
////            List<Map<String, Object>> variableNodes = browseResults.stream()
////                .filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
////                .collect(Collectors.toList());
////            
////            // Add copy-paste ready nodeId and usage instructions
////            List<Map<String, Object>> enhancedNodes = new ArrayList<>();
////            for (Map<String, Object> node : variableNodes) {
////                Map<String, Object> enhancedNode = new LinkedHashMap<>(node);
////                
////                // Add usage instructions
////                enhancedNode.put("usage", "Use this exact nodeId when adding as tag");
////                enhancedNode.put("copyReady", true);
////                
////                enhancedNodes.add(enhancedNode);
////            }
////            
////            return createSuccessResponse("browseResults", enhancedNodes);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing for tags: " + e.getMessage());
////        }
////    }
////
////    // Helper method to validate nodeId format
////    private boolean isValidNodeIdFormat(String nodeId) {
////        if (nodeId == null) return false;
////        
////        // Common OPC UA NodeId formats
////        return nodeId.startsWith("ns=") || 
////               nodeId.startsWith("i=") || 
////               nodeId.startsWith("s=") ||
////               nodeId.startsWith("g=") ||
////               nodeId.startsWith("b=");
////    }
////    
////    private Map<String, Object> handleBrowseAndAddTag(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            String nodeId = request.path("nodeId").asText();
////            String tagName = request.path("tagName").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("Node ID is required");
////            }
////            
////            // Step 1: Get node attributes to determine data type
////            Map<String, Object> nodeAttributes = browseService.getNodeAttributes(nodeId);
////            String dataType = (String) nodeAttributes.get("dataType");
////            String displayName = (String) nodeAttributes.get("displayName");
////            
////            // Use displayName as tagName if not provided
////            if (tagName == null || tagName.isEmpty()) {
////                tagName = displayName != null ? displayName : "Tag_" + System.currentTimeMillis();
////            }
////            
////            // Step 2: Add tag to group
////            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, 
////                dataType != null ? dataType : "Unknown");
////            
////            if (success) {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
////                    .filter(tag -> tag.getNodeId().equals(nodeId))
////                    .findFirst()
////                    .orElse(null);
////                
////                Map<String, Object> tagInfo = new LinkedHashMap<>();
////                tagInfo.put("groupId", groupId);
////                tagInfo.put("nodeId", nodeId);
////                tagInfo.put("tagName", tagName);
////                tagInfo.put("dataType", dataType);
////                tagInfo.put("displayName", displayName);
////                if (addedTag != null) {
////                    tagInfo.put("tagId", addedTag.getTagId());
////                    tagInfo.put("active", addedTag.isActive());
////                    tagInfo.put("inherited", addedTag.isInheritedActive());
////                }
////                tagInfo.put("status", "added");
////                
////                return createSuccessResponse("tagAddedFromBrowse", tagInfo);
////            } else {
////                return createErrorResponse("Failed to add tag to group: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing and adding tag: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleBatchAddTags(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            JsonNode tagsArray = request.path("tags");
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (!tagsArray.isArray()) {
////                return createErrorResponse("Tags must be an array");
////            }
////            
////            List<Map<String, Object>> results = new ArrayList<>();
////            int successCount = 0;
////            int failureCount = 0;
////            
////            for (JsonNode tagNode : tagsArray) {
////                try {
////                    String nodeId = tagNode.path("nodeId").asText();
////                    String tagName = tagNode.path("tagName").asText();
////                    String dataType = tagNode.path("dataType").asText("Unknown");
////                    Boolean active = tagNode.has("active") ? tagNode.path("active").asBoolean() : null;
////                    
////                    if (nodeId == null || nodeId.isEmpty()) {
////                        failureCount++;
////                        results.add(createTagResult("error", nodeId, "Node ID is required"));
////                        continue;
////                    }
////                    
////                    boolean success;
////                    if (active != null) {
////                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType, active);
////                    } else {
////                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
////                    }
////                    
////                    if (success) {
////                        successCount++;
////                        SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                        SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
////                            .filter(tag -> tag.getNodeId().equals(nodeId))
////                            .findFirst()
////                            .orElse(null);
////                        
////                        Map<String, Object> tagInfo = new LinkedHashMap<>();
////                        tagInfo.put("nodeId", nodeId);
////                        tagInfo.put("tagName", tagName);
////                        tagInfo.put("dataType", dataType);
////                        if (addedTag != null) {
////                            tagInfo.put("tagId", addedTag.getTagId());
////                            tagInfo.put("active", addedTag.isActive());
////                        }
////                        tagInfo.put("status", "added");
////                        
////                        results.add(tagInfo);
////                    } else {
////                        failureCount++;
////                        results.add(createTagResult("error", nodeId, "Failed to add tag"));
////                    }
////                } catch (Exception e) {
////                    failureCount++;
////                    results.add(createTagResult("error", tagNode.path("nodeId").asText(), e.getMessage()));
////                }
////            }
////            
////            Map<String, Object> batchResult = new LinkedHashMap<>();
////            batchResult.put("groupId", groupId);
////            batchResult.put("results", results);
////            batchResult.put("successCount", successCount);
////            batchResult.put("failureCount", failureCount);
////            batchResult.put("totalProcessed", tagsArray.size());
////            
////            return createSuccessResponse("batchTagAdd", batchResult);
////        } catch (Exception e) {
////            return createErrorResponse("Error in batch tag addition: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> createTagResult(String status, String nodeId, String message) {
////        Map<String, Object> result = new LinkedHashMap<>();
////        result.put("status", status);
////        result.put("nodeId", nodeId);
////        result.put("message", message);
////        return result;
////    }
////
////    private Map<String, Object> handleRemoveTagFromGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            String tagId = request.path("tagId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (tagId == null || tagId.isEmpty()) {
////                return createErrorResponse("Tag ID is required");
////            }
////            
////            boolean success = groupManager.removeTagFromGroup(groupId, tagId);
////            
////            if (success) {
////                Map<String, Object> removalInfo = new LinkedHashMap<>();
////                removalInfo.put("groupId", groupId);
////                removalInfo.put("tagId", tagId);
////                removalInfo.put("status", "removed");
////                return createSuccessResponse("tagRemoved", removalInfo);
////            } else {
////                return createErrorResponse("Tag or group not found");
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error removing tag: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleActivateTag(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            String tagId = request.path("tagId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (tagId == null || tagId.isEmpty()) {
////                return createErrorResponse("Tag ID is required");
////            }
////            
////            boolean success = groupManager.activateTag(groupId, tagId);
////            
////            if (success) {
////                Map<String, Object> activationInfo = new LinkedHashMap<>();
////                activationInfo.put("groupId", groupId);
////                activationInfo.put("tagId", tagId);
////                activationInfo.put("status", "activated");
////                return createSuccessResponse("tagActivated", activationInfo);
////            } else {
////                return createErrorResponse("Tag or group not found");
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error activating tag: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleDeactivateTag(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            String tagId = request.path("tagId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            if (tagId == null || tagId.isEmpty()) {
////                return createErrorResponse("Tag ID is required");
////            }
////            
////            boolean success = groupManager.deactivateTag(groupId, tagId);
////            
////            if (success) {
////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
////                deactivationInfo.put("groupId", groupId);
////                deactivationInfo.put("tagId", tagId);
////                deactivationInfo.put("status", "deactivated");
////                return createSuccessResponse("tagDeactivated", deactivationInfo);
////            } else {
////                return createErrorResponse("Tag or group not found");
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error deactivating tag: " + e.getMessage());
////        }
////    }
////    
////    private Map<String, Object> handleGetGroupTags(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            // Fetch the complete group configuration
////            SubscriptionGroupManager.GroupConfiguration groupConfig = groupManager.getGroupConfiguration(groupId);
////            if (groupConfig == null) {
////                return createErrorResponse("Group not found: " + groupId);
////            }
////            
////            // Get tags from the group configuration
////            Map<String, SubscriptionGroupManager.TagConfiguration> tagsMap = groupConfig.getTags();
////            List<SubscriptionGroupManager.TagConfiguration> tags = new ArrayList<>(tagsMap.values());
////            
////            // Convert tags to simple map for response
////            List<Map<String, Object>> tagsInfo = tags.stream()
////                .map(tag -> {
////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
////                    tagInfo.put("tagId", tag.getTagId());
////                    tagInfo.put("nodeId", tag.getNodeId());
////                    tagInfo.put("tagName", tag.getTagName());
////                    tagInfo.put("dataType", tag.getDataType());
////                    tagInfo.put("active", tag.isActive());
////                    tagInfo.put("inheritedActive", tag.isInheritedActive());
////                    tagInfo.put("createdAt", tag.getCreatedAt().toString());
////                    tagInfo.put("lastUpdated", tag.getLastUpdated().toString());
////                    return tagInfo;
////                })
////                .collect(Collectors.toList());
////            
////            // Build complete response with group info
////            Map<String, Object> responseData = new LinkedHashMap<>();
////            responseData.put("groupId", groupConfig.getGroupId());
////            responseData.put("groupName", groupConfig.getGroupName());
////            responseData.put("active", groupConfig.isActive());
////            responseData.put("scanRate", groupConfig.getScanRate());
////            responseData.put("createdAt", groupConfig.getCreatedAt().toString());
////            responseData.put("lastUpdated", groupConfig.getLastUpdated().toString());
////            responseData.put("tags", tagsInfo);
////            responseData.put("totalTags", tagsInfo.size());
////            
////            return createSuccessResponse("groupTags", responseData);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting group tags: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleGetActiveTags(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            List<SubscriptionGroupManager.TagConfiguration> activeTags = groupManager.getActiveTags(groupId);
////            
////            // Convert to simple map for response
////            List<Map<String, Object>> tagsInfo = activeTags.stream()
////                .map(tag -> {
////                    Map<String, Object> tagInfo = new LinkedHashMap<>();
////                    tagInfo.put("tagId", tag.getTagId());
////                    tagInfo.put("nodeId", tag.getNodeId());
////                    tagInfo.put("tagName", tag.getTagName());
////                    tagInfo.put("dataType", tag.getDataType());
////                    tagInfo.put("active", tag.isActive());
////                    tagInfo.put("inheritedActive", tag.isInheritedActive());
////                    return tagInfo;
////                })
////                .collect(Collectors.toList());
////            
////            Map<String, Object> responseData = new LinkedHashMap<>();
////            responseData.put("groupId", groupId);
////            responseData.put("activeTags", tagsInfo);
////            responseData.put("totalActive", tagsInfo.size());
////            
////            return createSuccessResponse("activeTags", responseData);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting active tags: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleBrowseNode(JsonNode request) {
////        try {
////            String nodeId = request.path("nodeId").asText();
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("nodeId is required for browseNode action");
////            }
////            
////            List<Map<String, Object>> nodeResults = browseService.browseNode(nodeId);
////            return createSuccessResponse("browseResults", nodeResults);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing node: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleBrowseRoot() {
////        try {
////            Map<String, Object> rootStructure = new LinkedHashMap<>();
////            rootStructure.put("objects", browseService.browseNode("i=85"));
////            rootStructure.put("types", browseService.browseNode("i=86"));
////            rootStructure.put("views", browseService.browseNode("i=87"));
////            rootStructure.put("server", browseService.browseNode("i=2253"));
////            rootStructure.put("commonRoots", browseService.getRootNodes());
////            return createSuccessResponse("rootStructure", rootStructure);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing root: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleBrowseRecursive(JsonNode request) {
////        try {
////            String nodeId = request.path("nodeId").asText();
////            int maxDepth = request.path("maxDepth").asInt(3);
////            
////            if (nodeId == null || nodeId.isEmpty()) {
////                return createErrorResponse("nodeId is required for browseRecursive action");
////            }
////            
////            List<Map<String, Object>> recursiveResults = browseService.browseRecursive(nodeId, maxDepth);
////            return createSuccessResponse("recursiveBrowse", recursiveResults);
////        } catch (Exception e) {
////            return createErrorResponse("Error browsing recursively: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleCreateSubscriptionGroup(JsonNode request) {
////        try {
////            String groupName = request.path("groupName").asText();
////            double scanRate = request.path("scanRate").asDouble(1000.0); // Default 1000ms
////            boolean activate = request.path("activate").asBoolean(false); // New parameter
////            
////            // Validate scan rate
////            if (scanRate < 100) {
////                return createErrorResponse("Scan rate must be at least 100ms");
////            }
////            
////            if (groupName == null || groupName.isEmpty()) {
////                return createErrorResponse("groupName is required");
////            }
////            
////            String groupId = groupManager.createSubscriptionGroup(groupName, scanRate, activate);
////            SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////            
////            Map<String, Object> groupInfo = new LinkedHashMap<>();
////            groupInfo.put("groupId", groupId);
////            groupInfo.put("groupName", config.getGroupName());
////            groupInfo.put("scanRate", config.getScanRate());
////            groupInfo.put("active", config.isActive());
////            groupInfo.put("status", "configured");
////            
////            return createSuccessResponse("subscriptionGroup", groupInfo);
////        } catch (Exception e) {
////            return createErrorResponse("Error creating subscription group: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleUpdateGroupScanRate(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            double newScanRate = request.path("newScanRate").asDouble();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            if (newScanRate < 100) {
////                return createErrorResponse("Scan rate must be at least 100ms");
////            }
////            
////            boolean success = groupManager.updateGroupScanRate(groupId, newScanRate);
////            
////            if (success) {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                Map<String, Object> updateInfo = new LinkedHashMap<>();
////                updateInfo.put("groupId", groupId);
////                updateInfo.put("groupName", config.getGroupName());
////                updateInfo.put("newScanRate", config.getScanRate());
////                updateInfo.put("active", config.isActive());
////                updateInfo.put("status", "updated");
////                return createSuccessResponse("scanRateUpdate", updateInfo);
////            } else {
////                return createErrorResponse("Group not found: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error updating scan rate: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleRemoveSubscriptionGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            boolean success = groupManager.removeSubscriptionGroup(groupId);
////            
////            if (success) {
////                Map<String, Object> removalInfo = new LinkedHashMap<>();
////                removalInfo.put("groupId", groupId);
////                removalInfo.put("status", "removed");
////                return createSuccessResponse("groupRemoval", removalInfo);
////            } else {
////                return createErrorResponse("Group not found: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error removing subscription group: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleGetSubscriptionGroups() {
////        try {
////            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = groupManager.getActiveGroups();
////            
////            // Convert to simple map for response
////            Map<String, Object> groupsInfo = new LinkedHashMap<>();
////            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
////                SubscriptionGroupManager.GroupConfiguration config = entry.getValue();
////                Map<String, Object> groupInfo = new LinkedHashMap<>();
////                groupInfo.put("groupName", config.getGroupName());
////                groupInfo.put("scanRate", config.getScanRate());
////                groupInfo.put("active", config.isActive());
////                groupInfo.put("totalTags", config.getTags().size());
////                groupInfo.put("activeTags", config.getActiveTags().size());
////                groupInfo.put("createdAt", config.getCreatedAt().toString());
////                groupsInfo.put(entry.getKey(), groupInfo);
////            }
////            
////            return createSuccessResponse("subscriptionGroups", groupsInfo);
////        } catch (Exception e) {
////            return createErrorResponse("Error getting subscription groups: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleActivateGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            boolean updateTags = request.path("updateTags").asBoolean(false); // New parameter
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            boolean success = groupManager.setGroupActive(groupId, true, updateTags);
////            
////            if (success) {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                Map<String, Object> activationInfo = new LinkedHashMap<>();
////                activationInfo.put("groupId", groupId);
////                activationInfo.put("groupName", config.getGroupName());
////                activationInfo.put("active", config.isActive());
////                activationInfo.put("tagsUpdated", updateTags);
////                activationInfo.put("totalTags", config.getTags().size());
////                activationInfo.put("status", "activated");
////                return createSuccessResponse("groupActivation", activationInfo);
////            } else {
////                return createErrorResponse("Group not found: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error activating group: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> handleDeactivateGroup(JsonNode request) {
////        try {
////            String groupId = request.path("groupId").asText();
////            boolean updateTags = request.path("updateTags").asBoolean(false); // New parameter
////            
////            if (groupId == null || groupId.isEmpty()) {
////                return createErrorResponse("Group ID is required");
////            }
////            
////            boolean success = groupManager.setGroupActive(groupId, false, updateTags);
////            
////            if (success) {
////                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
////                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
////                deactivationInfo.put("groupId", groupId);
////                deactivationInfo.put("groupName", config.getGroupName());
////                deactivationInfo.put("active", config.isActive());
////                deactivationInfo.put("tagsUpdated", updateTags);
////                deactivationInfo.put("totalTags", config.getTags().size());
////                deactivationInfo.put("status", "deactivated");
////                return createSuccessResponse("groupDeactivation", deactivationInfo);
////            } else {
////                return createErrorResponse("Group not found: " + groupId);
////            }
////        } catch (Exception e) {
////            return createErrorResponse("Error deactivating group: " + e.getMessage());
////        }
////    }
////
////    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
////        Map<String, Object> response = new LinkedHashMap<>();
////        response.put("status", "success");
////        response.put("timestamp", Instant.now().toString());
////        response.put(dataKey, data);
////        return response;
////    }
////
////    private Map<String, Object> createErrorResponse(String errorMessage) {
////        Map<String, Object> response = new LinkedHashMap<>();
////        response.put("status", "error");
////        response.put("timestamp", Instant.now().toString());
////        response.put("message", errorMessage);
////        return response;
////    }
////
////    // Setup WebSocket notifications for real-time data
////    private void setupMonitoringCallbacks() {
////        // Data update callback
////        monitoringService.addDataCallback((groupId, updates) -> {
////            try {
////                Map<String, Object> notification = new LinkedHashMap<>();
////                notification.put("type", "dataUpdate");
////                notification.put("groupId", groupId);
////                notification.put("timestamp", Instant.now().toString());
////                
////                Map<String, Object> updatesMap = new LinkedHashMap<>();
////                for (Map.Entry<String, DataValue> entry : updates.entrySet()) {
////                    Map<String, Object> valueInfo = new LinkedHashMap<>();
////                    DataValue dataValue = entry.getValue();
////                    
////                    valueInfo.put("value", dataValue.getValue().getValue());
////                    valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
////                    valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
////                        dataValue.getSourceTime().toString() : null);
////                    
////                    updatesMap.put(entry.getKey(), valueInfo);
////                }
////                notification.put("updates", updatesMap);
////                
////                // Broadcast to all connected sessions
////                broadcastMessage(objectMapper.writeValueAsString(notification));
////                
////            } catch (Exception e) {
////                System.err.println("Error sending data update notification: " + e.getMessage());
////            }
////        });
////        
////        // Error callback
////        monitoringService.addErrorCallback((groupId, errors) -> {
////            try {
////                Map<String, Object> notification = new LinkedHashMap<>();
////                notification.put("type", "errorUpdate");
////                notification.put("groupId", groupId);
////                notification.put("timestamp", Instant.now().toString());
////                notification.put("errors", errors);
////                
////                broadcastMessage(objectMapper.writeValueAsString(notification));
////                
////            } catch (Exception e) {
////                System.err.println("Error sending error notification: " + e.getMessage());
////            }
////        });
////    }
////
////    // Helper method to broadcast to all WebSocket sessions
////    private void broadcastMessage(String message) {
////        // You'll need to track active WebSocket sessions
////        // This is a simplified version - you'll need to implement session management
////        System.out.println("Broadcasting: " + message);
////        // Implementation depends on how you manage WebSocket sessions
////    }
////}
//
//package com.opc.client.handler;
//
//import java.io.IOException;
//import java.time.Instant;
//import java.util.ArrayList;
//import java.util.HashMap;
//import java.util.LinkedHashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
//import java.util.concurrent.CompletableFuture;
//import java.util.concurrent.TimeUnit;
//import java.util.concurrent.TimeoutException;
//import java.util.stream.Collectors;
//
//import org.springframework.stereotype.Component;
//import org.springframework.web.socket.TextMessage;
//import org.springframework.web.socket.WebSocketSession;
//import org.springframework.web.socket.handler.TextWebSocketHandler;
//
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.opc.client.service.OpcUaBrowseService;
//import com.opc.client.service.SubscriptionGroupManager;
//import com.opc.client.service.OpcUaMonitoringService;
//import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
//import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
//import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
//import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
//import com.opc.client.config.OpcUaClientConfiguration;
//
//@Component
//public class OpcUaWebSocketHandler extends TextWebSocketHandler {
//
//    private final OpcUaBrowseService browseService;
//    private final Map<String, SubscriptionGroupManager> serverGroupManagers = new HashMap<>();
//    private final Map<String, OpcUaMonitoringService> serverMonitoringServices = new HashMap<>();
//    private final OpcUaClientConfiguration clientConfig;
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    public OpcUaWebSocketHandler(OpcUaBrowseService browseService, OpcUaClientConfiguration clientConfig) {
//        this.browseService = browseService;
//        this.clientConfig = clientConfig;
//        
//        // Setup monitoring callbacks for WebSocket notifications
//        setupMonitoringCallbacks();
//    }
//    
//    /**
//     * Get or create SubscriptionGroupManager for a specific server
//     */
//    private SubscriptionGroupManager getGroupManager(String serverId) {
//        return serverGroupManagers.computeIfAbsent(serverId, 
//            id -> new SubscriptionGroupManager(clientConfig, serverId));
//    }
//    
//    /**
//     * Get or create MonitoringService for a specific server
//     */
//    private OpcUaMonitoringService getMonitoringService(String serverId) {
//        return serverMonitoringServices.computeIfAbsent(serverId, 
//            id -> new OpcUaMonitoringService(clientConfig, id));
//    }
//
//    @Override
//    public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
//        Map<String, Object> response;
//        JsonNode request = null;
//        String action = null;
//
//        try {
//            request = objectMapper.readTree(message.getPayload());
//            action = request.path("action").asText();
//
//            switch (action) {
//                // Server Management
//                case "discoverServers":
//                    response = handleDiscoverServers(request); l
//                    break;
//                    
//                case "addServer":
//                    response = handleAddServer(request);
//                    break;
//                    
//                case "connectServer":
//                    response = handleConnectServer(request);
//                    break;
//                    
//                case "disconnectServer":
//                    response = handleDisconnectServer(request);
//                    break;
//                    
//                case "discoverServersNew":
//                    response = handleDiscoverServersNew(request);
//                    break;
//                    
//                case "registerServer":
//                    response = handleRegisterServer(request);
//                    break;
//                    
//                case "connectServerNew":
//                    response = handleConnectServerNew(request);
//                    break;
//                    
//                case "disconnectServerNew":
//                    response = handleDisconnectServerNew(request);
//                    break;
//                    
//                case "getConnectedServers":
//                    response = handleGetConnectedServers(request);
//                    break;
//                    
//                case "getRegisteredServers":
//                    response = handleGetRegisteredServers(request);
//                    break;
//                    
//                case "getServerInfo":
//                    response = handleGetServerInfo(request);
//                    break;
//                    
//                // Browsing - Multi-server
//                case "browseNode":
//                    response = handleBrowseNode(request);
//                    break;
//
//                case "browseRoot":
//                    response = handleBrowseRoot(request);
//                    break;
//
//                case "browseRecursive":
//                    response = handleBrowseRecursive(request);
//                    break;
//                    
//                case "browseForTags":
//                    response = handleBrowseForTags(request);
//                    break;
//                    
//                case "getNodeAttributes":
//                    response = handleGetNodeAttributes(request);
//                    break;
//                    
//                // Group Management - Multi-server
//                case "createSubscriptionGroup":
//                    response = handleCreateSubscriptionGroup(request);
//                    break;
//
//                case "updateGroupScanRate":
//                    response = handleUpdateGroupScanRate(request);
//                    break;
//
//                case "removeSubscriptionGroup":
//                    response = handleRemoveSubscriptionGroup(request);
//                    break;
//
//                case "getSubscriptionGroups":
//                    response = handleGetSubscriptionGroups(request);
//                    break;
//
//                case "activateGroup":
//                    response = handleActivateGroup(request);
//                    break;
//
//                case "deactivateGroup":
//                    response = handleDeactivateGroup(request);
//                    break;
//                
//                // Tag Management - Multi-server
//                case "addTagToGroup":
//                    response = handleAddTagToGroup(request);
//                    break;
//
//                case "removeTagFromGroup":
//                    response = handleRemoveTagFromGroup(request);
//                    break;
//
//                case "activateTag":
//                    response = handleActivateTag(request);
//                    break;
//
//                case "deactivateTag":
//                    response = handleDeactivateTag(request);
//                    break;
//
//                case "getGroupTags":
//                    response = handleGetGroupTags(request);
//                    break;
//
//                case "getActiveTags":
//                    response = handleGetActiveTags(request);
//                    break;
//                    
//                case "browseAndAddTag":
//                    response = handleBrowseAndAddTag(request);
//                    break;
//                    
//                case "batchAddTags":
//                    response = handleBatchAddTags(request);
//                    break;
//                    
//                // Monitoring - Multi-server
//                case "startMonitoringGroup":
//                    response = handleStartMonitoringGroup(request);
//                    break;
//
//                case "stopMonitoringGroup":
//                    response = handleStopMonitoringGroup(request);
//                    break;
//
//                case "getCurrentValues":
//                    response = handleGetCurrentValues(request);
//                    break;
//
//                case "getMonitoredGroups":
//                    response = handleGetMonitoredGroups(request);
//                    break;
//                    
//                // Read/Write - Multi-server
//                case "writeTag":
//                    response = handleWriteTag(request);
//                    break;
//                    
//                case "readTag":
//                    response = handleReadTag(request);
//                    break;
//
//                default:
//                    response = createErrorResponse("Unknown action: " + action);
//            }
//
//        } catch (Exception e) {
//            response = createErrorResponse("Error processing message: " + e.getMessage());
//        }
//
//        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
//    }
//    
//    // =========================================================================
//    // SERVER MANAGEMENT METHODS
//    // =========================================================================
//    
//    private Map<String, Object> handleDiscoverServers(JsonNode request) {
//        try {
//            List<Map<String, Object>> servers = clientConfig.discoverLocalServers();
//            return createSuccessResponse("discoveredServers", servers);
//        } catch (Exception e) {
//            return createErrorResponse("Error discovering servers: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleAddServer(JsonNode request) {
//        try {
//            Map<String, Object> serverData = new HashMap<>();
//            serverData.put("name", request.path("name").asText());
//            serverData.put("endpointUrl", request.path("endpointUrl").asText());
//            serverData.put("securityPolicy", request.path("securityPolicy").asText("None"));
//            serverData.put("autoConnect", request.path("autoConnect").asBoolean(false));
//            
//            Map<String, Object> result = clientConfig.addServer(serverData);
//            return createSuccessResponse("serverAdded", result);
//        } catch (Exception e) {
//            return createErrorResponse("Error adding server: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleConnectServer(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            Map<String, Object> result = clientConfig.connectToServer(serverId);
//            
//            if (Boolean.TRUE.equals(result.get("success"))) {
//                return createSuccessResponse("serverConnected", result);
//            } else {
//                return createErrorResponse((String) result.getOrDefault("error", "Connection failed"));
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error connecting to server: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleDisconnectServer(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            Map<String, Object> result = clientConfig.disconnectFromServer(serverId);
//            
//            if (Boolean.TRUE.equals(result.get("success"))) {
//                return createSuccessResponse("serverDisconnected", result);
//            } else {
//                return createErrorResponse((String) result.getOrDefault("error", "Disconnection failed"));
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error disconnecting from server: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleDiscoverServersNew(JsonNode request) {
//        try {
//            List<OpcUaClientConfiguration.ServerInfo> serverInfos = clientConfig.discoverServers();
//            
//            List<Map<String, Object>> servers = serverInfos.stream()
//                .map(server -> {
//                    Map<String, Object> serverMap = new LinkedHashMap<>();
//                    serverMap.put("id", server.getId());
//                    serverMap.put("name", server.getName());
//                    serverMap.put("endpointUrl", server.getEndpointUrl());
//                    serverMap.put("discovered", server.isDiscovered());
//                    serverMap.put("available", server.isAvailable());
//                    serverMap.put("securityPolicy", server.getSecurityPolicy());
//                    serverMap.put("availableSecurityPolicies", server.getAvailableSecurityPolicies());
//                    serverMap.put("autoConnect", server.isAutoConnect());
//                    serverMap.put("autoRetry", server.isAutoRetry());
//                    serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
//                        server.getRegisteredAt().toString() : null);
//                    return serverMap;
//                })
//                .collect(Collectors.toList());
//            
//            return createSuccessResponse("discoveredServers", servers);
//        } catch (Exception e) {
//            return createErrorResponse("Error discovering servers: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleRegisterServer(JsonNode request) {
//        try {
//            String name = request.path("name").asText();
//            String endpointUrl = request.path("endpointUrl").asText();
//            String securityPolicy = request.path("securityPolicy").asText("None");
//            
//            if (name == null || name.isEmpty()) {
//                return createErrorResponse("Server name is required");
//            }
//            if (endpointUrl == null || endpointUrl.isEmpty()) {
//                return createErrorResponse("Endpoint URL is required");
//            }
//            
//            OpcUaClientConfiguration.ServerInfo serverInfo = 
//                clientConfig.registerServer(name, endpointUrl, securityPolicy);
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverInfo.getId());
//            response.put("name", serverInfo.getName());
//            response.put("endpointUrl", serverInfo.getEndpointUrl());
//            response.put("securityPolicy", serverInfo.getSecurityPolicy());
//            response.put("status", "registered");
//            response.put("registeredAt", serverInfo.getRegisteredAt().toString());
//            
//            return createSuccessResponse("serverRegistered", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error registering server: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleConnectServerNew(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("Server ID is required");
//            }
//            
//            OpcUaClientConfiguration.ConnectionResult result = clientConfig.connectToServerInternal(serverId);
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("success", result.isSuccess());
//            response.put("message", result.getMessage());
//            
//            if (result.isSuccess()) {
//                response.put("serverId", result.getServerInfo().getId());
//                response.put("serverName", result.getServerInfo().getName());
//                response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
//                response.put("status", "connected");
//                return createSuccessResponse("serverConnected", response);
//            } else {
//                return createErrorResponse(result.getMessage());
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error connecting to server: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleDisconnectServerNew(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("Server ID is required");
//            }
//            
//            boolean success = clientConfig.disconnectFromServerInternal(serverId);
//            
//            if (success) {
//                Map<String, Object> response = new LinkedHashMap<>();
//                response.put("serverId", serverId);
//                response.put("status", "disconnected");
//                response.put("message", "Successfully disconnected");
//                return createSuccessResponse("serverDisconnected", response);
//            } else {
//                return createErrorResponse("Failed to disconnect server: " + serverId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error disconnecting from server: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetConnectedServers(JsonNode request) {
//        try {
//            Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
//            
//            List<Map<String, Object>> servers = new ArrayList<>();
//            for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
//                String serverId = entry.getKey();
//                OpcUaClient client = entry.getValue();
//                OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);
//                
//                Map<String, Object> serverMap = new LinkedHashMap<>();
//                serverMap.put("serverId", serverId);
//                serverMap.put("name", serverInfo != null ? serverInfo.getName() : "Unknown");
//                serverMap.put("endpointUrl", serverInfo != null ? serverInfo.getEndpointUrl() : "Unknown");
//                serverMap.put("connected", true);
//                serverMap.put("clientAvailable", client != null);
//                serverMap.put("securityPolicy", serverInfo != null ? serverInfo.getSecurityPolicy() : "Unknown");
//                serverMap.put("autoRetry", serverInfo != null ? serverInfo.isAutoRetry() : false);
//                
//                // Get groups for this server
//                SubscriptionGroupManager groupManager = serverGroupManagers.get(serverId);
//                if (groupManager != null) {
//                    Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getActiveGroups();
//                    serverMap.put("totalGroups", groups.size());
//                    serverMap.put("totalTags", groups.values().stream()
//                        .mapToInt(group -> group.getTags().size())
//                        .sum());
//                } else {
//                    serverMap.put("totalGroups", 0);
//                    serverMap.put("totalTags", 0);
//                }
//                
//                servers.add(serverMap);
//            }
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("connectedServers", servers);
//            response.put("totalConnected", servers.size());
//            
//            return createSuccessResponse("connectedServers", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting connected servers: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetRegisteredServers(JsonNode request) {
//        try {
//            List<OpcUaClientConfiguration.ServerInfo> allServers = clientConfig.getAllServers();
//            
//            List<Map<String, Object>> servers = allServers.stream()
//                .map(server -> {
//                    Map<String, Object> serverMap = new LinkedHashMap<>();
//                    serverMap.put("serverId", server.getId());
//                    serverMap.put("name", server.getName());
//                    serverMap.put("endpointUrl", server.getEndpointUrl());
//                    serverMap.put("securityPolicy", server.getSecurityPolicy());
//                    serverMap.put("autoConnect", server.isAutoConnect());
//                    serverMap.put("autoRetry", server.isAutoRetry());
//                    serverMap.put("discovered", server.isDiscovered());
//                    serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
//                        server.getRegisteredAt().toString() : null);
//                    
//                    // Check if connected
//                    boolean isConnected = clientConfig.getClient(server.getId()) != null;
//                    serverMap.put("connected", isConnected);
//                    
//                    // Get groups for this server if connected
//                    if (isConnected) {
//                        SubscriptionGroupManager groupManager = serverGroupManagers.get(server.getId());
//                        if (groupManager != null) {
//                            Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getActiveGroups();
//                            serverMap.put("totalGroups", groups.size());
//                        }
//                    }
//                    
//                    return serverMap;
//                })
//                .collect(Collectors.toList());
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("registeredServers", servers);
//            response.put("totalRegistered", servers.size());
//            
//            return createSuccessResponse("registeredServers", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting registered servers: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetServerInfo(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);
//            
//            if (serverInfo == null) {
//                return createErrorResponse("Server not found: " + serverId);
//            }
//            
//            Map<String, Object> serverMap = new LinkedHashMap<>();
//            serverMap.put("serverId", serverInfo.getId());
//            serverMap.put("name", serverInfo.getName());
//            serverMap.put("endpointUrl", serverInfo.getEndpointUrl());
//            serverMap.put("securityPolicy", serverInfo.getSecurityPolicy());
//            serverMap.put("autoConnect", serverInfo.isAutoConnect());
//            serverMap.put("autoRetry", serverInfo.isAutoRetry());
//            serverMap.put("discovered", serverInfo.isDiscovered());
//            serverMap.put("available", serverInfo.isAvailable());
//            serverMap.put("availableSecurityPolicies", serverInfo.getAvailableSecurityPolicies());
//            serverMap.put("registeredAt", serverInfo.getRegisteredAt() != null ? 
//                serverInfo.getRegisteredAt().toString() : null);
//            
//            // Check connection status
//            boolean isConnected = clientConfig.getClient(serverId) != null;
//            serverMap.put("connected", isConnected);
//            
//            // Get groups for this server if connected
//            if (isConnected) {
//                SubscriptionGroupManager groupManager = serverGroupManagers.get(serverId);
//                if (groupManager != null) {
//                    Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getActiveGroups();
//                    List<Map<String, Object>> groupList = groups.values().stream()
//                        .map(group -> {
//                            Map<String, Object> groupInfo = new LinkedHashMap<>();
//                            groupInfo.put("groupId", group.getGroupId());
//                            groupInfo.put("groupName", group.getGroupName());
//                            groupInfo.put("active", group.isActive());
//                            groupInfo.put("scanRate", group.getScanRate());
//                            groupInfo.put("totalTags", group.getTags().size());
//                            groupInfo.put("activeTags", group.getActiveTags().size());
//                            return groupInfo;
//                        })
//                        .collect(Collectors.toList());
//                    
//                    serverMap.put("groups", groupList);
//                    serverMap.put("totalGroups", groupList.size());
//                    serverMap.put("totalTags", groups.values().stream()
//                        .mapToInt(group -> group.getTags().size())
//                        .sum());
//                }
//            }
//            
//            return createSuccessResponse("serverInfo", serverMap);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting server info: " + e.getMessage());
//        }
//    }
//    
//    // =========================================================================
//    // BROWSING METHODS (Multi-server)
//    // =========================================================================
//    
//    private Map<String, Object> handleBrowseNode(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String nodeId = request.path("nodeId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("nodeId is required");
//            }
//            
//            List<Map<String, Object>> nodeResults = browseService.browseNode(serverId, nodeId);
//            
//            // Add server info to each result
//            for (Map<String, Object> result : nodeResults) {
//                result.put("serverId", serverId);
//            }
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("nodeId", nodeId);
//            response.put("results", nodeResults);
//            response.put("totalResults", nodeResults.size());
//            
//            return createSuccessResponse("browseResults", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error browsing node: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleBrowseRoot(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            Map<String, Object> rootStructure = new LinkedHashMap<>();
//            rootStructure.put("serverId", serverId);
//            
//            try {
//                rootStructure.put("objects", browseService.browseNode(serverId, "i=85"));
//            } catch (Exception e) {
//                rootStructure.put("objectsError", e.getMessage());
//            }
//            
//            try {
//                rootStructure.put("types", browseService.browseNode(serverId, "i=86"));
//            } catch (Exception e) {
//                rootStructure.put("typesError", e.getMessage());
//            }
//            
//            try {
//                rootStructure.put("views", browseService.browseNode(serverId, "i=87"));
//            } catch (Exception e) {
//                rootStructure.put("viewsError", e.getMessage());
//            }
//            
//            try {
//                rootStructure.put("server", browseService.browseNode(serverId, "i=2253"));
//            } catch (Exception e) {
//                rootStructure.put("serverError", e.getMessage());
//            }
//            
//            try {
//                rootStructure.put("commonRoots", browseService.getRootNodes(serverId));
//            } catch (Exception e) {
//                rootStructure.put("commonRootsError", e.getMessage());
//            }
//            
//            return createSuccessResponse("rootStructure", rootStructure);
//        } catch (Exception e) {
//            return createErrorResponse("Error browsing root: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleBrowseRecursive(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String nodeId = request.path("nodeId").asText();
//            int maxDepth = request.path("maxDepth").asInt(3);
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("nodeId is required");
//            }
//            
//            List<Map<String, Object>> recursiveResults = browseService.browseRecursive(serverId, nodeId, maxDepth);
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("startingNodeId", nodeId);
//            response.put("maxDepth", maxDepth);
//            response.put("results", recursiveResults);
//            response.put("totalResults", recursiveResults.size());
//            
//            return createSuccessResponse("recursiveBrowse", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error browsing recursively: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleBrowseForTags(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String startingNodeId = request.path("startingNodeId").asText("i=85");
//            int maxDepth = request.path("maxDepth").asInt(2);
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            List<Map<String, Object>> browseResults = browseService.browseRecursive(serverId, startingNodeId, maxDepth);
//            
//            // Filter for Variable nodes only
//            List<Map<String, Object>> variableNodes = browseResults.stream()
//                .filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
//                .collect(Collectors.toList());
//            
//            // Add copy-paste ready nodeId and usage instructions
//            List<Map<String, Object>> enhancedNodes = new ArrayList<>();
//            for (Map<String, Object> node : variableNodes) {
//                Map<String, Object> enhancedNode = new LinkedHashMap<>(node);
//                enhancedNode.put("serverId", serverId);
//                enhancedNode.put("usage", "Use this exact nodeId when adding as tag");
//                enhancedNode.put("copyReady", true);
//                enhancedNodes.add(enhancedNode);
//            }
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("startingNodeId", startingNodeId);
//            response.put("maxDepth", maxDepth);
//            response.put("results", enhancedNodes);
//            response.put("totalVariables", enhancedNodes.size());
//            
//            return createSuccessResponse("browseTagsResults", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error browsing for tags: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetNodeAttributes(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String nodeId = request.path("nodeId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("nodeId is required");
//            }
//            
//            Map<String, Object> nodeAttributes = browseService.getNodeAttributes(serverId, nodeId);
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("nodeId", nodeId);
//            response.put("attributes", nodeAttributes);
//            
//            return createSuccessResponse("nodeAttributes", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting node attributes: " + e.getMessage());
//        }
//    }
//    
//    // =========================================================================
//    // GROUP MANAGEMENT METHODS (Multi-server)
//    // =========================================================================
//    
//    private Map<String, Object> handleCreateSubscriptionGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupName = request.path("groupName").asText();
//            double scanRate = request.path("scanRate").asDouble(1000.0);
//            boolean activate = request.path("activate").asBoolean(false);
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            // Validate scan rate
//            if (scanRate < 100) {
//                return createErrorResponse("Scan rate must be at least 100ms");
//            }
//            
//            if (groupName == null || groupName.isEmpty()) {
//                return createErrorResponse("groupName is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            String groupId = groupManager.createSubscriptionGroup(groupName, scanRate, activate);
//            SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//            
//            Map<String, Object> groupInfo = new LinkedHashMap<>();
//            groupInfo.put("serverId", serverId);
//            groupInfo.put("groupId", groupId);
//            groupInfo.put("groupName", config.getGroupName());
//            groupInfo.put("scanRate", config.getScanRate());
//            groupInfo.put("active", config.isActive());
//            groupInfo.put("status", "configured");
//            
//            return createSuccessResponse("subscriptionGroup", groupInfo);
//        } catch (Exception e) {
//            return createErrorResponse("Error creating subscription group: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleUpdateGroupScanRate(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            double newScanRate = request.path("newScanRate").asDouble();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            if (newScanRate < 100) {
//                return createErrorResponse("Scan rate must be at least 100ms");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.updateGroupScanRate(groupId, newScanRate);
//            
//            if (success) {
//                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                Map<String, Object> updateInfo = new LinkedHashMap<>();
//                updateInfo.put("serverId", serverId);
//                updateInfo.put("groupId", groupId);
//                updateInfo.put("groupName", config.getGroupName());
//                updateInfo.put("newScanRate", config.getScanRate());
//                updateInfo.put("active", config.isActive());
//                updateInfo.put("status", "updated");
//                return createSuccessResponse("scanRateUpdate", updateInfo);
//            } else {
//                return createErrorResponse("Group not found: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error updating scan rate: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleRemoveSubscriptionGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.removeSubscriptionGroup(groupId);
//            
//            if (success) {
//                Map<String, Object> removalInfo = new LinkedHashMap<>();
//                removalInfo.put("serverId", serverId);
//                removalInfo.put("groupId", groupId);
//                removalInfo.put("status", "removed");
//                return createSuccessResponse("groupRemoval", removalInfo);
//            } else {
//                return createErrorResponse("Group not found: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error removing subscription group: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleGetSubscriptionGroups(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            Map<String, SubscriptionGroupManager.GroupConfiguration> activeGroups = groupManager.getActiveGroups();
//            
//            // Convert to simple map for response
//            Map<String, Object> groupsInfo = new LinkedHashMap<>();
//            for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : activeGroups.entrySet()) {
//                SubscriptionGroupManager.GroupConfiguration config = entry.getValue();
//                Map<String, Object> groupInfo = new LinkedHashMap<>();
//                groupInfo.put("serverId", serverId);
//                groupInfo.put("groupId", entry.getKey());
//                groupInfo.put("groupName", config.getGroupName());
//                groupInfo.put("scanRate", config.getScanRate());
//                groupInfo.put("active", config.isActive());
//                groupInfo.put("totalTags", config.getTags().size());
//                groupInfo.put("activeTags", config.getActiveTags().size());
//                groupInfo.put("createdAt", config.getCreatedAt().toString());
//                groupsInfo.put(entry.getKey(), groupInfo);
//            }
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("groups", groupsInfo);
//            response.put("totalGroups", groupsInfo.size());
//            
//            return createSuccessResponse("subscriptionGroups", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting subscription groups: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleActivateGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            boolean updateTags = request.path("updateTags").asBoolean(false);
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.setGroupActive(groupId, true, updateTags);
//            
//            if (success) {
//                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                Map<String, Object> activationInfo = new LinkedHashMap<>();
//                activationInfo.put("serverId", serverId);
//                activationInfo.put("groupId", groupId);
//                activationInfo.put("groupName", config.getGroupName());
//                activationInfo.put("active", config.isActive());
//                activationInfo.put("tagsUpdated", updateTags);
//                activationInfo.put("totalTags", config.getTags().size());
//                activationInfo.put("status", "activated");
//                return createSuccessResponse("groupActivation", activationInfo);
//            } else {
//                return createErrorResponse("Group not found: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error activating group: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleDeactivateGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            boolean updateTags = request.path("updateTags").asBoolean(false);
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.setGroupActive(groupId, false, updateTags);
//            
//            if (success) {
//                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
//                deactivationInfo.put("serverId", serverId);
//                deactivationInfo.put("groupId", groupId);
//                deactivationInfo.put("groupName", config.getGroupName());
//                deactivationInfo.put("active", config.isActive());
//                deactivationInfo.put("tagsUpdated", updateTags);
//                deactivationInfo.put("totalTags", config.getTags().size());
//                deactivationInfo.put("status", "deactivated");
//                return createSuccessResponse("groupDeactivation", deactivationInfo);
//            } else {
//                return createErrorResponse("Group not found: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error deactivating group: " + e.getMessage());
//        }
//    }
//    
//    // =========================================================================
//    // TAG MANAGEMENT METHODS (Multi-server)
//    // =========================================================================
//    
//    private Map<String, Object> handleAddTagToGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            String nodeId = request.path("nodeId").asText();
//            String tagName = request.path("tagName").asText();
//            String dataType = request.path("dataType").asText("Unknown");
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("Node ID is required and must be in exact format from browsing");
//            }
//            
//            // Verify nodeId format matches browsing pattern
//            if (!isValidNodeIdFormat(nodeId)) {
//                return createErrorResponse("Invalid Node ID format. Use exact Node ID from browsing results");
//            }
//            
//            if (tagName == null || tagName.isEmpty()) {
//                return createErrorResponse("Tag name is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
//            
//            if (success) {
//                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                // Find the tag by exact nodeId match
//                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//                    .filter(tag -> tag.getNodeId().equals(nodeId))
//                    .findFirst()
//                    .orElse(null);
//                
//                Map<String, Object> tagInfo = new LinkedHashMap<>();
//                tagInfo.put("serverId", serverId);
//                tagInfo.put("groupId", groupId);
//                tagInfo.put("nodeId", nodeId);
//                tagInfo.put("tagName", tagName);
//                tagInfo.put("dataType", dataType);
//                if (addedTag != null) {
//                    tagInfo.put("tagId", addedTag.getTagId());
//                    tagInfo.put("active", addedTag.isActive());
//                    tagInfo.put("inherited", addedTag.isInheritedActive());
//                }
//                tagInfo.put("status", "added");
//                tagInfo.put("nodeIdFormat", "exact");
//                return createSuccessResponse("tagAdded", tagInfo);
//            } else {
//                return createErrorResponse("Failed to add tag. Group not found: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error adding tag: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleRemoveTagFromGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            String tagId = request.path("tagId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (tagId == null || tagId.isEmpty()) {
//                return createErrorResponse("Tag ID is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.removeTagFromGroup(groupId, tagId);
//            
//            if (success) {
//                Map<String, Object> removalInfo = new LinkedHashMap<>();
//                removalInfo.put("serverId", serverId);
//                removalInfo.put("groupId", groupId);
//                removalInfo.put("tagId", tagId);
//                removalInfo.put("status", "removed");
//                return createSuccessResponse("tagRemoved", removalInfo);
//            } else {
//                return createErrorResponse("Tag or group not found");
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error removing tag: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleActivateTag(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            String tagId = request.path("tagId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (tagId == null || tagId.isEmpty()) {
//                return createErrorResponse("Tag ID is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.activateTag(groupId, tagId);
//            
//            if (success) {
//                Map<String, Object> activationInfo = new LinkedHashMap<>();
//                activationInfo.put("serverId", serverId);
//                activationInfo.put("groupId", groupId);
//                activationInfo.put("tagId", tagId);
//                activationInfo.put("status", "activated");
//                return createSuccessResponse("tagActivated", activationInfo);
//            } else {
//                return createErrorResponse("Tag or group not found");
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error activating tag: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleDeactivateTag(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            String tagId = request.path("tagId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (tagId == null || tagId.isEmpty()) {
//                return createErrorResponse("Tag ID is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.deactivateTag(groupId, tagId);
//            
//            if (success) {
//                Map<String, Object> deactivationInfo = new LinkedHashMap<>();
//                deactivationInfo.put("serverId", serverId);
//                deactivationInfo.put("groupId", groupId);
//                deactivationInfo.put("tagId", tagId);
//                deactivationInfo.put("status", "deactivated");
//                return createSuccessResponse("tagDeactivated", deactivationInfo);
//            } else {
//                return createErrorResponse("Tag or group not found");
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error deactivating tag: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetGroupTags(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            SubscriptionGroupManager.GroupConfiguration groupConfig = groupManager.getGroupConfiguration(groupId);
//            if (groupConfig == null) {
//                return createErrorResponse("Group not found: " + groupId);
//            }
//            
//            // Get tags from the group configuration
//            Map<String, SubscriptionGroupManager.TagConfiguration> tagsMap = groupConfig.getTags();
//            List<SubscriptionGroupManager.TagConfiguration> tags = new ArrayList<>(tagsMap.values());
//            
//            // Convert tags to simple map for response
//            List<Map<String, Object>> tagsInfo = tags.stream()
//                .map(tag -> {
//                    Map<String, Object> tagInfo = new LinkedHashMap<>();
//                    tagInfo.put("serverId", serverId);
//                    tagInfo.put("groupId", groupId);
//                    tagInfo.put("tagId", tag.getTagId());
//                    tagInfo.put("nodeId", tag.getNodeId());
//                    tagInfo.put("tagName", tag.getTagName());
//                    tagInfo.put("dataType", tag.getDataType());
//                    tagInfo.put("active", tag.isActive());
//                    tagInfo.put("inheritedActive", tag.isInheritedActive());
//                    tagInfo.put("createdAt", tag.getCreatedAt().toString());
//                    tagInfo.put("lastUpdated", tag.getLastUpdated().toString());
//                    return tagInfo;
//                })
//                .collect(Collectors.toList());
//            
//            // Build complete response with group info
//            Map<String, Object> responseData = new LinkedHashMap<>();
//            responseData.put("serverId", serverId);
//            responseData.put("groupId", groupConfig.getGroupId());
//            responseData.put("groupName", groupConfig.getGroupName());
//            responseData.put("active", groupConfig.isActive());
//            responseData.put("scanRate", groupConfig.getScanRate());
//            responseData.put("createdAt", groupConfig.getCreatedAt().toString());
//            responseData.put("lastUpdated", groupConfig.getLastUpdated().toString());
//            responseData.put("tags", tagsInfo);
//            responseData.put("totalTags", tagsInfo.size());
//            
//            return createSuccessResponse("groupTags", responseData);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting group tags: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleGetActiveTags(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            List<SubscriptionGroupManager.TagConfiguration> activeTags = groupManager.getActiveTags(groupId);
//            
//            // Convert to simple map for response
//            List<Map<String, Object>> tagsInfo = activeTags.stream()
//                .map(tag -> {
//                    Map<String, Object> tagInfo = new LinkedHashMap<>();
//                    tagInfo.put("serverId", serverId);
//                    tagInfo.put("groupId", groupId);
//                    tagInfo.put("tagId", tag.getTagId());
//                    tagInfo.put("nodeId", tag.getNodeId());
//                    tagInfo.put("tagName", tag.getTagName());
//                    tagInfo.put("dataType", tag.getDataType());
//                    tagInfo.put("active", tag.isActive());
//                    tagInfo.put("inheritedActive", tag.isInheritedActive());
//                    return tagInfo;
//                })
//                .collect(Collectors.toList());
//            
//            Map<String, Object> responseData = new LinkedHashMap<>();
//            responseData.put("serverId", serverId);
//            responseData.put("groupId", groupId);
//            responseData.put("activeTags", tagsInfo);
//            responseData.put("totalActive", tagsInfo.size());
//            
//            return createSuccessResponse("activeTags", responseData);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting active tags: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleBrowseAndAddTag(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            String nodeId = request.path("nodeId").asText();
//            String tagName = request.path("tagName").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("Node ID is required");
//            }
//            
//            // Step 1: Get node attributes to determine data type
//            Map<String, Object> nodeAttributes = browseService.getNodeAttributes(serverId, nodeId);
//            String dataType = (String) nodeAttributes.get("dataType");
//            String displayName = (String) nodeAttributes.get("displayName");
//            
//            // Use displayName as tagName if not provided
//            if (tagName == null || tagName.isEmpty()) {
//                tagName = displayName != null ? displayName : "Tag_" + System.currentTimeMillis();
//            }
//            
//            // Step 2: Add tag to group
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            boolean success = groupManager.addTagToGroup(groupId, nodeId, tagName, 
//                dataType != null ? dataType : "Unknown");
//            
//            if (success) {
//                SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//                    .filter(tag -> tag.getNodeId().equals(nodeId))
//                    .findFirst()
//                    .orElse(null);
//                
//                Map<String, Object> tagInfo = new LinkedHashMap<>();
//                tagInfo.put("serverId", serverId);
//                tagInfo.put("groupId", groupId);
//                tagInfo.put("nodeId", nodeId);
//                tagInfo.put("tagName", tagName);
//                tagInfo.put("dataType", dataType);
//                tagInfo.put("displayName", displayName);
//                if (addedTag != null) {
//                    tagInfo.put("tagId", addedTag.getTagId());
//                    tagInfo.put("active", addedTag.isActive());
//                    tagInfo.put("inherited", addedTag.isInheritedActive());
//                }
//                tagInfo.put("status", "added");
//                
//                return createSuccessResponse("tagAddedFromBrowse", tagInfo);
//            } else {
//                return createErrorResponse("Failed to add tag to group: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error browsing and adding tag: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleBatchAddTags(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            JsonNode tagsArray = request.path("tags");
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("groupId is required");
//            }
//            if (!tagsArray.isArray()) {
//                return createErrorResponse("Tags must be an array");
//            }
//            
//            SubscriptionGroupManager groupManager = getGroupManager(serverId);
//            List<Map<String, Object>> results = new ArrayList<>();
//            int successCount = 0;
//            int failureCount = 0;
//            
//            for (JsonNode tagNode : tagsArray) {
//                try {
//                    String nodeId = tagNode.path("nodeId").asText();
//                    String tagName = tagNode.path("tagName").asText();
//                    String dataType = tagNode.path("dataType").asText("Unknown");
//                    Boolean active = tagNode.has("active") ? tagNode.path("active").asBoolean() : null;
//                    
//                    if (nodeId == null || nodeId.isEmpty()) {
//                        failureCount++;
//                        results.add(createTagResult(serverId, groupId, "error", nodeId, "Node ID is required"));
//                        continue;
//                    }
//                    
//                    boolean success;
//                    if (active != null) {
//                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType, active);
//                    } else {
//                        success = groupManager.addTagToGroup(groupId, nodeId, tagName, dataType);
//                    }
//                    
//                    if (success) {
//                        successCount++;
//                        SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(groupId);
//                        SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
//                            .filter(tag -> tag.getNodeId().equals(nodeId))
//                            .findFirst()
//                            .orElse(null);
//                        
//                        Map<String, Object> tagInfo = new LinkedHashMap<>();
//                        tagInfo.put("serverId", serverId);
//                        tagInfo.put("groupId", groupId);
//                        tagInfo.put("nodeId", nodeId);
//                        tagInfo.put("tagName", tagName);
//                        tagInfo.put("dataType", dataType);
//                        if (addedTag != null) {
//                            tagInfo.put("tagId", addedTag.getTagId());
//                            tagInfo.put("active", addedTag.isActive());
//                        }
//                        tagInfo.put("status", "added");
//                        
//                        results.add(tagInfo);
//                    } else {
//                        failureCount++;
//                        results.add(createTagResult(serverId, groupId, "error", nodeId, "Failed to add tag"));
//                    }
//                } catch (Exception e) {
//                    failureCount++;
//                    results.add(createTagResult(serverId, groupId, "error", tagNode.path("nodeId").asText(), e.getMessage()));
//                }
//            }
//            
//            Map<String, Object> batchResult = new LinkedHashMap<>();
//            batchResult.put("serverId", serverId);
//            batchResult.put("groupId", groupId);
//            batchResult.put("results", results);
//            batchResult.put("successCount", successCount);
//            batchResult.put("failureCount", failureCount);
//            batchResult.put("totalProcessed", tagsArray.size());
//            
//            return createSuccessResponse("batchTagAdd", batchResult);
//        } catch (Exception e) {
//            return createErrorResponse("Error in batch tag addition: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> createTagResult(String serverId, String groupId, String status, String nodeId, String message) {
//        Map<String, Object> result = new LinkedHashMap<>();
//        result.put("serverId", serverId);
//        result.put("groupId", groupId);
//        result.put("status", status);
//        result.put("nodeId", nodeId);
//        result.put("message", message);
//        return result;
//    }
//    
//    // =========================================================================
//    // MONITORING METHODS (Multi-server)
//    // =========================================================================
//    
//    private Map<String, Object> handleStartMonitoringGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("Group ID is required");
//            }
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            CompletableFuture<Boolean> result = monitoringService.startMonitoringGroup(groupId);
//            boolean success = result.get(30, TimeUnit.SECONDS); // Wait with timeout
//            
//            if (success) {
//                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
//                monitoringInfo.put("serverId", serverId);
//                monitoringInfo.put("groupId", groupId);
//                monitoringInfo.put("status", "monitoring_started");
//                monitoringInfo.put("timestamp", Instant.now().toString());
//                return createSuccessResponse("monitoringStarted", monitoringInfo);
//            } else {
//                return createErrorResponse("Failed to start monitoring group: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error starting monitoring: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleStopMonitoringGroup(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("Group ID is required");
//            }
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            CompletableFuture<Boolean> result = monitoringService.stopMonitoringGroup(groupId);
//            boolean success = result.get(10, TimeUnit.SECONDS);
//            
//            if (success) {
//                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
//                monitoringInfo.put("serverId", serverId);
//                monitoringInfo.put("groupId", groupId);
//                monitoringInfo.put("status", "monitoring_stopped");
//                monitoringInfo.put("timestamp", Instant.now().toString());
//                return createSuccessResponse("monitoringStopped", monitoringInfo);
//            } else {
//                return createErrorResponse("Failed to stop monitoring group: " + groupId);
//            }
//        } catch (Exception e) {
//            return createErrorResponse("Error stopping monitoring: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleGetCurrentValues(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String groupId = request.path("groupId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (groupId == null || groupId.isEmpty()) {
//                return createErrorResponse("Group ID is required");
//            }
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            Map<String, DataValue> currentValues = monitoringService.getCurrentValues(groupId);
//            
//            // Convert DataValue to simple map for response
//            Map<String, Object> valuesMap = new LinkedHashMap<>();
//            for (Map.Entry<String, DataValue> entry : currentValues.entrySet()) {
//                Map<String, Object> valueInfo = new LinkedHashMap<>();
//                DataValue dataValue = entry.getValue();
//                
//                valueInfo.put("value", dataValue.getValue().getValue());
//                valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
//                valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
//                    dataValue.getSourceTime().toString() : null);
//                valueInfo.put("serverTimestamp", dataValue.getServerTime() != null ? 
//                    dataValue.getServerTime().toString() : null);
//                
//                valuesMap.put(entry.getKey(), valueInfo);
//            }
//            
//            Map<String, Object> responseData = new LinkedHashMap<>();
//            responseData.put("serverId", serverId);
//            responseData.put("groupId", groupId);
//            responseData.put("values", valuesMap);
//            responseData.put("totalValues", valuesMap.size());
//            responseData.put("timestamp", Instant.now().toString());
//            
//            return createSuccessResponse("currentValues", responseData);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting current values: " + e.getMessage());
//        }
//    }
//
//    private Map<String, Object> handleGetMonitoredGroups(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            Set<String> monitoredGroups = monitoringService.getMonitoredGroups();
//            
//            Map<String, Object> groupsInfo = new LinkedHashMap<>();
//            for (String groupId : monitoredGroups) {
//                Map<String, Object> groupInfo = new LinkedHashMap<>();
//                groupInfo.put("serverId", serverId);
//                groupInfo.put("monitored", true);
//                groupInfo.put("totalTags", monitoringService.getCurrentValues(groupId).size());
//                groupsInfo.put(groupId, groupInfo);
//            }
//            
//            Map<String, Object> response = new LinkedHashMap<>();
//            response.put("serverId", serverId);
//            response.put("monitoredGroups", groupsInfo);
//            response.put("totalMonitored", groupsInfo.size());
//            
//            return createSuccessResponse("monitoredGroups", response);
//        } catch (Exception e) {
//            return createErrorResponse("Error getting monitored groups: " + e.getMessage());
//        }
//    }
//    
//    // =========================================================================
//    // READ/WRITE METHODS (Multi-server)
//    // =========================================================================
//    
//    private Map<String, Object> handleWriteTag(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String nodeId = request.path("nodeId").asText();
//            JsonNode valueNode = request.path("value");
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("Node ID is required");
//            }
//            if (valueNode.isMissingNode()) {
//                return createErrorResponse("Value is required");
//            }
//            
//            // Convert JSON value to appropriate Java type
//            Object value = convertJsonValue(valueNode);
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(nodeId, value);
//            
//            // Wait for the async write to complete with timeout
//            StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
//            
//            Map<String, Object> writeResult = new LinkedHashMap<>();
//            writeResult.put("serverId", serverId);
//            writeResult.put("nodeId", nodeId);
//            writeResult.put("value", value);
//            writeResult.put("statusCode", status.getValue());
//            writeResult.put("status", status.isGood() ? "success" : "failed");
//            writeResult.put("timestamp", Instant.now().toString());
//            
//            if (status.isGood()) {
//                return createSuccessResponse("Write Request : ", writeResult);
//            } else {
//                writeResult.put("error", "Write operation failed with status: " + status);
//                return createErrorResponse("Write failed: " + status);
//            }
//            
//        } catch (Exception e) {
//            return createErrorResponse("Error writing tag: " + e.getMessage());
//        }
//    }
//    
//    private Map<String, Object> handleReadTag(JsonNode request) {
//        try {
//            String serverId = request.path("serverId").asText();
//            String nodeId = request.path("nodeId").asText();
//            
//            if (serverId == null || serverId.isEmpty()) {
//                return createErrorResponse("serverId is required");
//            }
//            if (nodeId == null || nodeId.isEmpty()) {
//                return createErrorResponse("Node ID is required");
//            }
//            
//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
//            CompletableFuture<DataValue> readFuture = monitoringService.readTagAsync(nodeId);
//            
//            // Wait for the async read to complete with timeout
//            DataValue dataValue = readFuture.get(15, TimeUnit.SECONDS);
//            
//            Map<String, Object> readResult = new LinkedHashMap<>();
//            readResult.put("serverId", serverId);
//            readResult.put("nodeId", nodeId);
//            readResult.put("value", convertVariantToObject(dataValue.getValue()));
//            readResult.put("statusCode", dataValue.getStatusCode().getValue());
//            readResult.put("status", dataValue.getStatusCode().isGood() ? "success" : "failed");
//            readResult.put("timestamp", dataValue.getServerTime() != null ? 
//                          dataValue.getServerTime().toString() : Instant.now().toString());
//            readResult.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
//                          dataValue.getSourceTime().toString() : null);
//            
//            if (dataValue.getStatusCode().isGood()) {
//                return createSuccessResponse("Read Request : ", readResult);
//            } else {
//                readResult.put("error", "Read operation failed with status: " + dataValue.getStatusCode());
//                return createErrorResponse("Read failed: " + dataValue.getStatusCode());
//            }
//            
//        } catch (TimeoutException e) {
//            return createErrorResponse("Read operation timed out");
//        } catch (Exception e) {
//            return createErrorResponse("Error reading tag: " + e.getMessage());
//        }
//    }
//
//    // Helper method to convert Variant to Java object
//    private Object convertVariantToObject(Variant variant) {
//        if (variant == null) {
//            return null;
//        }
//        
//        Object value = variant.getValue();
//        
//        // Handle specific OPC UA types
//        if (value instanceof UByte) {
//            return ((UByte) value).intValue();
//        } else if (value instanceof UShort) {
//            return ((UShort) value).intValue();
//        } else if (value instanceof UInteger) {
//            return ((UInteger) value).longValue();
//        } else if (value instanceof ULong) {
//            return ((ULong) value).longValue();
//        } else if (value instanceof DateTime) {
//            return ((DateTime) value).getJavaDate().toInstant().toString();
//        } else if (value instanceof LocalizedText) {
//            return ((LocalizedText) value).getText();
//        } else if (value instanceof QualifiedName) {
//            return ((QualifiedName) value).toString();
//        } else if (value instanceof NodeId) {
//            return ((NodeId) value).toParseableString();
//        }
//        
//        return value;
//    }
//
//    /**
//     * Convert JSON value to appropriate Java type for OPC UA writing
//     */
//    private Object convertJsonValue(JsonNode valueNode) {
//        if (valueNode.isBoolean()) {
//            return valueNode.asBoolean();
//        } else if (valueNode.isInt()) {
//            return valueNode.asInt();
//        } else if (valueNode.isLong()) {
//            return valueNode.asLong();
//        } else if (valueNode.isDouble()) {
//            return valueNode.asDouble();
//        } else if (valueNode.isFloat()) {
//            return valueNode.floatValue();
//        } else if (valueNode.isTextual()) {
//            return valueNode.asText();
//        } else {
//            // For other types, return as string
//            return valueNode.toString();
//        }
//    }
//
//    // =========================================================================
//    // HELPER METHODS
//    // =========================================================================
//    
//    // Helper method to validate nodeId format
//    private boolean isValidNodeIdFormat(String nodeId) {
//        if (nodeId == null) return false;
//        
//        // Common OPC UA NodeId formats
//        return nodeId.startsWith("ns=") || 
//               nodeId.startsWith("i=") || 
//               nodeId.startsWith("s=") ||
//               nodeId.startsWith("g=") ||
//               nodeId.startsWith("b=");
//    }
//
//    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
//        Map<String, Object> response = new LinkedHashMap<>();
//        response.put("status", "success");
//        response.put("timestamp", Instant.now().toString());
//        response.put(dataKey, data);
//        return response;
//    }
//
//    private Map<String, Object> createErrorResponse(String errorMessage) {
//        Map<String, Object> response = new LinkedHashMap<>();
//        response.put("status", "error");
//        response.put("timestamp", Instant.now().toString());
//        response.put("message", errorMessage);
//        return response;
//    }
//
//    // Setup WebSocket notifications for real-time data
//    private void setupMonitoringCallbacks() {
//        // We'll implement this per server as needed
//    }
//}
package com.opc.client.handler;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opc.client.service.OpcUaBrowseService;
import com.opc.client.service.SubscriptionGroupManager;

import jakarta.annotation.PostConstruct;

import com.opc.client.service.OpcUaMonitoringService;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
import org.eclipse.milo.opcua.stack.core.types.builtin.StatusCode;
import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;

import com.opc.client.config.OpcUaClientConfiguration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
@Component
public class OpcUaWebSocketHandler extends TextWebSocketHandler {

	//    private final OpcUaBrowseService browseService;
	//    private final SubscriptionGroupManager groupManager; // SINGLE instance for all servers
	//    private final Map<String, OpcUaMonitoringService> serverMonitoringServices = new HashMap<>();
	//    private final OpcUaClientConfiguration clientConfig;
	//    private final ObjectMapper objectMapper = new ObjectMapper();

	private final OpcUaBrowseService browseService;
	private final SubscriptionGroupManager groupManager;
	private final OpcUaClientConfiguration clientConfig;
	private final OpcUaMonitoringService monitoringService;
	private final ObjectMapper objectMapper = new ObjectMapper();
	//    private WebSocketSession activeSession;//Use this when we use single session
	private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

	@Autowired
	public OpcUaWebSocketHandler(OpcUaBrowseService browseService,
			SubscriptionGroupManager groupManager,
			OpcUaClientConfiguration clientConfig,
			OpcUaMonitoringService monitoringService) {
		this.browseService = browseService;
		this.groupManager = groupManager;
		this.clientConfig = clientConfig;
		this.monitoringService = monitoringService;

		System.out.println("WebSocket handler initialized with all dependencies");
	}

	@Override
	public void afterConnectionEstablished(WebSocketSession session) throws Exception {
		System.out.println("WebSocket connection established: " + session.getId());

		sessions.add(session);

		sendConnectionMessage(session);      // only to this session
		sendInitialServerStatus();           // uses notifier => will broadcast to all sessions now

		super.afterConnectionEstablished(session);
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
		System.out.println("WebSocket connection closed: " + session.getId());
		sessions.remove(session);
		super.afterConnectionClosed(session, status);
	}


	//Use below code only when we want to use signle session
	//    @Override
	//    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
	//        System.out.println("WebSocket connection established: " + session.getId());
	//        
	//        this.activeSession = session;
	//        
	//        // Send connection confirmation
	//        sendConnectionMessage(session);
	//        
	//        // Send initial status of all servers
	//        sendInitialServerStatus();
	//        
	//        super.afterConnectionEstablished(session);
	//    }
	//    
	//    @Override
	//    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
	//        System.out.println("WebSocket connection closed: " + session.getId());
	//        
	//        // Clear the active session
	//        if (this.activeSession != null && this.activeSession.getId().equals(session.getId())) {
	//            this.activeSession = null;
	//        }
	//        
	//        super.afterConnectionClosed(session, status);
	//    }

	@PostConstruct
	public void initialize() {
		System.out.println("Initializing WebSocket Handler for real-time data...");
		setupMonitoringCallbacks();
		System.out.println("WebSocket Handler ready to broadcast real-time data");
	}


	//    public OpcUaWebSocketHandler(OpcUaBrowseService browseService, 
	//                               SubscriptionGroupManager groupManager, // Inject the single manager
	//                               OpcUaClientConfiguration clientConfig) {
	//        this.browseService = browseService;
	//        this.groupManager = groupManager; // Use the injected single manager
	//        this.clientConfig = clientConfig;
	//        
	//        // Setup monitoring callbacks for WebSocket notifications
	//        setupMonitoringCallbacks();
	//    }

	/**
	 * Get MonitoringService for a specific server
	 */
	//    private OpcUaMonitoringService getMonitoringService(String serverId) {
	//        return serverMonitoringServices.computeIfAbsent(serverId, 
	//            id -> new OpcUaMonitoringService(clientConfig, id));
	//    }
	
	public void sendStatusUpdate(String serverId, String status, String message,
			boolean isSuccess, Map<String, Object> data) {

		Map<String, Object> messageMap = new HashMap<>();
		messageMap.put("type", "CONNECTION_STATUS");
		messageMap.put("serverId", serverId);
		messageMap.put("status", status);
		messageMap.put("message", message);
		messageMap.put("success", isSuccess);

		if (data != null) {
			messageMap.putAll(data); // includes event, endpointUrl, etc.
		}

		broadcast(messageMap);
	}

	@Override
	public void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
		Map<String, Object> response;
		JsonNode request = null;
		String action = null;

		try {
			request = objectMapper.readTree(message.getPayload());
			action = request.path("action").asText();

			switch (action) {
			// Server Management
			case "discoverServers":
				response = handleDiscoverServers(request);
				break;

			case "addServer":
				response = handleAddServer(request);
				break;

			case "connectServer":
				response = handleConnectServer(request);
				break;

			case "disconnectServer":
				response = handleDisconnectServer(request);
				break;

			case "discoverServersNew":
				response = handleDiscoverServersNew(request);
				break;

			case "registerServer":
				response = handleRegisterServer(request);
				break;

			case "connectServerNew":
				response = handleConnectServerNew(request);
				break;

			case "disconnectServerNew":
				response = handleDisconnectServerNew(request);
				break;

			case "getConnectedServers":
				response = handleGetConnectedServers(request);
				break;

			case "getRegisteredServers":
				response = handleGetRegisteredServers(request);
				break;

			case "getServerInfo":
				response = handleGetServerInfo(request);
				break;

			case "checkConnectionStatus":
				response = handleGetConnectionStatus(request);
				break;

				// Browsing - Multi-server
			case "browseNode":
				response = handleBrowseNode(request);
				break;

			case "browseRoot":
				response = handleBrowseRoot(request);
				break;

			case "browseRecursive":
				response = handleBrowseRecursive(request);
				break;

			case "browseForTags":
				response = handleBrowseForTags(request);
				break;

			case "getNodeAttributes":
				response = handleGetNodeAttributes(request);
				break;

				// Group Management - Multi-server
			case "createSubscriptionGroup":
				response = handleCreateSubscriptionGroup(request);
				break;

			case "updateSubscriptionGroup":
				response = handleUpdateGroupScanRate(request);
				break;

			case "removeSubscriptionGroup":
				response = handleRemoveSubscriptionGroup(request);
				break;

			case "getSubscriptionGroups":
				response = handleGetSubscriptionGroups(request);
				break;

			case "activateGroup":
				response = handleActivateGroup(request);
				break;

			case "deactivateGroup":
				response = handleDeactivateGroup(request);
				break;

				// Tag Management - Multi-server
			case "addTagToGroup":
				response = handleAddTagToGroup(request);
				break;

			case "removeTagFromGroup":
				response = handleRemoveTagFromGroup(request);
				break;

			case "activateTag":
				response = handleActivateTag(request);
				break;

			case "deactivateTag":
				response = handleDeactivateTag(request);
				break;

			case "getGroupTags":
				response = handleGetGroupTags(request);
				break;

			case "getActiveTags":
				response = handleGetActiveTags(request);
				break;

			case "browseAndAddTag":
				response = handleBrowseAndAddTag(request);
				break;

			case "batchAddTags":
				response = handleBatchAddTags(request);
				break;

				// Monitoring - Multi-server
			case "startMonitoringGroup":
				response = handleStartMonitoringGroup(request);
				break;

			case "stopMonitoringGroup":
				response = handleStopMonitoringGroup(request);
				break;

			case "getCurrentValues":
				response = handleGetCurrentValues(request);
				break;

			case "getMonitoredGroups":
				response = handleGetMonitoredGroups(request);
				break;

				// Read/Write - Multi-server
			case "writeTag":
				response = handleWriteTag(request);
				break;

			case "readTag":
				response = handleReadTag(request);
				break;

			default:
				response = createErrorResponse("Unknown action: " + action);
			}

		} catch (Exception e) {
			response = createErrorResponse("Error processing message: " + e.getMessage());
		}

		session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
	}

	//=========================================================================
	//Send Server Status
	//=========================================================================
	/**
	 * Send initial status of all servers when WebSocket connects
	 */
	private void sendInitialServerStatus() {
		try {
			if (clientConfig != null) {
				clientConfig.sendInitialStatusForAllServers();
				System.out.println("Sent initial server status to WebSocket client");
			}
		} catch (Exception e) {
			System.out.println("Failed to send initial server status: {}" + e.getMessage() + e);
		}
	}

	/**
	 * Send status update to connected client
	 * This method maintains the consistent JSON format
	 */
//	public void sendStatusUpdate(String serverId, String status, String message, 
//			boolean isSuccess, Map<String, Object> data) {
//		if (this.activeSession != null && this.activeSession.isOpen()) {
//			try {
//				Map<String, Object> messageMap = new HashMap<>();
//				messageMap.put("type", "CONNECTION_STATUS");
//				messageMap.put("serverId", serverId);
//				messageMap.put("status", status);
//				messageMap.put("message", message);
//				messageMap.put("success", isSuccess);
//
//				if (data != null) {
//					// Add all additional data fields
//					messageMap.putAll(data);
//				}
//
//				String json = objectMapper.writeValueAsString(messageMap);
//				this.activeSession.sendMessage(new TextMessage(json));
//
//				System.out.println("Sent WebSocket update: server={}, status={}" + serverId + status);
//
//			} catch (Exception e) {
//				System.out.println("Failed to send WebSocket message: {}" + e.getMessage());
//
//				// If sending fails, the connection might be broken
//				if (this.activeSession != null && !this.activeSession.isOpen()) {
//					System.out.println("WebSocket session appears to be closed, clearing active session");
//					this.activeSession = null;
//				}
//			}
//		} else {
//			System.out.println("No active WebSocket session to send status update");
//		}
//	}

	/**
	 * Check if WebSocket is connected
	 */
	public boolean isConnected() {
	    return !sessions.isEmpty();
	}
	
	private void broadcast(Map<String, Object> payload) {
	    String json;
	    try {
	        json = objectMapper.writeValueAsString(payload);
	    } catch (Exception e) {
	        System.err.println("Failed to serialize WebSocket payload: " + e.getMessage());
	        return;
	    }

	    TextMessage msg = new TextMessage(json);

	    for (WebSocketSession s : sessions) {
	        try {
	            if (s.isOpen()) {
	                s.sendMessage(msg);
	            } else {
	                sessions.remove(s);
	            }
	        } catch (Exception ex) {
	            sessions.remove(s);
	            System.err.println("Failed sending to session " + s.getId() + ": " + ex.getMessage());
	        }
	    }
	}



	// =========================================================================
	// SERVER MANAGEMENT METHODS
	// =========================================================================

	private Map<String, Object> handleDiscoverServers(JsonNode request) {
		try {
			List<Map<String, Object>> servers = clientConfig.discoverLocalServers();
			return createSuccessResponse("discoveredServers", servers);
		} catch (Exception e) {
			return createErrorResponse("Error discovering servers: " + e.getMessage());
		}
	}

	private Map<String, Object> handleAddServer(JsonNode request) {
		try {
			Map<String, Object> serverData = new HashMap<>();
			serverData.put("name", request.path("name").asText());
			serverData.put("endpointUrl", request.path("endpointUrl").asText());
			serverData.put("securityPolicy", request.path("securityPolicy").asText("None"));
			serverData.put("autoConnect", request.path("autoConnect").asBoolean(false));

			Map<String, Object> result = clientConfig.addServer(serverData);
			return createSuccessResponse("serverAdded", result);
		} catch (Exception e) {
			return createErrorResponse("Error adding server: " + e.getMessage());
		}
	}

	private Map<String, Object> handleConnectServer(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			Map<String, Object> result = clientConfig.connectToServer(serverId);

			if (Boolean.TRUE.equals(result.get("success"))) {
				return createSuccessResponse("serverConnected", result);
			} else {
				return createErrorResponse((String) result.getOrDefault("error", "Connection failed"));
			}
		} catch (Exception e) {
			return createErrorResponse("Error connecting to server: " + e.getMessage());
		}
	}

	private Map<String, Object> handleDisconnectServer(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			Map<String, Object> result = clientConfig.disconnectFromServer(serverId);

			if (Boolean.TRUE.equals(result.get("success"))) {
				return createSuccessResponse("serverDisconnected", result);
			} else {
				return createErrorResponse((String) result.getOrDefault("error", "Disconnection failed"));
			}
		} catch (Exception e) {
			return createErrorResponse("Error disconnecting from server: " + e.getMessage());
		}
	}

	private Map<String, Object> handleDiscoverServersNew(JsonNode request) {
		try {
			List<OpcUaClientConfiguration.ServerInfo> serverInfos = clientConfig.discoverServers();

			List<Map<String, Object>> servers = serverInfos.stream()
					.map(server -> {
						Map<String, Object> serverMap = new LinkedHashMap<>();
						serverMap.put("id", server.getId());
						serverMap.put("name", server.getName());
						serverMap.put("endpointUrl", server.getEndpointUrl());
						serverMap.put("discovered", server.isDiscovered());
						serverMap.put("available", server.isAvailable());
						serverMap.put("securityPolicy", server.getSecurityPolicy());
						serverMap.put("availableSecurityPolicies", server.getAvailableSecurityPolicies());
						serverMap.put("autoConnect", server.isAutoConnect());
						serverMap.put("autoRetry", server.isAutoRetry());
						serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
								server.getRegisteredAt().toString() : null);
						return serverMap;
					})
					.collect(Collectors.toList());

			return createSuccessResponse("discoveredServers", servers);
		} catch (Exception e) {
			return createErrorResponse("Error discovering servers: " + e.getMessage());
		}
	}

	//    private Map<String, Object> handleRegisterServer(JsonNode request) {
	//        try {
	//            String name = request.path("name").asText();
	//            String endpointUrl = request.path("endpointUrl").asText();
	//            String securityPolicy = request.path("securityPolicy").asText("None");
	//            
	//            if (name == null || name.isEmpty()) {
	//                return createErrorResponse("Server name is required");
	//            }
	//            if (endpointUrl == null || endpointUrl.isEmpty()) {
	//                return createErrorResponse("Endpoint URL is required");
	//            }
	//            
	//            OpcUaClientConfiguration.ServerInfo serverInfo = 
	//                clientConfig.registerServer(name, endpointUrl, securityPolicy);
	//            
	//            Map<String, Object> response = new LinkedHashMap<>();
	//            response.put("serverId", serverInfo.getId());
	//            response.put("name", serverInfo.getName());
	//            response.put("endpointUrl", serverInfo.getEndpointUrl());
	//            response.put("securityPolicy", serverInfo.getSecurityPolicy());
	//            response.put("status", "registered");
	//            response.put("registeredAt", serverInfo.getRegisteredAt().toString());
	//            
	//            return createSuccessResponse("serverRegistered", response);
	//        } catch (Exception e) {
	//            return createErrorResponse("Error registering server: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleRegisterServer(JsonNode request) {
		try {
			String name = request.path("name").asText();
			int identifier = request.path("identifier").asInt();
			String endpointUrl = request.path("endpointUrl").asText();
			String securityPolicy = request.path("securityPolicy").asText("None");
			boolean autoConnect = request.path("autoConnect").asBoolean(true); // Default to true

			if (name == null || name.isEmpty()) {
				return createErrorResponse("Server name is required");
			}
			if (endpointUrl == null || endpointUrl.isEmpty()) {
				return createErrorResponse("Endpoint URL is required");
			}

			OpcUaClientConfiguration.ServerInfo serverInfo = 
					clientConfig.registerServer(identifier, name, endpointUrl, securityPolicy);

			// Set auto-connect if requested
			serverInfo.setAutoConnect(autoConnect);

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("type", "registerAndConnectServer");
			response.put("serverId", serverInfo.getId());
			response.put("name", serverInfo.getName());
			response.put("identifier", serverInfo.getIdentifier());
			response.put("endpointUrl", serverInfo.getEndpointUrl());
			response.put("securityPolicy", serverInfo.getSecurityPolicy());
			response.put("status", "registered");
			response.put("registeredAt", serverInfo.getRegisteredAt().toString());
			response.put("autoConnect", autoConnect);

			//            Map<String, Object> defaultGroupCreation = new LinkedHashMap<>();
			//            defaultGroupCreation.put("serverId", serverInfo.getId());
			//            defaultGroupCreation.put("groupName", "DefaultGroup");
			//            defaultGroupCreation.put("scanRate", 1000);
			//            defaultGroupCreation.put("activate", true);
			//            
			//            ObjectMapper mapper = new ObjectMapper();
			//            JsonNode jsonNode = mapper.convertValue(defaultGroupCreation, JsonNode.class);
			//            
			//            handleCreateSubscriptionGroup(jsonNode);

			// If auto-connect is enabled, connect immediately
			if (autoConnect) {
				try {
					OpcUaClientConfiguration.ConnectionResult connectionResult = 
							clientConfig.connectToServerInternal(serverInfo.getId());
					String serverId = serverInfo.getId();

					//                    Map<String, Object> status = this.handleGetConnectionStatus(serverId);
					//                    response.put("status", status);
					//                    Map<String, Object> statusResponse = this.handleGetConnectionStatus(serverId);
					//                    if ("success".equals(statusResponse.get("status"))) {
					//                        Map<String, Object> statusData = (Map<String, Object>) statusResponse.get("data");
					//                        response.put("connectionStatus", statusData); // Just the status info
					//                    } else {
					//                        response.put("connectionStatus", null);
					//                        response.put("connectionError", statusResponse.get("message"));
					//                    }

					if (connectionResult.isSuccess()) {
						// Set client in monitoring service
						OpcUaClient client = clientConfig.getClient(serverInfo.getId());
//						createDefaultGroup(serverInfo.getId());
						if (client != null) {
							//                            monitoringService.setClientForServer(serverInfo.getId(), client);
							System.out.println("Auto-connected and set client for server: " + serverInfo.getId());
						}

						response.put("connected", true);
						response.put("connectionMessage", "Auto-connected successfully");

					} else {
//						createDefaultGroup(serverInfo.getId());
						response.put("connected", false);
						response.put("connectionMessage", "Auto-connect failed: " + connectionResult.getMessage());
					}
				} catch (Exception e) {
					response.put("connected", false);
					response.put("connectionMessage", "Auto-connect error: " + e.getMessage());
				}
			} else {
//				createDefaultGroup(serverInfo.getId());
				response.put("connected", false);
				response.put("connectionMessage", "Registered but not connected (autoConnect=false)");
			}

			return createSuccessResponse("serverRegistered", response);
		} catch (Exception e) {
			return createErrorResponse("Error registering server: " + e.getMessage());
		}
	}
	
	//Default Group Creation -> It is pending yet because it is giving error

//	private void createDefaultGroup(String serverId) {
//		try {
//			Map<String, Object> defaultGroupCreation = new LinkedHashMap<>();
//			defaultGroupCreation.put("serverId", serverId);
//			defaultGroupCreation.put("groupName", "DefaultGroup");
//			defaultGroupCreation.put("scanRate", 1000);
//			defaultGroupCreation.put("activate", true);
//
//			JsonNode jsonNode = new ObjectMapper().valueToTree(defaultGroupCreation);
//			Map<String, Object> groupResponse = handleCreateSubscriptionGroup(jsonNode);
//
//			if (!"success".equals(groupResponse.get("status"))) {
//				System.err.println("Warning: Failed to create default group for server " + 
//						serverId + ": " + groupResponse.get("message"));
//			} else {
//				System.out.println("Created default group for server: " + serverId);
//			}
//		} catch (Exception e) {
//			System.err.println("Error creating default group: " + e.getMessage());
//		}
//	}

	//    private Map<String, Object> handleConnectServerNew(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("Server ID is required");
	//            }
	//            
	//            OpcUaClientConfiguration.ConnectionResult result = clientConfig.connectToServerInternal(serverId);
	//            
	//            Map<String, Object> response = new LinkedHashMap<>();
	//            response.put("success", result.isSuccess());
	//            response.put("message", result.getMessage());
	//            
	//            if (result.isSuccess()) {
	//                response.put("serverId", result.getServerInfo().getId());
	//                response.put("serverName", result.getServerInfo().getName());
	//                response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
	//                response.put("status", "connected");
	//                return createSuccessResponse("serverConnected", response);
	//            } else {
	//                return createErrorResponse(result.getMessage());
	//            }
	//        } catch (Exception e) {
	//            return createErrorResponse("Error connecting to server: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleDisconnectServerNew(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("Server ID is required");
			}

			boolean success = clientConfig.disconnectFromServerInternal(serverId);

			if (success) {
				Map<String, Object> response = new LinkedHashMap<>();
				response.put("serverId", serverId);
				response.put("status", "disconnected");
				response.put("message", "Successfully disconnected");
				return createSuccessResponse("serverDisconnected", response);
			} else {
				return createErrorResponse("Failed to disconnect server: " + serverId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error disconnecting from server: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetConnectedServers(JsonNode request) {
		try {
			Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();

			List<Map<String, Object>> servers = new ArrayList<>();
			for (Map.Entry<String, OpcUaClient> entry : connectedClients.entrySet()) {
				String serverId = entry.getKey();
				OpcUaClient client = entry.getValue();
				OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);

				Map<String, Object> serverMap = new LinkedHashMap<>();
				serverMap.put("type", "getConnectedServers");
				serverMap.put("serverId", serverId);
				serverMap.put("name", serverInfo != null ? serverInfo.getName() : "Unknown");
				serverMap.put("endpointUrl", serverInfo != null ? serverInfo.getEndpointUrl() : "Unknown");
				serverMap.put("connected", true);
				serverMap.put("clientAvailable", client != null);
				serverMap.put("securityPolicy", serverInfo != null ? serverInfo.getSecurityPolicy() : "Unknown");
				serverMap.put("autoRetry", serverInfo != null ? serverInfo.isAutoRetry() : false);

				// Get groups for this server
				Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getGroupsForServer(serverId);
				serverMap.put("totalGroups", groups.size());
				serverMap.put("totalTags", groups.values().stream()
						.mapToInt(group -> group.getTags().size())
						.sum());

				servers.add(serverMap);
			}

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("connectedServers", servers);
			response.put("totalConnected", servers.size());

			return createSuccessResponse("connectedServers", response);
		} catch (Exception e) {
			return createErrorResponse("Error getting connected servers: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetRegisteredServers(JsonNode request) {
		try {
			List<OpcUaClientConfiguration.ServerInfo> allServers = clientConfig.getAllServers();

			List<Map<String, Object>> servers = allServers.stream()
					.map(server -> {
						Map<String, Object> serverMap = new LinkedHashMap<>();
						serverMap.put("type", "getStoredServers");
						serverMap.put("serverId", server.getId());
						serverMap.put("name", server.getName());
						serverMap.put("endpointUrl", server.getEndpointUrl());
						serverMap.put("securityPolicy", server.getSecurityPolicy());
						serverMap.put("autoConnect", server.isAutoConnect());
						serverMap.put("autoRetry", server.isAutoRetry());
						serverMap.put("discovered", server.isDiscovered());
						serverMap.put("registeredAt", server.getRegisteredAt() != null ? 
								server.getRegisteredAt().toString() : null);

						// Check if connected
						boolean isConnected = clientConfig.getClient(server.getId()) != null;
						serverMap.put("connected", isConnected);

						// Get groups for this server if connected
						if (isConnected) {
							Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getGroupsForServer(server.getId());
							serverMap.put("totalGroups", groups.size());
						}

						return serverMap;
					})
					.collect(Collectors.toList());

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("registeredServers", servers);
			response.put("totalRegistered", servers.size());

			return createSuccessResponse("registeredServers", response);
		} catch (Exception e) {
			return createErrorResponse("Error getting registered servers: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetServerInfo(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);

			if (serverInfo == null) {
				return createErrorResponse("Server not found: " + serverId);
			}

			Map<String, Object> serverMap = new LinkedHashMap<>();
			serverMap.put("type", "getServerInfo");
			serverMap.put("serverId", serverInfo.getId());
			serverMap.put("name", serverInfo.getName());
			serverMap.put("endpointUrl", serverInfo.getEndpointUrl());
			serverMap.put("securityPolicy", serverInfo.getSecurityPolicy());
			serverMap.put("autoConnect", serverInfo.isAutoConnect());
			serverMap.put("autoRetry", serverInfo.isAutoRetry());
			serverMap.put("discovered", serverInfo.isDiscovered());
			serverMap.put("available", serverInfo.isAvailable());
			serverMap.put("availableSecurityPolicies", serverInfo.getAvailableSecurityPolicies());
			serverMap.put("registeredAt", serverInfo.getRegisteredAt() != null ? 
					serverInfo.getRegisteredAt().toString() : null);

			// Check connection status
			boolean isConnected = clientConfig.getClient(serverId) != null;
			serverMap.put("connected", isConnected);

			// Get groups for this server if connected
			if (isConnected) {
				Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getGroupsForServer(serverId);
				List<Map<String, Object>> groupList = groups.values().stream()
						.map(group -> {
							Map<String, Object> groupInfo = new LinkedHashMap<>();
							groupInfo.put("groupId", group.getGroupId());
							groupInfo.put("groupName", group.getGroupName());
							groupInfo.put("active", group.isActive());
							groupInfo.put("scanRate", group.getScanRate());
							groupInfo.put("totalTags", group.getTags().size());
							groupInfo.put("activeTags", group.getActiveTags().size());
							return groupInfo;
						})
						.collect(Collectors.toList());

				serverMap.put("groups", groupList);
				serverMap.put("totalGroups", groupList.size());
				serverMap.put("totalTags", groups.values().stream()
						.mapToInt(group -> group.getTags().size())
						.sum());
			}

			return createSuccessResponse("serverInfo", serverMap);
		} catch (Exception e) {
			return createErrorResponse("Error getting server info: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetConnectionStatus(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			// Get server info
			OpcUaClientConfiguration.ServerInfo serverInfo = clientConfig.getServerInfo(serverId);
			if (serverInfo == null) {
				return createErrorResponse("Server not found: " + serverId);
			}

			// Get client connection status
			OpcUaClient client = clientConfig.getClient(serverId);
			boolean isConnected = client != null;

			// Perform health check if connected
			boolean isHealthy = false;
			String healthStatus = "NOT_CONNECTED";
			String healthMessage = "Server is not connected";

			if (isConnected) {
				try {
					// Try to read root folder (i=84) to check connection
					client.readValue(0.0, TimestampsToReturn.Both, NodeId.parse("i=84"))
					.get(5, TimeUnit.SECONDS);

					isHealthy = true;
					healthStatus = "CONNECTED";
					healthMessage = "Server is responding";
				} catch (Exception e) {
					isHealthy = false;
					healthStatus = "READ_ERROR";
					healthMessage = "Failed to read from server: " + e.getMessage();
				}
			}

			// Get database status
			//            String dbStatus = clientConfig.getServerStatusFromDatabase(serverId);

			// Get retry count
			int retryCount = 0; // You'll need to expose this from clientConfig
			// Or use: clientConfig.getRetryCount(serverId) if you implement it

			// Check if auto-retry is enabled
			boolean autoRetry = serverInfo.isAutoRetry();

			// Check certificate status
			boolean hasCertificateError = false;
			if (healthStatus.equals("READ_ERROR") && healthMessage.toLowerCase().contains("certificate")) {
				hasCertificateError = true;
			}

			// Create comprehensive response
			Map<String, Object> statusInfo = new LinkedHashMap<>();

			// Basic info
			statusInfo.put("serverId", serverId);
			statusInfo.put("serverName", serverInfo.getName());
			statusInfo.put("endpointUrl", serverInfo.getEndpointUrl());
			statusInfo.put("securityPolicy", serverInfo.getSecurityPolicy());

			// Connection status
			statusInfo.put("connected", isConnected);
			statusInfo.put("clientAvailable", client != null);
			statusInfo.put("healthy", isHealthy);
			statusInfo.put("healthStatus", healthStatus);
			statusInfo.put("healthMessage", healthMessage);

			// Configuration
			statusInfo.put("autoConnect", serverInfo.isAutoConnect());
			statusInfo.put("autoRetry", autoRetry);
			statusInfo.put("discovered", serverInfo.isDiscovered());
			statusInfo.put("available", serverInfo.isAvailable());

			// Database status
			//            statusInfo.put("databaseStatus", dbStatus);

			// Issues
			statusInfo.put("hasCertificateError", hasCertificateError);
			statusInfo.put("needsAttention", hasCertificateError || (!isHealthy && autoRetry));

			// Timestamps
			statusInfo.put("registeredAt", serverInfo.getRegisteredAt() != null ? 
					serverInfo.getRegisteredAt().toString() : null);
			statusInfo.put("checkTimestamp", Instant.now().toString());

			// Add certificate instructions if needed
			if (hasCertificateError) {
				statusInfo.put("certificateInstructions", 
						"Certificate validation failed. Please add server certificate to the trusted certificates folder.");
			}

			return createSuccessResponse("connectionStatus", statusInfo);

		} catch (Exception e) {
			return createErrorResponse("Error getting connection status: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetConnectionStatus(String serverId) {
		try {
			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			// Get server info
			OpcUaClientConfiguration.ServerInfo serverInfo =
					clientConfig.getServerInfo(serverId);

			if (serverInfo == null) {
				return createErrorResponse("Server not found: " + serverId);
			}

			// Get client connection status
			OpcUaClient client = clientConfig.getClient(serverId);
			boolean isConnected = client != null;

			boolean isHealthy = false;
			String healthStatus = "NOT_CONNECTED";
			String healthMessage = "Server is not connected";

			if (isConnected) {
				try {
					client.readValue(
							0.0,
							TimestampsToReturn.Both,
							NodeId.parse("i=84")
							).get(5, TimeUnit.SECONDS);

					isHealthy = true;
					healthStatus = "CONNECTED";
					healthMessage = "Server is responding";
				} catch (Exception e) {
					healthStatus = "READ_ERROR";
					healthMessage = "Failed to read from server: " + e.getMessage();
				}
			}

			boolean autoRetry = serverInfo.isAutoRetry();
			boolean hasCertificateError =
					healthStatus.equals("READ_ERROR")
					&& healthMessage.toLowerCase().contains("certificate");

			Map<String, Object> statusInfo = new LinkedHashMap<>();

			// Basic info
			statusInfo.put("serverId", serverId);
			statusInfo.put("serverName", serverInfo.getName());
			statusInfo.put("endpointUrl", serverInfo.getEndpointUrl());
			statusInfo.put("securityPolicy", serverInfo.getSecurityPolicy());

			// Connection status
			statusInfo.put("connected", isConnected);
			statusInfo.put("clientAvailable", client != null);
			statusInfo.put("healthy", isHealthy);
			statusInfo.put("healthStatus", healthStatus);
			statusInfo.put("healthMessage", healthMessage);

			// Configuration
			statusInfo.put("autoConnect", serverInfo.isAutoConnect());
			statusInfo.put("autoRetry", autoRetry);
			statusInfo.put("discovered", serverInfo.isDiscovered());
			statusInfo.put("available", serverInfo.isAvailable());

			// Issues
			statusInfo.put("hasCertificateError", hasCertificateError);
			statusInfo.put("needsAttention",
					hasCertificateError || (!isHealthy && autoRetry));

			// Timestamps
			statusInfo.put(
					"registeredAt",
					serverInfo.getRegisteredAt() != null
					? serverInfo.getRegisteredAt().toString()
							: null
					);
			statusInfo.put("checkTimestamp", Instant.now().toString());

			if (hasCertificateError) {
				statusInfo.put(
						"certificateInstructions",
						"Certificate validation failed. Please add server certificate to the trusted certificates folder."
						);
			}

			return createSuccessResponse("connectionStatus", statusInfo);

		} catch (Exception e) {
			return createErrorResponse(
					"Error getting connection status: " + e.getMessage()
					);
		}
	}


	// =========================================================================
	// BROWSING METHODS (Multi-server)
	// =========================================================================

	private Map<String, Object> handleBrowseNode(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String nodeId = request.path("nodeId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("nodeId is required");
			}

			List<Map<String, Object>> nodeResults = browseService.browseNode(serverId, nodeId);

			// Add server info to each result
			for (Map<String, Object> result : nodeResults) {
				result.put("serverId", serverId);
			}

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("type", "browseNode");
			response.put("serverId", serverId);
			response.put("nodeId", nodeId);
			response.put("results", nodeResults);
			response.put("totalResults", nodeResults.size());

			return createSuccessResponse("browseResults", response);
		} catch (Exception e) {
			return createErrorResponse("Error browsing node: " + e.getMessage());
		}
	}

	private Map<String, Object> handleBrowseRoot(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			Map<String, Object> rootStructure = new LinkedHashMap<>();
			rootStructure.put("type", "browseRootNodes");
			rootStructure.put("serverId", serverId);

			try {
				rootStructure.put("objects", browseService.browseNode(serverId, "i=85"));
			} catch (Exception e) {
				rootStructure.put("objectsError", e.getMessage());
			}

			try {
				rootStructure.put("types", browseService.browseNode(serverId, "i=86"));
			} catch (Exception e) {
				rootStructure.put("typesError", e.getMessage());
			}

			try {
				rootStructure.put("views", browseService.browseNode(serverId, "i=87"));
			} catch (Exception e) {
				rootStructure.put("viewsError", e.getMessage());
			}

			try {
				rootStructure.put("server", browseService.browseNode(serverId, "i=2253"));
			} catch (Exception e) {
				rootStructure.put("serverError", e.getMessage());
			}

			try {
				rootStructure.put("commonRoots", browseService.getRootNodes(serverId));
			} catch (Exception e) {
				rootStructure.put("commonRootsError", e.getMessage());
			}

			return createSuccessResponse("rootStructure", rootStructure);
		} catch (Exception e) {
			return createErrorResponse("Error browsing root: " + e.getMessage());
		}
	}

	private Map<String, Object> handleBrowseRecursive(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String nodeId = request.path("nodeId").asText();
			int maxDepth = request.path("maxDepth").asInt(3);

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("nodeId is required");
			}

			List<Map<String, Object>> recursiveResults = browseService.browseRecursive(serverId, nodeId, maxDepth);

			Map<String, Object> response = new LinkedHashMap<>();
//			response.put("type", "browseNodesRecursive");
			response.put("serverId", serverId);
			response.put("startingNodeId", nodeId);
			response.put("maxDepth", maxDepth);
			response.put("results", recursiveResults);
			response.put("totalResults", recursiveResults.size());

			return createSuccessResponse("recursiveBrowse", response);
		} catch (Exception e) {
			return createErrorResponse("Error browsing recursively: " + e.getMessage());
		}
	}

	private Map<String, Object> handleBrowseForTags(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String startingNodeId = request.path("startingNodeId").asText("i=85");
			int maxDepth = request.path("maxDepth").asInt(2);

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			List<Map<String, Object>> browseResults = browseService.browseRecursive(serverId, startingNodeId, maxDepth);

			// Filter for Variable nodes only
			List<Map<String, Object>> variableNodes = browseResults.stream()
					.filter(node -> "Variable".equalsIgnoreCase((String) node.get("nodeClass")))
					.collect(Collectors.toList());

			// Add copy-paste ready nodeId and usage instructions
			List<Map<String, Object>> enhancedNodes = new ArrayList<>();
			for (Map<String, Object> node : variableNodes) {
				Map<String, Object> enhancedNode = new LinkedHashMap<>(node);
				enhancedNode.put("serverId", serverId);
				enhancedNode.put("usage", "Use this exact nodeId when adding as tag");
				enhancedNode.put("copyReady", true);
				enhancedNodes.add(enhancedNode);
			}

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("type", "browseAllNodes");
			response.put("serverId", serverId);
			response.put("startingNodeId", startingNodeId);
			response.put("maxDepth", maxDepth);
			response.put("results", enhancedNodes);
			response.put("totalVariables", enhancedNodes.size());

			return createSuccessResponse("browseTagsResults", response);
		} catch (Exception e) {
			return createErrorResponse("Error browsing for tags: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetNodeAttributes(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String nodeId = request.path("nodeId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("nodeId is required");
			}

			Map<String, Object> nodeAttributes = browseService.getNodeAttributes(serverId, nodeId);

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("type", "getNodeAttributes");
			response.put("serverId", serverId);
			response.put("nodeId", nodeId);
			response.put("attributes", nodeAttributes);

			return createSuccessResponse("nodeAttributes", response);
		} catch (Exception e) {
			return createErrorResponse("Error getting node attributes: " + e.getMessage());
		}
	}

	// =========================================================================
	// GROUP MANAGEMENT METHODS (Multi-server)
	// =========================================================================

	private Map<String, Object> handleCreateSubscriptionGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupName = request.path("groupName").asText();
			double scanRate = request.path("scanRate").asDouble(1000.0);
			boolean activate = request.path("active").asBoolean(false);

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			// Validate scan rate
			if (scanRate < 100) {
				return createErrorResponse("Scan rate must be at least 100ms");
			}

			if (groupName == null || groupName.isEmpty()) {
				return createErrorResponse("groupName is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			String groupId = groupManager.createSubscriptionGroup(serverId, groupName, scanRate, activate);
			SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);

			Map<String, Object> groupInfo = new LinkedHashMap<>();
			groupInfo.put("type", "createGroup");
			groupInfo.put("serverId", serverId);
			groupInfo.put("groupId", groupId);
			groupInfo.put("groupName", config.getGroupName());
			groupInfo.put("scanRate", config.getScanRate());
			groupInfo.put("active", config.isActive());
			groupInfo.put("status", "configured");

			return createSuccessResponse("subscriptionGroup", groupInfo);
		} catch (Exception e) {
			return createErrorResponse("Error creating subscription group: " + e.getMessage());
		}
	}

	private Map<String, Object> handleUpdateGroupScanRate(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			double newScanRate = request.path("newScanRate").asDouble();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			if (newScanRate < 100) {
				return createErrorResponse("Scan rate must be at least 100ms");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.updateGroupScanRate(serverId, groupId, newScanRate);

			if (success) {
				SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
				Map<String, Object> updateInfo = new LinkedHashMap<>();
				updateInfo.put("type", "updateGroupScanRate");
				updateInfo.put("serverId", serverId);
				updateInfo.put("groupId", groupId);
				updateInfo.put("groupName", config.getGroupName());
				updateInfo.put("newScanRate", config.getScanRate());
				updateInfo.put("active", config.isActive());
				updateInfo.put("status", "updated");
				return createSuccessResponse("scanRateUpdate", updateInfo);
			} else {
				return createErrorResponse("Group not found: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error updating scan rate: " + e.getMessage());
		}
	}

	private Map<String, Object> handleRemoveSubscriptionGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.removeSubscriptionGroup(serverId, groupId);

			if (success) {
				Map<String, Object> removalInfo = new LinkedHashMap<>();
				removalInfo.put("type", "groupRemoval");
				removalInfo.put("serverId", serverId);
				removalInfo.put("groupId", groupId);
				removalInfo.put("status", "removed");
				return createSuccessResponse("groupRemoval", removalInfo);
			} else {
				return createErrorResponse("Group not found: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error removing subscription group: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetSubscriptionGroups(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			// CORRECTED: Use groupManager with serverId as parameter
			Map<String, SubscriptionGroupManager.GroupConfiguration> groups = groupManager.getGroupsForServer(serverId);

			// Convert to simple map for response
			Map<String, Object> groupsInfo = new LinkedHashMap<>();
			for (Map.Entry<String, SubscriptionGroupManager.GroupConfiguration> entry : groups.entrySet()) {
				SubscriptionGroupManager.GroupConfiguration config = entry.getValue();
				Map<String, Object> groupInfo = new LinkedHashMap<>();
				groupInfo.put("serverId", serverId);
				groupInfo.put("groupId", entry.getKey());
				groupInfo.put("groupName", config.getGroupName());
				groupInfo.put("scanRate", config.getScanRate());
				groupInfo.put("active", config.isActive());
				groupInfo.put("totalTags", config.getTags().size());
				groupInfo.put("activeTags", config.getActiveTags().size());
				groupInfo.put("createdAt", config.getCreatedAt().toString());
				groupsInfo.put(entry.getKey(), groupInfo);
			}

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("type", "getGroupsForServer");
			response.put("serverId", serverId);
			response.put("groups", groupsInfo);
			response.put("totalGroups", groupsInfo.size());

			return createSuccessResponse("subscriptionGroups", response);
		} catch (Exception e) {
			return createErrorResponse("Error getting subscription groups: " + e.getMessage());
		}
	}

	private Map<String, Object> handleActivateGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
//			boolean updateTags = request.path("updateTags").asBoolean(false);
			boolean updateTags = request.path("updateTags").asBoolean(true);

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.setGroupActive(serverId, groupId, true, updateTags);

			if (success) {
				SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
				Map<String, Object> activationInfo = new LinkedHashMap<>();
				activationInfo.put("type", "activateGroup");
				activationInfo.put("serverId", serverId);
				activationInfo.put("groupId", groupId);
				activationInfo.put("groupName", config.getGroupName());
				activationInfo.put("active", config.isActive());
				activationInfo.put("tagsUpdated", updateTags);
				activationInfo.put("totalTags", config.getTags().size());
				activationInfo.put("status", "activated");
				return createSuccessResponse("groupActivation", activationInfo);
			} else {
				return createErrorResponse("Group not found: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error activating group: " + e.getMessage());
		}
	}

	private Map<String, Object> handleDeactivateGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			boolean updateTags = request.path("updateTags").asBoolean(false);

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.setGroupActive(serverId, groupId, false, updateTags);

			if (success) {
				SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
				Map<String, Object> deactivationInfo = new LinkedHashMap<>();
				deactivationInfo.put("type", "deactivateGroup");
				deactivationInfo.put("serverId", serverId);
				deactivationInfo.put("groupId", groupId);
				deactivationInfo.put("groupName", config.getGroupName());
				deactivationInfo.put("active", config.isActive());
				deactivationInfo.put("tagsUpdated", updateTags);
				deactivationInfo.put("totalTags", config.getTags().size());
				deactivationInfo.put("status", "deactivated");
				return createSuccessResponse("groupDeactivation", deactivationInfo);
			} else {
				return createErrorResponse("Group not found: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error deactivating group: " + e.getMessage());
		}
	}

	// =========================================================================
	// TAG MANAGEMENT METHODS (Multi-server)
	// =========================================================================

	private Map<String, Object> handleAddTagToGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			String nodeId = request.path("nodeId").asText();
			String tagName = request.path("tagName").asText();
			String dataType = request.path("dataType").asText("Unknown");

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("Node ID is required and must be in exact format from browsing");
			}

			// Verify nodeId format matches browsing pattern
			if (!isValidNodeIdFormat(nodeId)) {
				return createErrorResponse("Invalid Node ID format. Use exact Node ID from browsing results");
			}

			if (tagName == null || tagName.isEmpty()) {
				return createErrorResponse("Tag name is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.addTagToGroup(serverId, groupId, nodeId, tagName, dataType);

			if (success) {
				SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
				// Find the tag by exact nodeId match
				SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
						.filter(tag -> tag.getNodeId().equals(nodeId))
						.findFirst()
						.orElse(null);

				Map<String, Object> tagInfo = new LinkedHashMap<>();
				tagInfo.put("type", "addTagToGroup");
				tagInfo.put("serverId", serverId);
				tagInfo.put("groupId", groupId);
				tagInfo.put("nodeId", nodeId);
				tagInfo.put("tagName", tagName);
				tagInfo.put("dataType", dataType);
				if (addedTag != null) {
					tagInfo.put("tagId", addedTag.getTagId());
					tagInfo.put("active", addedTag.isActive());
					tagInfo.put("inherited", addedTag.isInheritedActive());
				}
				tagInfo.put("status", "added");
				tagInfo.put("nodeIdFormat", "exact");
				return createSuccessResponse("tagAdded", tagInfo);
			} else {
				return createErrorResponse("Failed to add tag. Group not found: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error adding tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleRemoveTagFromGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			String tagId = request.path("tagId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (tagId == null || tagId.isEmpty()) {
				return createErrorResponse("Tag ID is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.removeTagFromGroup(serverId, groupId, tagId);

			if (success) {
				Map<String, Object> removalInfo = new LinkedHashMap<>();
				removalInfo.put("type", "removeTagFromGroup");
				removalInfo.put("serverId", serverId);
				removalInfo.put("groupId", groupId);
				removalInfo.put("tagId", tagId);
				removalInfo.put("status", "removed");
				return createSuccessResponse("tagRemoved", removalInfo);
			} else {
				return createErrorResponse("Tag or group not found");
			}
		} catch (Exception e) {
			return createErrorResponse("Error removing tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleActivateTag(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			String tagId = request.path("tagId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (tagId == null || tagId.isEmpty()) {
				return createErrorResponse("Tag ID is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.activateTag(serverId, groupId, tagId);

			if (success) {
				Map<String, Object> activationInfo = new LinkedHashMap<>();
				activationInfo.put("type", "activateTag");
				activationInfo.put("serverId", serverId);
				activationInfo.put("groupId", groupId);
				activationInfo.put("tagId", tagId);
				activationInfo.put("status", "activated");
				return createSuccessResponse("tagActivated", activationInfo);
			} else {
				return createErrorResponse("Tag or group not found");
			}
		} catch (Exception e) {
			return createErrorResponse("Error activating tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleDeactivateTag(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			String tagId = request.path("tagId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (tagId == null || tagId.isEmpty()) {
				return createErrorResponse("Tag ID is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.deactivateTag(serverId, groupId, tagId);

			if (success) {
				Map<String, Object> deactivationInfo = new LinkedHashMap<>();
				deactivationInfo.put("type", "deactivateTag");
				deactivationInfo.put("serverId", serverId);
				deactivationInfo.put("groupId", groupId);
				deactivationInfo.put("tagId", tagId);
				deactivationInfo.put("status", "deactivated");
				return createSuccessResponse("tagDeactivated", deactivationInfo);
			} else {
				return createErrorResponse("Tag or group not found");
			}
		} catch (Exception e) {
			return createErrorResponse("Error deactivating tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetGroupTags(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			SubscriptionGroupManager.GroupConfiguration groupConfig = groupManager.getGroupConfiguration(serverId, groupId);
			if (groupConfig == null) {
				return createErrorResponse("Group not found: " + groupId);
			}

			// Get tags from the group configuration
			Map<String, SubscriptionGroupManager.TagConfiguration> tagsMap = groupConfig.getTags();
			List<SubscriptionGroupManager.TagConfiguration> tags = new ArrayList<>(tagsMap.values());

			// Convert tags to simple map for response
			List<Map<String, Object>> tagsInfo = tags.stream()
					.map(tag -> {
						Map<String, Object> tagInfo = new LinkedHashMap<>();
						tagInfo.put("serverId", serverId);
						tagInfo.put("groupId", groupId);
						tagInfo.put("tagId", tag.getTagId());
						tagInfo.put("nodeId", tag.getNodeId());
						tagInfo.put("tagName", tag.getTagName());
						tagInfo.put("dataType", tag.getDataType());
						tagInfo.put("active", tag.isActive());
						tagInfo.put("inheritedActive", tag.isInheritedActive());
						tagInfo.put("createdAt", tag.getCreatedAt().toString());
						tagInfo.put("lastUpdated", tag.getLastUpdated().toString());
						return tagInfo;
					})
					.collect(Collectors.toList());

			// Build complete response with group info
			Map<String, Object> responseData = new LinkedHashMap<>();
			responseData.put("type", "getGroupTags");
			responseData.put("serverId", serverId);
			responseData.put("groupId", groupConfig.getGroupId());
			responseData.put("groupName", groupConfig.getGroupName());
			responseData.put("active", groupConfig.isActive());
			responseData.put("scanRate", groupConfig.getScanRate());
			responseData.put("createdAt", groupConfig.getCreatedAt().toString());
			responseData.put("lastUpdated", groupConfig.getLastUpdated().toString());
			responseData.put("tags", tagsInfo);
			responseData.put("totalTags", tagsInfo.size());

			return createSuccessResponse("groupTags", responseData);
		} catch (Exception e) {
			return createErrorResponse("Error getting group tags: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetActiveTags(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}

			// CORRECTED: Use groupManager with serverId as FIRST parameter
			List<SubscriptionGroupManager.TagConfiguration> activeTags = groupManager.getActiveTags(serverId, groupId);

			// Convert to simple map for response
			List<Map<String, Object>> tagsInfo = activeTags.stream()
					.map(tag -> {
						Map<String, Object> tagInfo = new LinkedHashMap<>();
						tagInfo.put("serverId", serverId);
						tagInfo.put("groupId", groupId);
						tagInfo.put("tagId", tag.getTagId());
						tagInfo.put("nodeId", tag.getNodeId());
						tagInfo.put("tagName", tag.getTagName());
						tagInfo.put("dataType", tag.getDataType());
						tagInfo.put("active", tag.isActive());
						tagInfo.put("inheritedActive", tag.isInheritedActive());
						return tagInfo;
					})
					.collect(Collectors.toList());

			Map<String, Object> responseData = new LinkedHashMap<>();
			responseData.put("type", "getActivateTags");
			responseData.put("serverId", serverId);
			responseData.put("groupId", groupId);
			responseData.put("activeTags", tagsInfo);
			responseData.put("totalActive", tagsInfo.size());

			return createSuccessResponse("activeTags", responseData);
		} catch (Exception e) {
			return createErrorResponse("Error getting active tags: " + e.getMessage());
		}
	}

	private Map<String, Object> handleBrowseAndAddTag(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			String nodeId = request.path("nodeId").asText();
			String tagName = request.path("tagName").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("Node ID is required");
			}

			// Step 1: Get node attributes to determine data type
			Map<String, Object> nodeAttributes = browseService.getNodeAttributes(serverId, nodeId);
			String dataType = (String) nodeAttributes.get("dataType");
			String displayName = (String) nodeAttributes.get("displayName");

			// Use displayName as tagName if not provided
			if (tagName == null || tagName.isEmpty()) {
				tagName = displayName != null ? displayName : "Tag_" + System.currentTimeMillis();
			}

			// Step 2: Add tag to group
			// CORRECTED: Use groupManager with serverId as FIRST parameter
			boolean success = groupManager.addTagToGroup(serverId, groupId, nodeId, tagName, 
					dataType != null ? dataType : "Unknown");

			if (success) {
				SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
				SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
						.filter(tag -> tag.getNodeId().equals(nodeId))
						.findFirst()
						.orElse(null);

				Map<String, Object> tagInfo = new LinkedHashMap<>();
				tagInfo.put("type", "browseAndAddTags");
				tagInfo.put("serverId", serverId);
				tagInfo.put("groupId", groupId);
				tagInfo.put("nodeId", nodeId);
				tagInfo.put("tagName", tagName);
				tagInfo.put("dataType", dataType);
				tagInfo.put("displayName", displayName);
				if (addedTag != null) {
					tagInfo.put("tagId", addedTag.getTagId());
					tagInfo.put("active", addedTag.isActive());
					tagInfo.put("inherited", addedTag.isInheritedActive());
				}
				tagInfo.put("status", "added");

				return createSuccessResponse("tagAddedFromBrowse", tagInfo);
			} else {
				return createErrorResponse("Failed to add tag to group: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error browsing and adding tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleBatchAddTags(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();
			JsonNode tagsArray = request.path("tags");

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("groupId is required");
			}
			if (!tagsArray.isArray()) {
				return createErrorResponse("Tags must be an array");
			}

			List<Map<String, Object>> results = new ArrayList<>();
			int successCount = 0;
			int failureCount = 0;

			for (JsonNode tagNode : tagsArray) {
				try {
					String nodeId = tagNode.path("nodeId").asText();
					String tagName = tagNode.path("tagName").asText();
					String dataType = tagNode.path("dataType").asText("Unknown");
					Boolean active = tagNode.has("active") ? tagNode.path("active").asBoolean() : null;

					if (nodeId == null || nodeId.isEmpty()) {
						failureCount++;
						results.add(createTagResult(serverId, groupId, "error", nodeId, "Node ID is required"));
						continue;
					}

					boolean success;
					if (active != null) {
						// CORRECTED: Use groupManager with serverId as FIRST parameter
						success = groupManager.addTagToGroup(serverId, groupId, nodeId, tagName, dataType, active);
					} else {
						success = groupManager.addTagToGroup(serverId, groupId, nodeId, tagName, dataType);
					}

					if (success) {
						successCount++;
						SubscriptionGroupManager.GroupConfiguration config = groupManager.getGroupConfiguration(serverId, groupId);
						SubscriptionGroupManager.TagConfiguration addedTag = config.getTags().values().stream()
								.filter(tag -> tag.getNodeId().equals(nodeId))
								.findFirst()
								.orElse(null);

						Map<String, Object> tagInfo = new LinkedHashMap<>();
						tagInfo.put("serverId", serverId);
						tagInfo.put("groupId", groupId);
						tagInfo.put("nodeId", nodeId);
						tagInfo.put("tagName", tagName);
						tagInfo.put("dataType", dataType);
						if (addedTag != null) {
							tagInfo.put("tagId", addedTag.getTagId());
							tagInfo.put("active", addedTag.isActive());
						}
						tagInfo.put("status", "added");

						results.add(tagInfo);
					} else {
						failureCount++;
						results.add(createTagResult(serverId, groupId, "error", nodeId, "Failed to add tag"));
					}
				} catch (Exception e) {
					failureCount++;
					results.add(createTagResult(serverId, groupId, "error", tagNode.path("nodeId").asText(), e.getMessage()));
				}
			}

			Map<String, Object> batchResult = new LinkedHashMap<>();
			batchResult.put("type", "addedMultipleTags");
			batchResult.put("serverId", serverId);
			batchResult.put("groupId", groupId);
			batchResult.put("results", results);
			batchResult.put("successCount", successCount);
			batchResult.put("failureCount", failureCount);
			batchResult.put("totalProcessed", tagsArray.size());

			return createSuccessResponse("batchTagAdd", batchResult);
		} catch (Exception e) {
			return createErrorResponse("Error in batch tag addition: " + e.getMessage());
		}
	}

	private Map<String, Object> createTagResult(String serverId, String groupId, String status, String nodeId, String message) {
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("serverId", serverId);
		result.put("groupId", groupId);
		result.put("status", status);
		result.put("nodeId", nodeId);
		result.put("message", message);
		return result;
	}

	// =========================================================================
	// MONITORING METHODS (Multi-server)
	// =========================================================================

	//    private Map<String, Object> handleStartMonitoringGroup(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            String groupId = request.path("groupId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            if (groupId == null || groupId.isEmpty()) {
	//                return createErrorResponse("Group ID is required");
	//            }
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            CompletableFuture<Boolean> result = monitoringService.startMonitoringGroup(groupId);
	//            boolean success = result.get(30, TimeUnit.SECONDS); // Wait with timeout
	//            
	//            if (success) {
	//                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
	//                monitoringInfo.put("serverId", serverId);
	//                monitoringInfo.put("groupId", groupId);
	//                monitoringInfo.put("status", "monitoring_started");
	//                monitoringInfo.put("timestamp", Instant.now().toString());
	//                return createSuccessResponse("monitoringStarted", monitoringInfo);
	//            } else {
	//                return createErrorResponse("Failed to start monitoring group: " + groupId);
	//            }
	//        } catch (Exception e) {
	//            return createErrorResponse("Error starting monitoring: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleStartMonitoringGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("Group ID is required");
			}

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService with serverId parameter
			CompletableFuture<Boolean> result = monitoringService.startMonitoringGroup(serverId, groupId);
			boolean success = result.get(30, TimeUnit.SECONDS);

			if (success) {
				Map<String, Object> monitoringInfo = new LinkedHashMap<>();
				monitoringInfo.put("type", "startGroupMonitoring");
				monitoringInfo.put("serverId", serverId);
				monitoringInfo.put("groupId", groupId);
				monitoringInfo.put("status", "monitoring_started");
				monitoringInfo.put("timestamp", Instant.now().toString());
				return createSuccessResponse("monitoringStarted", monitoringInfo);
			} else {
				return createErrorResponse("Failed to start monitoring group: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error starting monitoring: " + e.getMessage());
		}
	}

	//    private Map<String, Object> handleStopMonitoringGroup(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            String groupId = request.path("groupId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            if (groupId == null || groupId.isEmpty()) {
	//                return createErrorResponse("Group ID is required");
	//            }
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            CompletableFuture<Boolean> result = monitoringService.stopMonitoringGroup(groupId);
	//            boolean success = result.get(10, TimeUnit.SECONDS);
	//            
	//            if (success) {
	//                Map<String, Object> monitoringInfo = new LinkedHashMap<>();
	//                monitoringInfo.put("serverId", serverId);
	//                monitoringInfo.put("groupId", groupId);
	//                monitoringInfo.put("status", "monitoring_stopped");
	//                monitoringInfo.put("timestamp", Instant.now().toString());
	//                return createSuccessResponse("monitoringStopped", monitoringInfo);
	//            } else {
	//                return createErrorResponse("Failed to stop monitoring group: " + groupId);
	//            }
	//        } catch (Exception e) {
	//            return createErrorResponse("Error stopping monitoring: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleStopMonitoringGroup(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("Group ID is required");
			}

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService
			CompletableFuture<Boolean> result = monitoringService.stopMonitoringGroup(serverId, groupId);
			boolean success = result.get(10, TimeUnit.SECONDS);

			if (success) {
				Map<String, Object> monitoringInfo = new LinkedHashMap<>();
				monitoringInfo.put("type", "stopGroupMonitoring");
				monitoringInfo.put("serverId", serverId);
				monitoringInfo.put("groupId", groupId);
				monitoringInfo.put("status", "monitoring_stopped");
				monitoringInfo.put("timestamp", Instant.now().toString());
				return createSuccessResponse("monitoringStopped", monitoringInfo);
			} else {
				return createErrorResponse("Failed to stop monitoring group: " + groupId);
			}
		} catch (Exception e) {
			return createErrorResponse("Error stopping monitoring: " + e.getMessage());
		}
	}

	//    private Map<String, Object> handleGetCurrentValues(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            String groupId = request.path("groupId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            if (groupId == null || groupId.isEmpty()) {
	//                return createErrorResponse("Group ID is required");
	//            }
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            Map<String, DataValue> currentValues = monitoringService.getCurrentValues(groupId);
	//            
	//            // Convert DataValue to simple map for response
	//            Map<String, Object> valuesMap = new LinkedHashMap<>();
	//            for (Map.Entry<String, DataValue> entry : currentValues.entrySet()) {
	//                Map<String, Object> valueInfo = new LinkedHashMap<>();
	//                DataValue dataValue = entry.getValue();
	//                
	//                valueInfo.put("value", dataValue.getValue().getValue());
	//                valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
	//                valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
	//                    dataValue.getSourceTime().toString() : null);
	//                valueInfo.put("serverTimestamp", dataValue.getServerTime() != null ? 
	//                    dataValue.getServerTime().toString() : null);
	//                
	//                valuesMap.put(entry.getKey(), valueInfo);
	//            }
	//            
	//            Map<String, Object> responseData = new LinkedHashMap<>();
	//            responseData.put("serverId", serverId);
	//            responseData.put("groupId", groupId);
	//            responseData.put("values", valuesMap);
	//            responseData.put("totalValues", valuesMap.size());
	//            responseData.put("timestamp", Instant.now().toString());
	//            
	//            return createSuccessResponse("currentValues", responseData);
	//        } catch (Exception e) {
	//            return createErrorResponse("Error getting current values: " + e.getMessage());
	//        }
	//    }
	//
	//    private Map<String, Object> handleGetMonitoredGroups(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            Set<String> monitoredGroups = monitoringService.getMonitoredGroups();
	//            
	//            Map<String, Object> groupsInfo = new LinkedHashMap<>();
	//            for (String groupId : monitoredGroups) {
	//                Map<String, Object> groupInfo = new LinkedHashMap<>();
	//                groupInfo.put("serverId", serverId);
	//                groupInfo.put("monitored", true);
	//                groupInfo.put("totalTags", monitoringService.getCurrentValues(groupId).size());
	//                groupsInfo.put(groupId, groupInfo);
	//            }
	//            
	//            Map<String, Object> response = new LinkedHashMap<>();
	//            response.put("serverId", serverId);
	//            response.put("monitoredGroups", groupsInfo);
	//            response.put("totalMonitored", groupsInfo.size());
	//            
	//            return createSuccessResponse("monitoredGroups", response);
	//        } catch (Exception e) {
	//            return createErrorResponse("Error getting monitored groups: " + e.getMessage());
	//        }
	//    }
	//    
	//    // =========================================================================
	//    // READ/WRITE METHODS (Multi-server)
	//    // =========================================================================
	//    
	//    private Map<String, Object> handleWriteTag(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            String nodeId = request.path("nodeId").asText();
	//            JsonNode valueNode = request.path("value");
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            if (nodeId == null || nodeId.isEmpty()) {
	//                return createErrorResponse("Node ID is required");
	//            }
	//            if (valueNode.isMissingNode()) {
	//                return createErrorResponse("Value is required");
	//            }
	//            
	//            // Convert JSON value to appropriate Java type
	//            Object value = convertJsonValue(valueNode);
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(nodeId, value);
	//            
	//            // Wait for the async write to complete with timeout
	//            StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
	//            
	//            Map<String, Object> writeResult = new LinkedHashMap<>();
	//            writeResult.put("serverId", serverId);
	//            writeResult.put("nodeId", nodeId);
	//            writeResult.put("value", value);
	//            writeResult.put("statusCode", status.getValue());
	//            writeResult.put("status", status.isGood() ? "success" : "failed");
	//            writeResult.put("timestamp", Instant.now().toString());
	//            
	//            if (status.isGood()) {
	//                return createSuccessResponse("Write Request : ", writeResult);
	//            } else {
	//                writeResult.put("error", "Write operation failed with status: " + status);
	//                return createErrorResponse("Write failed: " + status);
	//            }
	//            
	//        } catch (Exception e) {
	//            return createErrorResponse("Error writing tag: " + e.getMessage());
	//        }
	//    }
	//    
	//    private Map<String, Object> handleReadTag(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            String nodeId = request.path("nodeId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("serverId is required");
	//            }
	//            if (nodeId == null || nodeId.isEmpty()) {
	//                return createErrorResponse("Node ID is required");
	//            }
	//            
	//            OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
	//            CompletableFuture<DataValue> readFuture = monitoringService.readTagAsync(nodeId);
	//            
	//            // Wait for the async read to complete with timeout
	//            DataValue dataValue = readFuture.get(15, TimeUnit.SECONDS);
	//            
	//            Map<String, Object> readResult = new LinkedHashMap<>();
	//            readResult.put("serverId", serverId);
	//            readResult.put("nodeId", nodeId);
	//            readResult.put("value", convertVariantToObject(dataValue.getValue()));
	//            readResult.put("statusCode", dataValue.getStatusCode().getValue());
	//            readResult.put("status", dataValue.getStatusCode().isGood() ? "success" : "failed");
	//            readResult.put("timestamp", dataValue.getServerTime() != null ? 
	//                          dataValue.getServerTime().toString() : Instant.now().toString());
	//            readResult.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
	//                          dataValue.getSourceTime().toString() : null);
	//            
	//            if (dataValue.getStatusCode().isGood()) {
	//                return createSuccessResponse("Read Request : ", readResult);
	//            } else {
	//                readResult.put("error", "Read operation failed with status: " + dataValue.getStatusCode());
	//                return createErrorResponse("Read failed: " + dataValue.getStatusCode());
	//            }
	//            
	//        } catch (TimeoutException e) {
	//            return createErrorResponse("Read operation timed out");
	//        } catch (Exception e) {
	//            return createErrorResponse("Error reading tag: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleGetCurrentValues(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String groupId = request.path("groupId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (groupId == null || groupId.isEmpty()) {
				return createErrorResponse("Group ID is required");
			}

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService
			Map<String, DataValue> currentValues = monitoringService.getCurrentValues(serverId, groupId);

			// Convert DataValue to simple map for response
			Map<String, Object> valuesMap = new LinkedHashMap<>();
			for (Map.Entry<String, DataValue> entry : currentValues.entrySet()) {
				Map<String, Object> valueInfo = new LinkedHashMap<>();
				DataValue dataValue = entry.getValue();

				valueInfo.put("value", dataValue.getValue().getValue());
				valueInfo.put("statusCode", dataValue.getStatusCode().getValue());
				valueInfo.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
						dataValue.getSourceTime().toString() : null);
				valueInfo.put("serverTimestamp", dataValue.getServerTime() != null ? 
						dataValue.getServerTime().toString() : null);

				valuesMap.put(entry.getKey(), valueInfo);
			}

			Map<String, Object> responseData = new LinkedHashMap<>();
			responseData.put("type", "currentValuesOfTags");
			responseData.put("serverId", serverId);
			responseData.put("groupId", groupId);
			responseData.put("values", valuesMap);
			responseData.put("totalValues", valuesMap.size());
			responseData.put("timestamp", Instant.now().toString());

			return createSuccessResponse("currentValues", responseData);
		} catch (Exception e) {
			return createErrorResponse("Error getting current values: " + e.getMessage());
		}
	}

	private Map<String, Object> handleGetMonitoredGroups(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService
			//            Set<String> monitoredGroups = monitoringService.getMonitoredGroups(serverId);

			Map<String, Object> groupsInfo = new LinkedHashMap<>();
			//            for (String groupId : monitoredGroups) {
			//                Map<String, Object> groupInfo = new LinkedHashMap<>();
			//                groupInfo.put("serverId", serverId);
			//                groupInfo.put("groupId", groupId);
			//                groupInfo.put("monitored", true);
			//                groupInfo.put("totalTags", monitoringService.getCurrentValues(serverId, groupId).size());
			//                groupsInfo.put(groupId, groupInfo);
			//            }

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("serverId", serverId);
			response.put("monitoredGroups", groupsInfo);
			response.put("totalMonitored", groupsInfo.size());

			return createSuccessResponse("monitoredGroups", response);
		} catch (Exception e) {
			return createErrorResponse("Error getting monitored groups: " + e.getMessage());
		}
	}
	private Map<String, Object> handleWriteTag(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String nodeId = request.path("nodeId").asText();
			JsonNode valueNode = request.path("value");

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("Node ID is required");
			}
			if (valueNode.isMissingNode()) {
				return createErrorResponse("Value is required");
			}

			// Convert JSON value to appropriate Java type
			Object value = convertJsonValue(valueNode);

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService
			CompletableFuture<StatusCode> writeFuture = monitoringService.writeTagAsync(serverId, nodeId, value);

			StatusCode status = writeFuture.get(15, TimeUnit.SECONDS);
			//          
			Map<String, Object> writeResult = new LinkedHashMap<>();
			writeResult.put("type", "writeTag");
			writeResult.put("serverId", serverId);
			writeResult.put("nodeId", nodeId);
			writeResult.put("value", value);
			writeResult.put("statusCode", status.getValue());
			writeResult.put("status", status.isGood() ? "success" : "failed");
			writeResult.put("timestamp", Instant.now().toString());

			if (status.isGood()) {
				return createSuccessResponse("Write Request : ", writeResult);
			} else {
				writeResult.put("error", "Write operation failed with status: " + status);
				return createErrorResponse("Write failed: " + status);
			}
		} catch (Exception e) {
			return createErrorResponse("Error writing tag: " + e.getMessage());
		}
	}

	private Map<String, Object> handleReadTag(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();
			String nodeId = request.path("nodeId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("serverId is required");
			}
			if (nodeId == null || nodeId.isEmpty()) {
				return createErrorResponse("Node ID is required");
			}

			// BEFORE: OpcUaMonitoringService monitoringService = getMonitoringService(serverId);
			// AFTER: Use the injected monitoringService
			CompletableFuture<DataValue> readFuture = monitoringService.readTagAsync(serverId, nodeId);

			DataValue dataValue = readFuture.get(15, TimeUnit.SECONDS);
			//          
			Map<String, Object> readResult = new LinkedHashMap<>();
			readResult.put("type", "readTag");
			readResult.put("serverId", serverId);
			readResult.put("nodeId", nodeId);
			readResult.put("value", convertVariantToObject(dataValue.getValue()));
			readResult.put("statusCode", dataValue.getStatusCode().getValue());
			readResult.put("status", dataValue.getStatusCode().isGood() ? "success" : "failed");
			readResult.put("timestamp", dataValue.getServerTime() != null ? 
					dataValue.getServerTime().toString() : Instant.now().toString());
			readResult.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
					dataValue.getSourceTime().toString() : null);

			if (dataValue.getStatusCode().isGood()) {
				return createSuccessResponse("Read Request : ", readResult);
			} else {
				readResult.put("error", "Read operation failed with status: " + dataValue.getStatusCode());
				return createErrorResponse("Read failed: " + dataValue.getStatusCode());
			}
		} catch (Exception e) {
			return createErrorResponse("Error reading tag: " + e.getMessage());
		}
	}

	//    private Map<String, Object> handleConnectServerNew(JsonNode request) {
	//        try {
	//            String serverId = request.path("serverId").asText();
	//            
	//            if (serverId == null || serverId.isEmpty()) {
	//                return createErrorResponse("Server ID is required");
	//            }
	//            
	//            OpcUaClientConfiguration.ConnectionResult result = clientConfig.connectToServerInternal(serverId);
	//            
	//            Map<String, Object> response = new LinkedHashMap<>();
	//            response.put("success", result.isSuccess());
	//            response.put("message", result.getMessage());
	//            
	//            if (result.isSuccess()) {
	//                // ADD THIS: Get the client and set it in monitoring service
	//                OpcUaClient client = clientConfig.getClient(serverId);
	//                if (client != null) {
	//                    monitoringService.setClientForServer(serverId, client);
	//                }
	//                
	//                response.put("serverId", result.getServerInfo().getId());
	//                response.put("serverName", result.getServerInfo().getName());
	//                response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
	//                response.put("status", "connected");
	//                return createSuccessResponse("serverConnected", response);
	//            } else {
	//                return createErrorResponse(result.getMessage());
	//            }
	//        } catch (Exception e) {
	//            return createErrorResponse("Error connecting to server: " + e.getMessage());
	//        }
	//    }

	private Map<String, Object> handleConnectServerNew(JsonNode request) {
		try {
			String serverId = request.path("serverId").asText();

			if (serverId == null || serverId.isEmpty()) {
				return createErrorResponse("Server ID is required");
			}

			OpcUaClientConfiguration.ConnectionResult result = clientConfig.connectToServerInternal(serverId);

			Map<String, Object> response = new LinkedHashMap<>();
			response.put("success", result.isSuccess());
			response.put("message", result.getMessage());

			if (result.isSuccess()) {
				// IMPORTANT: Get the client and set it in monitoring service
				OpcUaClient client = clientConfig.getClient(serverId);
				if (client != null) {
					// Set the client for this server in monitoring service
					//                    monitoringService.setClientForServer(serverId, client);
					System.out.println("[" + serverId + "] Client set in monitoring service");
				}

				response.put("serverId", result.getServerInfo().getId());
				response.put("serverName", result.getServerInfo().getName());
				response.put("endpointUrl", result.getServerInfo().getEndpointUrl());
				response.put("status", "connected");
				return createSuccessResponse("serverConnected", response);
			} else {
				return createErrorResponse(result.getMessage());
			}
		} catch (Exception e) {
			return createErrorResponse("Error connecting to server: " + e.getMessage());
		}
	}



	// Helper method to convert Variant to Java object
	private Object convertVariantToObject(Variant variant) {
		if (variant == null) {
			return null;
		}

		Object value = variant.getValue();

		// Handle specific OPC UA types
		if (value instanceof UByte) {
			return ((UByte) value).intValue();
		} else if (value instanceof UShort) {
			return ((UShort) value).intValue();
		} else if (value instanceof UInteger) {
			return ((UInteger) value).longValue();
		} else if (value instanceof ULong) {
			return ((ULong) value).longValue();
		} else if (value instanceof DateTime) {
			return ((DateTime) value).getJavaDate().toInstant().toString();
		} else if (value instanceof LocalizedText) {
			return ((LocalizedText) value).getText();
		} else if (value instanceof QualifiedName) {
			return ((QualifiedName) value).toString();
		} else if (value instanceof NodeId) {
			return ((NodeId) value).toParseableString();
		}

		return value;
	}

	/**
	 * Convert JSON value to appropriate Java type for OPC UA writing
	 */
	private Object convertJsonValue(JsonNode valueNode) {
		if (valueNode.isBoolean()) {
			return valueNode.asBoolean();
		} else if (valueNode.isInt()) {
			return valueNode.asInt();
		} else if (valueNode.isLong()) {
			return valueNode.asLong();
		} else if (valueNode.isDouble()) {
			return valueNode.asDouble();
		} else if (valueNode.isFloat()) {
			return valueNode.floatValue();
		} else if (valueNode.isTextual()) {
			return valueNode.asText();
		} else {
			// For other types, return as string
			return valueNode.toString();
		}
	}

	// =========================================================================
	// HELPER METHODS
	// =========================================================================

	// Helper method to validate nodeId format
	private boolean isValidNodeIdFormat(String nodeId) {
		if (nodeId == null) return false;

		// Common OPC UA NodeId formats
		return nodeId.startsWith("ns=") || 
				nodeId.startsWith("i=") || 
				nodeId.startsWith("s=") ||
				nodeId.startsWith("g=") ||
				nodeId.startsWith("b=");
	}

	private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("status", "success");
		response.put("timestamp", Instant.now().toString());
		response.put(dataKey, data);
		return response;
	}

	private Map<String, Object> createErrorResponse(String errorMessage) {
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("status", "error");
		response.put("timestamp", Instant.now().toString());
		response.put("message", errorMessage);
		return response;
	}

	// Setup WebSocket notifications for real-time data
	private void setupMonitoringCallbacks() {
		System.out.println("Setting up real-time monitoring callbacks...");

		// Register broadcaster with monitoring service
		monitoringService.setRealTimeDataBroadcaster(realTimeData -> {
			// Send real-time data to the active WebSocket session
			broadcastRealTimeData(realTimeData);
		});

		System.out.println("Real-time monitoring callbacks setup complete");
	}

//	private void broadcastRealTimeData(OpcUaMonitoringService.RealTimeData realTimeData) {
//		if (activeSession == null || !activeSession.isOpen()) {
//			// No active WebSocket connection
//			return;
//		}
//
//		try {
//			// Create the message
//			Map<String, Object> message = createRealTimeDataMessage(realTimeData);
//
//			// Send to frontend
//			activeSession.sendMessage(new TextMessage(
//					objectMapper.writeValueAsString(message)
//					));
//
//		} catch (IOException e) {
//			System.err.println("Error sending real-time data: " + e.getMessage());
//		}
//	}

	private void broadcastRealTimeData(OpcUaMonitoringService.RealTimeData realTimeData) {
	    Map<String, Object> message = createRealTimeDataMessage(realTimeData);
	    broadcast(message);
	}

	
	/**
	 * Create a real-time data message
	 */
	private Map<String, Object> createRealTimeDataMessage(OpcUaMonitoringService.RealTimeData realTimeData) {
		DataValue dataValue = realTimeData.getDataValue();

		Map<String, Object> message = new LinkedHashMap<>();
		message.put("type", "realtimeData");
		message.put("timestamp", Instant.now().toString());
		message.put("serverId", realTimeData.getServerId());
		message.put("groupId", realTimeData.getGroupId());
		message.put("tagId", realTimeData.getTagId());

		// Get tag name from group manager
		try {
			SubscriptionGroupManager.GroupConfiguration groupConfig = 
					groupManager.getGroupConfiguration(realTimeData.getServerId(), realTimeData.getGroupId());
			if (groupConfig != null) {
				SubscriptionGroupManager.TagConfiguration tagConfig = 
						groupConfig.getTag(realTimeData.getTagId());
				if (tagConfig != null) {
					message.put("tagName", tagConfig.getTagName());
					message.put("nodeId", tagConfig.getNodeId());
				}
			}
		} catch (Exception e) {
			// Continue without tag info
		}

		// Convert DataValue to serializable format
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("value", convertVariantToObject(dataValue.getValue()));
		data.put("statusCode", dataValue.getStatusCode().getValue());
		data.put("quality", dataValue.getStatusCode().isGood() ? "good" : "bad");
		data.put("sourceTimestamp", dataValue.getSourceTime() != null ? 
				dataValue.getSourceTime().toString() : null);
		data.put("serverTimestamp", dataValue.getServerTime() != null ? 
				dataValue.getServerTime().toString() : null);

		message.put("data", data);

		return message;
	}

	/**
	 * Send connection message
	 */
	private void sendConnectionMessage(WebSocketSession session) throws IOException {
		Map<String, Object> message = new LinkedHashMap<>();
		message.put("type", "connection");
		message.put("sessionId", session.getId());
		message.put("status", "connected");
		message.put("timestamp", Instant.now().toString());
		message.put("message", "WebSocket connected. Real-time data will be sent automatically.");

		// Get active monitoring info
		List<Map<String, Object>> activeMonitoring = new ArrayList<>();

		// Find all active groups across all servers
		for (String serverId : groupManager.getServersWithGroups()) {
			Map<String, SubscriptionGroupManager.GroupConfiguration> groups = 
					groupManager.getGroupsForServer(serverId);

			for (SubscriptionGroupManager.GroupConfiguration group : groups.values()) {
				if (group.isActive() && !group.getActiveTags().isEmpty()) {
					Map<String, Object> groupInfo = new LinkedHashMap<>();
					groupInfo.put("serverId", serverId);
					groupInfo.put("groupId", group.getGroupId());
					groupInfo.put("groupName", group.getGroupName());
					groupInfo.put("activeTags", group.getActiveTags().size());
					activeMonitoring.add(groupInfo);
				}
			}
		}

		message.put("activeMonitoring", activeMonitoring);

		session.sendMessage(new TextMessage(
				objectMapper.writeValueAsString(message)
				));
	}
}