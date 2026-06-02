# SRI Verificador - ejecución del programa

Este paquete deja el proyecto Java con estructura Maven estándar y dos puntos de ejecución:

## 1. Main de demostración en consola

Sirve para ver una ejecución simulada sin levantar el servidor ni consultar APIs externas.

```bash
mvn -q exec:java -Dexec.mainClass=com.sri.Main
```

Clase principal:

```text
src/main/java/com/sri/Main.java
```

## 2. Main real de Spring Boot

Levanta el backend REST en `http://localhost:8080/api`.

```bash
mvn spring-boot:run
```

Clase principal:

```text
src/main/java/com/sri/SriVerificadorApplication.java
```

Al iniciar, imprime en consola las rutas principales:

```text
Backend/API: http://localhost:8080/api
Health:      http://localhost:8080/api/verificador/health
```

## Endpoints principales

```text
GET /api/verificador/health
GET /api/verificador/contribuyente/existe?ruc=0102030405001
GET /api/verificador/contribuyente/datos?ruc=0102030405001
GET /api/verificador/vehiculo?placa=ABC1234
GET /api/verificador/licencia?cedula=0102030405&placa=ABC1234
GET /api/verificador/flujo-completo?ruc=0102030405001&placa=ABC1234
```

## Nota

Para la ejecución real del backend se requiere Java 17 y Maven instalados. Redis está configurado por defecto en `localhost:6379`; si no lo tienes instalado, puedes configurar las variables de entorno correspondientes o ajustar `application.yml`.
