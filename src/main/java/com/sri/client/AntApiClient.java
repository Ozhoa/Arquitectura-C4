package com.sri.client;

import com.sri.model.LicenciaResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Cliente ANT con patrón Cache-Aside sobre Redis Cloud.
 *
 * ╔══════════════════════════════════════════════════════════════╗
 *  Patrón de resiliencia para ANT (baja disponibilidad):
 *
 *  1. CACHE-ASIDE: consultar Redis ANTES de llamar a ANT.
 *     Si hay hit → devolver inmediatamente (fuenteDatos=REDIS_CACHE).
 *
 *  2. CIRCUIT BREAKER (Resilience4j):
 *     Si ANT falla 50% de las últimas 5 llamadas → abrir circuito 30s.
 *     Evita saturar un servicio que ya está caído.
 *
 *  3. RETRY: hasta 3 intentos con 2s de espera entre llamadas.
 *
 *  4. FALLBACK: si ANT no responde Y no hay cache →
 *     devolver datos de fallback-cache (TTL 12h) o mensaje de error.
 *
 *  5. WRITE-ON-SUCCESS: solo cachear si ANT respondió correctamente.
 * ╚══════════════════════════════════════════════════════════════╝
 */
@Component
public class AntApiClient {

    private static final Logger log = Logger.getLogger(AntApiClient.class.getName());

    private static final boolean USE_MOCK_DATA = true;

    private static final String CACHE_PREFIX       = "ant:licencia:";
    private static final String FALLBACK_PREFIX    = "ant:fallback:";
    private static final long   CACHE_TTL_SECONDS  = 3600;
    private static final long   FALLBACK_TTL_SEC   = 43200;

    @Value("${ant.base-url}")
    private String antBaseUrl;

    @Value("${ant.citaciones-url}")
    private String citacionesUrl;

    private final RestTemplate restTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    public AntApiClient(RestTemplate restTemplate, RedisTemplate<String, Object> redisTemplate) {
        this.restTemplate = restTemplate;
        this.redisTemplate = redisTemplate;
    }

    /**
     * Consulta puntos de licencia con Cache-Aside + Circuit Breaker.
     * Flujo: Redis hit → retorno; Redis miss → ANT; ANT falla → fallback cache.
     */
    public LicenciaResponse consultarLicencia(String cedula, String placa) {
        String cacheKey    = CACHE_PREFIX + cedula + ":" + placa;
        String fallbackKey = FALLBACK_PREFIX + cedula + ":" + placa;

        // ── 1. Cache-Aside: consultar Redis primero ───────────
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof LicenciaResponse r) {
                r.setDatosDesdeCache(true);
                r.setFuenteDatos("REDIS_CACHE");
                log.info("CACHE HIT para licencia: " + cedula);
                return r;
            }
        } catch (Exception e) {
            log.warning("Redis no disponible para lectura: " + e.getMessage());
            // Continuar con llamada a ANT
        }

        // ── 2. Llamar a ANT con Circuit Breaker ───────────────
        return consultarAntConCircuitBreaker(cedula, placa, cacheKey, fallbackKey);
    }

    @CircuitBreaker(name = "antService", fallbackMethod = "fallbackAnt")
    @Retry(name = "antService")
    public LicenciaResponse consultarAntConCircuitBreaker(
            String cedula, String placa, String cacheKey, String fallbackKey) {

        if (USE_MOCK_DATA) {
            LicenciaResponse mock = mockConsultarAnt(cedula, placa);
            guardarEnCache(cacheKey, fallbackKey, mock);
            return mock;
        }

        try {
            String url = antBaseUrl + citacionesUrl +
                "?ps_tipo_identificacion=CED&ps_identificacion=" + cedula +
                "&ps_placa=" + placa;

            // ANT devuelve HTML — parseamos el HTML de la tabla de citaciones
            String html = restTemplate.getForObject(url, String.class);
            LicenciaResponse response = parseAntHtml(html, cedula, placa);

            // ── 3. Write-on-success: guardar en Redis ─────────
            guardarEnCache(cacheKey, fallbackKey, response);
            response.setFuenteDatos("ANT_LIVE");
            return response;

        } catch (Exception e) {
            log.severe("ANT error: " + e.getMessage());
            throw e; // Resilience4j reintentará
        }
    }

    /**
     * Fallback de Resilience4j — se invoca cuando el circuito está abierto
     * o se agotan los reintentos.
     */
    public LicenciaResponse fallbackAnt(
            String cedula, String placa, String cacheKey, String fallbackKey, Throwable t) {

        log.warning("Circuito ANT abierto/timeout — usando fallback cache. Causa: " + t.getMessage());

        // ── 4. Fallback cache (12 horas) ──────────────────────
        try {
            Object fallback = redisTemplate.opsForValue().get(fallbackKey);
            if (fallback instanceof LicenciaResponse r) {
                r.setDatosDesdeCache(true);
                r.setFuenteDatos("FALLBACK");
                log.info("FALLBACK CACHE HIT para: " + cedula);
                return r;
            }
        } catch (Exception e) {
            log.warning("Fallback cache también falló: " + e.getMessage());
        }

        // Sin datos en ningún cache — devolver respuesta de error controlada
        LicenciaResponse error = new LicenciaResponse();
        error.setCedula(cedula);
        error.setFuenteDatos("ERROR");
        error.setEstadoLicencia("NO_DISPONIBLE");
        error.setFechaConsulta(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        error.setInfracciones(new ArrayList<>());
        return error;
    }

    private void guardarEnCache(String cacheKey, String fallbackKey, LicenciaResponse resp) {
        try {
            redisTemplate.opsForValue().set(cacheKey, resp, Duration.ofSeconds(CACHE_TTL_SECONDS));
            redisTemplate.opsForValue().set(fallbackKey, resp, Duration.ofSeconds(FALLBACK_TTL_SEC));
            log.info("Datos ANT guardados en Redis: " + cacheKey);
        } catch (Exception e) {
            log.warning("No se pudo guardar en Redis: " + e.getMessage());
        }
    }

    /**
     * Parser de la respuesta HTML de la ANT.
     * La página de la ANT devuelve una tabla HTML con las citaciones.
     */
    private LicenciaResponse parseAntHtml(String html, String cedula, String placa) {
        LicenciaResponse resp = new LicenciaResponse();
        resp.setCedula(cedula);
        resp.setFechaConsulta(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        List<LicenciaResponse.Infraccion> infracciones = new ArrayList<>();
        int puntosDescontados = 0;

        // Parsear tabla HTML de la ANT (estructura conocida)
        if (html != null && html.contains("<table")) {
            // Extraer filas de la tabla
            String[] rows = html.split("<tr");
            for (String row : rows) {
                if (row.contains("<td")) {
                    String[] cols = row.split("<td[^>]*>");
                    if (cols.length >= 5) {
                        LicenciaResponse.Infraccion inf = new LicenciaResponse.Infraccion();
                        inf.setFecha(stripHtml(cols.length > 1 ? cols[1] : ""));
                        inf.setDescripcion(stripHtml(cols.length > 2 ? cols[2] : ""));
                        inf.setLugar(stripHtml(cols.length > 3 ? cols[3] : ""));
                        try {
                            int pts = Integer.parseInt(stripHtml(cols.length > 4 ? cols[4] : "0").trim());
                            inf.setPuntosDescontados(pts);
                            puntosDescontados += pts;
                        } catch (NumberFormatException ignored) {}
                        inf.setEstado("NOTIFICADA");
                        infracciones.add(inf);
                    }
                }
            }
        }

        resp.setInfracciones(infracciones);
        resp.setPuntosMaximos(30);
        resp.setPuntosActuales(Math.max(0, 30 - puntosDescontados));
        resp.setEstadoLicencia(resp.getPuntosActuales() > 0 ? "VIGENTE" : "SUSPENDIDA");
        return resp;
    }

    private String stripHtml(String html) {
        return html.replaceAll("<[^>]+>", "").replaceAll("&nbsp;", " ").trim();
    }

    // ── Mock data ─────────────────────────────────────────────

    private LicenciaResponse mockConsultarAnt(String cedula, String placa) {
        LicenciaResponse r = new LicenciaResponse();
        r.setCedula(cedula);
        r.setFechaConsulta(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        r.setDatosDesdeCache(false);
        r.setFuenteDatos("ANT_LIVE");
        r.setPuntosMaximos(30);

        List<LicenciaResponse.Infraccion> infracciones = new ArrayList<>();

        if (cedula.startsWith("17")) {
            // Contribuyente con 2 infracciones
            LicenciaResponse.Infraccion i1 = new LicenciaResponse.Infraccion();
            i1.setFecha("2024-03-15"); i1.setDescripcion("EXCESO DE VELOCIDAD");
            i1.setPuntosDescontados(3); i1.setEstado("PAGADA");
            i1.setLugar("AV. SHYRIS Y PORTUGAL"); i1.setNumeroResolucion("ANT-2024-001234");
            infracciones.add(i1);

            LicenciaResponse.Infraccion i2 = new LicenciaResponse.Infraccion();
            i2.setFecha("2024-07-22"); i2.setDescripcion("NO RESPETAR SEÑAL DE TRANSITO");
            i2.setPuntosDescontados(2); i2.setEstado("NOTIFICADA");
            i2.setLugar("CALLE 10 DE AGOSTO"); i2.setNumeroResolucion("ANT-2024-005678");
            infracciones.add(i2);

            r.setPuntosActuales(25);
        } else {
            // Sin infracciones
            r.setPuntosActuales(30);
        }

        r.setInfracciones(infracciones);
        r.setEstadoLicencia(r.getPuntosActuales() > 0 ? "VIGENTE" : "SUSPENDIDA");
        r.setNombreTitular("Titular de la licencia");
        return r;
    }
}
