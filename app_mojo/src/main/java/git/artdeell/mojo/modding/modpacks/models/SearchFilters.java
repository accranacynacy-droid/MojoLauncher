package git.artdeell.mojo.modding.modpacks.models;

import org.jetbrains.annotations.Nullable;

/**
 * Search filters, passed to APIs
 */
public class SearchFilters {
    public enum Type {
        MODPACK,
        MOD,
        RESOURCEPACK,
        SHADER
    }

    public Type type = Type.MODPACK;
    public boolean isModpack;
    public String name;
    @Nullable public String mcVersion;

    public void setType(Type type) {
        this.type = type;
        this.isModpack = type == Type.MODPACK;
    }
}
