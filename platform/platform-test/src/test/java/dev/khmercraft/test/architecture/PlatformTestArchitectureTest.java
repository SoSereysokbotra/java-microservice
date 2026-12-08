package dev.khmercraft.test.architecture;

class PlatformTestArchitectureTest extends ArchUnitBaseTest {

    @Override
    protected String servicePackage() {
        return "dev.khmercraft.test.archsample";
    }

    @Override
    protected boolean includeTestClasses() {
        return true;
    }
}
