package me.tuanzi.gacha;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerGachaState {
    private final UUID uuid;
    // 抽卡历史记录列表（无上限）
    private final List<GachaHistoryEntry> history = new ArrayList<>();
    // 常驻池保底计数器
    private int normalLegendaryCounter = 0;
    private int normalEpicCounter = 0;
    // 限定池保底计数器（全局限定池共享）
    private int sakuraLegendaryCounter = 0;
    private int sakuraEpicCounter = 0;
    // 定轨数据存储 (poolId -> FateAnchor)
    private java.util.Map<String, FateAnchor> fateAnchors = new java.util.HashMap<>();

    // 内存脏标记与修订号，transient 避免序列化入 JSON
    private transient boolean isDirty = false;
    private transient long dirtyRevision = 0L;
    private transient long savedRevision = 0L;

    public PlayerGachaState(UUID uuid) {
        this.uuid = uuid;
    }

    private void markDirtyLocked() {
        this.isDirty = true;
        this.dirtyRevision++;
    }

    public synchronized java.util.Map<String, FateAnchor> getFateAnchors() {
        if (this.fateAnchors == null) {
            this.fateAnchors = new java.util.HashMap<>();
        }
        return this.fateAnchors;
    }

    public String getFateKey(String poolId, String rarity) {
        return poolId + "_" + rarity.toLowerCase();
    }

    public synchronized FateAnchor getFateAnchor(String poolId, String rarity) {
        return getFateAnchors().get(getFateKey(poolId, rarity));
    }

    public void setFateAnchor(String poolId, String rarity, String targetItemId) {
        setFateAnchor(poolId, rarity, targetItemId, false);
    }

    public void setFateAnchor(String poolId, String rarity, String targetItemId, boolean alwaysTrack) {
        synchronized (this) {
            java.util.Map<String, FateAnchor> anchors = getFateAnchors();
            String key = getFateKey(poolId, rarity);
            if (targetItemId == null) {
                anchors.remove(key);
                me.tuanzi.util.ModLog.debug("清除定轨目标: player=" + uuid + ", key=" + key);
            } else {
                boolean effectiveAlwaysTrack = alwaysTrack && GachaLogic.supportsAlwaysTrack(rarity);
                FateAnchor anchor = anchors.computeIfAbsent(key, k -> new FateAnchor());
                anchor.setTargetItemId(targetItemId);
                anchor.setFateValue(0);
                anchor.setAlwaysTrack(effectiveAlwaysTrack);
                me.tuanzi.util.ModLog.debug("设置定轨目标: player=" + uuid + ", key=" + key + ", target=" + targetItemId + ", alwaysTrack=" + effectiveAlwaysTrack);
            }
            markDirtyLocked();
        }
        // 在释放 state 锁之后再执行磁盘写盘，防止锁顺序反转
        PlayerGachaManager.saveStateSafe(this);
    }

    public UUID getUuid() {
        return uuid;
    }

    public synchronized int getNormalLegendaryCounter() {
        return normalLegendaryCounter;
    }

    public synchronized void setNormalLegendaryCounter(int normalLegendaryCounter) {
        this.normalLegendaryCounter = normalLegendaryCounter;
        markDirtyLocked();
    }

    public synchronized int getNormalEpicCounter() {
        return normalEpicCounter;
    }

    public synchronized void setNormalEpicCounter(int normalEpicCounter) {
        this.normalEpicCounter = normalEpicCounter;
        markDirtyLocked();
    }

    public synchronized int getSakuraLegendaryCounter() {
        return sakuraLegendaryCounter;
    }

    public synchronized void setSakuraLegendaryCounter(int sakuraLegendaryCounter) {
        this.sakuraLegendaryCounter = sakuraLegendaryCounter;
        markDirtyLocked();
    }

    public synchronized int getSakuraEpicCounter() {
        return sakuraEpicCounter;
    }

    public synchronized void setSakuraEpicCounter(int sakuraEpicCounter) {
        this.sakuraEpicCounter = sakuraEpicCounter;
        markDirtyLocked();
    }

    public synchronized List<GachaHistoryEntry> getHistory() {
        return history;
    }

    public synchronized void addHistoryEntry(GachaHistoryEntry entry) {
        this.history.add(entry);
        markDirtyLocked();
    }

    public synchronized boolean isDirty() {
        return isDirty;
    }

    public synchronized void setDirty(boolean dirty) {
        if (dirty) {
            markDirtyLocked();
        } else {
            this.isDirty = false;
            this.savedRevision = this.dirtyRevision;
        }
    }

    public synchronized long getDirtyRevision() {
        return dirtyRevision;
    }

    public synchronized boolean clearDirtyIfRevisionMatches(long expectedRevision) {
        if (this.dirtyRevision == expectedRevision) {
            this.savedRevision = expectedRevision;
            this.isDirty = false;
            return true;
        }
        return false;
    }

    public static class FateAnchor {
        private String targetItemId;
        private int fateValue = 0;
        private boolean alwaysTrack = false;

        public FateAnchor() {
        }

        public String getTargetItemId() {
            return targetItemId;
        }

        public void setTargetItemId(String targetItemId) {
            this.targetItemId = targetItemId;
        }

        public int getFateValue() {
            return fateValue;
        }

        public void setFateValue(int fateValue) {
            this.fateValue = fateValue;
        }

        public boolean isAlwaysTrack() {
            return alwaysTrack;
        }

        public void setAlwaysTrack(boolean alwaysTrack) {
            this.alwaysTrack = alwaysTrack;
        }
    }
}
