package com.espe.girocontrol.presentation.main;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import com.espe.girocontrol.R;
import com.espe.girocontrol.databinding.ActivityMainBinding;
import com.espe.girocontrol.presentation.ui.giroscopio.GiroscopioFragment;
import com.espe.girocontrol.presentation.ui.historial.HistorialFragment;
import com.espe.girocontrol.presentation.ui.inicio.InicioFragment;
import com.espe.girocontrol.presentation.viewmodel.GiroViewModel;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_INICIO = "tab_inicio";
    private static final String TAG_GIROSCOPIO = "tab_giroscopio";
    private static final String TAG_HISTORIAL = "tab_historial";
    private static final String KEY_ACTIVE_TAG = "active_tab_tag";

    private ActivityMainBinding binding;
    private GiroViewModel viewModel;
    private String activeTag = TAG_INICIO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(GiroViewModel.class);

        if (savedInstanceState != null) {
            activeTag = savedInstanceState.getString(KEY_ACTIVE_TAG, TAG_INICIO);
        } else {
            initFragments();
        }

        setupBottomNavigation();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_ACTIVE_TAG, activeTag);
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.refreshAppAvailability();
        viewModel.startSensorStream();
    }

    @Override
    protected void onPause() {
        super.onPause();
        viewModel.stopSensorStream();
    }

    private void initFragments() {
        FragmentManager fm = getSupportFragmentManager();
        InicioFragment inicio = new InicioFragment();
        GiroscopioFragment giroscopio = new GiroscopioFragment();
        HistorialFragment historial = new HistorialFragment();

        fm.beginTransaction()
                .add(R.id.fragment_container, historial, TAG_HISTORIAL).hide(historial)
                .add(R.id.fragment_container, giroscopio, TAG_GIROSCOPIO).hide(giroscopio)
                .add(R.id.fragment_container, inicio, TAG_INICIO)
                .commit();
        activeTag = TAG_INICIO;
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_inicio) {
                switchToTab(TAG_INICIO);
                return true;
            } else if (itemId == R.id.nav_giroscopio) {
                switchToTab(TAG_GIROSCOPIO);
                return true;
            } else if (itemId == R.id.nav_historial) {
                switchToTab(TAG_HISTORIAL);
                return true;
            }
            return false;
        });
    }

    public void navigateToGiroscopio() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_giroscopio);
    }

    private void switchToTab(String targetTag) {
        if (targetTag.equals(activeTag)) {
            return;
        }
        FragmentManager fm = getSupportFragmentManager();
        Fragment current = fm.findFragmentByTag(activeTag);
        Fragment target = fm.findFragmentByTag(targetTag);

        FragmentTransaction tx = fm.beginTransaction();
        if (current != null) {
            tx.hide(current);
        }
        if (target != null) {
            tx.show(target);
        }
        tx.commit();
        activeTag = targetTag;
    }
}
