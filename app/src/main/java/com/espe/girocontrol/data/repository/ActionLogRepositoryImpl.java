package com.espe.girocontrol.data.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.data.local.ActionLogDbHelper;
import com.espe.girocontrol.domain.model.ActionLog;
import com.espe.girocontrol.domain.model.AxisType;
import com.espe.girocontrol.domain.repository.ActionLogRepository;

import java.util.ArrayList;
import java.util.List;

public class ActionLogRepositoryImpl implements ActionLogRepository {

    private final ActionLogDbHelper dbHelper;

    public ActionLogRepositoryImpl(Context context) {
        this.dbHelper = new ActionLogDbHelper(context.getApplicationContext());
    }

    @Override
    public long insertLog(ActionLog log) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(Constants.COL_FECHA, log.getFecha());
        values.put(Constants.COL_HORA, log.getHora());
        values.put(Constants.COL_EJE, log.getEje().name());
        values.put(Constants.COL_APLICACION, log.getAplicacion());
        values.put(Constants.COL_ESTADO, log.getEstado());
        values.put(Constants.COL_PICO_RAD_S, log.getPicoRadS());
        return db.insert(Constants.TABLE_ACTION_LOGS, null, values);
    }

    @Override
    public List<ActionLog> getAllLogs() {
        List<ActionLog> logs = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] projection = {
                Constants.COL_ID,
                Constants.COL_FECHA,
                Constants.COL_HORA,
                Constants.COL_EJE,
                Constants.COL_APLICACION,
                Constants.COL_ESTADO,
                Constants.COL_PICO_RAD_S
        };

        try (Cursor cursor = db.query(
                Constants.TABLE_ACTION_LOGS,
                projection,
                null,
                null,
                null,
                null,
                Constants.COL_ID + " DESC"
        )) {
            int idxId = cursor.getColumnIndexOrThrow(Constants.COL_ID);
            int idxFecha = cursor.getColumnIndexOrThrow(Constants.COL_FECHA);
            int idxHora = cursor.getColumnIndexOrThrow(Constants.COL_HORA);
            int idxEje = cursor.getColumnIndexOrThrow(Constants.COL_EJE);
            int idxAplicacion = cursor.getColumnIndexOrThrow(Constants.COL_APLICACION);
            int idxEstado = cursor.getColumnIndexOrThrow(Constants.COL_ESTADO);
            int idxPico = cursor.getColumnIndexOrThrow(Constants.COL_PICO_RAD_S);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idxId);
                String fecha = cursor.getString(idxFecha);
                String hora = cursor.getString(idxHora);
                AxisType eje = parseAxis(cursor.getString(idxEje));
                String aplicacion = cursor.getString(idxAplicacion);
                String estado = cursor.getString(idxEstado);
                float pico = cursor.getFloat(idxPico);

                logs.add(new ActionLog(id, fecha, hora, eje, aplicacion, estado, pico));
            }
        }
        return logs;
    }

    @Override
    public void clearAllLogs() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Constants.TABLE_ACTION_LOGS, null, null);
    }

    @Override
    public int getLogCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        return (int) DatabaseUtils.queryNumEntries(db, Constants.TABLE_ACTION_LOGS);
    }

    private AxisType parseAxis(String raw) {
        if (raw == null) {
            return AxisType.NONE;
        }
        try {
            return AxisType.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return AxisType.NONE;
        }
    }
}
