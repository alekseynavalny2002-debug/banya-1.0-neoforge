package ru.banya;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

public class StoveBlockEntity extends RandomizableContainerBlockEntity {
    private static final ResourceKey<DamageType> OVERHEAT = ResourceKey.create(Registries.DAMAGE_TYPE, Banya.id("overheat"));
    private NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private int burnTime;
    private float temperature = 20.0F;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(Banya.STOVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (stove.burnTime > 0) {
            stove.burnTime--;
        }
        if (stove.burnTime == 0) {
            stove.takeFuel();
        }

        boolean lit = stove.burnTime > 0;
        float perSecond = lit ? 0.25F + 0.25F * Math.min(stove.fuelCount(), 64) / 64.0F : -0.5F;
        float old = stove.temperature;
        stove.temperature = Mth.clamp(old + perSecond / 20.0F, 20.0F, 120.0F);
        if (state.getValue(StoveBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(StoveBlock.LIT, lit), 3);
        }
        if (lit || old != stove.temperature) {
            stove.setChanged();
        }
        if (level.getGameTime() % 10L == 0L) {
            stove.affectPlayers(level);
        }
    }

    private static int burnTimeOf(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING);
    }

    private int fuelCount() {
        int count = 0;
        for (ItemStack stack : items) {
            if (burnTimeOf(stack) > 0) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void takeFuel() {
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int time = burnTimeOf(stack);
            if (time > 0) {
                burnTime = time;
                ItemStack rest = stack.getCraftingRemainingItem();
                stack.shrink(1);
                if (stack.isEmpty()) {
                    items.set(i, rest);
                }
                setChanged();
                return;
            }
        }
    }

    private void affectPlayers(Level level) {
        boolean damageTick = level.getGameTime() % 40L == 0L;
        for (Player player : playersInside(level)) {
            boolean hat = player.getItemBySlot(EquipmentSlot.HEAD).is(Banya.HAT.get());
            boolean danger = temperature >= (hat ? 100.0F : 90.0F);
            if (player instanceof ServerPlayer serverPlayer) {
                Network.sendHeat(serverPlayer, Math.round(temperature), danger);
            }
            if (danger && damageTick && !player.getAbilities().invulnerable && !player.isCreative()) {
                player.hurt(new DamageSource(level.registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(OVERHEAT)), 2.0F);
            }
        }
    }

    private AABB zone() {
        Direction forward = getBlockState().getValue(StoveBlock.FACING).getOpposite();
        Direction right = forward.getClockWise();
        BlockPos a = worldPosition.relative(right, -2).relative(forward, -4);
        BlockPos b = worldPosition.relative(right, 2).above(3);
        return AABB.of(BoundingBox.fromCorners(a, b));
    }

    public List<Player> playersInside(Level level) {
        return level.getEntitiesOfClass(Player.class, zone(), p -> p.isAlive() && !p.isSpectator());
    }

    public static StoveBlockEntity findFor(Level level, Player player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 1, 4))) {
            if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove
                    && stove.zone().intersects(player.getBoundingBox())) {
                return stove;
            }
        }
        return null;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        burnTime = tag.getInt("BurnTime");
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : 20.0F;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("BurnTime", burnTime);
        tag.putFloat("Temperature", temperature);
    }

    @Override
    public int getContainerSize() {
        return 5;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> newItems) {
        items = newItems;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.banya.banya_stove");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new HopperMenu(id, inventory, this);
    }
}
