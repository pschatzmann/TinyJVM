package java.lang;

// A package of classes (java.lang.Package). The VM has no manifests: the version and vendor attributes are null.
/**
 * Information about a package, such as its implementation title, version and vendor.
 */
public class Package {
    private final String name;

    private Package(String name) {
        this.name = name;
    }

    // Called by Class.getPackage (see src/tinyjvm/Builtins.h).
    public static Package of(String name) {
        return new Package(name);
    }

    public String getName() {
        return name;
    }

    public String getImplementationTitle() {
        return null;
    }

    public String getImplementationVersion() {
        return null;
    }

    public String getImplementationVendor() {
        return null;
    }

    public String getSpecificationTitle() {
        return null;
    }

    public String getSpecificationVersion() {
        return null;
    }

    public String getSpecificationVendor() {
        return null;
    }

    public String toString() {
        return "package " + name;
    }
}
