package com.thermoguard.app.data.remote.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatResponse {
    @SerializedName("id")
    public String id;

    @SerializedName("choices")
    public List<Choice> choices;

    @SerializedName("usage")
    public Usage usage;

    public static class Choice {
        @SerializedName("index")
        public int index;

        @SerializedName("message")
        public Message message;

        @SerializedName("finish_reason")
        public String finishReason;
    }

    public static class Message {
        @SerializedName("role")
        public String role;

        @SerializedName("content")
        public String content;
    }

    public static class Usage {
        @SerializedName("prompt_tokens")
        public int promptTokens;

        @SerializedName("completion_tokens")
        public int completionTokens;

        @SerializedName("total_tokens")
        public int totalTokens;
    }

    public String getContent() {
        if (choices != null && !choices.isEmpty() && choices.get(0).message != null) {
            return choices.get(0).message.content;
        }
        return "抱歉，未能获取到回复。";
    }
}
