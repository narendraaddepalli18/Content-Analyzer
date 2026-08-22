package com.socialanalyzer.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ContentAnalyzerService {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’-][\\p{L}\\p{N}]+)*");
    private static final Pattern SENTENCE = Pattern.compile("[^.!?\\n]+[.!?]+|[^.!?\\n]+$");
    private static final Pattern HASHTAG = Pattern.compile("(?<![\\p{L}\\p{N}_])#[\\p{L}\\p{N}_]+");
    private static final Pattern MENTION = Pattern.compile("(?<![\\p{L}\\p{N}_])@[A-Za-z0-9_]+");
    private static final Pattern LINK = Pattern.compile("(?i)(https?://\\S+|www\\.\\S+)");
    private static final Pattern EMOJI = Pattern.compile(
            "[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2300}-\\x{23FF}]");

    private static final Set<String> POSITIVE = Set.of(
            "amazing", "awesome", "excellent", "good", "great", "happy",
            "love", "perfect", "success", "successful", "wonderful", "best", "win");
    private static final Set<String> NEGATIVE = Set.of(
            "bad", "boring", "broken", "difficult", "fail", "failure", "hate",
            "issue", "problem", "sad", "terrible", "worst", "wrong");

    private static final List<String> CTA_WORDS = List.of(
            "comment", "share", "follow", "learn more", "try", "join",
            "tell us", "visit", "discover", "download", "subscribe");

    public Map<String, Object> analyze(String text) {
        String safe = text == null ? "" : text.trim();

        List<String> words = find(WORD, safe);
        List<String> hashtags = find(HASHTAG, safe);
        List<String> mentions = find(MENTION, safe);
        List<String> links = find(LINK, safe);
        List<String> emojis = find(EMOJI, safe);

        int wordCount = words.size();
        int sentenceCount = count(SENTENCE, safe);
        int paragraphCount = countParagraphs(safe);
        int characterCount = safe.length();

        String sentiment = sentiment(safe);
        boolean cta = hasCta(safe);
        int engagement = engagementScore(wordCount, hashtags.size(), mentions.size(),
                links.size(), emojis.size(), sentiment, cta);
        int clarity = clarityScore(safe, words, sentenceCount, paragraphCount);
        int readability = readabilityScore(safe, wordCount, sentenceCount);
        String quality = quality(engagement, clarity, readability, cta, hashtags.size());

        List<Map<String, String>> suggestions = recommendations(
                wordCount, hashtags.size(), mentions.size(), sentiment, cta, clarity, readability);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("wordCount", wordCount);
        result.put("characterCount", characterCount);
        result.put("sentenceCount", sentenceCount);
        result.put("paragraphCount", paragraphCount);
        result.put("hashtagCount", hashtags.size());
        result.put("mentionCount", mentions.size());
        result.put("linkCount", links.size());
        result.put("emojiCount", emojis.size());
        result.put("readingTime", readingTime(wordCount));
        result.put("sentiment", sentiment);
        result.put("engagementScore", engagement);
        result.put("clarityScore", clarity);
        result.put("readabilityScore", readability);
        result.put("contentQuality", quality);
        result.put("callToActionDetected", cta);
        result.put("hashtags", hashtags);
        result.put("mentions", mentions);
        result.put("links", links);
        result.put("suggestions", suggestions);
        result.put("scoreFactors", scoreFactors(wordCount, hashtags.size(), mentions.size(),
                sentiment, cta, clarity, readability));
        return result;
    }

    private int count(Pattern pattern, String text) {
        if (text.isBlank()) return 0;
        Matcher matcher = pattern.matcher(text);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    private int countParagraphs(String text) {
        if (text.isBlank()) return 0;
        return (int) Arrays.stream(text.split("\\n\\s*\\n"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .count();
    }

    private List<String> find(Pattern pattern, String text) {
        List<String> result = new ArrayList<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) result.add(matcher.group());
        return result;
    }

    private String sentiment(String text) {
        int positive = 0, negative = 0;
        for (String word : find(WORD, text.toLowerCase(Locale.ROOT))) {
            if (POSITIVE.contains(word)) positive++;
            if (NEGATIVE.contains(word)) negative++;
        }
        if (positive > negative) return "Positive";
        if (negative > positive) return "Negative";
        return "Neutral";
    }

    private boolean hasCta(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return CTA_WORDS.stream().anyMatch(lower::contains) || text.contains("?");
    }

    private int engagementScore(int words, int hashtags, int mentions, int links,
                                int emojis, String sentiment, boolean cta) {
        if (words == 0) {
            return 0;
        }

        int score = 45;
        if (words >= 30 && words <= 220) score += 12;
        else if (words > 0 && words <= 400) score += 6;
        else if (words > 400) score -= 6;

        if (hashtags >= 2 && hashtags <= 5) score += 12;
        else if (hashtags == 1 || hashtags == 6) score += 5;
        else if (hashtags > 6) score -= 5;

        if (mentions >= 1 && mentions <= 3) score += 6;
        if (links >= 1) score += 3;
        if (emojis >= 1 && emojis <= 5) score += 4;
        if ("Positive".equals(sentiment)) score += 7;
        else if ("Negative".equals(sentiment)) score -= 6;
        if (cta) score += 11;

        return clamp(score);
    }

    private int clarityScore(String text, List<String> words, int sentences, int paragraphs) {
        if (words.isEmpty()) return 0;
        double avgSentenceWords = sentences == 0 ? words.size() : (double) words.size() / sentences;
        long punctuation = text.chars().filter(c -> c == '!' || c == '?').count();
        long uppercase = text.chars().filter(Character::isUpperCase).count();
        long letters = text.chars().filter(Character::isLetter).count();

        int score = 88;
        if (avgSentenceWords > 28) score -= 18;
        else if (avgSentenceWords > 20) score -= 10;
        else if (avgSentenceWords < 4) score -= 8;

        if (paragraphs > 0 && words.size() / paragraphs > 120) score -= 10;
        if (punctuation > Math.max(8, words.size() / 12)) score -= 8;
        if (letters > 0 && (double) uppercase / letters > 0.28) score -= 10;

        return clamp(score);
    }

    private int readabilityScore(String text, int words, int sentences) {
        if (words == 0) return 0;
        int effectiveSentences = Math.max(sentences, 1);
        int syllables = estimateSyllables(text);
        double wordsPerSentence = (double) words / effectiveSentences;
        double syllablesPerWord = (double) syllables / words;

        double score = 206.835 - 1.015 * wordsPerSentence - 84.6 * syllablesPerWord;
        return clamp((int) Math.round(score));
    }

    private int estimateSyllables(String text) {
        int total = 0;
        for (String word : find(WORD, text.toLowerCase(Locale.ROOT))) {
            String letters = word.replaceAll("[^a-z]", "");
            if (letters.isBlank()) continue;
            int syllables = 0;
            boolean prevVowel = false;
            for (char c : letters.toCharArray()) {
                boolean vowel = "aeiouy".indexOf(c) >= 0;
                if (vowel && !prevVowel) syllables++;
                prevVowel = vowel;
            }
            if (letters.endsWith("e") && syllables > 1) syllables--;
            total += Math.max(1, syllables);
        }
        return total;
    }

    private String quality(int engagement, int clarity, int readability, boolean cta, int hashtags) {
        int total = (engagement + clarity + readability) / 3;
        if (cta) total += 3;
        if (hashtags >= 2 && hashtags <= 5) total += 2;

        if (total >= 88) return "Excellent";
        if (total >= 75) return "Strong";
        if (total >= 60) return "Good";
        return "Needs Improvement";
    }

    private String readingTime(int words) {
        int minutes = Math.max(1, (int) Math.ceil(words / 200.0));
        return minutes + (minutes == 1 ? " min" : " mins");
    }

    private List<Map<String, String>> recommendations(int words, int hashtags, int mentions,
                                                        String sentiment, boolean cta,
                                                        int clarity, int readability) {
        List<Map<String, String>> result = new ArrayList<>();
        add(result, !cta, "Strengthen your call to action",
                "Your content does not clearly tell the reader what to do next.", "Medium");
        add(result, hashtags == 0, "Add relevant hashtags",
                "Consider adding 2–4 relevant hashtags for discoverability.", "Medium");
        add(result, hashtags > 6, "Reduce hashtag density",
                "Too many hashtags can make the content feel unfocused.", "Low");
        add(result, words > 400, "Shorten the content",
                "Consider shortening the post for easier reading.", "High");
        add(result, mentions == 0, "Consider a relevant mention",
                "Mentioning a relevant person, creator or community can improve context.", "Low");
        add(result, "Negative".equals(sentiment), "Use more constructive language",
                "Focus more strongly on the solution and constructive framing.", "High");
        add(result, clarity < 65, "Improve sentence clarity",
                "Shorter sentences and clearer paragraph breaks would improve readability.", "High");
        add(result, readability < 60, "Simplify difficult wording",
                "Use simpler words and shorter sentences where possible.", "Medium");

        if (result.isEmpty()) {
            add(result, true, "Keep testing your strongest structure",
                    "Strong structure. Keep testing different hooks and calls to action.", "Low");
        }
        return result;
    }

    private void add(List<Map<String, String>> list, boolean condition, String title,
                     String description, String priority) {
        if (!condition) return;
        Map<String, String> item = new LinkedHashMap<>();
        item.put("title", title);
        item.put("description", description);
        item.put("priority", priority);
        list.add(item);
    }

    private Map<String, Integer> scoreFactors(int words, int hashtags, int mentions,
                                               String sentiment, boolean cta,
                                               int clarity, int readability) {
        Map<String, Integer> factors = new LinkedHashMap<>();
        factors.put("Content length", words >= 30 && words <= 220 ? 90 : words <= 400 ? 70 : 45);
        factors.put("Hashtags", hashtags >= 2 && hashtags <= 5 ? 100 : hashtags == 0 ? 35 : 70);
        factors.put("Mentions", mentions > 0 ? 90 : 45);
        factors.put("CTA", cta ? 100 : 35);
        factors.put("Sentiment", "Positive".equals(sentiment) ? 95 : "Neutral".equals(sentiment) ? 75 : 45);
        factors.put("Structure", (clarity + readability) / 2);
        return factors;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
