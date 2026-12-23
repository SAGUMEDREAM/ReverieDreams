package cc.thonly.reverie_dreams.world.gensokyo.data;

/** Marks the dedicated distant-terrain worker without loading game registries
 * or initializing map resources when the scheduler starts. */
public final class GensokyoLodWorker extends Thread {
    public GensokyoLodWorker(Runnable task) {
        super(task, "reverie-gensokyo-lod");
        setDaemon(true);
        setPriority(Thread.MIN_PRIORITY);
    }
}
