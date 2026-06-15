package com.thermoguard.app.ui.login;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.SharedPrefsManager;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class UserCenterFragment extends Fragment {

    @Inject SharedPrefsManager prefs;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_user_center, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        TextView usernameTv = v.findViewById(R.id.userCenterUsername);
        String displayName = prefs.getUsername();
        if (displayName == null || displayName.isEmpty()) displayName = "本地用户";
        usernameTv.setText(displayName);

        v.findViewById(R.id.btnChangePassword).setOnClickListener(btn -> showChangePasswordDialog());

        // 创建共享组
        v.findViewById(R.id.btnCreateGroup).setOnClickListener(btn -> showCreateGroupDialog());

        // 加入共享组
        v.findViewById(R.id.btnJoinGroup).setOnClickListener(btn -> showJoinGroupDialog());

        // 退出登录
        v.findViewById(R.id.btnLogout).setOnClickListener(btn -> {
            prefs.setLoggedIn(false);
            prefs.setUsername("");
            prefs.setAuthToken("");
            Toast.makeText(getContext(), "已退出登录", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(requireView()).navigate(R.id.loginFragment);
        });

        View deleteBtn = v.findViewById(R.id.btnDeleteAccount);
        if (deleteBtn != null) {
            deleteBtn.setOnClickListener(btn -> {
                new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("清除本地数据")
                    .setMessage("确定要清除所有本地数据吗？")
                    .setPositiveButton("确定清除", (d, w) -> {
                        prefs.setLoggedIn(false);
                        prefs.setUsername("");
                        prefs.setAuthToken("");
                        Toast.makeText(getContext(), "数据已清除，请重启应用", Toast.LENGTH_SHORT).show();
                        requireActivity().finishAffinity();
                    })
                    .setNegativeButton("取消", null)
                    .show();
            });
        }
    }

    // ===== 创建共享组 =====
    private void showCreateGroupDialog() {
        EditText input = new EditText(getContext());
        input.setHint("输入组名称");
        input.setTextColor(0xFFE6EDF3);
        input.setHintTextColor(0xFF8B949E);
        input.setBackgroundColor(0xFF161B22);
        input.setPadding(32, 24, 32, 24);

        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("创建共享组")
            .setView(input)
            .setPositiveButton("创建", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(getContext(), "请输入组名称", Toast.LENGTH_SHORT).show();
                    return;
                }
                callApi("/api/groups", "POST", "{\"group_name\":\"" + name + "\"}", resp -> {
                    String code = resp.optString("invite_code", "");
                    requireActivity().runOnUiThread(() -> {
                        if (!code.isEmpty()) {
                            showInviteCodeDialog(code);
                        } else {
                            Toast.makeText(getContext(), "创建失败: " + resp.optString("error"), Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void showInviteCodeDialog(String code) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("共享组已创建")
            .setMessage("邀请码: " + code + "\n\n将此邀请码发给同学，他们在 App 中输入此码即可加入共享组，互相查看传感器数据和告警。")
            .setPositiveButton("复制并关闭", (d, w) -> {
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                    requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("invite", code);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(getContext(), "邀请码已复制", Toast.LENGTH_SHORT).show();
            })
            .show();
    }

    // ===== 加入共享组 =====
    private void showJoinGroupDialog() {
        EditText input = new EditText(getContext());
        input.setHint("输入6位邀请码");
        input.setTextColor(0xFFE6EDF3);
        input.setHintTextColor(0xFF8B949E);
        input.setBackgroundColor(0xFF161B22);
        input.setPadding(32, 24, 32, 24);

        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("加入共享组")
            .setView(input)
            .setPositiveButton("加入", (d, w) -> {
                String code = input.getText().toString().trim().toUpperCase();
                if (code.isEmpty()) {
                    Toast.makeText(getContext(), "请输入邀请码", Toast.LENGTH_SHORT).show();
                    return;
                }
                callApi("/api/groups/join", "POST", "{\"invite_code\":\"" + code + "\"}", resp -> {
                    String groupName = resp.optString("group_name", "");
                    requireActivity().runOnUiThread(() -> {
                        if (!groupName.isEmpty()) {
                            Toast.makeText(getContext(), "已加入: " + groupName, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "加入失败: " + resp.optString("error", "请检查邀请码"), Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            })
            .setNegativeButton("取消", null)
            .show();
    }

    // ===== API 调用 =====
    private void callApi(String endpoint, String method, String body, ApiCallback callback) {
        String serverUrl = prefs.getServerUrl();
        String token = prefs.getAuthToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(getContext(), "请先登录服务器", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(() -> {
            try {
                URL url = new URL(serverUrl + endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("bypass-tunnel-reminder", "1");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(body.getBytes("UTF-8"));
                os.close();

                int code = conn.getResponseCode();
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        code == 200 ? conn.getInputStream() : conn.getErrorStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                String respText = sb.toString();
                if (respText.startsWith("{")) {
                    callback.onResult(new JSONObject(respText));
                } else {
                    String err = respText.length() > 150 ? respText.substring(0, 150) : respText;
                    requireActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "返回非JSON: " + err, Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                    Toast.makeText(getContext(), "网络错误: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    interface ApiCallback {
        void onResult(JSONObject resp);
    }

    private void showChangePasswordDialog() {
        EditText input = new EditText(getContext());
        input.setHint("输入新密码（至少4位）");
        input.setTextColor(0xFFE6EDF3);
        input.setHintTextColor(0xFF8B949E);
        input.setBackgroundColor(0xFF161B22);
        input.setPadding(32, 24, 32, 24);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("修改密码")
                .setView(input)
                .setPositiveButton("确定", (d, w) -> {
                    String newPwd = input.getText().toString().trim();
                    if (newPwd.length() < 4) {
                        Toast.makeText(getContext(), "密码至少4位", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.saveUser(prefs.getUsername(), newPwd);
                    Toast.makeText(getContext(), "密码已修改", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
