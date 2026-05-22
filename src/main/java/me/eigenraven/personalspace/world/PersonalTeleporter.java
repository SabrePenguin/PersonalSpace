package me.eigenraven.personalspace.world;

import net.minecraft.entity.Entity;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

import me.eigenraven.personalspace.block.PortalTileEntity;

public class PersonalTeleporter extends Teleporter {

    int x, y, z;
    private PortalTileEntity sourceTeleporter;

    public PersonalTeleporter(WorldServer world, int x, int y, int z) {
        super(world);
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PersonalTeleporter(PortalTileEntity sourceTeleporter, WorldServer world) {
        super(world);
        this.sourceTeleporter = sourceTeleporter;
        this.x = sourceTeleporter.getTargetTeleportX();
        this.y = sourceTeleporter.getTargetTeleportY();
        this.z = sourceTeleporter.getTargetTeleportZ();
    }

    @Override
    public void placeInPortal(Entity entityIn, float rotationYaw) {
        this.placeInExistingPortal(entityIn, rotationYaw);
    }

    @Override
    public boolean placeInExistingPortal(Entity entityIn, float rotationYaw) {
        if (sourceTeleporter != null) {

            double dX = sourceTeleporter.targetPosX - sourceTeleporter.getTargetTeleportX();
            double dZ = sourceTeleporter.targetPosZ - sourceTeleporter.getTargetTeleportZ();
            double distanceXZ = Math.sqrt(dX * dX + dZ * dZ);
            double newYaw = Math.acos(dX / distanceXZ) * 180 / Math.PI - 90;

            if (dZ < 0) {
                newYaw = newYaw - 180;
            }

            rotationYaw = (float) newYaw;
        }

        entityIn.setLocationAndAngles(x + 0.5, y + 0.1, z + 0.5, rotationYaw, 0.0F);
        entityIn.motionX = 0.0F;
        entityIn.motionY = 0.0F;
        entityIn.motionZ = 0.0F;
        return true;
    }

    @Override
    public boolean makePortal(Entity player) {
        return true;
    }

    @Override
    public void removeStalePortalLocations(long p_85189_1_) {}
}
