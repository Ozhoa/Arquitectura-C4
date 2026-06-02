package com.sri.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ContribuyenteResponse implements Serializable {

    @JsonProperty("numeroRuc")
    private String numeroRuc;

    @JsonProperty("nombreComercial")
    private String nombreComercial;

    @JsonProperty("razonSocial")
    private String razonSocial;

    @JsonProperty("estadoContribuyenteRuc")
    private String estadoContribuyente;

    @JsonProperty("tipoContribuyente")
    private String tipoContribuyente;

    @JsonProperty("actividadesEconomicas")
    private Object actividadesEconomicas;

    @JsonProperty("establecimientos")
    private Object establecimientos;

    private String tipoPersona;
    private boolean esPersonaNatural;

    public ContribuyenteResponse() {}

    public String getNumeroRuc()                { return numeroRuc; }
    public void setNumeroRuc(String v)          { this.numeroRuc = v; }
    public String getNombreComercial()          { return nombreComercial; }
    public void setNombreComercial(String v)    { this.nombreComercial = v; }
    public String getRazonSocial()              { return razonSocial; }
    public void setRazonSocial(String v)        { this.razonSocial = v; }
    public String getEstadoContribuyente()      { return estadoContribuyente; }
    public void setEstadoContribuyente(String v){ this.estadoContribuyente = v; }
    public String getTipoContribuyente()        { return tipoContribuyente; }
    public void setTipoContribuyente(String v)  { this.tipoContribuyente = v; }
    public Object getActividadesEconomicas()    { return actividadesEconomicas; }
    public void setActividadesEconomicas(Object v){ this.actividadesEconomicas = v; }
    public Object getEstablecimientos()         { return establecimientos; }
    public void setEstablecimientos(Object v)   { this.establecimientos = v; }
    public String getTipoPersona()              { return tipoPersona; }
    public void setTipoPersona(String v)        { this.tipoPersona = v; }
    public boolean isEsPersonaNatural()         { return esPersonaNatural; }
    public void setEsPersonaNatural(boolean v)  { this.esPersonaNatural = v; }
}
