package com.espe.girocontrol.domain.model;

public class ActionLog {

    private final long id;
    private final String fecha;
    private final String hora;
    private final AxisType eje;
    private final String aplicacion;
    private final String estado;
    private final float picoRadS;

    public ActionLog(long id, String fecha, String hora, AxisType eje, String aplicacion, String estado, float picoRadS) {
        this.id = id;
        this.fecha = fecha;
        this.hora = hora;
        this.eje = eje;
        this.aplicacion = aplicacion;
        this.estado = estado;
        this.picoRadS = picoRadS;
    }

    public ActionLog(String fecha, String hora, AxisType eje, String aplicacion, String estado, float picoRadS) {
        this(0L, fecha, hora, eje, aplicacion, estado, picoRadS);
    }

    public long getId() {
        return id;
    }

    public String getFecha() {
        return fecha;
    }

    public String getHora() {
        return hora;
    }

    public AxisType getEje() {
        return eje;
    }

    public String getAplicacion() {
        return aplicacion;
    }

    public String getEstado() {
        return estado;
    }

    public float getPicoRadS() {
        return picoRadS;
    }
}
