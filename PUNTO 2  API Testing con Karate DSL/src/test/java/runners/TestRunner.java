package runners;

import com.intuit.karate.junit5.Karate;

/**
 * Test Runner para ejecutar todos los tests de Karate
 * Esta clase utiliza JUnit 5 para ejecutar los feature files
 */
public class TestRunner {

    /**
     * Ejecuta todos los feature files en el paquete 'features'
     * Esto generará un reporte consolidado con todos los escenarios
     * @return Karate test
     */
    @Karate.Test
    Karate testAll() {
        return Karate.run("classpath:features").relativeTo(getClass());
    }
}
