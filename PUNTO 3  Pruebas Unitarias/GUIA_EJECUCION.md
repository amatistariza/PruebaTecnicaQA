# Tests Unitarios


**Tests Totales:** 294 pruebas  
**Cobertura:** 88% total | 95% en services (supera el 80% requerido)  
**Estado:** ✅ Todos los niveles completados (Básico, Intermedio, Avanzado, Experto)

---

### Paso 1: Verificar Java
```powershell
java -version
```
**Debe mostrar:** Java 17 o superior

Si no tienes Java 17, descárgalo de: https://adoptium.net/

---

### Paso 2: Ejecutar Jacoco
## Cómo ejecutar

```bash
# Ejecutar todos los tests
./gradlew test

# Ejecutar con reporte de cobertura
./gradlew test jacocoTestReport

# Ver reporte en build/reports/jacoco/html/index.html

# Verificar cobertura mínima (80%)
./gradlew jacocoTestCoverageVerification

# Limpiar y ejecutar tests
./gradlew clean test
```
