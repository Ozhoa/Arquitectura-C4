package com.sri.model;

import java.io.Serializable;
import java.util.List;

public class LicenciaResponse implements Serializable {

    private String cedula;
    private String nombreTitular;
    private int puntosActuales;
    private int puntosMaximos;
    private String estadoLicencia;
    private List<Infraccion> infracciones;
    private boolean datosDesdeCache;
    private String fechaConsulta;
    /** "ANT_LIVE" | "REDIS_CACHE" | "FALLBACK" */
    private String fuenteDatos;

    public LicenciaResponse() {}

    public String getCedula()                      { return cedula; }
    public void setCedula(String v)                { this.cedula = v; }
    public String getNombreTitular()               { return nombreTitular; }
    public void setNombreTitular(String v)         { this.nombreTitular = v; }
    public int getPuntosActuales()                 { return puntosActuales; }
    public void setPuntosActuales(int v)           { this.puntosActuales = v; }
    public int getPuntosMaximos()                  { return puntosMaximos; }
    public void setPuntosMaximos(int v)            { this.puntosMaximos = v; }
    public String getEstadoLicencia()              { return estadoLicencia; }
    public void setEstadoLicencia(String v)        { this.estadoLicencia = v; }
    public List<Infraccion> getInfracciones()      { return infracciones; }
    public void setInfracciones(List<Infraccion> v){ this.infracciones = v; }
    public boolean isDatosDesdeCache()             { return datosDesdeCache; }
    public void setDatosDesdeCache(boolean v)      { this.datosDesdeCache = v; }
    public String getFechaConsulta()               { return fechaConsulta; }
    public void setFechaConsulta(String v)         { this.fechaConsulta = v; }
    public String getFuenteDatos()                 { return fuenteDatos; }
    public void setFuenteDatos(String v)           { this.fuenteDatos = v; }

    public static class Infraccion implements Serializable {
        private String fecha;
        private String descripcion;
        private int puntosDescontados;
        private String estado;
        private String numeroResolucion;
        private String lugar;

        public Infraccion() {}

        public String getFecha()                   { return fecha; }
        public void setFecha(String v)             { this.fecha = v; }
        public String getDescripcion()             { return descripcion; }
        public void setDescripcion(String v)       { this.descripcion = v; }
        public int getPuntosDescontados()          { return puntosDescontados; }
        public void setPuntosDescontados(int v)    { this.puntosDescontados = v; }
        public String getEstado()                  { return estado; }
        public void setEstado(String v)            { this.estado = v; }
        public String getNumeroResolucion()        { return numeroResolucion; }
        public void setNumeroResolucion(String v)  { this.numeroResolucion = v; }
        public String getLugar()                   { return lugar; }
        public void setLugar(String v)             { this.lugar = v; }
    }
}
