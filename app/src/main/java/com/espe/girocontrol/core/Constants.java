package com.espe.girocontrol.core;

public final class Constants {

    private Constants() {
    }

    // Sensibilidad (rad/s)
    public static final float THRESHOLD_SOFT_RAD_S = 2.0f;
    public static final float THRESHOLD_NORMAL_RAD_S = 2.8f;
    public static final float THRESHOLD_STRONG_RAD_S = 3.8f;
    public static final float DEFAULT_THRESHOLD_RAD_S = THRESHOLD_NORMAL_RAD_S;

    // Histéresis / Retorno a estabilidad
    public static final float STABILITY_THRESHOLD_RAD_S = 0.45f;
    public static final long STABILITY_WINDOW_MS = 350L;

    // Aplicaciones destino e Intents
    public static final String WORD_PACKAGE_NAME = "com.microsoft.office.word";
    public static final String GOOGLE_URL = "https://www.google.com";
    public static final String APP_NAME_WORD = "Microsoft Word";
    public static final String APP_NAME_BROWSER = "Navegador Web";
    public static final String APP_NAME_MEDIA = "Reproductor Media";

    // Estados de ejecución registrados en historial
    public static final String STATUS_OPENED = "Abierta";
    public static final String STATUS_NOT_INSTALLED = "No instalada";

    // Base de datos SQLite
    public static final String DB_NAME = "girocontrol.db";
    public static final int DB_VERSION = 1;
    public static final String TABLE_ACTION_LOGS = "action_logs";
    public static final String COL_ID = "id";
    public static final String COL_FECHA = "fecha";
    public static final String COL_HORA = "hora";
    public static final String COL_EJE = "eje";
    public static final String COL_APLICACION = "aplicacion";
    public static final String COL_ESTADO = "estado";
    public static final String COL_PICO_RAD_S = "pico_rad_s";
}
