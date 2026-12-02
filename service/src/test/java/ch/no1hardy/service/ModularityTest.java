package ch.no1hardy.service;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;
import org.springframework.modulith.docs.Documenter.DiagramOptions;
import org.springframework.modulith.docs.Documenter.DiagramOptions.ElementsWithoutRelationships;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.fail;

class ModularityTest {
    private static final Path COMMITTED_DIAGRAM = Path.of("docs/modules/components.puml");

    private static final ApplicationModules MODULES = ApplicationModules.of(ServiceApplication.class);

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
