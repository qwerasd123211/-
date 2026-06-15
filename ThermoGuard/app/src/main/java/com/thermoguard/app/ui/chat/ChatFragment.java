package com.thermoguard.app.ui.chat;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.thermoguard.app.databinding.FragmentChatBinding;
import com.thermoguard.app.viewmodel.ChatViewModel;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ChatFragment extends Fragment {

    private static final String TAG = "ChatFragment";
    private ChatViewModel viewModel;
    private FragmentChatBinding binding;
    private ChatAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        try {
            binding = FragmentChatBinding.inflate(inflater, container, false);
            return binding.getRoot();
        } catch (Exception e) {
            Log.e(TAG, "onCreateView崩溃", e);
            if (getContext() != null) {
                Toast.makeText(getContext(), "AI助手加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            return new View(getContext());
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        try {
            viewModel = new ViewModelProvider(this).get(ChatViewModel.class);

            setupRecyclerView();
            setupInput();
            setupToolbar();
            observeData();

            if (!viewModel.hasApiKey()) {
                showApiKeyDialog();
            }
        } catch (Exception e) {
            Log.e(TAG, "onViewCreated崩溃", e);
            if (getContext() != null) {
                Toast.makeText(getContext(), "AI助手初始化失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void setupRecyclerView() {
        adapter = new ChatAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(true);
        binding.chatRecycler.setLayoutManager(layoutManager);
        binding.chatRecycler.setAdapter(adapter);
    }

    private void setupInput() {
        binding.btnSend.setOnClickListener(v -> sendMessage());
        binding.chatInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    private void setupToolbar() {
        binding.chatToolbar.setNavigationOnClickListener(v -> {
            Navigation.findNavController(requireView()).navigateUp();
        });
    }

    private void sendMessage() {
        if (binding == null) return;
        String text = binding.chatInput.getText().toString().trim();
        if (text.isEmpty()) return;

        binding.chatInput.setText("");
        viewModel.sendMessage(text);
    }

    private void observeData() {
        viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            if (messages != null && binding != null) {
                adapter.setMessages(messages);
                binding.chatRecycler.postDelayed(() -> {
                    if (binding != null && binding.chatRecycler.getAdapter() != null
                            && binding.chatRecycler.getAdapter().getItemCount() > 0) {
                        binding.chatRecycler.smoothScrollToPosition(
                                binding.chatRecycler.getAdapter().getItemCount() - 1);
                    }
                }, 150);
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            if (binding != null) {
                binding.loadingIndicator.setVisibility(
                        loading != null && loading ? View.VISIBLE : View.GONE);
                binding.btnSend.setEnabled(loading == null || !loading);
            }
        });
    }

    private void showApiKeyDialog() {
        if (!isAdded() || getContext() == null) return;
        try {
            android.widget.EditText input = new android.widget.EditText(getContext());
            input.setHint("sk-xxxxxxxxxxxxxxxxxxxxxxxx");
            input.setTextColor(0xFFE6EDF3);
            input.setHintTextColor(0xFF8B949E);
            input.setBackgroundColor(0xFF161B22);
            input.setPadding(32, 24, 32, 24);
            input.setText(viewModel.getApiKey() != null ? viewModel.getApiKey() : "");

            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("设置 API Key")
                    .setMessage("请输入 DeepSeek API Key\n获取地址: platform.deepseek.com")
                    .setView(input)
                    .setPositiveButton("保存", (dialog, which) -> {
                        String key = input.getText().toString().trim();
                        if (!key.isEmpty()) {
                            viewModel.saveApiKey(key);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Exception e) {
            Log.e(TAG, "showApiKeyDialog失败", e);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
