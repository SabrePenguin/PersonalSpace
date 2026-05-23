package me.eigenraven.personalspace.world;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

import me.eigenraven.personalspace.block.PortalTileEntity;

public class PersonalTeleporter extends Teleporter {

    BlockPos pos;
    private PortalTileEntity sourceTeleporter;

    public PersonalTeleporter(WorldServer world, BlockPos pos) {
        super(world);
        this.pos = pos;
    }

    public PersonalTeleporter(PortalTileEntity sourceTeleporter, WorldServer world) {
        super(world);
        this.sourceTeleporter = sourceTeleporter;
        this.pos = sourceTeleporter.getPos();
    }

    @Override
    public void placeInPortal(Entity entityIn, float rotationYaw) {
        this.placeInExistingPortal(entityIn, rotationYaw);
    }

    @Override
    public boolean placeInExistingPortal(Entity entityIn, float rotationYaw) {
        if (sourceTeleporter != null) {
            BlockPos target = sourceTeleporter.getTarget();
            BlockPos offset = sourceTeleporter.getTargetTeleport();
            double dX = target.getX() - offset.getX();
            double dZ = target.getZ() - offset.getZ();
            double distanceXZ = Math.sqrt(dX * dX + dZ * dZ);
            double newYaw = Math.acos(dX / distanceXZ) * 180 / Math.PI - 90;

            if (dZ < 0) {
                newYaw = newYaw - 180;
            }

            rotationYaw = (float) newYaw;
        }

        entityIn.setLocationAndAngles(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, rotationYaw, 0.0F);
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
