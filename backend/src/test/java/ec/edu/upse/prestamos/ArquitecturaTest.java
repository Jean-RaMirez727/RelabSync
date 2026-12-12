package ec.edu.upse.prestamos;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hace cumplir la arquitectura hexagonal / Functional Core:
 * el núcleo (domain, application, ports) no puede importar infraestructura ni a los adaptadores.
 * Prueba sin framework: solo lee el código fuente.
 */
class ArquitecturaTest {

    private static final Path RAIZ = Path.of("src/main/java/ec/edu/upse/prestamos");
    private static final List<String> PROHIBIDOS = List.of(
            "import org.springframework",
            "import jakarta.persistence",
            "import jakarta.servlet",
            "import ec.edu.upse.prestamos.adapters");

    @Test
    void elNucleoNoDependeDeInfraestructuraNiDeAdaptadores() throws IOException {
        for (String capa : List.of("domain", "application", "ports")) {
            try (Stream<Path> archivos = Files.walk(RAIZ.resolve(capa))) {
                List<String> violaciones = archivos
                        .filter(p -> p.toString().endsWith(".java"))
                        .flatMap(ArquitecturaTest::violacionesEn)
                        .toList();
                assertTrue(violaciones.isEmpty(), "Dependencias prohibidas en " + capa + ": " + violaciones);
            }
        }
    }

    @Test
    void elDominioNoConsultaLaHoraDelSistema() throws IOException {
        try (Stream<Path> archivos = Files.walk(RAIZ.resolve("domain"))) {
            List<Path> conNow = archivos
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> leer(p).contains(".now("))
                    .toList();
            assertTrue(conNow.isEmpty(), "El dominio debe recibir 'ahora' como parámetro: " + conNow);
        }
    }

    private static Stream<String> violacionesEn(Path archivo) {
        return leer(archivo).lines()
                .filter(linea -> PROHIBIDOS.stream().anyMatch(linea.trim()::startsWith))
                .map(linea -> archivo.getFileName() + " -> " + linea.trim());
    }

    private static String leer(Path p) {
        try {
            return Files.readString(p);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
