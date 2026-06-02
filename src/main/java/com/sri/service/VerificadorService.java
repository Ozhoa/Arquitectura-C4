package com.sri.service;

import com.sri.client.AntApiClient;
import com.sri.client.SriApiClient;
import com.sri.model.ContribuyenteResponse;
import com.sri.model.LicenciaResponse;
import com.sri.model.VehiculoResponse;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.logging.Logger;

/**
 * Servicio de orquestación del flujo de verificación.
 *
 * Responsabilidades:
 * ─ Validar RUC (formato y verificador)
 * ─ Orquestar llamadas a SRI y ANT
 * ─ Aplicar cache con @Cacheable sobre Redis Cloud
 * ─ Verificar que sea persona natural
 */
@Service
public class VerificadorService {

    private static final Logger log = Logger.getLogger(VerificadorService.class.getName());

    private final SriApiClient sriClient;
    private final AntApiClient antClient;

    public VerificadorService(SriApiClient sriClient, AntApiClient antClient) {
        this.sriClient = sriClient;
        this.antClient = antClient;
    }

    /**
     * Valida el formato del RUC de persona natural ecuatoriana.
     * - 13 dígitos
     * - Dígitos 1-2: código de provincia (01-24)
     * - Dígito 3: tipo (0-5 para natural, 6 para público, 9 para jurídica)
     * - Termina en 001
     */
    public boolean validarFormatoRuc(String ruc) {
        if (ruc == null || !ruc.matches("\\d{13}")) return false;
        int provincia = Integer.parseInt(ruc.substring(0, 2));
        if (provincia < 1 || provincia > 24) return false;
        int tercerDigito = Integer.parseInt(ruc.substring(2, 3));
        if (tercerDigito > 5) return false; // Solo persona natural (0-5)
        return ruc.endsWith("001");
    }

    /**
     * Verifica si el RUC existe en el SRI.
     * Cache: contribuyente-cache con TTL de 1 hora.
     */
    @Cacheable(value = "contribuyente-cache", key = "'existe:' + #ruc",
               unless = "#result == false")
    public boolean existeContribuyente(String ruc) {
        log.info("Consultando existencia en SRI: " + ruc);
        return sriClient.existeContribuyente(ruc);
    }

    /**
     * Obtiene datos del contribuyente desde el SRI.
     * Cache: contribuyente-cache con TTL de 1 hora.
     */
    @Cacheable(value = "contribuyente-cache", key = "'datos:' + #ruc")
    public ContribuyenteResponse obtenerContribuyente(String ruc) {
        log.info("Obteniendo contribuyente del SRI: " + ruc);
        return sriClient.obtenerContribuyente(ruc);
    }

    /**
     * Obtiene datos del vehículo por placa.
     * Cache: vehiculo-cache con TTL de 24 horas.
     */
    @Cacheable(value = "vehiculo-cache", key = "#placa.toUpperCase()")
    public VehiculoResponse obtenerVehiculo(String placa) {
        String placaNorm = placa.toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (placaNorm.length() < 6 || placaNorm.length() > 8) {
            throw new IllegalArgumentException("PLACA_INVALIDA");
        }
        log.info("Obteniendo vehículo del SRI: " + placaNorm);
        return sriClient.obtenerVehiculo(placaNorm);
    }

    /**
     * Consulta puntos de licencia en la ANT.
     * Cache-aside implementado en AntApiClient (para control fino del fallback).
     */
    public LicenciaResponse consultarLicencia(String cedula, String placa) {
        log.info("Consultando licencia ANT: cedula=" + cedula + ", placa=" + placa);
        return antClient.consultarLicencia(cedula, placa);
    }

    /**
     * Extrae la cédula del RUC (primeros 10 dígitos).
     */
    public String extraerCedula(String ruc) {
        return ruc != null && ruc.length() >= 10 ? ruc.substring(0, 10) : ruc;
    }
}
