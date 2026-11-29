package ch.no1hardy.service;

import com.tngtech.archunit.core.domain.JavaClass;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;
import org.springframework.modulith.docs.Documenter.DiagramOptions;
import org.springframework.modulith.docs.Documenter.DiagramOptions.ElementsWithoutRelationships;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;

class ModularityTest {
    /**
     * The old layer packages, which are being drained into modules. Each module ticket removes the packages it
     * empties, until the list and this mechanism are deleted.
     */
    private static final List<String> LAYER_PACKAGES = List.of(
            "config", "controller", "exception", "front", "mapper", "model", "provider", "service", "storage"
    );

    private static final Path COMMITTED_DIAGRAM = Path.of("docs/modules/components.puml");

    private static final ApplicationModules MODULES = ApplicationModules.of(
            ServiceApplication.class, JavaClass.Predicates.resideInAnyPackage(
                    LAYER_PACKAGES.stream().map(name -> "ch.no1hardy.service." + name + "..").toArray(String[]::new)
            )
    );

    @Test
    void modulesRespectTheirBoundaries() {
        MODULES.verify();
    }

    /**
     * On a mismatch the committed diagram is overwritten with the current one, so the change shows up in the diff
     * and the next run passes.
     */
    @Test
    void committedModuleDiagramIsUpToDate() throws IOException {
        Path outputFolder = Files.createTempDirectory("modulith-docs");
        new Documenter(MODULES, Documenter.Options.defaults().withOutputFolder(outputFolder.toString()))
                .writeModulesAsPlantUml(
                        DiagramOptions.defaults()
                                .withElementsWithoutRelationships(ElementsWithoutRelationships.VISIBLE)
                );
        String current = Files.readString(outputFolder.resolve(COMMITTED_DIAGRAM.getFileName()));

        String committed = Files.exists(COMMITTED_DIAGRAM) ? Files.readString(COMMITTED_DIAGRAM) : null;
        if (!current.equals(committed)) {
            Files.createDirectories(COMMITTED_DIAGRAM.getParent());
            Files.writeString(COMMITTED_DIAGRAM, current);
            fail(
                    "The module diagram was out of date and has been rewritten at service/" + COMMITTED_DIAGRAM +
                            ". Commit it."
            );
        }
    }
}
