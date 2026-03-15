package com.gapfinder.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class RedditScraperService {

    private static final List<String> PAIN_PHRASES = List.of(
        "i wish there was", "why is there no", "does anyone know a tool",
        "i hate how", "doing this manually", "no good tool for",
        "looking for a tool", "anyone built", "wish someone would build",
        "painful to", "can't find anything that", "frustrated with",
        "there should be an app", "automate this", "is there a way to"
    );

    public String scrapeRedditSignals(String keyword, List<String> subreddits) {
        StringBuilder signals = new StringBuilder();

        for (String subreddit : subreddits) {
            try {
                String query = keyword + " site:reddit.com/r/" + subreddit;
                String url = "https://html.duckduckgo.com/html/?q=" +
                    java.net.URLEncoder.encode(query, "UTF-8");

                Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; GapFinder/1.0)")
                    .timeout(10000)
                    .get();

                Elements results = doc.select(".result__snippet");
                for (Element result : results) {
                    String text = result.text().toLowerCase();
                    for (String phrase : PAIN_PHRASES) {
                        if (text.contains(phrase)) {
                            signals.append("• [r/").append(subreddit).append("] ")
                                   .append(result.text()).append("\n");
                            break;
                        }
                    }
                }

                Thread.sleep(1000);
            } catch (Exception e) {
                signals.append("• Could not scrape r/").append(subreddit).append("\n");
            }
        }

        return signals.length() > 0 ? signals.toString()
            : "No direct pain signals found — using keyword context for analysis.";
    }
}
