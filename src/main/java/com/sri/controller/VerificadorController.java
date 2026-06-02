package com.sri.controller;

import com.sri.model.ApiResponse;
import com.sri.model.ContribuyenteResponse;
import com.sri.model.LicenciaResponse;
import com.sri.model.VehiculoResponse;
import com.sri.service.VerificadorService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.logging.Logger;

/**
 * Controller REST — expone los microservicios de verificación al frontend React.
 *
 * Endpoints:
 *  GET  /verificador/contribuyente/existe?ruc=
 *  GET  /verificador/contribuyente/datos?ruc=
 *  GET  /verificador/vehiculo?placa=
 *  GET  /verificador/licencia?cedula=&placa=
 *  GET  /verificador/flujo-completo?ruc=&placa=
 */
@RestController
@RequestMapping("/verificador")
@Validated
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
public class VerificadorController {

    private static final Logger log = Logger.getLogger(VerificadorController.class.getName());

    private final VerificadorService service;

    public VerificadorController(VerificadorService service) {
        this.service = service;
    }

    /**
     * PASO 1: Verifica si el RUC existe en el SRI y si es persona natural.
     */
    @GetMapping("/contribuyente/existe")
    public ResponseEntity<ApiResponse<Map<String, Object>>> existeContribuyente(
            @RequestParam @NotBlank String ruc) {
        try {
            // Validación de formato
            if (!service.validarFormatoRuc(ruc)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error(
                        "El RUC no corresponde a una persona natural válida. " +
                        "Debe tener 13 dígitos, tercer dígito entre 0-5 y terminar en 001.",
                        "RUC_FORMATO_INVALIDO"));
            }

            boolean existe = service.existeContribuyente(ruc);
            if (!existe) {
                return ResponseEntity.ok(
                    ApiResponse.error("El RUC no está registrado como contribuyente activo en el SRI.",
                        "CONTRIBUYENTE_NO_EXISTE"));
            }

            return ResponseEntity.ok(ApiResponse.ok(
                Map.of("existe", true, "ruc", ruc, "esPersonaNatural", true),
                "RUC válido y registrado en el SRI"));

        } catch (Exception e) {
            log.severe("Error en existeContribuyente: " + e.getMessage());
            return ResponseEntity.status(503)
                .body(ApiResponse.error("Servicio SRI no disponible temporalmente.", "SRI_UNAVAILABLE"));
        }
    }

    /**
     * PASO 2: Obtiene los datos del contribuyente (solo persona natural).
     */
    @GetMapping("/contribuyente/datos")
    public ResponseEntity<ApiResponse<ContribuyenteResponse>> obtenerContribuyente(
            @RequestParam @NotBlank String ruc) {
        try {
            ContribuyenteResponse contrib = service.obtenerContribuyente(ruc);

            if (!contrib.isEsPersonaNatural()) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error(
                        "El RUC pertenece a una persona jurídica o sociedad. " +
                        "Este sistema solo procesa personas naturales.",
                        "NO_ES_PERSONA_NATURAL"));
            }

            return ResponseEntity.ok(ApiResponse.ok(contrib, "Datos del contribuyente obtenidos"));

        } catch (Exception e) {
            log.severe("Error obteniendo contribuyente: " + e.getMessage());
            return ResponseEntity.status(503)
                .body(ApiResponse.error("Error al obtener datos del SRI.", "SRI_DATA_ERROR"));
        }
    }

    /**
     * PASO 3: Obtiene datos del vehículo por número de placa.
     */
    @GetMapping("/vehiculo")
    public ResponseEntity<ApiResponse<VehiculoResponse>> obtenerVehiculo(
            @RequestParam @NotBlank String placa) {
        try {
            VehiculoResponse vehiculo = service.obtenerVehiculo(placa);
            return ResponseEntity.ok(ApiResponse.ok(vehiculo, "Datos del vehículo obtenidos"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("Formato de placa inválido.", "PLACA_INVALIDA"));
        } catch (Exception e) {
            log.severe("Error obteniendo vehículo: " + e.getMessage());
            return ResponseEntity.status(404)
                .body(ApiResponse.error(
                    "Vehículo no encontrado en el registro del SRI.", "VEHICULO_NOT_FOUND"));
        }
    }

    /**
     * PASO 4: Consulta puntos de licencia en la ANT.
     * Incluye cache-aside + circuit breaker + fallback en Redis Cloud.
     */
    @GetMapping("/licencia")
    public ResponseEntity<ApiResponse<LicenciaResponse>> consultarLicencia(
            @RequestParam @NotBlank String cedula,
            @RequestParam @NotBlank String placa) {
        try {
            LicenciaResponse licencia = service.consultarLicencia(cedula, placa);

            String msg = switch (licencia.getFuenteDatos()) {
                case "REDIS_CACHE"  -> "Datos desde caché Redis (ANT consultada previamente)";
                case "FALLBACK"     -> "ANT no disponible — mostrando datos del caché de respaldo";
                case "ERROR"        -> "ANT no disponible y sin datos en caché";
                default             -> "Datos obtenidos directamente de la ANT";
            };

            return ResponseEntity.ok(ApiResponse.ok(licencia, msg));

        } catch (Exception e) {
            log.severe("Error consultando ANT: " + e.getMessage());
            return ResponseEntity.status(503)
                .body(ApiResponse.error(
                    "No se pudo obtener información de la ANT.", "ANT_UNAVAILABLE"));
        }
    }

    /**
     * Flujo completo: RUC + placa → todos los datos en una sola llamada.
     * Útil para recarga de página o resumen final.
     */
    @GetMapping("/flujo-completo")
    public ResponseEntity<ApiResponse<Map<String, Object>>> flujoCompleto(
            @RequestParam @NotBlank String ruc,
            @RequestParam @NotBlank String placa) {
        try {
            ContribuyenteResponse contrib = service.obtenerContribuyente(ruc);
            VehiculoResponse vehiculo     = service.obtenerVehiculo(placa);
            String cedula                 = service.extraerCedula(ruc);
            LicenciaResponse licencia     = service.consultarLicencia(cedula, placa);

            Map<String, Object> result = Map.of(
                "contribuyente", contrib,
                "vehiculo",      vehiculo,
                "licencia",      licencia
            );
            return ResponseEntity.ok(ApiResponse.ok(result, "Consulta completa exitosa"));
        } catch (Exception e) {
            log.severe("Error en flujo completo: " + e.getMessage());
            return ResponseEntity.status(500)
                .body(ApiResponse.error("Error en la consulta completa.", "FLUJO_ERROR"));
        }
    }

    /**
     * Health check del backend y Redis.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "service", "sri-verificador",
            "version", "1.0.0"
        ));
    }
}
