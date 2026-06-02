package com.sri.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sri.model.ContribuyenteResponse;
import com.sri.model.VehiculoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.logging.Logger;

/**
 * Cliente HTTP para las APIs del SRI.
 *
 * Incluye mock data para desarrollo local.
 * En producción, desactivar USE_MOCK_DATA.
 */
@Component
public class SriApiClient {

    private static final Logger log = Logger.getLogger(SriApiClient.class.getName());

    // ── Para desarrollo: usar datos mock cuando SRI no es accesible ──
    private static final boolean USE_MOCK_DATA = true;

    @Value("${sri.base-url}")
    private String baseUrl;

    @Value("${sri.contribuyente-url}")
    private String contribuyenteUrl;

    @Value("${sri.vehiculo-url}")
    private String vehiculoUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public SriApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Verifica si el RUC existe en el SRI.
     * GET /existePorNumeroRuc?numeroRuc={ruc}
     */
    public boolean existeContribuyente(String ruc) {
        if (USE_MOCK_DATA) return mockExisteContribuyente(ruc);
        try {
            String url = baseUrl + contribuyenteUrl + "/existePorNumeroRuc?numeroRuc=" + ruc;
            Boolean result = restTemplate.getForObject(url, Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.severe("Error consultando existencia en SRI: " + e.getMessage());
            throw new RuntimeException("SRI_UNAVAILABLE");
        }
    }

    /**
     * Obtiene los datos completos del contribuyente.
     * GET /obtenerPorNumerosRuc?&ruc={ruc}
     */
    public ContribuyenteResponse obtenerContribuyente(String ruc) {
        if (USE_MOCK_DATA) return mockObtenerContribuyente(ruc);
        try {
            String url = baseUrl + contribuyenteUrl + "/obtenerPorNumerosRuc?&ruc=" + ruc;
            String json = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(json);
            // La API devuelve un array; tomamos el primer elemento
            JsonNode data = root.isArray() ? root.get(0) : root;
            ContribuyenteResponse resp = objectMapper.treeToValue(data, ContribuyenteResponse.class);
            // Determinar si es persona natural (cédula termina en 001 con 13 dígitos)
            boolean esNatural = ruc.length() == 13 && Integer.parseInt(ruc.substring(9, 10)) != 6;
            resp.setEsPersonaNatural(esNatural);
            resp.setTipoPersona(esNatural ? "NATURAL" : "JURIDICA");
            return resp;
        } catch (Exception e) {
            log.severe("Error obteniendo contribuyente del SRI: " + e.getMessage());
            throw new RuntimeException("SRI_DATA_ERROR: " + e.getMessage());
        }
    }

    /**
     * Obtiene datos del vehículo por placa.
     * GET /obtenerPorNumeroPlacaOPorNumeroCampvOPorNumeroCpn?numeroPlacaCampvCpn={placa}
     */
    public VehiculoResponse obtenerVehiculo(String placa) {
        if (USE_MOCK_DATA) return mockObtenerVehiculo(placa);
        try {
            String url = baseUrl + vehiculoUrl +
                "/obtenerPorNumeroPlacaOPorNumeroCampvOPorNumeroCpn?numeroPlacaCampvCpn=" +
                placa.toUpperCase();
            String json = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(json);
            JsonNode data = root.isArray() ? root.get(0) : root;
            return objectMapper.treeToValue(data, VehiculoResponse.class);
        } catch (Exception e) {
            log.severe("Error obteniendo vehículo del SRI: " + e.getMessage());
            throw new RuntimeException("VEHICULO_NOT_FOUND");
        }
    }

    // ── Mock data para desarrollo ─────────────────────────────

    private boolean mockExisteContribuyente(String ruc) {
        // Simular: RUC válido si tiene 13 dígitos y termina en 001
        return ruc != null && ruc.length() == 13 && ruc.endsWith("001");
    }

    private ContribuyenteResponse mockObtenerContribuyente(String ruc) {
        ContribuyenteResponse r = new ContribuyenteResponse();
        r.setNumeroRuc(ruc);
        String cedula = ruc.substring(0, 10);

        // Simular distintos contribuyentes por cédula
        if (cedula.startsWith("17")) {
            r.setRazonSocial("ANA SOFIA GARCIA TORRES");
            r.setNombreComercial("ANA GARCIA");
        } else if (cedula.startsWith("09")) {
            r.setRazonSocial("CARLOS ANDRES PEREZ MOLINA");
            r.setNombreComercial("CARLOS PEREZ");
        } else {
            r.setRazonSocial("MARIA ELENA LOPEZ VEGA");
            r.setNombreComercial("MARIA LOPEZ");
        }

        r.setEstadoContribuyente("ACTIVO");
        r.setTipoContribuyente("NATURAL");
        r.setTipoPersona("NATURAL");
        r.setEsPersonaNatural(true);
        return r;
    }

    private VehiculoResponse mockObtenerVehiculo(String placa) {
        VehiculoResponse v = new VehiculoResponse();
        v.setNumeroPlaca(placa.toUpperCase());

        // Simular distintos vehículos por placa
        String p = placa.toUpperCase();
        if (p.startsWith("A")) {
            v.setMarca("TOYOTA"); v.setModelo("COROLLA"); v.setAnio("2020");
            v.setColor("BLANCO"); v.setClase("AUTOMOVIL"); v.setTipo("SEDAN");
            v.setCilindraje("1800CC"); v.setCombustible("GASOLINA"); v.setNroPasajeros(5);
        } else if (p.startsWith("P")) {
            v.setMarca("CHEVROLET"); v.setModelo("D-MAX"); v.setAnio("2019");
            v.setColor("NEGRO"); v.setClase("CAMIONETA"); v.setTipo("DOBLE CABINA");
            v.setCilindraje("2400CC"); v.setCombustible("DIESEL"); v.setNroPasajeros(5);
        } else {
            v.setMarca("HYUNDAI"); v.setModelo("TUCSON"); v.setAnio("2021");
            v.setColor("GRIS"); v.setClase("AUTOMOVIL"); v.setTipo("SUV");
            v.setCilindraje("2000CC"); v.setCombustible("GASOLINA"); v.setNroPasajeros(5);
        }
        return v;
    }
}
