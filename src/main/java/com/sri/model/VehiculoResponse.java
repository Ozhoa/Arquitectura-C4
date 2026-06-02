package com.sri.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
public class VehiculoResponse implements Serializable {

    @JsonProperty("numeroPlaca")
    private String numeroPlaca;

    @JsonProperty("marca")
    private String marca;

    @JsonProperty("modelo")
    private String modelo;

    @JsonProperty("anio")
    private String anio;

    @JsonProperty("color")
    private String color;

    @JsonProperty("clase")
    private String clase;

    @JsonProperty("tipo")
    private String tipo;

    @JsonProperty("cilindraje")
    private String cilindraje;

    @JsonProperty("combustible")
    private String combustible;

    @JsonProperty("nroPasajeros")
    private Integer nroPasajeros;

    @JsonProperty("propietario")
    private String propietario;

    @JsonProperty("cedulaPropietario")
    private String cedulaPropietario;

    public VehiculoResponse() {}

    public String getNumeroPlaca()          { return numeroPlaca; }
    public void setNumeroPlaca(String v)    { this.numeroPlaca = v; }
    public String getMarca()                { return marca; }
    public void setMarca(String v)          { this.marca = v; }
    public String getModelo()               { return modelo; }
    public void setModelo(String v)         { this.modelo = v; }
    public String getAnio()                 { return anio; }
    public void setAnio(String v)           { this.anio = v; }
    public String getColor()                { return color; }
    public void setColor(String v)          { this.color = v; }
    public String getClase()                { return clase; }
    public void setClase(String v)          { this.clase = v; }
    public String getTipo()                 { return tipo; }
    public void setTipo(String v)           { this.tipo = v; }
    public String getCilindraje()           { return cilindraje; }
    public void setCilindraje(String v)     { this.cilindraje = v; }
    public String getCombustible()          { return combustible; }
    public void setCombustible(String v)    { this.combustible = v; }
    public Integer getNroPasajeros()        { return nroPasajeros; }
    public void setNroPasajeros(Integer v)  { this.nroPasajeros = v; }
    public String getPropietario()          { return propietario; }
    public void setPropietario(String v)    { this.propietario = v; }
    public String getCedulaPropietario()    { return cedulaPropietario; }
    public void setCedulaPropietario(String v){ this.cedulaPropietario = v; }
}
