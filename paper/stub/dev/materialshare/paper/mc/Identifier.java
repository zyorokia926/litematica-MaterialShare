package dev.materialshare.paper.mc;

/** Stands in for Minecraft's resource names in the Paper plugin: "namespace:path", also the plugin channel name. */
public final class Identifier {
    private final String namespace;
    private final String path;

    public Identifier(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    public String getNamespace() {
        return namespace;
    }

    public String getPath() {
        return path;
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Identifier i && i.namespace.equals(namespace) && i.path.equals(path);
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }
}
