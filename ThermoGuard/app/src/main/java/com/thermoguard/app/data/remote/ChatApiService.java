package com.thermoguard.app.data.remote;

import com.thermoguard.app.data.remote.model.ChatRequest;
import com.thermoguard.app.data.remote.model.ChatResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ChatApiService {
    @POST("/v1/chat/completions")
    Call<ChatResponse> sendMessage(@Body ChatRequest request);
}
