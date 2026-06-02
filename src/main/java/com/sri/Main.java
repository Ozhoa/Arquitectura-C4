package com.sri;

import com.sri.model.ApiResponse;
import com.sri.model.ContribuyenteResponse;
import com.sri.model.LicenciaResponse;
import com.sri.model.VehiculoResponse;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Main de demostración para ver la ejecución lógica del programa sin levantar el servidor.
 *
 * Ejecución sugerida:
 *   mvn -q exec:java -Dexec.mainClass=com.sri.Main
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println(" DEMO - SRI Verificador de Contribuyentes");
        System.out.println("====================================================");

        ContribuyenteResponse contribuyente = crearContribuyenteDemo();
        VehiculoResponse vehiculo = crearVehiculoDemo();
        LicenciaResponse licencia = crearLicenciaDemo();

        ApiResponse<Map<String, Object>> respuesta = ApiResponse.ok(
                Map.of(
                        "contribuyente", contribuyente,
                        "vehiculo", vehiculo,
                        "licencia", licencia
                ),
                "Consulta completa simulada correctamente"
        );

        imprimirResultado(respuesta, contribuyente, vehiculo, licencia);
    }

    private static ContribuyenteResponse crearContribuyenteDemo() {
        ContribuyenteResponse c = new ContribuyenteResponse();
        c.setNumeroRuc("0102030405001");
        c.setRazonSocial("JUAN CARLOS PEREZ LOPEZ");
        c.setNombreComercial("Servicios Técnicos Pérez");
        c.setEstadoContribuyente("ACTIVO");
        c.setTipoContribuyente("PERSONA NATURAL");
        c.setTipoPersona("NATURAL");
        c.setEsPersonaNatural(true);
        return c;
    }

    private static VehiculoResponse crearVehiculoDemo() {
        VehiculoResponse v = new VehiculoResponse();
        v.setNumeroPlaca("ABC1234");
        v.setMarca("TOYOTA");
        v.setModelo("COROLLA");
        v.setAnio("2021");
        v.setColor("BLANCO");
        v.setClase("AUTOMOVIL");
        v.setTipo("SEDAN");
        v.setPropietario("JUAN CARLOS PEREZ LOPEZ");
        v.setCedulaPropietario("0102030405");
        return v;
    }

    private static LicenciaResponse crearLicenciaDemo() {
        LicenciaResponse licencia = new LicenciaResponse();
        licencia.setCedula("0102030405");
        licencia.setNombreTitular("JUAN CARLOS PEREZ LOPEZ");
        licencia.setPuntosActuales(28);
        licencia.setPuntosMaximos(30);
        licencia.setEstadoLicencia("VIGENTE");
        licencia.setDatosDesdeCache(false);
        licencia.setFuenteDatos("DEMO_LOCAL");
        licencia.setFechaConsulta(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        licencia.setInfracciones(List.of());
        return licencia;
    }

    private static void imprimirResultado(
            ApiResponse<Map<String, Object>> respuesta,
            ContribuyenteResponse c,
            VehiculoResponse v,
            LicenciaResponse l
    ) {
        System.out.println("Estado de respuesta: " + (respuesta.isSuccess() ? "OK" : "ERROR"));
        System.out.println("Mensaje: " + respuesta.getMessage());
        System.out.println();

        System.out.println("1. Contribuyente");
        System.out.println("   RUC: " + c.getNumeroRuc());
        System.out.println("   Razón social: " + c.getRazonSocial());
        System.out.println("   Estado: " + c.getEstadoContribuyente());
        System.out.println("   Persona natural: " + (c.isEsPersonaNatural() ? "Sí" : "No"));
        System.out.println();

        System.out.println("2. Vehículo");
        System.out.println("   Placa: " + v.getNumeroPlaca());
        System.out.println("   Marca/modelo: " + v.getMarca() + " " + v.getModelo());
        System.out.println("   Año: " + v.getAnio());
        System.out.println("   Propietario: " + v.getPropietario());
        System.out.println();

        System.out.println("3. Licencia");
        System.out.println("   Titular: " + l.getNombreTitular());
        System.out.println("   Puntos: " + l.getPuntosActuales() + "/" + l.getPuntosMaximos());
        System.out.println("   Estado: " + l.getEstadoLicencia());
        System.out.println("   Fuente de datos: " + l.getFuenteDatos());
        System.out.println();

        System.out.println("Ejecución de demostración finalizada.");
        System.out.println("Para levantar la API real usa: mvn spring-boot:run");
    }
}
