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

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.SharedPrefsManager;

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

        android.widget.TextView usernameTv = v.findViewById(R.id.userCenterUsername);
        usernameTv.setText(prefs.isLoggedIn() ? prefs.getUsername() : "未登录");

        v.findViewById(R.id.btnChangePassword).setOnClickListener(btn -> {
            if (!prefs.isLoggedIn()) {
                Toast.makeText(getContext(), "请先登录", Toast.LENGTH_SHORT).show();
                return;
            }
            showChangePasswordDialog();
        });

        v.findViewById(R.id.btnLogout).setOnClickListener(btn -> {
            prefs.setLoggedIn(false);
            prefs.setUsername("");
            Toast.makeText(getContext(), "已退出登录", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(requireView())
                .navigate(R.id.loginFragment);
        });

        View deleteBtn = v.findViewById(R.id.btnDeleteAccount);
        if (deleteBtn != null) {
            deleteBtn.setOnClickListener(btn -> {
                new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("注销账号")
                    .setMessage("确定要注销当前账号吗？\n所有数据将被永久删除。")
                    .setPositiveButton("确定注销", (d, w) -> {
                        String user = prefs.getUsername();
                        prefs.setLoggedIn(false);
                        prefs.setUsername("");
                        prefs.saveUser(user, "");
                        Toast.makeText(getContext(), "账号已注销", Toast.LENGTH_SHORT).show();
                        Navigation.findNavController(requireView())
                            .navigate(R.id.loginFragment);
                    })
                    .setNegativeButton("取消", null)
                    .show();
            });
        }
    }

    private void showChangePasswordDialog() {
        android.widget.EditText input = new android.widget.EditText(getContext());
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
