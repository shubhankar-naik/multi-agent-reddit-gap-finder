package com.gapfinder.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gapfinder.model.*;
import com.gapfinder.repository.SessionRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;

@Service
public class AgentPipelineService {

    private final OllamaService ollama;
    private final RedditScraperService scraper;
    private final SessionRepository sessionRepo;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, PipelineState> activeSessions = new ConcurrentHashMap<>();

    public AgentPipelineService(OllamaService ollama,
                                 RedditScraperService scraper,
                                 SessionRepository sessionRepo) {
        this.ollama      = ollama;
        this.scraper     = scraper;
        this.sessionRepo = sessionRepo;
    }

    public String startPipeline(String keyword) {
        String sessionId = UUID.randomUUID().toString();
        PipelineState state = new PipelineState();
        state.setSessionId(sessionId);
        state.setKeyword(keyword);
        state.setOverallStatus("RUNNING");

        List.of("Subreddit Mapper", "Pain Miner", "Gap Clusterer", "Product Ideator")
            .forEach(name -> state.getAgents().add(new AgentResult(name, "PENDING", "")));

        activeSessions.put(sessionId, state);
        CompletableFuture.runAsync(() -> runPipeline(sessionId, keyword));
        return sessionId;
    }

    private void runPipeline(String sessionId, String keyword) {
        PipelineState state = activeSessions.get(sessionId);
        SessionEntity entity = new SessionEntity();
        entity.setSessionId(sessionId);
        entity.setKeyword(keyword);

        try {
            // ── Agent 1: Subreddit Mapper ──────────────────────
            setAgent(state, 0, "RUNNING", "");
            String mapperOut = ollama.chat(
                "You are a Reddit expert. Given a keyword, return ONLY a comma-separated list of 6 relevant subreddit names (no r/ prefix, no explanation).",
                "Keyword: " + keyword
            );
            List<String> subreddits = Arrays.stream(mapperOut.split(","))
                .map(String::trim).limit(6).toList();
            setAgent(state, 0, "DONE", "Subreddits: " + String.join(", ", subreddits));
            entity.setMapperOutput(mapperOut);

            // ── Agent 2: Pain Miner ────────────────────────────
            setAgent(state, 1, "RUNNING", "");
            String rawSignals = scraper.scrapeRedditSignals(keyword, subreddits);
            String minerOut = ollama.chat(
                "You are a pain point analyst. Extract and summarize the top frustrations and unmet needs from these Reddit signals. Be concise, bullet-pointed, max 200 words.",
                "Keyword: " + keyword + "\n\nRaw signals:\n" + rawSignals
            );
            setAgent(state, 1, "DONE", minerOut);
            entity.setMinerOutput(minerOut);

            // ── Agent 3: Gap Clusterer ─────────────────────────
            setAgent(state, 2, "RUNNING", "");
            String clustererOut = ollama.chat(
                "You are a market gap analyst. Group the pain points into 3–5 themed clusters. For each: Theme name, frequency (High/Medium/Low), pain score (1–10). No existing AI tool should already solve it. Format as a clean list.",
                "Pain points:\n" + minerOut
            );
            setAgent(state, 2, "DONE", clustererOut);
            entity.setClustererOutput(clustererOut);

            // ── Agent 4: Product Ideator ───────────────────────
            setAgent(state, 3, "RUNNING", "");
            String ideatorOut = ollama.chat(
                """
                You are a startup product strategist. Based on the gap clusters, generate exactly 3 AI tool ideas ranked by opportunity.
                For each idea output EXACTLY this format:

                RANK: 1
                NAME: <tool name>
                FEATURE: <core feature in one sentence>
                USER: <target user>
                DIFFICULTY: Easy | Medium | Hard
                EVIDENCE: <one Reddit pain signal that proves this need>
                ---
                """,
                "Gap clusters:\n" + clustererOut
            );
            setAgent(state, 3, "DONE", ideatorOut);
            entity.setIdeatorOutput(ideatorOut);

            // Parse & save
            List<ProductIdea> ideas = parseIdeas(ideatorOut);
            state.setTopIdeas(ideas);
            entity.setIdeasJson(mapper.writeValueAsString(ideas));

            state.setOverallStatus("DONE");
            sessionRepo.save(entity);

        } catch (Exception e) {
            state.setOverallStatus("ERROR");
        }
    }

    private void setAgent(PipelineState state, int i, String status, String output) {
        AgentResult a = state.getAgents().get(i);
        a.setStatus(status);
        a.setOutput(output);
    }

    private List<ProductIdea> parseIdeas(String raw) {
        List<ProductIdea> ideas = new ArrayList<>();
        String[] blocks = raw.split("---");
        for (String block : blocks) {
            if (block.isBlank()) continue;
            try {
                ProductIdea idea = new ProductIdea();
                for (String line : block.strip().split("\n")) {
                    if      (line.startsWith("RANK:"))       idea.setRank(Integer.parseInt(line.replace("RANK:", "").trim()));
                    else if (line.startsWith("NAME:"))       idea.setName(line.replace("NAME:", "").trim());
                    else if (line.startsWith("FEATURE:"))    idea.setCoreFeature(line.replace("FEATURE:", "").trim());
                    else if (line.startsWith("USER:"))       idea.setTargetUser(line.replace("USER:", "").trim());
                    else if (line.startsWith("DIFFICULTY:")) idea.setBuildDifficulty(line.replace("DIFFICULTY:", "").trim());
                    else if (line.startsWith("EVIDENCE:"))   idea.setPainEvidence(line.replace("EVIDENCE:", "").trim());
                }
                if (idea.getName() != null) ideas.add(idea);
            } catch (Exception ignored) {}
        }
        return ideas;
    }

    public PipelineState getState(String sessionId) {
        return activeSessions.get(sessionId);
    }

    public List<SessionEntity> getAllSessions() {
        return sessionRepo.findAllByOrderByCreatedAtDesc();
    }

    public SessionEntity getSessionEntity(String sessionId) {
        return sessionRepo.findById(sessionId).orElse(null);
    }

    public List<ProductIdea> getIdeasFromEntity(SessionEntity entity) {
        try {
            return mapper.readValue(entity.getIdeasJson(), new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
