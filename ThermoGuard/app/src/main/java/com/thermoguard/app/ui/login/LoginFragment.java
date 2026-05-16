package com.thermoguard.app.ui.login;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.thermoguard.app.R;
import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.remote.SyncManager;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class LoginFragment extends Fragment {

    @Inject SharedPrefsManager prefs;
    @Inject SyncManager syncManager;

    private android.widget.EditText usernameInput;
    private android.widget.EditText passwordInput;
    private android.widget.Button loginBtn;
    private android.widget.Button registerBtn;
    private android.widget.TextView statusText;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        usernameInput = v.findViewById(R.id.usernameInput);
        passwordInput = v.findViewById(R.id.passwordInput);
        loginBtn = v.findViewById(R.id.loginBtn);
        registerBtn = v.findViewById(R.id.registerBtn);
        statusText = v.findViewById(R.id.statusText);

        // 如果已经登录，直接跳转
        if (prefs.isLoggedIn() && prefs.getAuthToken() != null) {
            navigateToDashboard();
            return;
        }

        loginBtn.setOnClickListener(btn -> doAuth(false));
        registerBtn.setOnClickListener(btn -> doAuth(true));
    }

    private void doAuth(boolean isRegister) {
        String user = usernameInput.getText().toString().trim();
        String pass = passwordInput.getText().toString().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            Toast.makeText(getContext(), "请输入用户名和密码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (pass.length() < 4) {
            Toast.makeText(getContext(), "密码至少4位", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        String endpoint = isRegister ? "/api/auth/register" : "/api/auth/login";
        String serverUrl = prefs.getServerUrl() + endpoint;

        new Thread(() -> {
            try {
                URL url = new URL(serverUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                body.put("username", user);
                body.put("password", pass);
                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                int code = conn.getResponseCode();
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        code == 200 ? conn.getInputStream() : conn.getErrorStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                JSONObject resp = new JSONObject(sb.toString());
                int respCode = resp.optInt("code", -1);

                requireActivity().runOnUiThread(() -> {
                    setLoading(false);
                    if (respCode == 0) {
                        String token = resp.optString("token");
                        if (token != null && !token.isEmpty()) {
                            syncManager.onLogin(token);
                            prefs.setUsername(user);
                            String msg = isRegister ? "注册成功" : "登录成功";
                            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                            navigateToDashboard();
                        }
                    } else {
                        String err = resp.optString("error", "操作失败");
                        Toast.makeText(getContext(), err, Toast.LENGTH_SHORT).show();
                        if (statusText != null) statusText.setText(err);
                    }
                });
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    setLoading(false);
                    String msg = "连接服务端失败: " + e.getMessage();
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    if (statusText != null) statusText.setText(msg);
                });
            }
        }).start();
    }

    private void setLoading(boolean loading) {
        if (statusText != null) statusText.setText(loading ? "连接中..." : "");
        loginBtn.setEnabled(!loading);
        registerBtn.setEnabled(!loading);
    }

    private void navigateToDashboard() {
        try {
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_loginFragment_to_dashboardFragment);
        } catch (Exception e) {
            // fallback
        }
    }
}
