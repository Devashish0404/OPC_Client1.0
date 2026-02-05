//@Service
//public class OpcUaBrowseService {
//    
//    private static final Logger logger = LoggerFactory.getLogger(OpcUaBrowseService.class);
//    
//    @Autowired
//    private OpcUaClientConfiguration clientConfig;
//    
//    /**
//     * Browse a specific node and return its children dynamically
//     */
//    public List<Map<String, Object>> browseNode(String nodeId) throws Exception {
//        OpcUaClient client = clientConfig.getClient();
//        
//        NodeId nodeToBrowse = parseNodeId(nodeId);
//        
//        BrowseDescription browseDescription = new BrowseDescription(
//            nodeToBrowse,
//            BrowseDirection.Forward,
//            Identifiers.References,
//            true,
//            NodeClass.Unspecified,
//            BrowseResultMask.All
//        );
//        
//        BrowseResult browseResult = client.browse(browseDescription).get();
//        
//        return convertToDynamicResults(browseResult);
//    }
//    
//    /**
//     * Browse with specific node classes filter
//     */
//    public List<Map<String, Object>> browseNodeWithFilter(String nodeId, List<String> nodeClasses) throws Exception {
//        List<Map<String, Object>> allResults = browseNode(nodeId);
//        
//        if (nodeClasses == null || nodeClasses.isEmpty()) {
//            return allResults;
//        }
//        
//        Set<String> classFilter = nodeClasses.stream()
//            .map(String::toUpperCase)
//            .collect(Collectors.toSet());
//        
//        return allResults.stream()
//            .filter(result -> {
//                String nodeClass = (String) result.get("nodeClass");
//                return classFilter.contains(nodeClass.toUpperCase());
//            })
//            .collect(Collectors.toList());
//    }
//    
//    /**
//     * Recursive browsing up to specified depth
//     */
//    public List<Map<String, Object>> browseRecursive(String startingNodeId, int maxDepth) throws Exception {
//        List<Map<String, Object>> allResults = new ArrayList<>();
//        browseRecursiveInternal(parseNodeId(startingNodeId), 0, maxDepth, allResults);
//        return allResults;
//    }
//    
//    private void browseRecursiveInternal(NodeId currentNode, int currentDepth, int maxDepth, 
//                                       List<Map<String, Object>> results) throws Exception {
//        if (currentDepth > maxDepth) return;
//        
//        List<Map<String, Object>> children = browseNode(currentNode.toParseableString());
//        
//        for (Map<String, Object> child : children) {
//            // Add depth information
//            child.put("depth", currentDepth);
//            results.add(child);
//            
//            // Only recurse into objects and variables (not data types, etc.)
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                browseRecursiveInternal(
//                    parseNodeId(childNodeId),
//                    currentDepth + 1,
//                    maxDepth,
//                    results
//                );
//            }
//        }
//    }
//    
//    /**
//     * Get the entire address space structure as nested maps
//     */
//    public Map<String, Object> getAddressSpace() throws Exception {
//        return buildAddressSpaceStructure(Identifiers.ObjectsFolder, "Objects");
//    }
//    
//    private Map<String, Object> buildAddressSpaceStructure(NodeId nodeId, String name) throws Exception {
//        Map<String, Object> structure = new LinkedHashMap<>();
//        structure.put("nodeId", nodeId.toParseableString());
//        structure.put("name", name);
//        structure.put("displayName", name);
//        
//        List<Map<String, Object>> children = browseNode(nodeId.toParseableString());
//        List<Map<String, Object>> childStructures = new ArrayList<>();
//        
//        for (Map<String, Object> child : children) {
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                String childName = (String) child.get("displayName");
//                Map<String, Object> childStructure = buildAddressSpaceStructure(
//                    parseNodeId(childNodeId),
//                    childName
//                );
//                childStructures.add(childStructure);
//            }
//        }
//        
//        structure.put("children", childStructures);
//        return structure;
//    }
//    
//    /**
//     * Search for nodes by name pattern
//     */
//    public List<Map<String, Object>> searchNodes(String searchPattern) throws Exception {
//        return searchNodesRecursive(Identifiers.RootFolder, searchPattern.toLowerCase());
//    }
//    
//    private List<Map<String, Object>> searchNodesRecursive(NodeId currentNode, String searchPattern) throws Exception {
//        List<Map<String, Object>> foundNodes = new ArrayList<>();
//        List<Map<String, Object>> children = browseNode(currentNode.toParseableString());
//        
//        for (Map<String, Object> child : children) {
//            String displayName = (String) child.get("displayName");
//            if (displayName.toLowerCase().contains(searchPattern)) {
//                foundNodes.add(child);
//            }
//            
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                foundNodes.addAll(searchNodesRecursive(
//                    parseNodeId(childNodeId),
//                    searchPattern
//                ));
//            }
//        }
//        
//        return foundNodes;
//    }
//    
//    /**
//     * Get node attributes for a specific node
//     */
//    public Map<String, Object> getNodeAttributes(String nodeId) throws Exception {
//        OpcUaClient client = clientConfig.getClient();
//        NodeId nodeToRead = parseNodeId(nodeId);
//        
//        Map<String, Object> attributes = new LinkedHashMap<>();
//        
//        // Read common attributes
//        List<ReadValueId> readValueIds = Arrays.asList(
//            new ReadValueId(nodeToRead, AttributeId.NodeId.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.NodeClass.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.BrowseName.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.DisplayName.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.Description.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.DataType.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.Value.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.ValueRank.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.ArrayDimensions.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.AccessLevel.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.UserAccessLevel.uid(), null, null),
//            new ReadValueId(nodeToRead, AttributeId.Historizing.uid(), null, null)
//        );
//        
//        List<DataValue> dataValues = client.readValues(0.0, TimestampsToReturn.Both, readValueIds).get();
//        
//        for (int i = 0; i < readValueIds.size(); i++) {
//            ReadValueId readValueId = readValueIds.get(i);
//            DataValue dataValue = dataValues.get(i);
//            
//            String attributeName = getAttributeName(readValueId.getAttributeId());
//            Object value = extractAttributeValue(readValueId.getAttributeId(), dataValue);
//            
//            attributes.put(attributeName, value);
//        }
//        
//        return attributes;
//    }
//    
//    /**
//     * Get common root nodes for easy navigation
//     */
//    public Map<String, Object> getRootNodes() throws Exception {
//        Map<String, Object> rootNodes = new LinkedHashMap<>();
//        
//        String[] rootNodeIds = {"i=84", "i=85", "i=86", "i=87", "i=2253"};
//        String[] rootNodeNames = {"Root", "Objects", "Types", "Views", "Server"};
//        
//        for (int i = 0; i < rootNodeIds.length; i++) {
//            Map<String, Object> nodeInfo = new LinkedHashMap<>();
//            nodeInfo.put("nodeId", rootNodeIds[i]);
//            nodeInfo.put("displayName", rootNodeNames[i]);
//            nodeInfo.put("description", "Standard " + rootNodeNames[i] + " Folder");
//            
//            rootNodes.put(rootNodeNames[i].toLowerCase(), nodeInfo);
//        }
//        
//        return rootNodes;
//    }
//    
//    private boolean shouldRecurseIntoNode(Map<String, Object> node) {
//        String nodeClass = (String) node.get("nodeClass");
//        return "Object".equalsIgnoreCase(nodeClass) || 
//               "Variable".equalsIgnoreCase(nodeClass) ||
//               "Folder".equalsIgnoreCase(nodeClass);
//    }
//    
//    private List<Map<String, Object>> convertToDynamicResults(BrowseResult browseResult) {
//        List<Map<String, Object>> results = new ArrayList<>();
//        
//        if (browseResult.getReferences() != null) {
//            for (ReferenceDescription reference : browseResult.getReferences()) {
//                Map<String, Object> result = new LinkedHashMap<>();
//                result.put("nodeId", reference.getNodeId().toParseableString());
//                result.put("displayName", reference.getDisplayName().getText());
//                result.put("nodeClass", reference.getNodeClass().toString());
//                result.put("browseName", reference.getBrowseName().getName());
//                result.put("typeDefinition", reference.getTypeDefinition() != null ? 
//                    reference.getTypeDefinition().toParseableString() : null);
//                result.put("isForward", reference.getIsForward());
//                
//                results.add(result);
//            }
//        }
//        
//        return results;
//    }
//    
//    private String getAttributeName(UInteger attributeId) {
//        if (AttributeId.NodeId.uid().equals(attributeId)) return "nodeId";
//        if (AttributeId.NodeClass.uid().equals(attributeId)) return "nodeClass";
//        if (AttributeId.BrowseName.uid().equals(attributeId)) return "browseName";
//        if (AttributeId.DisplayName.uid().equals(attributeId)) return "displayName";
//        if (AttributeId.Description.uid().equals(attributeId)) return "description";
//        if (AttributeId.DataType.uid().equals(attributeId)) return "dataType";
//        if (AttributeId.Value.uid().equals(attributeId)) return "value";
//        if (AttributeId.ValueRank.uid().equals(attributeId)) return "valueRank";
//        if (AttributeId.ArrayDimensions.uid().equals(attributeId)) return "arrayDimensions";
//        if (AttributeId.AccessLevel.uid().equals(attributeId)) return "accessLevel";
//        if (AttributeId.UserAccessLevel.uid().equals(attributeId)) return "userAccessLevel";
//        if (AttributeId.Historizing.uid().equals(attributeId)) return "historizing";
//        return "attribute_" + attributeId;
//    }
//    
//    private Object extractAttributeValue(UInteger attributeId, DataValue dataValue) {
//        if (dataValue == null || dataValue.getValue() == null) {
//            return null;
//        }
//        
//        Variant variant = dataValue.getValue();
//        
//        if (AttributeId.NodeClass.uid().equals(attributeId)) {
//            return variant.getValue() != null ? ((NodeClass) variant.getValue()).toString() : null;
//        }
//        
//        // Return the raw value, let Jackson serialize it appropriately
//        return variant.getValue();
//    }
//    
//    /**
//     * Parse node ID from string format
//     */
//    private NodeId parseNodeId(String nodeIdString) {
//        try {
//            return NodeId.parse(nodeIdString);
//        } catch (Exception e) {
//            logger.warn("Failed to parse node ID: {}, using as string identifier", nodeIdString);
//            return new NodeId(2, nodeIdString);
//        }
//    }
//}

/**
 * Browse multiple nodes in one call
 */
//public List<Map<String, Object>> browseMultipleNodes(List<String> nodeIds) throws Exception {
//    OpcUaClient client = clientConfig.getClient();
//    List<BrowseDescription> browseDescriptions = new ArrayList<>();
//    
//    for (String nodeId : nodeIds) {
//        BrowseDescription browseDescription = new BrowseDescription(
//            parseNodeId(nodeId),
//            BrowseDirection.Forward,
//            Identifiers.References,
//            true,
//            Unsigned.uint(0),
//            Unsigned.uint(BrowseResultMask.All.getValue())
//        );
//        browseDescriptions.add(browseDescription);
//    }
//    
//    // Browse multiple nodes
//    BrowseResponse browseResponse = client.browse(browseDescriptions).get();
//    
//    List<Map<String, Object>> allResults = new ArrayList<>();
//    if (browseResponse.getResults() != null) {
//        for (int i = 0; i < browseResponse.getResults().length; i++) {
//            BrowseResult browseResult = browseResponse.getResults()[i];
//            List<Map<String, Object>> nodeResults = convertToDynamicResults(browseResult);
//            
//            // Add parent node ID to each result
//            for (Map<String, Object> result : nodeResults) {
//                result.put("parentNodeId", nodeIds.get(i));
//            }
//            
//            allResults.addAll(nodeResults);
//        }
//    }
//    
//    return allResults;
//}
//package com.opc.client.service;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.HashMap;
//import java.util.LinkedHashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
//import java.util.stream.Collectors;
//
//import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
//import org.eclipse.milo.opcua.stack.core.AttributeId;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
//import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
//import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
//import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
//import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.NodeClass;
//import org.eclipse.milo.opcua.stack.core.types.structured.ReadResponse;
//import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
//import org.eclipse.milo.opcua.stack.core.Identifiers;
//import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseDirection;
//import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseResultMask;
//import org.eclipse.milo.opcua.stack.core.types.structured.BrowseDescription;
//import org.eclipse.milo.opcua.stack.core.types.structured.BrowseResult;
//import org.eclipse.milo.opcua.stack.core.types.structured.ReferenceDescription;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import com.opc.client.config.OpcUaClientConfiguration;
//
//@Service
//public class OpcUaBrowseService {
//    
//    private static final Logger logger = LoggerFactory.getLogger(OpcUaBrowseService.class);
//    
//    @Autowired
//    private OpcUaClientConfiguration clientConfig;
//    
//    /**
//     * Browse a specific node and return its children dynamically
//     */
//    public List<Map<String, Object>> browseNode(String nodeId) throws Exception {
//        OpcUaClient client = clientConfig.getClient();
//        if (client == null) {
//            throw new IllegalStateException("OPC UA Client is not available");
//        }
//        
//        NodeId nodeToBrowse = parseNodeId(nodeId);
//        
//        // Create browse description using the correct constructor
//        BrowseDescription browseDescription = new BrowseDescription(
//            nodeToBrowse,
//            BrowseDirection.Forward,
//            Identifiers.References,
//            true,                    
//            Unsigned.uint(0),
//            Unsigned.uint(BrowseResultMask.All.getValue())
//        );
//        
//        // Browse the node
//        BrowseResult browseResult = client.browse(browseDescription).get();
//        
//        return convertToDynamicResults(browseResult);
//    }
//    
//    
//    
//    /**
//     * Get common root nodes for easy navigation
//     */
//    public Map<String, Object> getRootNodes() {
//        Map<String, Object> rootNodes = new LinkedHashMap<>();
//        
//        String[] rootNodeIds = {"i=84", "i=85", "i=86", "i=87", "i=2253"};
//        String[] rootNodeNames = {"Root", "Objects", "Types", "Views", "Server"};
//        
//        for (int i = 0; i < rootNodeIds.length; i++) {
//            Map<String, Object> nodeInfo = new LinkedHashMap<>();
//            nodeInfo.put("nodeId", rootNodeIds[i]);
//            nodeInfo.put("displayName", rootNodeNames[i]);
//            nodeInfo.put("description", "Standard " + rootNodeNames[i] + " Folder");
//            
//            rootNodes.put(rootNodeNames[i].toLowerCase(), nodeInfo);
//        }
//        
//        return rootNodes;
//    }
//    
//   
//    
////    private List<Map<String, Object>> convertToDynamicResults(BrowseResult browseResult) {
////        List<Map<String, Object>> results = new ArrayList<>();
////        
////        if (browseResult.getReferences() != null) {
////            for (ReferenceDescription reference : browseResult.getReferences()) {
////                Map<String, Object> result = new LinkedHashMap<>();
////                result.put("nodeId", reference.getNodeId().toParseableString());
////                result.put("displayName", reference.getDisplayName().getText());
////                result.put("nodeClass", reference.getNodeClass().toString());
////                result.put("browseName", reference.getBrowseName().getName());
////                result.put("typeDefinition", reference.getTypeDefinition() != null ? 
////                    reference.getTypeDefinition().toParseableString() : null);
////                result.put("isForward", reference.getIsForward());
////                
////                results.add(result);
////            }
////        }
////        
////        return results;
////    }
//    
//    private List<Map<String, Object>> convertToDynamicResults(BrowseResult browseResult) throws Exception {
//        List<Map<String, Object>> results = new ArrayList<>();
//
//        if (browseResult.getReferences() != null) {
//            for (ReferenceDescription reference : browseResult.getReferences()) {
//                Map<String, Object> result = new LinkedHashMap<>();
//
//                String nodeIdStr = reference.getNodeId().toParseableString();
//                result.put("nodeId", nodeIdStr);
//                result.put("browseName", reference.getBrowseName().getName());
//                result.put("displayName", reference.getDisplayName().getText());
//                result.put("nodeClass", reference.getNodeClass().toString());
//                result.put("typeDefinition", reference.getTypeDefinition() != null
//                        ? reference.getTypeDefinition().toParseableString()
//                        : null);
//                result.put("isForward", reference.getIsForward());
//
//                // Enrich with extra attributes
//                try {
//                    Map<String, Object> attrs = getNodeAttributes(nodeIdStr);
//                    result.putAll(attrs);
//                } catch (Exception e) {
//                    logger.debug("Failed to get attributes for node {}: {}", nodeIdStr, e.getMessage());
//                }
//
//                results.add(result);
//            }
//        }
//
//        return results;
//    }
//
//    
//    /**
//     * Parse node ID from string format
//     */
//    private NodeId parseNodeId(String nodeIdString) {
//        try {
//            return NodeId.parse(nodeIdString);
//        } catch (Exception e) {
//            logger.warn("Failed to parse node ID: {}, using as string identifier", nodeIdString);
//            return new NodeId(2, nodeIdString);
//        }
//    }
//    
//    /**
//     * Browse with specific node classes filter
//     */
//    public List<Map<String, Object>> browseNodeWithFilter(String nodeId, List<String> nodeClasses) throws Exception {
//        List<Map<String, Object>> allResults = browseNode(nodeId);
//        
//        if (nodeClasses == null || nodeClasses.isEmpty()) {
//            return allResults;
//        }
//        
//        Set<String> classFilter = nodeClasses.stream()
//            .map(String::toUpperCase)
//            .collect(Collectors.toSet());
//        
//        return allResults.stream()
//            .filter(result -> {
//                String nodeClass = (String) result.get("nodeClass");
//                return classFilter.contains(nodeClass.toUpperCase());
//            })
//            .collect(Collectors.toList());
//    }
//    
//    /**
//     * Recursive browsing up to specified depth
//     */
//    public List<Map<String, Object>> browseRecursive(String startingNodeId, int maxDepth) throws Exception {
//        List<Map<String, Object>> allResults = new ArrayList<>();
//        browseRecursiveInternal(parseNodeId(startingNodeId), 0, maxDepth, allResults);
//        return allResults;
//    }
//    
//    private void browseRecursiveInternal(NodeId currentNode, int currentDepth, int maxDepth, 
//                                       List<Map<String, Object>> results) throws Exception {
//        if (currentDepth > maxDepth) return;
//        
//        List<Map<String, Object>> children = browseNode(currentNode.toParseableString());
//        
//        for (Map<String, Object> child : children) {
//            // Add depth information
//            child.put("depth", currentDepth);
//            results.add(child);
//            
//            // Only recurse into objects and variables (not data types, etc.)
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                browseRecursiveInternal(
//                    parseNodeId(childNodeId),
//                    currentDepth + 1,
//                    maxDepth,
//                    results
//                );
//            }
//        }
//    }
//    
//    /**
//     * Get the entire address space structure as nested maps
//     */
//    public Map<String, Object> getAddressSpace() throws Exception {
//        return buildAddressSpaceStructure(Identifiers.ObjectsFolder, "Objects");
//    }
//    
//    private Map<String, Object> buildAddressSpaceStructure(NodeId nodeId, String name) throws Exception {
//        Map<String, Object> structure = new LinkedHashMap<>();
//        structure.put("nodeId", nodeId.toParseableString());
//        structure.put("name", name);
//        structure.put("displayName", name);
//        
//        List<Map<String, Object>> children = browseNode(nodeId.toParseableString());
//        List<Map<String, Object>> childStructures = new ArrayList<>();
//        
//        for (Map<String, Object> child : children) {
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                String childName = (String) child.get("displayName");
//                Map<String, Object> childStructure = buildAddressSpaceStructure(
//                    parseNodeId(childNodeId),
//                    childName
//                );
//                childStructures.add(childStructure);
//            }
//        }
//        
//        structure.put("children", childStructures);
//        return structure;
//    }
//    
//    /**
//     * Search for nodes by name pattern
//     */
//    public List<Map<String, Object>> searchNodes(String searchPattern) throws Exception {
//        return searchNodesRecursive(Identifiers.RootFolder, searchPattern.toLowerCase());
//    }
//    
//    private List<Map<String, Object>> searchNodesRecursive(NodeId currentNode, String searchPattern) throws Exception {
//        List<Map<String, Object>> foundNodes = new ArrayList<>();
//        List<Map<String, Object>> children = browseNode(currentNode.toParseableString());
//        
//        for (Map<String, Object> child : children) {
//            String displayName = (String) child.get("displayName");
//            if (displayName.toLowerCase().contains(searchPattern)) {
//                foundNodes.add(child);
//            }
//            
//            if (shouldRecurseIntoNode(child)) {
//                String childNodeId = (String) child.get("nodeId");
//                foundNodes.addAll(searchNodesRecursive(
//                    parseNodeId(childNodeId),
//                    searchPattern
//                ));
//            }
//        }
//        
//        return foundNodes;
//    }
//    
//    /**
//     * Get node attributes for a specific node (without reading values)
//     */
//
//    public Map<String, Object> getNodeAttributes(String nodeIdStr) throws Exception {
//        OpcUaClient client = clientConfig.getClient();
//        NodeId nodeId = parseNodeId(nodeIdStr);
//
//        Map<String, Object> result = new LinkedHashMap<>();
//        result.put("nodeId", nodeIdStr);
//
//        // build ReadValueId list (only standard attributes)
//        List<ReadValueId> readValueIds = new ArrayList<>();
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.NodeClass.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.BrowseName.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.DisplayName.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.Description.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.DataType.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.ValueRank.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.AccessLevel.uid(), null, QualifiedName.NULL_VALUE));
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.UserAccessLevel.uid(), null, QualifiedName.NULL_VALUE));
//        // include current value (optional, kept as standard key "value")
//        readValueIds.add(new ReadValueId(nodeId, AttributeId.Value.uid(), null, QualifiedName.NULL_VALUE));
//
//        // use Milo's read(...) method you have
//        ReadResponse readResponse = client.read(0.0, TimestampsToReturn.Both, readValueIds).get();
//        DataValue[] results = readResponse.getResults();
//        if (results == null) return result;
//
//        // temporary storage of raw attribute values (keyed by attribute id)
//        Map<Integer, Object> rawByAttr = new HashMap<>();
//
//        for (int i = 0; i < results.length; i++) {
//            ReadValueId rvid = readValueIds.get(i);
//            UInteger attrId = rvid.getAttributeId();
//            DataValue dv = results[i];
//
//            Object raw = null;
//            if (dv != null && dv.getValue() != null) {
//                raw = dv.getValue().getValue();
//            }
//
//            rawByAttr.put(attrId.intValue(), raw);
//        }
//
//        // --- map and convert to only standard human-readable keys ---
//
//        // nodeClass
//        Object nc = rawByAttr.get(AttributeId.NodeClass.uid().intValue());
//        if (nc instanceof Number) {
//            try {
//                result.put("nodeClass", NodeClass.from(((Number) nc).intValue()).name());
//            } catch (Exception e) {
//                result.put("nodeClass", nc.toString());
//            }
//        } else if (nc != null) {
//            result.put("nodeClass", nc.toString());
//        }
//
//        // browseName / displayName
//        Object dn = rawByAttr.get(AttributeId.DisplayName.uid().intValue());
//        if (dn instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
//            result.put("displayName", ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) dn).getText());
//        } else if (dn != null) {
//            result.put("displayName", dn.toString());
//        } else {
//            // fallback to browseName
//            Object bn = rawByAttr.get(AttributeId.BrowseName.uid().intValue());
//            if (bn instanceof QualifiedName) {
//                result.put("displayName", ((QualifiedName) bn).getName());
//            } else if (bn != null) {
//                result.put("displayName", bn.toString());
//            }
//        }
//
//        // description
//        Object desc = rawByAttr.get(AttributeId.Description.uid().intValue());
//        if (desc instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
//            result.put("description", ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) desc).getText());
//        } else {
//            result.put("description", desc); // may be null
//        }
//
//        // dataType -> convert NodeId ns=0;i=XX to standard name
//        Object dtRaw = rawByAttr.get(AttributeId.DataType.uid().intValue());
//        if (dtRaw instanceof NodeId) {
//            String dtStr = ((NodeId) dtRaw).toParseableString();
//            result.put("dataType", getStandardDataType(dtStr));
//        } else if (dtRaw != null) {
//            // sometimes Milo returns a stringified NodeId; handle defensively
//            result.put("dataType", getStandardDataType(dtRaw.toString()));
//        }
//
//        // valueRank -> convert -1,0,1 to human string and put as "valueRank"
//        Object vr = rawByAttr.get(AttributeId.ValueRank.uid().intValue());
//        result.put("valueRank", getValueRankDescription(vr));
//
//        // accessLevel and userAccessLevel -> map to Read/Write/Read/Write/None
//        Object al = rawByAttr.get(AttributeId.AccessLevel.uid().intValue());
//        result.put("accessLevel", mapAccessLevel(al));
//
//        Object ual = rawByAttr.get(AttributeId.UserAccessLevel.uid().intValue());
//        result.put("userAccessLevel", mapAccessLevel(ual));
//
//        // value -> put raw value but sanitize common Milo types for JSON
//        Object valueRaw = rawByAttr.get(AttributeId.Value.uid().intValue());
//        result.put("value", sanitizeValue(valueRaw));
//
//        return result;
//    }
//
//    private String getStandardDataType(String dataTypeNodeId) {
//        if (dataTypeNodeId == null) return "Unknown";
//        switch (dataTypeNodeId) {
//            case "ns=0;i=1": return "Boolean";
//            case "ns=0;i=2": return "SByte";
//            case "ns=0;i=3": return "Byte";
//            case "ns=0;i=4": return "Int16";
//            case "ns=0;i=5": return "UInt16";
//            case "ns=0;i=6": return "Int32";
//            case "ns=0;i=7": return "UInt32";
//            case "ns=0;i=8": return "Int64";
//            case "ns=0;i=9": return "UInt64";
//            case "ns=0;i=10": return "Float";
//            case "ns=0;i=11": return "Double";
//            case "ns=0;i=12": return "String";
//            case "ns=0;i=13": return "DateTime";
//            case "ns=0;i=14": return "Guid";
//            case "ns=0;i=15": return "ByteString";
//            default:
//                // if it is ns=0;i=xxx but not standard, present as Custom(xxx)
//                if (dataTypeNodeId.contains("i=")) {
//                    String[] parts = dataTypeNodeId.split("i=");
//                    return "Custom(" + (parts.length > 1 ? parts[1] : dataTypeNodeId) + ")";
//                }
//                return dataTypeNodeId;
//        }
//    }
//
//    private String getValueRankDescription(Object valueRankObj) {
//        if (valueRankObj == null) return "Unknown";
//        try {
//            int vr;
//            if (valueRankObj instanceof Number) vr = ((Number) valueRankObj).intValue();
//            else vr = Integer.parseInt(valueRankObj.toString());
//
//            switch (vr) {
//                case -1: return "Scalar";
//                case 0: return "OneDimension";
//                case 1: return "TwoDimensions";
//                default: return "Array(" + vr + ")";
//            }
//        } catch (Exception e) {
//            return valueRankObj.toString();
//        }
//    }
//
//    private String mapAccessLevel(Object accessObj) {
//        if (accessObj == null) return "Unknown";
//        try {
//            int v;
//            if (accessObj instanceof Number) v = ((Number) accessObj).intValue();
//            else v = Integer.parseInt(accessObj.toString());
//
//            // common simple mapping
//            boolean read = (v & 0x01) != 0;
//            boolean write = (v & 0x02) != 0;
//            if (read && write) return "Read/Write";
//            if (read) return "Read";
//            if (write) return "Write";
//            return "None";
//        } catch (Exception e) {
//            return accessObj.toString();
//        }
//    }
//
//    private Object sanitizeValue(Object valueRaw) {
//        if (valueRaw == null) return null;
//
//        // LocalizedText -> string
//        if (valueRaw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
//            return ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) valueRaw).getText();
//        }
//
//        // DateTime -> ISO string
//        if (valueRaw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.DateTime) {
//            return ((org.eclipse.milo.opcua.stack.core.types.builtin.DateTime) valueRaw).getJavaInstant().toString();
//        }
//
//        // NodeId -> parseable string
//        if (valueRaw instanceof NodeId) {
//            return ((NodeId) valueRaw).toParseableString();
//        }
//
//        // Unsigned wrappers -> toString()
//        if (valueRaw.getClass().getName().contains("builtin.unsigned")) {
//            return valueRaw.toString();
//        }
//
//        // Arrays / Lists: sanitize elements
//        if (valueRaw instanceof Object[]) {
//            Object[] arr = (Object[]) valueRaw;
//            List<Object> out = new ArrayList<>();
//            for (Object o : arr) out.add(sanitizeValue(o));
//            return out;
//        }
//        if (valueRaw instanceof List) {
//            List<?> l = (List<?>) valueRaw;
//            return l.stream().map(this::sanitizeValue).collect(Collectors.toList());
//        }
//
//        // default primitives/strings
//        return valueRaw;
//    }
//
//    
////    public Map<String, Object> getNodeAttributes(String nodeIdStr) throws Exception {
////        OpcUaClient client = clientConfig.getClient();
////        NodeId nodeId = parseNodeId(nodeIdStr);
////
////        Map<String, Object> attributes = new LinkedHashMap<>();
////        attributes.put("nodeId", nodeIdStr);
////
////        // List attributes you want to read
////        List<ReadValueId> readValueIds = Arrays.asList(
////            new ReadValueId(nodeId, AttributeId.NodeClass.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.BrowseName.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.DisplayName.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.Description.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.DataType.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.ValueRank.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.AccessLevel.uid(), null, QualifiedName.NULL_VALUE),
////            new ReadValueId(nodeId, AttributeId.UserAccessLevel.uid(), null, QualifiedName.NULL_VALUE),
////            // If you want the current value, include AttributeId.Value
////            new ReadValueId(nodeId, AttributeId.Value.uid(), null, QualifiedName.NULL_VALUE)
////        );
////
////        // Call the client's read(...) that your pasted class exposes
////        ReadResponse readResponse = client
////            .read(0.0, TimestampsToReturn.Both, readValueIds)
////            .get();
////
////        if (readResponse.getResults() != null) {
////            DataValue[] results = readResponse.getResults();
////
////            for (int i = 0; i < results.length; i++) {
////                ReadValueId rvid = readValueIds.get(i);
////                UInteger attrId = rvid.getAttributeId();
////                DataValue dv = results[i];
////
////                Object raw = null;
////                if (dv != null && dv.getValue() != null) {
////                    raw = dv.getValue().getValue();
////                }
////
////                // map attribute id to friendly key
////                String key = getAttributeName(attrId);
////
////                // safe conversions for common types:
////                if (AttributeId.NodeClass.uid().equals(attrId)) {
////                    // NodeClass is returned as Integer (or Unsigned), convert to enum
////                    if (raw instanceof Number) {
////                        int intVal = ((Number) raw).intValue();
////                        try {
////                            attributes.put(key, NodeClass.from(intVal).name());
////                        } catch (Exception ex) {
////                            attributes.put(key, intVal);
////                        }
////                    } else {
////                        attributes.put(key, raw);
////                    }
////                    continue;
////                }
////
////                if (raw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
////                    attributes.put(key, ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) raw).getText());
////                    continue;
////                }
////
////                // NodeId and QualifiedName -> toParseableString or name
////                if (raw instanceof NodeId) {
////                    attributes.put(key, ((NodeId) raw).toParseableString());
////                    continue;
////                }
////                if (raw instanceof QualifiedName) {
////                    attributes.put(key, ((QualifiedName) raw).getName());
////                    continue;
////                }
////
////                // Unsigned wrappers to int/long
////                if (raw != null && raw.getClass().getName().startsWith("org.eclipse.milo.opcua.stack.core.types.builtin.unsigned")) {
////                    // generic conversion using toString() or .intValue() by reflection is possible;
////                    attributes.put(key, raw.toString());
////                    continue;
////                }
////                
////                if (raw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.DateTime) {
////                    DateTime dt = (DateTime) raw;
////                    attributes.put(key, dt.getJavaInstant().toString());
////                    continue;
////                }
////
////
////                // default: put raw
////                attributes.put(key, raw);
////            }
////        }
////
////        return attributes;
////    }
////    
//    
//
////    public Map<String, Object> getNodeAttributes(String nodeId) throws Exception {
////        OpcUaClient client = clientConfig.getClient();
////        NodeId nodeToRead = parseNodeId(nodeId);
////        
////        Map<String, Object> attributes = new LinkedHashMap<>();
////        attributes.put("nodeId", nodeId);
////        
////        // For browsing phase, we only get basic attributes without reading values
////        // Value reading will be in the next phase
////        
////        try {
////            // Read basic attributes that don't require value reading
////            List<ReadValueId> readValueIds = Arrays.asList(
////                new ReadValueId(nodeToRead, AttributeId.NodeClass.uid(), null, null),
////                new ReadValueId(nodeToRead, AttributeId.BrowseName.uid(), null, null),
////                new ReadValueId(nodeToRead, AttributeId.DisplayName.uid(), null, null),
////                new ReadValueId(nodeToRead, AttributeId.Description.uid(), null, null),
////                new ReadValueId(nodeToRead, AttributeId.DataType.uid(), null, null)
////            );
////            
////            // Use the correct read method for multiple attributes
////            ReadResponse readResponse = client.read(0.0, TimestampsToReturn.Both, readValueIds).get();
////            
////            if (readResponse.getResults() != null) {
////                for (int i = 0; i < readValueIds.size(); i++) {
////                    ReadValueId readValueId = readValueIds.get(i);
////                    DataValue dataValue = readResponse.getResults()[i];
////                    
////                    String attributeName = getAttributeName(readValueId.getAttributeId());
////                    Object value = extractAttributeValue(readValueId.getAttributeId(), dataValue);
////                    
////                    if (value != null) {
////                        attributes.put(attributeName, value);
////                    }
////                }
////            }
////        } catch (Exception e) {
////            logger.warn("Failed to read some attributes for node {}: {}", nodeId, e.getMessage());
////        }
////        
////        return attributes;
////    }
//	
//	private String getAttributeName(UInteger attributeId) {
//        if (AttributeId.NodeClass.uid().equals(attributeId)) return "nodeClass";
//        if (AttributeId.BrowseName.uid().equals(attributeId)) return "browseName";
//        if (AttributeId.DisplayName.uid().equals(attributeId)) return "displayName";
//        if (AttributeId.Description.uid().equals(attributeId)) return "description";
//        if (AttributeId.DataType.uid().equals(attributeId)) return "dataType";
//        return "attribute_" + attributeId;
//    }
//    
//    private Object extractAttributeValue(UInteger attributeId, DataValue dataValue) {
//        if (dataValue == null || dataValue.getValue() == null) {
//            return null;
//        }
//        
//        Variant variant = dataValue.getValue();
//        
//        if (AttributeId.NodeClass.uid().equals(attributeId)) {
//            return variant.getValue() != null ? ((NodeClass) variant.getValue()).toString() : null;
//        }
//        
//        // Return the raw value
//        return variant.getValue();
//    }
// 
// /**
//     * Browse multiple nodes in one call
//     */
//    public List<Map<String, Object>> browseMultipleNodes(List<String> nodeIds) throws Exception {
//        OpcUaClient client = clientConfig.getClient();
//        List<BrowseDescription> browseDescriptions = new ArrayList<>();
//
//        for (String nodeId : nodeIds) {
//            BrowseDescription browseDescription = new BrowseDescription(
//                parseNodeId(nodeId),
//                BrowseDirection.Forward,
//                Identifiers.References,
//                true,
//                Unsigned.uint(0),
//                Unsigned.uint(BrowseResultMask.All.getValue())
//            );
//            browseDescriptions.add(browseDescription);
//        }
//        
//        List<BrowseResult> browseResults = client.browse(browseDescriptions).get();
//
//        List<Map<String, Object>> allResults = new ArrayList<>();
//        for (int i = 0; i < browseResults.size(); i++) {
//            BrowseResult browseResult = browseResults.get(i);
//            List<Map<String, Object>> nodeResults = convertToDynamicResults(browseResult);
//
//            // Add parent node ID to each result
//            for (Map<String, Object> result : nodeResults) {
//                result.put("parentNodeId", nodeIds.get(i));
//            }
//
//            allResults.addAll(nodeResults);
//        }
//
//        return allResults;
//    }
//
//    
//    private boolean shouldRecurseIntoNode(Map<String, Object> node) {
//        String nodeClass = (String) node.get("nodeClass");
//        return "Object".equalsIgnoreCase(nodeClass) || 
//               "Variable".equalsIgnoreCase(nodeClass) ||
//               "Folder".equalsIgnoreCase(nodeClass);
//    }
//
//}
package com.opc.client.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.stack.core.AttributeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.enumerated.NodeClass;
import org.eclipse.milo.opcua.stack.core.types.structured.ReadResponse;
import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.Identifiers;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseDirection;
import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseResultMask;
import org.eclipse.milo.opcua.stack.core.types.structured.BrowseDescription;
import org.eclipse.milo.opcua.stack.core.types.structured.BrowseResult;
import org.eclipse.milo.opcua.stack.core.types.structured.ReferenceDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.opc.client.config.OpcUaClientConfiguration;

@Service
public class OpcUaBrowseService {
    
    private static final Logger logger = LoggerFactory.getLogger(OpcUaBrowseService.class);
    
    @Autowired
    private OpcUaClientConfiguration clientConfig;
    
    // =========================================================================
    // MULTI-SERVER BROWSING METHODS (NEW)
    // =========================================================================
    
    /**
     * Browse a specific node on a specific server
     */
    public List<Map<String, Object>> browseNode(String serverId, String nodeId) throws Exception {
        // Get client for the specific server
        OpcUaClient client = clientConfig.getClient(serverId);
        if (client == null) {
            throw new IllegalStateException("OPC UA Client for server " + serverId + " is not available");
        }
        
        NodeId nodeToBrowse = parseNodeId(nodeId);
        
        // Create browse description
        BrowseDescription browseDescription = new BrowseDescription(
            nodeToBrowse,
            BrowseDirection.Forward,
            Identifiers.References,
            true,                    
            Unsigned.uint(0),
            Unsigned.uint(BrowseResultMask.All.getValue())
        );
        
        // Browse the node
        BrowseResult browseResult = client.browse(browseDescription).get();
        
        return convertToDynamicResults(serverId, browseResult);
    }
    
    /**
     * Get common root nodes for a specific server
     */
    public Map<String, Object> getRootNodes(String serverId) throws Exception {
        Map<String, Object> rootNodes = new LinkedHashMap<>();
        
        String[] rootNodeIds = {"i=84", "i=85", "i=86", "i=87", "i=2253"};
        String[] rootNodeNames = {"Root", "Objects", "Types", "Views", "Server"};
        
        for (int i = 0; i < rootNodeIds.length; i++) {
            try {
                List<Map<String, Object>> children = browseNode(serverId, rootNodeIds[i]);
                
                Map<String, Object> nodeInfo = new LinkedHashMap<>();
                nodeInfo.put("serverId", serverId);
                nodeInfo.put("nodeId", rootNodeIds[i]);
                nodeInfo.put("displayName", rootNodeNames[i]);
                nodeInfo.put("description", "Standard " + rootNodeNames[i] + " Folder");
                nodeInfo.put("hasChildren", !children.isEmpty());
                nodeInfo.put("totalChildren", children.size());
                
                rootNodes.put(rootNodeNames[i].toLowerCase(), nodeInfo);
            } catch (Exception e) {
                logger.warn("Failed to browse root node {} on server {}: {}", 
                    rootNodeIds[i], serverId, e.getMessage());
                
                // Still add basic info even if browsing fails
                Map<String, Object> nodeInfo = new LinkedHashMap<>();
                nodeInfo.put("serverId", serverId);
                nodeInfo.put("nodeId", rootNodeIds[i]);
                nodeInfo.put("displayName", rootNodeNames[i]);
                nodeInfo.put("description", "Standard " + rootNodeNames[i] + " Folder");
                nodeInfo.put("hasChildren", false);
                nodeInfo.put("error", e.getMessage());
                
                rootNodes.put(rootNodeNames[i].toLowerCase(), nodeInfo);
            }
        }
        
        return rootNodes;
    }
    
    /**
     * Recursive browsing on specific server
     */
    public List<Map<String, Object>> browseRecursive(String serverId, String startingNodeId, int maxDepth) throws Exception {
        List<Map<String, Object>> allResults = new ArrayList<>();
        browseRecursiveInternal(serverId, parseNodeId(startingNodeId), 0, maxDepth, allResults);
        return allResults;
    }
    
    private void browseRecursiveInternal(String serverId, NodeId currentNode, int currentDepth, int maxDepth, 
                                       List<Map<String, Object>> results) throws Exception {
        if (currentDepth > maxDepth) return;
        
        List<Map<String, Object>> children = browseNode(serverId, currentNode.toParseableString());
        
        for (Map<String, Object> child : children) {
            // Add server and depth information
            child.put("serverId", serverId);
            child.put("depth", currentDepth);
            results.add(child);
            
            // Only recurse into objects and variables
            if (shouldRecurseIntoNode(child)) {
                String childNodeId = (String) child.get("nodeId");
                browseRecursiveInternal(
                    serverId,
                    parseNodeId(childNodeId),
                    currentDepth + 1,
                    maxDepth,
                    results
                );
            }
        }
    }
    
    /**
     * Get node attributes for a specific node on a specific server
     */
    public Map<String, Object> getNodeAttributes(String serverId, String nodeIdStr) throws Exception {
        // Get client for the specific server
        OpcUaClient client = clientConfig.getClient(serverId);
        if (client == null) {
            throw new IllegalStateException("OPC UA Client for server " + serverId + " is not available");
        }
        
        NodeId nodeId = parseNodeId(nodeIdStr);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serverId", serverId);
        result.put("nodeId", nodeIdStr);

        // build ReadValueId list (only standard attributes)
        List<ReadValueId> readValueIds = new ArrayList<>();
        readValueIds.add(new ReadValueId(nodeId, AttributeId.NodeClass.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.BrowseName.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.DisplayName.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.Description.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.DataType.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.ValueRank.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.AccessLevel.uid(), null, QualifiedName.NULL_VALUE));
        readValueIds.add(new ReadValueId(nodeId, AttributeId.UserAccessLevel.uid(), null, QualifiedName.NULL_VALUE));
        // include current value (optional, kept as standard key "value")
        readValueIds.add(new ReadValueId(nodeId, AttributeId.Value.uid(), null, QualifiedName.NULL_VALUE));

        // use Milo's read(...) method you have
        ReadResponse readResponse = client.read(0.0, TimestampsToReturn.Both, readValueIds).get();
        DataValue[] results = readResponse.getResults();
        if (results == null) return result;

        // temporary storage of raw attribute values (keyed by attribute id)
        Map<Integer, Object> rawByAttr = new HashMap<>();

        for (int i = 0; i < results.length; i++) {
            ReadValueId rvid = readValueIds.get(i);
            UInteger attrId = rvid.getAttributeId();
            DataValue dv = results[i];

            Object raw = null;
            if (dv != null && dv.getValue() != null) {
                raw = dv.getValue().getValue();
            }

            rawByAttr.put(attrId.intValue(), raw);
        }

        // --- map and convert to only standard human-readable keys ---

        // nodeClass
        Object nc = rawByAttr.get(AttributeId.NodeClass.uid().intValue());
        if (nc instanceof Number) {
            try {
                result.put("nodeClass", NodeClass.from(((Number) nc).intValue()).name());
            } catch (Exception e) {
                result.put("nodeClass", nc.toString());
            }
        } else if (nc != null) {
            result.put("nodeClass", nc.toString());
        }

        // browseName / displayName
        Object dn = rawByAttr.get(AttributeId.DisplayName.uid().intValue());
        if (dn instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
            result.put("displayName", ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) dn).getText());
        } else if (dn != null) {
            result.put("displayName", dn.toString());
        } else {
            // fallback to browseName
            Object bn = rawByAttr.get(AttributeId.BrowseName.uid().intValue());
            if (bn instanceof QualifiedName) {
                result.put("displayName", ((QualifiedName) bn).getName());
            } else if (bn != null) {
                result.put("displayName", bn.toString());
            }
        }

        // description
        Object desc = rawByAttr.get(AttributeId.Description.uid().intValue());
        if (desc instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
            result.put("description", ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) desc).getText());
        } else {
            result.put("description", desc); // may be null
        }

        // dataType -> convert NodeId ns=0;i=XX to standard name
        Object dtRaw = rawByAttr.get(AttributeId.DataType.uid().intValue());
        if (dtRaw instanceof NodeId) {
            String dtStr = ((NodeId) dtRaw).toParseableString();
            result.put("dataType", getStandardDataType(dtStr));
        } else if (dtRaw != null) {
            // sometimes Milo returns a stringified NodeId; handle defensively
            result.put("dataType", getStandardDataType(dtRaw.toString()));
        }

        // valueRank -> convert -1,0,1 to human string and put as "valueRank"
        Object vr = rawByAttr.get(AttributeId.ValueRank.uid().intValue());
        result.put("valueRank", getValueRankDescription(vr));

        // accessLevel and userAccessLevel -> map to Read/Write/Read/Write/None
        Object al = rawByAttr.get(AttributeId.AccessLevel.uid().intValue());
        result.put("accessLevel", mapAccessLevel(al));

        Object ual = rawByAttr.get(AttributeId.UserAccessLevel.uid().intValue());
        result.put("userAccessLevel", mapAccessLevel(ual));

        // value -> put raw value but sanitize common Milo types for JSON
        Object valueRaw = rawByAttr.get(AttributeId.Value.uid().intValue());
        result.put("value", sanitizeValue(valueRaw));

        return result;
    }
    
    /**
     * Browse with specific node classes filter on a specific server
     */
    public List<Map<String, Object>> browseNodeWithFilter(String serverId, String nodeId, List<String> nodeClasses) throws Exception {
        List<Map<String, Object>> allResults = browseNode(serverId, nodeId);
        
        if (nodeClasses == null || nodeClasses.isEmpty()) {
            return allResults;
        }
        
        Set<String> classFilter = nodeClasses.stream()
            .map(String::toUpperCase)
            .collect(Collectors.toSet());
        
        return allResults.stream()
            .filter(result -> {
                String nodeClass = (String) result.get("nodeClass");
                return nodeClass != null && classFilter.contains(nodeClass.toUpperCase());
            })
            .collect(Collectors.toList());
    }
    
    /**
     * Get the entire address space structure as nested maps for a specific server
     */
    public Map<String, Object> getAddressSpace(String serverId) throws Exception {
        return buildAddressSpaceStructure(serverId, Identifiers.ObjectsFolder, "Objects");
    }
    
    private Map<String, Object> buildAddressSpaceStructure(String serverId, NodeId nodeId, String name) throws Exception {
        Map<String, Object> structure = new LinkedHashMap<>();
        structure.put("serverId", serverId);
        structure.put("nodeId", nodeId.toParseableString());
        structure.put("name", name);
        structure.put("displayName", name);
        
        List<Map<String, Object>> children = browseNode(serverId, nodeId.toParseableString());
        List<Map<String, Object>> childStructures = new ArrayList<>();
        
        for (Map<String, Object> child : children) {
            if (shouldRecurseIntoNode(child)) {
                String childNodeId = (String) child.get("nodeId");
                String childName = (String) child.get("displayName");
                Map<String, Object> childStructure = buildAddressSpaceStructure(
                    serverId,
                    parseNodeId(childNodeId),
                    childName
                );
                childStructures.add(childStructure);
            }
        }
        
        structure.put("children", childStructures);
        return structure;
    }
    
    /**
     * Search for nodes by name pattern on a specific server
     */
    public List<Map<String, Object>> searchNodes(String serverId, String searchPattern) throws Exception {
        return searchNodesRecursive(serverId, Identifiers.RootFolder, searchPattern.toLowerCase());
    }
    
    private List<Map<String, Object>> searchNodesRecursive(String serverId, NodeId currentNode, String searchPattern) throws Exception {
        List<Map<String, Object>> foundNodes = new ArrayList<>();
        List<Map<String, Object>> children = browseNode(serverId, currentNode.toParseableString());
        
        for (Map<String, Object> child : children) {
            String displayName = (String) child.get("displayName");
            if (displayName != null && displayName.toLowerCase().contains(searchPattern)) {
                foundNodes.add(child);
            }
            
            if (shouldRecurseIntoNode(child)) {
                String childNodeId = (String) child.get("nodeId");
                foundNodes.addAll(searchNodesRecursive(
                    serverId,
                    parseNodeId(childNodeId),
                    searchPattern
                ));
            }
        }
        
        return foundNodes;
    }
    
    /**
     * Browse multiple nodes on a specific server in one call
     */
    public List<Map<String, Object>> browseMultipleNodes(String serverId, List<String> nodeIds) throws Exception {
        // Get client for the specific server
        OpcUaClient client = clientConfig.getClient(serverId);
        if (client == null) {
            throw new IllegalStateException("OPC UA Client for server " + serverId + " is not available");
        }
        
        List<BrowseDescription> browseDescriptions = new ArrayList<>();

        for (String nodeId : nodeIds) {
            BrowseDescription browseDescription = new BrowseDescription(
                parseNodeId(nodeId),
                BrowseDirection.Forward,
                Identifiers.References,
                true,
                Unsigned.uint(0),
                Unsigned.uint(BrowseResultMask.All.getValue())
            );
            browseDescriptions.add(browseDescription);
        }
        
        List<BrowseResult> browseResults = client.browse(browseDescriptions).get();

        List<Map<String, Object>> allResults = new ArrayList<>();
        for (int i = 0; i < browseResults.size(); i++) {
            BrowseResult browseResult = browseResults.get(i);
            List<Map<String, Object>> nodeResults = convertToDynamicResults(serverId, browseResult);

            // Add server and parent node ID to each result
            for (Map<String, Object> result : nodeResults) {
                result.put("serverId", serverId);
                result.put("parentNodeId", nodeIds.get(i));
            }

            allResults.addAll(nodeResults);
        }

        return allResults;
    }
    
    // =========================================================================
    // BACKWARD COMPATIBILITY METHODS (OLD - Single Server)
    // =========================================================================
    
    /**
     * OLD METHOD: Browse a specific node (backward compatibility)
     * Uses the first connected server
     */
    public List<Map<String, Object>> browseNode(String nodeId) throws Exception {
        // For backward compatibility, use first connected server
        Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
        if (connectedClients.isEmpty()) {
            throw new IllegalStateException("No OPC UA servers are connected");
        }
        
        String firstServerId = connectedClients.keySet().iterator().next();
        return browseNode(firstServerId, nodeId);
    }
    
    /**
     * OLD METHOD: Get common root nodes (backward compatibility)
     */
    public Map<String, Object> getRootNodes() {
        try {
            // For backward compatibility, use first connected server
            Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
            if (connectedClients.isEmpty()) {
                return new LinkedHashMap<>();
            }
            
            String firstServerId = connectedClients.keySet().iterator().next();
            return getRootNodes(firstServerId);
        } catch (Exception e) {
            logger.error("Error getting root nodes: {}", e.getMessage());
            return new LinkedHashMap<>();
        }
    }
    
    /**
     * OLD METHOD: Recursive browsing (backward compatibility)
     */
    public List<Map<String, Object>> browseRecursive(String startingNodeId, int maxDepth) throws Exception {
        // For backward compatibility, use first connected server
        Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
        if (connectedClients.isEmpty()) {
            throw new IllegalStateException("No OPC UA servers are connected");
        }
        
        String firstServerId = connectedClients.keySet().iterator().next();
        return browseRecursive(firstServerId, startingNodeId, maxDepth);
    }
    
    /**
     * OLD METHOD: Get node attributes (backward compatibility)
     */
    public Map<String, Object> getNodeAttributes(String nodeIdStr) throws Exception {
        // For backward compatibility, use first connected server
        Map<String, OpcUaClient> connectedClients = clientConfig.getConnectedClients();
        if (connectedClients.isEmpty()) {
            throw new IllegalStateException("No OPC UA servers are connected");
        }
        
        String firstServerId = connectedClients.keySet().iterator().next();
        return getNodeAttributes(firstServerId, nodeIdStr);
    }
    
    // =========================================================================
    // PRIVATE HELPER METHODS
    // =========================================================================
    
    private List<Map<String, Object>> convertToDynamicResults(String serverId, BrowseResult browseResult) throws Exception {
        List<Map<String, Object>> results = new ArrayList<>();

        if (browseResult.getReferences() != null) {
            for (ReferenceDescription reference : browseResult.getReferences()) {
                Map<String, Object> result = new LinkedHashMap<>();

                String nodeIdStr = reference.getNodeId().toParseableString();
                result.put("serverId", serverId);
                result.put("nodeId", nodeIdStr);
                result.put("browseName", reference.getBrowseName().getName());
                result.put("displayName", reference.getDisplayName().getText());
                result.put("nodeClass", reference.getNodeClass().toString());
                result.put("typeDefinition", reference.getTypeDefinition() != null
                        ? reference.getTypeDefinition().toParseableString()
                        : null);
                result.put("isForward", reference.getIsForward());

                // Enrich with extra attributes
                try {
                    Map<String, Object> attrs = getNodeAttributes(serverId, nodeIdStr);
                    result.putAll(attrs);
                } catch (Exception e) {
                    logger.debug("Failed to get attributes for node {} on server {}: {}", 
                        nodeIdStr, serverId, e.getMessage());
                }

                results.add(result);
            }
        }

        return results;
    }
    
    /**
     * Parse node ID from string format
     */
    private NodeId parseNodeId(String nodeIdString) {
        try {
            return NodeId.parse(nodeIdString);
        } catch (Exception e) {
            logger.warn("Failed to parse node ID: {}, using as string identifier", nodeIdString);
            return new NodeId(2, nodeIdString);
        }
    }
    
    private boolean shouldRecurseIntoNode(Map<String, Object> node) {
        String nodeClass = (String) node.get("nodeClass");
        return "Object".equalsIgnoreCase(nodeClass) || 
               "Variable".equalsIgnoreCase(nodeClass) ||
               "Folder".equalsIgnoreCase(nodeClass);
    }
    
    private String getStandardDataType(String dataTypeNodeId) {
        if (dataTypeNodeId == null) return "Unknown";
        switch (dataTypeNodeId) {
            case "ns=0;i=1": return "Boolean";
            case "ns=0;i=2": return "SByte";
            case "ns=0;i=3": return "Byte";
            case "ns=0;i=4": return "Int16";
            case "ns=0;i=5": return "UInt16";
            case "ns=0;i=6": return "Int32";
            case "ns=0;i=7": return "UInt32";
            case "ns=0;i=8": return "Int64";
            case "ns=0;i=9": return "UInt64";
            case "ns=0;i=10": return "Float";
            case "ns=0;i=11": return "Double";
            case "ns=0;i=12": return "String";
            case "ns=0;i=13": return "DateTime";
            case "ns=0;i=14": return "Guid";
            case "ns=0;i=15": return "ByteString";
            default:
                // if it is ns=0;i=xxx but not standard, present as Custom(xxx)
                if (dataTypeNodeId.contains("i=")) {
                    String[] parts = dataTypeNodeId.split("i=");
                    return "Custom(" + (parts.length > 1 ? parts[1] : dataTypeNodeId) + ")";
                }
                return dataTypeNodeId;
        }
    }

    private String getValueRankDescription(Object valueRankObj) {
        if (valueRankObj == null) return "Unknown";
        try {
            int vr;
            if (valueRankObj instanceof Number) vr = ((Number) valueRankObj).intValue();
            else vr = Integer.parseInt(valueRankObj.toString());

            switch (vr) {
                case -1: return "Scalar";
                case 0: return "OneDimension";
                case 1: return "TwoDimensions";
                default: return "Array(" + vr + ")";
            }
        } catch (Exception e) {
            return valueRankObj.toString();
        }
    }

    private String mapAccessLevel(Object accessObj) {
        if (accessObj == null) return "Unknown";
        try {
            int v;
            if (accessObj instanceof Number) v = ((Number) accessObj).intValue();
            else v = Integer.parseInt(accessObj.toString());

            // common simple mapping
            boolean read = (v & 0x01) != 0;
            boolean write = (v & 0x02) != 0;
            if (read && write) return "Read/Write";
            if (read) return "Read";
            if (write) return "Write";
            return "None";
        } catch (Exception e) {
            return accessObj.toString();
        }
    }

    private Object sanitizeValue(Object valueRaw) {
        if (valueRaw == null) return null;

        // LocalizedText -> string
        if (valueRaw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) {
            return ((org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText) valueRaw).getText();
        }

        // DateTime -> ISO string
        if (valueRaw instanceof org.eclipse.milo.opcua.stack.core.types.builtin.DateTime) {
            return ((org.eclipse.milo.opcua.stack.core.types.builtin.DateTime) valueRaw).getJavaInstant().toString();
        }

        // NodeId -> parseable string
        if (valueRaw instanceof NodeId) {
            return ((NodeId) valueRaw).toParseableString();
        }

        // Unsigned wrappers -> toString()
        if (valueRaw.getClass().getName().contains("builtin.unsigned")) {
            return valueRaw.toString();
        }

        // Arrays / Lists: sanitize elements
        if (valueRaw instanceof Object[]) {
            Object[] arr = (Object[]) valueRaw;
            List<Object> out = new ArrayList<>();
            for (Object o : arr) out.add(sanitizeValue(o));
            return out;
        }
        if (valueRaw instanceof List) {
            List<?> l = (List<?>) valueRaw;
            return l.stream().map(this::sanitizeValue).collect(Collectors.toList());
        }

        // default primitives/strings
        return valueRaw;
    }
}