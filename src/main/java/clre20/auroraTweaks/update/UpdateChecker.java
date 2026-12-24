package clre20.auroraTweaks.update;

import clre20.auroraTweaks.AuroraTweaks;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * 向 GitHub Releases 檢查更新。
 * 網路請求在 Bukkit 非同步執行緒池執行；結果快取 10 分鐘，同時多個請求只連線一次；
 * 沒有定時輪詢，只在啟動、管理員登入、執行 version 指令時檢查。
 */
public final class UpdateChecker {

    public static final String REPO = "clre20/AuroraTweaks";
    public static final String RELEASES_URL = "https://github.com/" + REPO + "/releases";
    private static final long CACHE_MS = 10L * 60L * 1000L;

    public enum Status { OUTDATED, UP_TO_DATE, DEV_BUILD, NO_RELEASE, FAILED }

    public record Result(Status status, String current, String latest) {
    }

    private final AuroraTweaks plugin;
    private final String currentVersion;
    private final Object lock = new Object();
    private final List<Consumer<Result>> waiting = new ArrayList<>();
    private Result cached;
    private long cachedAt;
    private boolean inFlight;
    private volatile boolean shutdown;

    public UpdateChecker(AuroraTweaks plugin) {
        this.plugin = plugin;
        this.currentVersion = plugin.getPluginMeta().getVersion();
    }

    public void checkOnStartup() {
        check(r -> {
            switch (r.status()) {
                case OUTDATED -> plugin.getLogger().warning("有新版本 v" + r.latest() + "（目前 v" + r.current() + "）：" + RELEASES_URL);
                case UP_TO_DATE -> plugin.getLogger().info("目前已是最新版本 v" + r.current());
                case DEV_BUILD -> plugin.getLogger().info("目前版本 v" + r.current() + " 比 GitHub 最新版 v" + r.latest() + " 新（開發版）");
                case NO_RELEASE -> plugin.getLogger().info("GitHub 還沒有發布任何版本");
                case FAILED -> plugin.getLogger().warning("檢查更新失敗，請稍後再試");
            }
        });
    }

    /** 取得更新資訊；callback 一定在主執行緒執行。 */
    public void check(Consumer<Result> callback) {
        boolean start;
        Result fresh = null;
        synchronized (lock) {
            if (cached != null && System.currentTimeMillis() - cachedAt < CACHE_MS) {
                fresh = cached;
                start = false;
            } else {
                waiting.add(callback);
                start = !inFlight;
                inFlight = true;
            }
        }
        if (fresh != null) {
            callback.accept(fresh);
        } else if (start) {
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::fetch);
        }
    }

    private void fetch() {
        Result result = request();
        List<Consumer<Result>> callbacks;
        synchronized (lock) {
            cached = result;
            cachedAt = System.currentTimeMillis();
            inFlight = false;
            callbacks = new ArrayList<>(waiting);
            waiting.clear();
        }
        if (shutdown || !plugin.isEnabled()) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            for (Consumer<Result> cb : callbacks) {
                try {
                    cb.accept(result);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "處理更新檢查結果時發生錯誤", e);
                }
            }
        });
    }

    private Result request() {
        try {
            String latest = UpdateLookup.latestNow(REPO, "AuroraTweaks/" + currentVersion);
            if (latest == null) {
                return new Result(Status.NO_RELEASE, currentVersion, null);
            }
            int cmp = UpdateLookup.compare(currentVersion, latest);
            Status status = cmp < 0 ? Status.OUTDATED : cmp > 0 ? Status.DEV_BUILD : Status.UP_TO_DATE;
            return new Result(status, currentVersion, latest);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().fine("檢查更新失敗：" + e.getMessage());
            return new Result(Status.FAILED, currentVersion, null);
        }
    }

    public void shutdown() {
        shutdown = true;
        synchronized (lock) {
            waiting.clear();
        }
    }
}
