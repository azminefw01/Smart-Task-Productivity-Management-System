package com.stpms.ui;

import javafx.scene.Scene;

import java.net.URL;
import java.util.Objects;

public final class ThemeManager {

    public enum Theme {
        LIGHT,
        DARK
    }

    private static final String BASE_CSS = "/styles/base.css";
    private static final String LIGHT_CSS = "/styles/light.css";
    private static final String DARK_CSS = "/styles/dark.css";

    private ThemeManager() {
    }

    public static void applyTheme(Scene scene, Theme theme) {
        Objects.requireNonNull(scene, "Scene cannot be null");
        Objects.requireNonNull(theme, "Theme cannot be null");

        String themePath = theme == Theme.DARK ? DARK_CSS : LIGHT_CSS;

        String baseStylesheet = resolveStylesheet(BASE_CSS);
        String themeStylesheet = resolveStylesheet(themePath);

        scene.getStylesheets().setAll(
                baseStylesheet,
                themeStylesheet
        );
    }

    private static String resolveStylesheet(String path) {
        URL resource = ThemeManager.class.getResource(path);

        if (resource == null) {
            throw new IllegalStateException(
                    "Stylesheet not found: " + path
            );
        }

        return resource.toExternalForm();
    }
}
