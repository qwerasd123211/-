package com.thermoguard.app.data.remote.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatRequest {
    @SerializedName("model")
    public String model = "deepseek-chat";

    @SerializedName("messages")
    public List<Message> messages;

    @SerializedName("temperature")
    public double temperature = 0.7;

    @SerializedName("max_tokens")
    public int maxTokens = 500;

    public ChatRequest(List<Message> messages) {
        this.messages = messages;
    }

    public static class Message {
        @SerializedName("role")
        public String role;

        @SerializedName("content")
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
