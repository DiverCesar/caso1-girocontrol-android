package com.espe.girocontrol.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.espe.girocontrol.core.Constants;

public class ActionLogDbHelper extends SQLiteOpenHelper {

    private static final String SQL_CREATE_ENTRIES =
            "CREATE TABLE " + Constants.TABLE_ACTION_LOGS + " ("
                    + Constants.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Constants.COL_FECHA + " TEXT NOT NULL, "
                    + Constants.COL_HORA + " TEXT NOT NULL, "
                    + Constants.COL_EJE + " TEXT NOT NULL, "
                    + Constants.COL_APLICACION + " TEXT NOT NULL, "
                    + Constants.COL_ESTADO + " TEXT NOT NULL, "
                    + Constants.COL_PICO_RAD_S + " REAL NOT NULL)";

    private static final String SQL_DELETE_ENTRIES =
            "DROP TABLE IF EXISTS " + Constants.TABLE_ACTION_LOGS;

    public ActionLogDbHelper(Context context) {
        super(context, Constants.DB_NAME, null, Constants.DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ENTRIES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL(SQL_DELETE_ENTRIES);
        onCreate(db);
    }
}
