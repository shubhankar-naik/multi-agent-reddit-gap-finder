# Reddit Gap Finder 🔍
Multi-Agent AI Tool Opportunity Miner — Spring Boot + Ollama + DuckDuckGo

## Stack
- **Backend**: Spring Boot 3.2 + Thymeleaf
- **AI**: Ollama (llama3.2, fully local & free)
- **Data**: DuckDuckGo scraping (no API key needed)
- **DB**: H2 in-memory (zero setup, sessions saved per run)
- **PDF**: OpenPDF (free, no license restrictions)

## Prerequisites
- Java 17+
- Maven 3.8+
- Ollama installed → https://ollama.com

## Setup

### 1. Start Ollama
```bash
ollama serve
ollama pull llama3.2
```

### 2. Run the App
```bash
./mvnw spring-boot:run
```

### 3. Open Browser
```
http://localhost:8080
```

## Features
- 🗺️ **Subreddit Mapper** — auto-finds relevant subreddits from your keyword
- ⛏️ **Pain Miner** — scrapes DuckDuckGo for Reddit frustration signals
- 🔍 **Gap Clusterer** — groups unmet needs by theme and pain score
- 💡 **Product Ideator** — generates Top 3 ranked AI tool concepts
- 📋 **Session History** — all past runs saved in H2, browsable in sidebar
- 📄 **PDF Export** — one-page executive summary, dark terminal style

## Usage
1. Type a keyword (e.g. `invoicing`, `hiring`, `fitness`)
2. Hit **RUN →**
3. Watch 4 agents run sequentially in the left panel
4. Results appear on the right as they complete
5. Click any past session in the History sidebar to reload it
6. Click **📄 EXPORT PDF** to download a formatted report

## Project Structure
```
src/main/java/com/gapfinder/
├── GapFinderApplication.java
├── controller/GapFinderController.java
├── model/
│   ├── AgentResult.java
│   ├── PipelineState.java
│   ├── ProductIdea.java
│   └── SessionEntity.java
├── repository/SessionRepository.java
└── service/
    ├── AgentPipelineService.java
    ├── OllamaService.java
    ├── PdfExportService.java
    └── RedditScraperService.java
src/main/resources/
├── application.properties
└── templates/index.html
```

## Screenshots
![img.png](images/img.png)
