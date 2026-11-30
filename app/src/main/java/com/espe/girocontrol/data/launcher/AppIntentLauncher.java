package com.espe.girocontrol.data.launcher;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.domain.model.AxisType;

public class AppIntentLauncher {

    public static class LaunchOutcome {
        private final boolean launched;
        private final String appName;
        private final String status;
        private final String message;

        public LaunchOutcome(boolean launched, String appName, String status, String message) {
            this.launched = launched;
            this.appName = appName;
            this.status = status;
            this.message = message;
        }

        public boolean isLaunched() {
            return launched;
        }

        public String getAppName() {
            return appName;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }
    }

    private final Context appContext;

    public AppIntentLauncher(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public LaunchOutcome launchForAxis(AxisType axis) {
        switch (axis) {
            case X:
                return launchWord();
            case Y:
                return launchBrowser();
            case Z:
                return launchMediaPlayer();
            default:
                return new LaunchOutcome(false, "", Constants.STATUS_NOT_INSTALLED, null);
        }
    }

    public boolean isWordInstalled() {
        PackageManager pm = appContext.getPackageManager();
        if (pm == null) {
            return false;
        }
        return pm.getLaunchIntentForPackage(Constants.WORD_PACKAGE_NAME) != null;
    }

    public boolean isBrowserAvailable() {
        PackageManager pm = appContext.getPackageManager();
        if (pm == null) {
            return false;
        }
        Intent intent = buildBrowserIntent();
        return intent.resolveActivity(pm) != null;
    }

    public boolean isMediaPlayerAvailable() {
        PackageManager pm = appContext.getPackageManager();
        if (pm == null) {
            return false;
        }
        return buildPrimaryMediaIntent().resolveActivity(pm) != null
                || buildFallbackMediaIntent().resolveActivity(pm) != null;
    }

    private LaunchOutcome launchWord() {
        PackageManager pm = appContext.getPackageManager();
        Intent wordIntent = pm != null
                ? pm.getLaunchIntentForPackage(Constants.WORD_PACKAGE_NAME)
                : null;
        if (wordIntent == null) {
            return new LaunchOutcome(
                    false,
                    Constants.APP_NAME_WORD,
                    Constants.STATUS_NOT_INSTALLED,
                    "Microsoft Word (" + Constants.WORD_PACKAGE_NAME + ") no está instalado en este dispositivo."
            );
        }
        wordIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            appContext.startActivity(wordIntent);
            return new LaunchOutcome(true, Constants.APP_NAME_WORD, Constants.STATUS_OPENED, null);
        } catch (ActivityNotFoundException | SecurityException ex) {
            return new LaunchOutcome(
                    false,
                    Constants.APP_NAME_WORD,
                    Constants.STATUS_NOT_INSTALLED,
                    "Microsoft Word (" + Constants.WORD_PACKAGE_NAME + ") no pudo iniciarse."
            );
        }
    }

    private LaunchOutcome launchBrowser() {
        Intent browserIntent = buildBrowserIntent();
        try {
            appContext.startActivity(browserIntent);
            return new LaunchOutcome(true, Constants.APP_NAME_BROWSER, Constants.STATUS_OPENED, null);
        } catch (ActivityNotFoundException ex) {
            return new LaunchOutcome(
                    false,
                    Constants.APP_NAME_BROWSER,
                    Constants.STATUS_NOT_INSTALLED,
                    "No se encontró navegador web compatible."
            );
        }
    }

    private LaunchOutcome launchMediaPlayer() {
        PackageManager pm = appContext.getPackageManager();
        Intent primaryIntent = buildPrimaryMediaIntent();
        if (pm != null && primaryIntent.resolveActivity(pm) != null) {
            try {
                appContext.startActivity(primaryIntent);
                return new LaunchOutcome(true, Constants.APP_NAME_MEDIA, Constants.STATUS_OPENED, null);
            } catch (ActivityNotFoundException ignored) {
                // Continuar al fallback de audio/*
            }
        }

        Intent fallbackIntent = buildFallbackMediaIntent();
        try {
            appContext.startActivity(fallbackIntent);
            return new LaunchOutcome(true, Constants.APP_NAME_MEDIA, Constants.STATUS_OPENED, null);
        } catch (ActivityNotFoundException ex) {
            return new LaunchOutcome(
                    false,
                    Constants.APP_NAME_MEDIA,
                    Constants.STATUS_NOT_INSTALLED,
                    "No se encontró reproductor multimedia compatible."
            );
        }
    }

    private Intent buildBrowserIntent() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(Constants.GOOGLE_URL));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    private Intent buildPrimaryMediaIntent() {
        Intent intent = Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN,
                Intent.CATEGORY_APP_MUSIC
        );
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    private Intent buildFallbackMediaIntent() {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setType("audio/*");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }
}
