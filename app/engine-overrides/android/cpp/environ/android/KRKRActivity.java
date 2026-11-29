package org.tvp.krkrsdl3;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.AssetManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.graphics.Color;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;

/**
 * FateVN Android host for the KiriKiri SDL3 runtime.
 * Keeps KiriKiri's native SDL lifecycle and improves immersive display handling.
 */
public class KRKRActivity extends SDLActivity {
    public static final String EXTRA_ARGV = "org.tvp.krkrsdl3.ARGV";
    private ArrayList<String> m_gameargs = new ArrayList<>();

    public static Intent createIntent(Context context, ArrayList<String> argv) {
        Intent intent = new Intent(context, KRKRActivity.class);
        intent.putStringArrayListExtra(EXTRA_ARGV, argv);
        return intent;
    }

    static {
        System.loadLibrary("SDL3");
    }

    @Override
    protected String[] getLibraries() {
        return new String[] { "SDL3", "krkrsdl3" };
    }

    @Override
    protected String[] getArguments() {
        return m_gameargs.toArray(new String[0]);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SDLActivity.nativeSetenv("SDL_ANDROID_ALLOW_RECREATE_ACTIVITY", "1");
        super.onCreate(savedInstanceState);
        setNativeAssetManager(getAssets());

        ArrayList<String> args = getIntent().getStringArrayListExtra(EXTRA_ARGV);
        if (args != null) m_gameargs = args;
        applyImmersiveDisplay();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveDisplay();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveDisplay();
    }

    /**
     * Uses Android's modern insets controller where available and the SDL-compatible
     * immersive-sticky flags on older Android releases. Short-edge cutout layout keeps
     * landscape gameplay usable around camera cutouts.
     */
    private void applyImmersiveDisplay() {
        Window window = getWindow();
        if (window == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(attrs);
        }

        // Force a true fullscreen window as well as hiding Android's system bars.
        // SDL may recreate its surface after resume, so this is reapplied on focus.
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.clearFlags(WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN);
        window.setStatusBarColor(Color.BLACK);
        window.setNavigationBarColor(Color.BLACK);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars()
                        | WindowInsets.Type.captionBar());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            window.getDecorView().setSystemUiVisibility(flags);
        }

        try {
            if (getSupportActionBar() != null) getSupportActionBar().hide();
        } catch (RuntimeException ignored) {
            // SDL's activity theme may not expose an action bar.
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    public native void setNativeAssetManager(AssetManager assetManager);
}
