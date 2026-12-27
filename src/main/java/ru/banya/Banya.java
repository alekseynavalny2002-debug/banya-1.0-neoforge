package ru.banya;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Banya.MODID)
public class Banya {
    public static final String MODID = "banya";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

    // Кожаная броня со своими текстурами: banya_hat_layer_1.png и banya_hat_layer_1_overlay.png
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HAT_MATERIAL = ARMOR_MATERIALS.register("banya_hat",
            () -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.HELMET, 1),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(id("banya_hat"), "", true),
                            new ArmorMaterial.Layer(id("banya_hat"), "_overlay", false)),
                    0.0F,
                    0.0F));

    public static final DeferredBlock<Block> STOVE = BLOCKS.register("banya_stove",
            () -> new StoveBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(StoveBlock.LIT) ? 13 : 0)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StoveBlockEntity>> STOVE_ENTITY =
            BLOCK_ENTITIES.register("banya_stove",
                    () -> BlockEntityType.Builder.of(StoveBlockEntity::new, STOVE.get()).build(null));

    public static final DeferredItem<Item> BANYA = ITEMS.register("banya",
            () -> new BanyaItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> STOVE_ITEM = ITEMS.registerSimpleBlockItem(STOVE);
    public static final DeferredItem<Item> VENIK = ITEMS.register("venik",
            () -> new VenikItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> HAT = ITEMS.register("banya_hat",
            () -> new ArmorItem(HAT_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties()
                    .durability(ArmorItem.Type.HELMET.getDurability(5))
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(0xFFFFFF, true))));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("banya",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.banya"))
                    .icon(() -> BANYA.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(BANYA.get());
                        output.accept(STOVE_ITEM.get());
                        output.accept(VENIK.get());
                        output.accept(HAT.get().getDefaultInstance());
                    })
                    .build());

    public Banya(IEventBus modBus) {
        ARMOR_MATERIALS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        modBus.addListener(Network::register);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.awardRecipesByKey(List.of(id("banya"), id("venik"), id("banya_hat")));
        }
    }
}
