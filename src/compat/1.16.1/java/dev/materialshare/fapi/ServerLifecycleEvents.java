package dev.materialshare.fapi;

/**
 * The server starts and stops (through the v0 callbacks of Fabric API). v0 has one start and one stop callback, so
 * SERVER_STARTING and SERVER_STARTED come together after the server is set up, and SERVER_STOPPING then SERVER_STOPPED
 * when it shuts down.
 */
public final class ServerLifecycleEvents {
    public static final Event<ServerStarting> SERVER_STARTING = new Event<>();
    public static final Event<ServerStarted> SERVER_STARTED = new Event<>();
    public static final Event<ServerStopping> SERVER_STOPPING = new Event<>();
    public static final Event<ServerStopped> SERVER_STOPPED = new Event<>();

    static {
        net.fabricmc.fabric.api.event.server.ServerStartCallback.EVENT.register(server -> {
            for (ServerStarting l : SERVER_STARTING.listeners()) {
                l.onServerStarting(server);
            }
            for (ServerStarted l : SERVER_STARTED.listeners()) {
                l.onServerStarted(server);
            }
        });
        net.fabricmc.fabric.api.event.server.ServerStopCallback.EVENT.register(server -> {
            for (ServerStopping l : SERVER_STOPPING.listeners()) {
                l.onServerStopping(server);
            }
            for (ServerStopped l : SERVER_STOPPED.listeners()) {
                l.onServerStopped(server);
            }
        });
    }

    private ServerLifecycleEvents() {
    }

    public interface ServerStarting {
        void onServerStarting(net.minecraft.server.MinecraftServer server);
    }

    public interface ServerStarted {
        void onServerStarted(net.minecraft.server.MinecraftServer server);
    }

    public interface ServerStopping {
        void onServerStopping(net.minecraft.server.MinecraftServer server);
    }

    public interface ServerStopped {
        void onServerStopped(net.minecraft.server.MinecraftServer server);
    }
}
