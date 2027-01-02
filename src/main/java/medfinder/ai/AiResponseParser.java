package medfinder.ai;

import static medfinder.config.AppConfig.MAX_AI_KEYWORDS;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import medfinder.exception.AiServiceException;

/** Parses and validates the JSON returned by the language model. */
public final class AiResponseParser {

    /**
     * Converts provider text into a validated AI outcome.
     *
     * @param response raw JSON, optionally surrounded by a code fence
     * @return the validated search or unsupported outcome
     * @throws AiServiceException if the response does not match the contract
     */
    public AiOutcome parse(String response) {
        if (response == null || response.trim().isEmpty()) {
            throw invalidResponse();
        }

        try {
            JsonElement rootElement = JsonParser.parseString(removeFence(response));
            if (rootElement == null || !rootElement.isJsonObject()) {
                throw invalidResponse();
            }

            JsonObject root = rootElement.getAsJsonObject();
            String intent = requiredString(root, "intent").trim();
            String subCity = readSubCity(root);
            String message = readMessage(root);
            if ("UNSUPPORTED".equals(intent)) {
                return AiOutcome.unsupported(message);
            }
            if (!"SEARCH".equals(intent)) {
                throw invalidResponse();
            }

            List<String> keywords = readKeywords(root);
            return AiOutcome.search(keywords, subCity, message);
        } catch (JsonParseException | IllegalStateException e) {
            throw new AiServiceException(
                    "The AI response was not valid search JSON.", e);
        }
    }

    private String removeFence(String response) {
        String cleaned = response.trim();
        if (!cleaned.startsWith("```")) {
            return cleaned;
        }

        int openingLineEnd = cleaned.indexOf('\n');
        if (openingLineEnd < 0) {
            throw invalidResponse();
        }
        String fencedContent = cleaned.substring(openingLineEnd + 1);
        int closingFence = fencedContent.lastIndexOf("```");
        if (closingFence < 0
                || !fencedContent.substring(closingFence + 3).trim().isEmpty()) {
            throw invalidResponse();
        }
        return fencedContent.substring(0, closingFence).trim();
    }

    private String requiredString(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isString()) {
            throw invalidResponse();
        }
        return element.getAsString();
    }

    private String readSubCity(JsonObject object) {
        JsonElement element = object.get("subCity");
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (!element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isString()) {
            throw invalidResponse();
        }

        String subCity = element.getAsString().trim();
        if (subCity.isEmpty() || subCity.length() > 40) {
            throw invalidResponse();
        }
        return subCity;
    }

    private String readMessage(JsonObject object) {
        String message = requiredString(object, "message").trim();
        if (message.isEmpty()
                || message.length() > AiOutcome.MAX_MESSAGE_LENGTH) {
            throw invalidResponse();
        }
        return message;
    }

    private List<String> readKeywords(JsonObject object) {
        JsonElement element = object.get("keywords");
        if (element == null || !element.isJsonArray()) {
            throw invalidResponse();
        }

        JsonArray responseKeywords = element.getAsJsonArray();
        if (responseKeywords.isEmpty()) {
            throw invalidResponse();
        }

        List<String> keywords = new ArrayList<>();
        for (int index = 0; index < responseKeywords.size(); index++) {
            if (index >= MAX_AI_KEYWORDS) {
                break;
            }
            JsonElement keywordElement = responseKeywords.get(index);
            if (keywordElement == null || !keywordElement.isJsonPrimitive()
                    || !keywordElement.getAsJsonPrimitive().isString()) {
                throw invalidResponse();
            }
            String keyword = keywordElement.getAsString().trim();
            if (keyword.isEmpty() || keyword.length() > 60) {
                throw invalidResponse();
            }
            keywords.add(keyword);
        }
        return keywords;
    }

    private AiServiceException invalidResponse() {
        return new AiServiceException(
                "The AI response did not match the expected format.");
    }
}
