//package com.opc.client.controller;
//
//import java.time.Instant;
//import java.util.LinkedHashMap;
//import java.util.List;
//import java.util.Map;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.PathVariable;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.RestController;
//
//import com.opc.client.service.OpcUaBrowseService;
//
//@RestController
//@RequestMapping("/api/opcua/browse")
//public class OpcUaBrowseController {
//    
//    @Autowired
//    private OpcUaBrowseService browseService;
//    
//    /**
//     * Browse a specific node
//     */
////    @GetMapping("/node/{nodeId}")
////    public ResponseEntity<Map<String, Object>> browseNode(@PathVariable String nodeId) {
//    @GetMapping("/node")
//    public ResponseEntity<Map<String, Object>> browseNode(@RequestParam String nodeId) {
//        try {
//            List<Map<String, Object>> results = browseService.browseNode(nodeId);
//            return ResponseEntity.ok(createSuccessResponse("browseResults", results));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Browse root nodes (common starting points)
//     */
//    @GetMapping("/root")
//    public ResponseEntity<Map<String, Object>> browseRoot() {
//        try {
//            Map<String, Object> rootStructure = new LinkedHashMap<>();
//            
//            rootStructure.put("objects", browseService.browseNode("i=85"));
//            rootStructure.put("types", browseService.browseNode("i=86"));
//            rootStructure.put("views", browseService.browseNode("i=87"));
//            rootStructure.put("server", browseService.browseNode("i=2253"));
//            rootStructure.put("commonRoots", browseService.getRootNodes());
//            
//            return ResponseEntity.ok(createSuccessResponse("rootStructure", rootStructure));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Root browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Recursive browse with depth limit
//     */
//    @GetMapping("/recursive/{nodeId}")
//    public ResponseEntity<Map<String, Object>> browseRecursive(
//            @PathVariable String nodeId,
//            @RequestParam(defaultValue = "3") int depth) {
//        try {
//            List<Map<String, Object>> results = browseService.browseRecursive(nodeId, depth);
//            return ResponseEntity.ok(createSuccessResponse("recursiveResults", results));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Recursive browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Get complete address space structure
//     */
//    @GetMapping("/address-space")
//    public ResponseEntity<Map<String, Object>> getAddressSpace() {
//        try {
//            Map<String, Object> addressSpace = browseService.getAddressSpace();
//            return ResponseEntity.ok(createSuccessResponse("addressSpace", addressSpace));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Address space browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Search nodes by name pattern
//     */
//    @GetMapping("/search")
//    public ResponseEntity<Map<String, Object>> searchNodes(@RequestParam String pattern) {
//        try {
//            List<Map<String, Object>> results = browseService.searchNodes(pattern);
//            return ResponseEntity.ok(createSuccessResponse("searchResults", results));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Search failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Browse with node class filter
//     */
//    @GetMapping("/filtered/{nodeId}")
//    public ResponseEntity<Map<String, Object>> browseFiltered(
//            @PathVariable String nodeId,
//            @RequestParam(required = false) List<String> nodeClasses) {
//        try {
//            List<Map<String, Object>> results = browseService.browseNodeWithFilter(nodeId, nodeClasses);
//            return ResponseEntity.ok(createSuccessResponse("filteredResults", results));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Filtered browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Get basic node attributes (without reading values)
//     */
//    @GetMapping("/attributes/{nodeId}")
//    public ResponseEntity<Map<String, Object>> getNodeAttributes(@PathVariable String nodeId) {
//        try {
//            Map<String, Object> attributes = browseService.getNodeAttributes(nodeId);
//            return ResponseEntity.ok(createSuccessResponse("nodeAttributes", attributes));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Failed to read node attributes: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Get common root nodes information
//     */
//    @GetMapping("/common-roots")
//    public ResponseEntity<Map<String, Object>> getCommonRoots() {
//        try {
//            Map<String, Object> rootNodes = browseService.getRootNodes();
//            return ResponseEntity.ok(createSuccessResponse("commonRoots", rootNodes));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Failed to get root nodes: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Browse multiple nodes at once
//     */
//    @PostMapping("/multiple")
//    public ResponseEntity<Map<String, Object>> browseMultipleNodes(@RequestBody List<String> nodeIds) {
//        try {
//            List<Map<String, Object>> results = browseService.browseMultipleNodes(nodeIds);
//            return ResponseEntity.ok(createSuccessResponse("browseResults", results));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                .body(createErrorResponse("Multiple browse failed: " + e.getMessage()));
//        }
//    }
//    
//    /**
//     * Utility method to create success response
//     */
//    private Map<String, Object> createSuccessResponse(String dataKey, Object data) {
//        Map<String, Object> response = new LinkedHashMap<>();
//        response.put("status", "success");
//        response.put("timestamp", Instant.now().toString());
//        response.put(dataKey, data);
//        return response;
//    }
//    
//    /**
//     * Utility method to create error response
//     */
//    private Map<String, Object> createErrorResponse(String errorMessage) {
//        Map<String, Object> response = new LinkedHashMap<>();
//        response.put("status", "error");
//        response.put("timestamp", Instant.now().toString());
//        response.put("message", errorMessage);
//        return response;
//    }
//}