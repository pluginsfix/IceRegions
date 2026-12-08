package pluginsfix.iceregions.hook;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.World;
import pluginsfix.iceregions.domain.RegionBounds;
import pluginsfix.iceregions.domain.RegionRecord;

public final class WorldGuardRegionHook {
    public boolean hasOverlap(World world, RegionBounds bounds) {
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return true;
        }
        ProtectedCuboidRegion probe = new ProtectedCuboidRegion(
                "__iceregions_probe__",
                BlockVector3.at(bounds.minX(), bounds.minY(), bounds.minZ()),
                BlockVector3.at(bounds.maxX(), bounds.maxY(), bounds.maxZ())
        );
        ApplicableRegionSet set = manager.getApplicableRegions(probe);
        return set.size() > 0;
    }

    public boolean createRegion(RegionRecord record) {
        World world = Bukkit.getWorld(record.world());
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return false;
        }
        RegionBounds b = record.bounds();
        ProtectedCuboidRegion region = new ProtectedCuboidRegion(
                record.regionId(),
                BlockVector3.at(b.minX(), b.minY(), b.minZ()),
                BlockVector3.at(b.maxX(), b.maxY(), b.maxZ())
        );
        region.getOwners().addPlayer(UUID.fromString(record.ownerUuid()));
        region.setFlag(Flags.PVP, StateFlag.State.ALLOW);
        region.setFlag(Flags.TNT, StateFlag.State.ALLOW);
        region.setFlag(Flags.CREEPER_EXPLOSION, StateFlag.State.ALLOW);
        region.setFlag(Flags.OTHER_EXPLOSION, StateFlag.State.ALLOW);
        region.setFlag(Flags.BUILD, StateFlag.State.DENY);
        region.setFlag(Flags.INTERACT, StateFlag.State.DENY);
        region.setFlag(Flags.CHEST_ACCESS, StateFlag.State.DENY);
        region.setFlag(Flags.PISTONS, StateFlag.State.DENY);
        manager.addRegion(region);
        saveQuietly(manager);
        return true;
    }

    public void deleteRegion(String worldName, String regionId) {
        World world = Bukkit.getWorld(worldName);
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return;
        }
        if (manager.hasRegion(regionId)) {
            manager.removeRegion(regionId);
            saveQuietly(manager);
        }
    }

    public int getMemberCount(String worldName, String regionId) {
        World world = Bukkit.getWorld(worldName);
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return 0;
        }
        ProtectedRegion region = manager.getRegion(regionId);
        return region == null ? 0 : region.getMembers().size();
    }

    public boolean addMember(String worldName, String regionId, UUID targetUuid) {
        World world = Bukkit.getWorld(worldName);
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return false;
        }
        ProtectedRegion region = manager.getRegion(regionId);
        if (region == null) {
            return false;
        }
        region.getMembers().addPlayer(targetUuid);
        saveQuietly(manager);
        return true;
    }

    public boolean removeMember(String worldName, String regionId, UUID targetUuid) {
        World world = Bukkit.getWorld(worldName);
        RegionManager manager = getRegionManager(world);
        if (manager == null) {
            return false;
        }
        ProtectedRegion region = manager.getRegion(regionId);
        if (region == null) {
            return false;
        }
        region.getMembers().removePlayer(targetUuid);
        saveQuietly(manager);
        return true;
    }

    private RegionManager getRegionManager(World world) {
        if (world == null) {
            return null;
        }
        return WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
    }

    private void saveQuietly(RegionManager manager) {
        try {
            manager.save();
        } catch (Exception ignored) {
        }
    }
}
