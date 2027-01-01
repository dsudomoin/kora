package io.koraframework.kora.app.ksp

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class SourceOrderTest : AbstractKoraAppProcessorTest() {
    @Test
    fun testGeneratedGraphDoesNotDependOnSourceOrder() {
        val application = """
            @KoraApp
            interface ExampleApplication {
                @Root
                fun root(all: All<TestInterface>): Any = all
            }
            """
        val sources = listOf(
            "interface TestInterface",
            "@Component\nclass TestClass1 : TestInterface",
            "@Component\nclass TestClass2 : TestInterface",
            "class ModuleClass1 : TestInterface",
            "class ModuleClass2 : TestInterface",
            "@Module\ninterface TestModule1 { fun module1() = ModuleClass1() }",
            "@Module\ninterface TestModule2 { fun module2() = ModuleClass2() }",
        )

        val graph = generateGraph(application, sources)

        assertThat(generateGraph(application, sources.reversed())).isEqualTo(graph)
    }

    private fun generateGraph(application: String, sources: List<String>): String {
        compile(application, *sources.toTypedArray())
        return Files.readString(Path.of("build/in-test-generated-ksp/sources", testPackage().replace('.', '/'), "ExampleApplicationGraph.kt"))
    }
}
