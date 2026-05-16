package com.thermoguard.app;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.thermoguard.app.databinding.ActivityMainBinding;
import com.thermoguard.app.service.TempMonitorService;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHost.getNavController();

        BottomNavigationView bottomNav = binding.bottomNavigation;
        NavigationUI.setupWithNavController(bottomNav, navController);

        setSupportActionBar(binding.toolbar);
        binding.toolbar.inflateMenu(R.menu.toolbar_menu);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_user_center) {
                navController.navigate(R.id.action_global_userCenterFragment);
                return true;
            }
            return false;
        });

        setupFloatingBubble();

        navController.addOnDestinationChangedListener((ctrl, dest, args) -> {
            int id = dest.getId();
            if (id == R.id.chatFragment || id == R.id.loginFragment || id == R.id.userCenterFragment) {
                bottomNav.setVisibility(View.GONE);
                binding.chatBubble.setVisibility(View.GONE);
            } else {
                bottomNav.setVisibility(View.VISIBLE);
                binding.chatBubble.setVisibility(View.VISIBLE);
            }
        });

        TempMonitorService.startIfNeeded(this);
    }

    private void setupFloatingBubble() {
        binding.chatBubble.post(() ->
            binding.chatBubble.setScreenSize(
                    binding.getRoot().getWidth(),
                    binding.getRoot().getHeight()));
        binding.chatBubble.setOnClickListener(v -> {
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() != R.id.chatFragment) {
                navController.navigate(R.id.action_dashboardFragment_to_chatFragment);
            }
        });
    }
}
