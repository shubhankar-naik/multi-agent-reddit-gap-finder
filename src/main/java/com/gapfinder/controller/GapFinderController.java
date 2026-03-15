package com.gapfinder.controller;

import com.gapfinder.model.*;
import com.gapfinder.service.*;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
public class GapFinderController {

    private final AgentPipelineService pipeline;
    private final PdfExportService pdfExport;

    public GapFinderController(AgentPipelineService pipeline, PdfExportService pdfExport) {
        this.pipeline  = pipeline;
        this.pdfExport = pdfExport;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @PostMapping("/start")
    @ResponseBody
    public String start(@RequestParam String keyword) {
        return pipeline.startPipeline(keyword.trim());
    }

    @GetMapping("/status/{sessionId}")
    @ResponseBody
    public PipelineState status(@PathVariable String sessionId) {
        return pipeline.getState(sessionId);
    }

    @GetMapping("/history")
    @ResponseBody
    public List<Map<String, Object>> history() {
        return pipeline.getAllSessions().stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sessionId", s.getSessionId());
            m.put("keyword",   s.getKeyword());
            m.put("createdAt", s.getCreatedAt().toString());
            return m;
        }).toList();
    }

    @GetMapping("/session/{sessionId}")
    @ResponseBody
    public Map<String, Object> sessionDetail(@PathVariable String sessionId) {
        SessionEntity entity = pipeline.getSessionEntity(sessionId);
        if (entity == null) return Map.of("error", "Session not found");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId",  entity.getSessionId());
        result.put("keyword",    entity.getKeyword());
        result.put("createdAt",  entity.getCreatedAt().toString());
        result.put("topIdeas",   pipeline.getIdeasFromEntity(entity));
        result.put("agents", List.of(
            Map.of("agentName", "Subreddit Mapper", "status", "DONE", "output", orEmpty(entity.getMapperOutput())),
            Map.of("agentName", "Pain Miner",       "status", "DONE", "output", orEmpty(entity.getMinerOutput())),
            Map.of("agentName", "Gap Clusterer",    "status", "DONE", "output", orEmpty(entity.getClustererOutput())),
            Map.of("agentName", "Product Ideator",  "status", "DONE", "output", orEmpty(entity.getIdeatorOutput()))
        ));
        return result;
    }

    @GetMapping("/export/{sessionId}")
    public ResponseEntity<byte[]> export(@PathVariable String sessionId) {
        try {
            SessionEntity entity = pipeline.getSessionEntity(sessionId);
            if (entity == null) return ResponseEntity.notFound().build();

            List<ProductIdea> ideas = pipeline.getIdeasFromEntity(entity);
            byte[] pdf = pdfExport.exportSession(entity, ideas);

            String filename = "gap-finder-" + entity.getKeyword().replaceAll("\\s+", "-") + ".pdf";
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private String orEmpty(String s) {
        return s != null ? s : "";
    }
}
