package com.khaoskrew.khaosnexus.gate;

import com.khaoskrew.khaosnexus.KhaosNexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * One counter for the whole server, stored on the overworld, so a Minecraft day
 * allows only the configured number of natural gates no matter the dimension.
 */
public final class GateSpawnData extends SavedData {
    public static final String ID = KhaosNexus.MODID + "_gate_spawns";

    private long day = Long.MIN_VALUE;
    private int spawned;
    private long lastSpawnGameTime;
    private boolean hasLastE;
    private int lastEX;
    private int lastEY;
    private int lastEZ;
    private boolean hasLastEarly;
    private int lastEarlyX;
    private int lastEarlyY;
    private int lastEarlyZ;

    public static GateSpawnData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(new Factory<>(GateSpawnData::new, GateSpawnData::load), ID);
    }

    private static GateSpawnData load(CompoundTag tag, HolderLookup.Provider registries) {
        GateSpawnData data = new GateSpawnData();
        data.day = tag.getLong("Day");
        data.spawned = tag.getInt("Spawned");
        data.lastSpawnGameTime = tag.getLong("LastSpawn");
        data.hasLastE = tag.getBoolean("HasLastE");
        data.lastEX = tag.getInt("LastEX");
        data.lastEY = tag.getInt("LastEY");
        data.lastEZ = tag.getInt("LastEZ");
        data.hasLastEarly = tag.contains("HasLastEarly") ? tag.getBoolean("HasLastEarly") : data.hasLastE;
        data.lastEarlyX = tag.contains("LastEarlyX") ? tag.getInt("LastEarlyX") : data.lastEX;
        data.lastEarlyY = tag.contains("LastEarlyY") ? tag.getInt("LastEarlyY") : data.lastEY;
        data.lastEarlyZ = tag.contains("LastEarlyZ") ? tag.getInt("LastEarlyZ") : data.lastEZ;
        return data;
    }

    public boolean hasRoom(long today, int limit) {
        if (this.day != today) {
            return limit > 0;
        }
        return this.spawned < limit;
    }

    public void markSpawned(long today) {
        markSpawned(today, 0L, null, null);
    }

    public void markSpawned(long today, long gameTime, BlockPos pos, GateRank rank) {
        if (this.day != today) {
            this.day = today;
            this.spawned = 0;
        }
        this.spawned++;
        this.lastSpawnGameTime = gameTime;
        if (pos != null && rank == GateRank.E) {
            this.hasLastE = true;
            this.lastEX = pos.getX();
            this.lastEY = pos.getY();
            this.lastEZ = pos.getZ();
        }
        rememberEarly(pos, rank);
        this.setDirty();
    }

    public void rememberGate(BlockPos pos, GateRank rank) {
        if (rank == GateRank.E) {
            this.hasLastE = true;
            this.lastEX = pos.getX();
            this.lastEY = pos.getY();
            this.lastEZ = pos.getZ();
        }
        rememberEarly(pos, rank);
        this.setDirty();
    }

    private void rememberEarly(BlockPos pos, GateRank rank) {
        if (pos != null && rank != null && rank.ordinal() <= GateRank.D.ordinal()) {
            this.hasLastEarly = true;
            this.lastEarlyX = pos.getX();
            this.lastEarlyY = pos.getY();
            this.lastEarlyZ = pos.getZ();
        }
    }

    public long lastSpawnGameTime() {
        return this.lastSpawnGameTime;
    }

    public int spawnedToday(long today) {
        return this.day == today ? this.spawned : 0;
    }

    public BlockPos lastEGate() {
        return this.hasLastE ? new BlockPos(this.lastEX, this.lastEY, this.lastEZ) : null;
    }

    public BlockPos lastEarlyGate() {
        if (this.hasLastEarly) {
            return new BlockPos(this.lastEarlyX, this.lastEarlyY, this.lastEarlyZ);
        }
        return lastEGate();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Day", this.day);
        tag.putInt("Spawned", this.spawned);
        tag.putLong("LastSpawn", this.lastSpawnGameTime);
        tag.putBoolean("HasLastE", this.hasLastE);
        tag.putInt("LastEX", this.lastEX);
        tag.putInt("LastEY", this.lastEY);
        tag.putInt("LastEZ", this.lastEZ);
        tag.putBoolean("HasLastEarly", this.hasLastEarly);
        tag.putInt("LastEarlyX", this.lastEarlyX);
        tag.putInt("LastEarlyY", this.lastEarlyY);
        tag.putInt("LastEarlyZ", this.lastEarlyZ);
        return tag;
    }
}
