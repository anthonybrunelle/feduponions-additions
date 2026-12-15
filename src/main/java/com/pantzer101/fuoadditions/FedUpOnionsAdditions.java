package com.pantzer101.fuoadditions;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import com.pantzer101.fuoadditions.homekey.HomeKeyItem;
import com.pantzer101.fuoadditions.homekey.HomeLocation;
import com.pantzer101.fuoadditions.homekey.UseHomeKeyPayload;
import com.pantzer101.fuoadditions.prismatic.PrismaticOreData;
import com.pantzer101.fuoadditions.prismatic.RandomOreEntry;
import net.neoforged.fml.event.config.ModConfigEvent;
import com.pantzer101.fuoadditions.sprinkler.SprinklerBlock;
import com.pantzer101.fuoadditions.sprinkler.SprinklerBlockEntity;
import com.pantzer101.fuoadditions.rgblamp.RgbLampBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import com.pantzer101.fuoadditions.rgblamp.RgbLampBlockEntity;
import com.pantzer101.fuoadditions.fileserver.FileServerBlock;
import com.pantzer101.fuoadditions.fileserver.FileServerBlockEntity;
import com.pantzer101.fuoadditions.fileserver.FileServerItem;
import com.pantzer101.fuoadditions.fileserver.FileServerPeripheral;
import com.mojang.serialization.Codec;
import com.pantzer101.fuoadditions.bunker.BunkerFeature;
import com.pantzer101.fuoadditions.bunker.BunkerLockBlock;
import com.pantzer101.fuoadditions.bunker.BunkerLockBlockEntity;
import com.pantzer101.fuoadditions.bunker.BunkerLockPeripheral;
import com.pantzer101.fuoadditions.bunker.BunkerProtection;
import com.pantzer101.fuoadditions.bunker.BunkerWallBlock;
import com.pantzer101.fuoadditions.starfall.FallingStar;
import com.pantzer101.fuoadditions.starfall.StarArrow;
import com.pantzer101.fuoadditions.starfall.StarShower;
import com.pantzer101.fuoadditions.starfall.StarfallBowItem;
import com.pantzer101.fuoadditions.satchel.WorkstationSatchel;
import com.pantzer101.fuoadditions.tidestar.TidestarGear;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.feature.Feature;
import com.pantzer101.fuoadditions.crate.StorageCrateBlock;
import com.pantzer101.fuoadditions.crate.StorageCrateBlockEntity;
import com.pantzer101.fuoadditions.crate.StorageCrateMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import com.pantzer101.fuoadditions.rgblamp.RgbLampPeripheral;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(FedUpOnionsAdditions.MODID)
public class FedUpOnionsAdditions {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "fuoadditions";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "fuoadditions" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "fuoadditions" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "fuoadditions" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    // Each player's single home. Saved with the player and kept on death.
    // The default is never used: we only read it through getExistingData.
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HomeLocation>> HOME =
            ATTACHMENT_TYPES.register("home", () -> AttachmentType.<HomeLocation>builder(() -> {
                throw new IllegalStateException("Home has no default; use HomeData.get");
            }).serialize(HomeLocation.CODEC).copyOnDeath().build());

    // Central crafting block used across the mod's recipes
    public static final DeferredBlock<Block> TIDESTONE = BLOCKS.registerSimpleBlock("tidestone",BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops()
            .strength(1.5f, 6.0f)
            .sound(SoundType.STONE));
    public static final DeferredItem<BlockItem> TIDESTONE_ITEM = ITEMS.registerSimpleBlockItem("tidestone", TIDESTONE);
    /** Building block: Tidestone polished smooth, like polished diorite. */
    public static final DeferredBlock<Block> POLISHED_TIDESTONE = BLOCKS.registerSimpleBlock("polished_tidestone", BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops()
            .strength(1.5f, 6.0f)
            .sound(SoundType.STONE));
    public static final DeferredItem<BlockItem> POLISHED_TIDESTONE_ITEM = ITEMS.registerSimpleBlockItem("polished_tidestone", POLISHED_TIDESTONE);

    // Stairs, slabs and walls for both, with the same properties as their full block
    public static final DeferredBlock<StairBlock> TIDESTONE_STAIRS = BLOCKS.register("tidestone_stairs",
            () -> new StairBlock(TIDESTONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(TIDESTONE.get())));
    public static final DeferredBlock<SlabBlock> TIDESTONE_SLAB = BLOCKS.register("tidestone_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(TIDESTONE.get())));
    public static final DeferredBlock<WallBlock> TIDESTONE_WALL = BLOCKS.register("tidestone_wall",
            () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(TIDESTONE.get()).forceSolidOn()));
    public static final DeferredBlock<StairBlock> POLISHED_TIDESTONE_STAIRS = BLOCKS.register("polished_tidestone_stairs",
            () -> new StairBlock(POLISHED_TIDESTONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_TIDESTONE.get())));
    public static final DeferredBlock<SlabBlock> POLISHED_TIDESTONE_SLAB = BLOCKS.register("polished_tidestone_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_TIDESTONE.get())));
    public static final DeferredBlock<WallBlock> POLISHED_TIDESTONE_WALL = BLOCKS.register("polished_tidestone_wall",
            () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_TIDESTONE.get()).forceSolidOn()));
    public static final DeferredItem<BlockItem> TIDESTONE_STAIRS_ITEM = ITEMS.registerSimpleBlockItem("tidestone_stairs", TIDESTONE_STAIRS);
    public static final DeferredItem<BlockItem> TIDESTONE_SLAB_ITEM = ITEMS.registerSimpleBlockItem("tidestone_slab", TIDESTONE_SLAB);
    public static final DeferredItem<BlockItem> TIDESTONE_WALL_ITEM = ITEMS.registerSimpleBlockItem("tidestone_wall", TIDESTONE_WALL);
    public static final DeferredItem<BlockItem> POLISHED_TIDESTONE_STAIRS_ITEM = ITEMS.registerSimpleBlockItem("polished_tidestone_stairs", POLISHED_TIDESTONE_STAIRS);
    public static final DeferredItem<BlockItem> POLISHED_TIDESTONE_SLAB_ITEM = ITEMS.registerSimpleBlockItem("polished_tidestone_slab", POLISHED_TIDESTONE_SLAB);
    public static final DeferredItem<BlockItem> POLISHED_TIDESTONE_WALL_ITEM = ITEMS.registerSimpleBlockItem("polished_tidestone_wall", POLISHED_TIDESTONE_WALL);

    // Tidestone Bricks: from Polished Tidestone; cracked by smelting
    public static final DeferredBlock<Block> TIDESTONE_BRICKS = BLOCKS.register("tidestone_bricks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(TIDESTONE.get())));
    public static final DeferredBlock<Block> CRACKED_TIDESTONE_BRICKS = BLOCKS.register("cracked_tidestone_bricks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(TIDESTONE.get())));
    public static final DeferredBlock<StairBlock> TIDESTONE_BRICK_STAIRS = BLOCKS.register("tidestone_brick_stairs",
            () -> new StairBlock(TIDESTONE_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(TIDESTONE_BRICKS.get())));
    public static final DeferredBlock<SlabBlock> TIDESTONE_BRICK_SLAB = BLOCKS.register("tidestone_brick_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(TIDESTONE_BRICKS.get())));
    public static final DeferredBlock<WallBlock> TIDESTONE_BRICK_WALL = BLOCKS.register("tidestone_brick_wall",
            () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(TIDESTONE_BRICKS.get()).forceSolidOn()));
    public static final DeferredItem<BlockItem> TIDESTONE_BRICKS_ITEM = ITEMS.registerSimpleBlockItem("tidestone_bricks", TIDESTONE_BRICKS);
    public static final DeferredItem<BlockItem> CRACKED_TIDESTONE_BRICKS_ITEM = ITEMS.registerSimpleBlockItem("cracked_tidestone_bricks", CRACKED_TIDESTONE_BRICKS);
    public static final DeferredItem<BlockItem> TIDESTONE_BRICK_STAIRS_ITEM = ITEMS.registerSimpleBlockItem("tidestone_brick_stairs", TIDESTONE_BRICK_STAIRS);
    public static final DeferredItem<BlockItem> TIDESTONE_BRICK_SLAB_ITEM = ITEMS.registerSimpleBlockItem("tidestone_brick_slab", TIDESTONE_BRICK_SLAB);
    public static final DeferredItem<BlockItem> TIDESTONE_BRICK_WALL_ITEM = ITEMS.registerSimpleBlockItem("tidestone_brick_wall", TIDESTONE_BRICK_WALL);

    /** Two matching slabs (any slab, vanilla or modded) craft back into their full block. */
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<com.pantzer101.fuoadditions.building.SlabToBlockRecipe>> SLAB_TO_BLOCK =
            RECIPE_SERIALIZERS.register("slab_to_block", () -> new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(
                    com.pantzer101.fuoadditions.building.SlabToBlockRecipe::new));

    // Sea Glass: smelted from Tidestone; the mod's crafting material
    public static final DeferredItem<Item> SEA_GLASS_SHARD = ITEMS.registerSimpleItem("sea_glass_shard");
    public static final DeferredBlock<TransparentBlock> SEA_GLASS = BLOCKS.registerBlock("sea_glass",
            TransparentBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).mapColor(MapColor.COLOR_CYAN));
    public static final DeferredItem<BlockItem> SEA_GLASS_ITEM = ITEMS.registerSimpleBlockItem("sea_glass", SEA_GLASS);
    public static final DeferredBlock<IronBarsBlock> SEA_GLASS_PANE = BLOCKS.registerBlock("sea_glass_pane",
            IronBarsBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE).mapColor(MapColor.COLOR_CYAN));
    public static final DeferredItem<BlockItem> SEA_GLASS_PANE_ITEM = ITEMS.registerSimpleBlockItem("sea_glass_pane", SEA_GLASS_PANE);

    // Metals: sea glass shards + iron → Raw Sea Metal → (smelt) Sea Metal Ingot → (+ nether star, amethyst) Tidestar Ingot
    public static final DeferredItem<Item> RAW_SEA_METAL = ITEMS.registerSimpleItem("raw_sea_metal");
    public static final DeferredItem<Item> CRUSHED_RAW_SEA_METAL = ITEMS.registerSimpleItem("crushed_raw_sea_metal");
    public static final DeferredItem<Item> SEA_METAL_INGOT = ITEMS.registerSimpleItem("sea_metal_ingot");
    public static final DeferredItem<Item> SEA_METAL_NUGGET = ITEMS.registerSimpleItem("sea_metal_nugget");
    public static final DeferredBlock<Block> SEA_METAL_BLOCK = BLOCKS.registerSimpleBlock("sea_metal_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_CYAN));
    public static final DeferredItem<BlockItem> SEA_METAL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("sea_metal_block", SEA_METAL_BLOCK);
    public static final DeferredItem<Item> RAW_TIDESTAR = ITEMS.registerSimpleItem("raw_tidestar");
    public static final DeferredItem<Item> CRUSHED_RAW_TIDESTAR = ITEMS.registerSimpleItem("crushed_raw_tidestar");
    public static final DeferredItem<Item> TIDESTAR_INGOT = ITEMS.registerSimpleItem("tidestar_ingot", new Item.Properties().fireResistant());
    public static final DeferredItem<Item> TIDESTAR_NUGGET = ITEMS.registerSimpleItem("tidestar_nugget", new Item.Properties().fireResistant());
    public static final DeferredBlock<Block> TIDESTAR_BLOCK = BLOCKS.registerSimpleBlock("tidestar_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_BLOCK).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredItem<BlockItem> TIDESTAR_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("tidestar_block", TIDESTAR_BLOCK, new Item.Properties().fireResistant());

    public static final DeferredItem<HomeKeyItem> HOME_KEY = ITEMS.registerItem("home_key", HomeKeyItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    // RGB Lamp: color from dye or CC: Tweaked, brightness from redstone or CC: Tweaked
    public static final DeferredBlock<RgbLampBlock> RGB_LAMP = BLOCKS.registerBlock("rgb_lamp", RgbLampBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.QUARTZ)
            .strength(0.3f)
            .sound(SoundType.GLASS)
            .lightLevel(state -> state.getValue(RgbLampBlock.BRIGHTNESS)));
    public static final DeferredItem<BlockItem> RGB_LAMP_ITEM = ITEMS.registerSimpleBlockItem("rgb_lamp", RGB_LAMP);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RgbLampBlockEntity>> RGB_LAMP_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("rgb_lamp", () -> BlockEntityType.Builder.of(RgbLampBlockEntity::new, RGB_LAMP.get()).build(null));

    // Sprinkler: waters farmland and speeds up nearby crops, fed with water
    public static final DeferredBlock<SprinklerBlock> SPRINKLER = BLOCKS.registerBlock("sprinkler", SprinklerBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(1.5f, 6.0f)
            .sound(SoundType.METAL)
            .noOcclusion());
    public static final DeferredItem<BlockItem> SPRINKLER_ITEM = ITEMS.registerSimpleBlockItem("sprinkler", SPRINKLER);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SprinklerBlockEntity>> SPRINKLER_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("sprinkler", () -> BlockEntityType.Builder.of(SprinklerBlockEntity::new, SPRINKLER.get()).build(null));

    // Feeding Trough: holds food and breeds animals around it
    public static final DeferredBlock<com.pantzer101.fuoadditions.trough.FeedingTroughBlock> FEEDING_TROUGH = BLOCKS.registerBlock("feeding_trough",
            com.pantzer101.fuoadditions.trough.FeedingTroughBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f, 3.0f)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()
                    .noOcclusion());
    public static final DeferredItem<BlockItem> FEEDING_TROUGH_ITEM = ITEMS.registerSimpleBlockItem("feeding_trough", FEEDING_TROUGH);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.pantzer101.fuoadditions.trough.FeedingTroughBlockEntity>> FEEDING_TROUGH_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("feeding_trough", () -> BlockEntityType.Builder
                    .of(com.pantzer101.fuoadditions.trough.FeedingTroughBlockEntity::new, FEEDING_TROUGH.get()).build(null));

    // Prismatic Ore: rare ore that drops what a random other ore (vanilla or modded) would drop
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_PRISMATIC_ORE = BLOCKS.registerBlock("deepslate_prismatic_ore",
            props -> new DropExperienceBlock(UniformInt.of(3, 7), props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));
    public static final DeferredBlock<DropExperienceBlock> NETHERRACK_PRISMATIC_ORE = BLOCKS.registerBlock("netherrack_prismatic_ore",
            props -> new DropExperienceBlock(UniformInt.of(3, 7), props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_GOLD_ORE).strength(3.0f, 3.0f));
    public static final DeferredBlock<DropExperienceBlock> END_STONE_PRISMATIC_ORE = BLOCKS.registerBlock("end_stone_prismatic_ore",
            props -> new DropExperienceBlock(UniformInt.of(3, 7), props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).requiresCorrectToolForDrops().strength(3.0f, 9.0f));
    public static final DeferredItem<BlockItem> DEEPSLATE_PRISMATIC_ORE_ITEM = ITEMS.registerSimpleBlockItem("deepslate_prismatic_ore", DEEPSLATE_PRISMATIC_ORE);
    public static final DeferredItem<BlockItem> NETHERRACK_PRISMATIC_ORE_ITEM = ITEMS.registerSimpleBlockItem("netherrack_prismatic_ore", NETHERRACK_PRISMATIC_ORE);
    public static final DeferredItem<BlockItem> END_STONE_PRISMATIC_ORE_ITEM = ITEMS.registerSimpleBlockItem("end_stone_prismatic_ore", END_STONE_PRISMATIC_ORE);

    public static final DeferredRegister<LootPoolEntryType> LOOT_POOL_ENTRY_TYPES = DeferredRegister.create(Registries.LOOT_POOL_ENTRY_TYPE, MODID);
    public static final DeferredHolder<LootPoolEntryType, LootPoolEntryType> RANDOM_ORE_ENTRY =
            LOOT_POOL_ENTRY_TYPES.register("random_ore", () -> new LootPoolEntryType(RandomOreEntry.CODEC));

    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    // File Server: one shared folder for every computer on a wired network, sized by its Hard Drives.
    // These components let a broken server keep its files, drives and folder name.
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FILE_SERVER_ID =
            DATA_COMPONENTS.registerComponentType("file_server_id", builder -> builder
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FILE_SERVER_DRIVES =
            DATA_COMPONENTS.registerComponentType("file_server_drives", builder -> builder
                    .persistent(Codec.intRange(0, FileServerBlockEntity.MAX_DRIVES)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FILE_SERVER_NAME =
            DATA_COMPONENTS.registerComponentType("file_server_name", builder -> builder
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredBlock<FileServerBlock> FILE_SERVER = BLOCKS.registerBlock("file_server", FileServerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .pushReaction(PushReaction.BLOCK)); // two blocks tall: pistons would split it
    public static final DeferredItem<FileServerItem> FILE_SERVER_ITEM = ITEMS.registerItem("file_server",
            props -> new FileServerItem(FILE_SERVER.get(), props), new Item.Properties()); // stacks to 64; used servers never merge since their IDs differ
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FileServerBlockEntity>> FILE_SERVER_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("file_server", () -> BlockEntityType.Builder.of(FileServerBlockEntity::new, FILE_SERVER.get()).build(null));
    public static final DeferredItem<Item> HARD_DRIVE = ITEMS.registerSimpleItem("hard_drive");

    // Storage Crate: double chest size, 1024 per slot (16 for unstackable items), spills its items when broken
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredBlock<StorageCrateBlock> STORAGE_CRATE = BLOCKS.registerBlock("mass_storage_crate", StorageCrateBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.METAL));
    public static final DeferredItem<BlockItem> STORAGE_CRATE_ITEM = ITEMS.registerSimpleBlockItem("mass_storage_crate", STORAGE_CRATE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageCrateBlockEntity>> STORAGE_CRATE_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("mass_storage_crate", () -> BlockEntityType.Builder.of(StorageCrateBlockEntity::new, STORAGE_CRATE.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<StorageCrateMenu>> STORAGE_CRATE_MENU =
            MENUS.register("mass_storage_crate", () -> IMenuTypeExtension.create(StorageCrateMenu::new));

    // Bunkers: sealed underground boxes opened by solving a puzzle on the CC computer outside
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    public static final DeferredBlock<BunkerWallBlock> BUNKER_WALL = BLOCKS.registerBlock("bunker_wall", BunkerWallBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(10.0f, 6.0f) // once unsealed; sealed walls are unbreakable (see BunkerWallBlock)
                    .requiresCorrectToolForDrops()
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .isValidSpawn(Blocks::never));
    public static final DeferredItem<BlockItem> BUNKER_WALL_ITEM = ITEMS.registerSimpleBlockItem("bunker_wall", BUNKER_WALL);
    public static final DeferredBlock<BunkerLockBlock> BUNKER_LOCK = BLOCKS.registerBlock("bunker_lock", BunkerLockBlock::new,
            bunkerProperties().lightLevel(state -> 5));
    public static final DeferredItem<BlockItem> BUNKER_LOCK_ITEM = ITEMS.registerSimpleBlockItem("bunker_lock", BUNKER_LOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BunkerLockBlockEntity>> BUNKER_LOCK_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("bunker_lock", () -> BlockEntityType.Builder.of(BunkerLockBlockEntity::new, BUNKER_LOCK.get()).build(null));
    public static final DeferredHolder<Feature<?>, BunkerFeature> BUNKER_FEATURE = FEATURES.register("bunker", BunkerFeature::new);
    public static final DeferredHolder<Feature<?>, com.pantzer101.fuoadditions.monument.GeodudeFeature> GEODUDE_FEATURE =
            FEATURES.register("geodude", com.pantzer101.fuoadditions.monument.GeodudeFeature::new);

    // Starfall Bow: endgame bow, fires star arrows without ammo; full-power shots call down a star shower
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STAR_SPARKLE =
            PARTICLE_TYPES.register("star_sparkle", () -> new SimpleParticleType(false));
    /** Ticks until the bow's next star shower. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STARFALL_COOLDOWN =
            DATA_COMPONENTS.registerComponentType("starfall_cooldown", builder -> builder
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredItem<StarfallBowItem> STARFALL_BOW = ITEMS.registerItem("starfall_bow", StarfallBowItem::new,
            new Item.Properties().durability(1500).rarity(Rarity.EPIC).fireResistant()
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
    public static final DeferredHolder<EntityType<?>, EntityType<StarArrow>> STAR_ARROW = ENTITY_TYPES.register("star_arrow",
            () -> EntityType.Builder.<StarArrow>of(StarArrow::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).eyeHeight(0.13f).clientTrackingRange(4).updateInterval(20).build("star_arrow"));
    public static final DeferredHolder<EntityType<?>, EntityType<FallingStar>> FALLING_STAR = ENTITY_TYPES.register("falling_star",
            () -> EntityType.Builder.<FallingStar>of(FallingStar::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(2).build("falling_star"));
    public static final DeferredHolder<EntityType<?>, EntityType<StarShower>> STAR_SHOWER = ENTITY_TYPES.register("star_shower",
            () -> EntityType.Builder.<StarShower>of(StarShower::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20).build("star_shower"));

    // Bunker Guard: rusty robot sentries that wake up when a bunker's lock is cracked
    public static final DeferredHolder<EntityType<?>, EntityType<com.pantzer101.fuoadditions.bunker.BunkerGuard>> BUNKER_GUARD =
            ENTITY_TYPES.register("bunker_guard", () -> EntityType.Builder
                    .<com.pantzer101.fuoadditions.bunker.BunkerGuard>of(com.pantzer101.fuoadditions.bunker.BunkerGuard::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(8).build("bunker_guard"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BUNKER_GUARD_SPAWN_EGG =
            ITEMS.registerItem("bunker_guard_spawn_egg", props -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(
                    BUNKER_GUARD, 0x3E6B66, 0xA0522D, props));

    // Cinder Sentry: scorched robots that roam the Nether and shoot fireballs
    public static final DeferredHolder<EntityType<?>, EntityType<com.pantzer101.fuoadditions.robot.CinderSentry>> CINDER_SENTRY =
            ENTITY_TYPES.register("cinder_sentry", () -> EntityType.Builder
                    .<com.pantzer101.fuoadditions.robot.CinderSentry>of(com.pantzer101.fuoadditions.robot.CinderSentry::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).fireImmune().clientTrackingRange(8).build("cinder_sentry"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> CINDER_SENTRY_SPAWN_EGG =
            ITEMS.registerItem("cinder_sentry_spawn_egg", props -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(
                    CINDER_SENTRY, 0x5A1E12, 0xFF8A1E, props));
    /** Salvaged from robots (Bunker Guards, Cinder Sentries); a crafting part for robot gear. */
    public static final DeferredItem<Item> BROKEN_CIRCUIT_BOARD = ITEMS.registerSimpleItem("broken_circuit_board");
    /** Dropped by wither skeletons that don't drop their skull; 9 craft a Wither Skeleton Skull. */
    public static final DeferredItem<Item> WITHER_SKULL_FRAGMENT = ITEMS.registerSimpleItem("wither_skull_fragment");
    /** A Broken Circuit Board repaired with copper and redstone; a crafting part. */
    public static final DeferredItem<Item> CIRCUIT_BOARD = ITEMS.registerSimpleItem("circuit_board");

    /** Unbreakable like bedrock, can't be pushed, and mobs can't spawn on it. */
    private static BlockBehaviour.Properties bunkerProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY)
                .strength(-1.0f, 3600000.0f)
                .noLootTable()
                .pushReaction(PushReaction.BLOCK)
                .sound(SoundType.NETHERITE_BLOCK)
                .isValidSpawn(Blocks::never);
    }

    // Creates a creative tab with the id "fuoadditions:example_tab" for the example item, that is placed after the combat tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fuoadditions")) //The language key for the title of your CreativeModeTab
            // No ordering set: NeoForge places it after all the vanilla tabs, on a later page
            .icon(() -> TIDESTAR_INGOT.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(TIDESTONE_ITEM.get());
                output.accept(TIDESTONE_STAIRS_ITEM.get());
                output.accept(TIDESTONE_SLAB_ITEM.get());
                output.accept(TIDESTONE_WALL_ITEM.get());
                output.accept(POLISHED_TIDESTONE_ITEM.get());
                output.accept(POLISHED_TIDESTONE_STAIRS_ITEM.get());
                output.accept(POLISHED_TIDESTONE_SLAB_ITEM.get());
                output.accept(POLISHED_TIDESTONE_WALL_ITEM.get());
                output.accept(TIDESTONE_BRICKS_ITEM.get());
                output.accept(TIDESTONE_BRICK_STAIRS_ITEM.get());
                output.accept(TIDESTONE_BRICK_SLAB_ITEM.get());
                output.accept(TIDESTONE_BRICK_WALL_ITEM.get());
                output.accept(CRACKED_TIDESTONE_BRICKS_ITEM.get());
                output.accept(SEA_GLASS_SHARD.get());
                output.accept(SEA_GLASS_ITEM.get());
                output.accept(SEA_GLASS_PANE_ITEM.get());
                output.accept(RAW_SEA_METAL.get());
                output.accept(CRUSHED_RAW_SEA_METAL.get());
                output.accept(SEA_METAL_NUGGET.get());
                output.accept(SEA_METAL_INGOT.get());
                output.accept(SEA_METAL_BLOCK_ITEM.get());
                output.accept(RAW_TIDESTAR.get());
                output.accept(CRUSHED_RAW_TIDESTAR.get());
                output.accept(TIDESTAR_NUGGET.get());
                output.accept(TIDESTAR_INGOT.get());
                output.accept(TIDESTAR_BLOCK_ITEM.get());
                output.accept(TidestarGear.UPGRADE_TEMPLATE.get());
                output.accept(TidestarGear.HELMET.get());
                output.accept(TidestarGear.CHESTPLATE.get());
                output.accept(TidestarGear.LEGGINGS.get());
                output.accept(TidestarGear.BOOTS.get());
                output.accept(TidestarGear.SWORD.get());
                output.accept(TidestarGear.PICKAXE.get());
                output.accept(TidestarGear.AXE.get());
                output.accept(TidestarGear.SHOVEL.get());
                output.accept(TidestarGear.HOE.get());
                if (com.pantzer101.fuoadditions.compat.FarmersDelightCompat.loaded()) {
                    output.accept(com.pantzer101.fuoadditions.compat.FarmersDelightCompat.TIDESTAR_KNIFE.get());
                }
                output.accept(HOME_KEY.get());
                output.accept(WorkstationSatchel.SATCHEL.get());
                output.accept(RGB_LAMP_ITEM.get());
                output.accept(SPRINKLER_ITEM.get());
                output.accept(FEEDING_TROUGH_ITEM.get());
                output.accept(DEEPSLATE_PRISMATIC_ORE_ITEM.get());
                output.accept(NETHERRACK_PRISMATIC_ORE_ITEM.get());
                output.accept(END_STONE_PRISMATIC_ORE_ITEM.get());
                output.accept(FILE_SERVER_ITEM.get());
                output.accept(HARD_DRIVE.get());
                output.accept(BROKEN_CIRCUIT_BOARD.get());
                output.accept(CIRCUIT_BOARD.get());
                output.accept(WITHER_SKULL_FRAGMENT.get());
                output.accept(STORAGE_CRATE_ITEM.get());
                output.accept(BUNKER_WALL_ITEM.get());
                output.accept(BUNKER_LOCK_ITEM.get());
                output.accept(STARFALL_BOW.get());
                output.accept(BUNKER_GUARD_SPAWN_EGG.get());
                output.accept(CINDER_SENTRY_SPAWN_EGG.get());
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public FedUpOnionsAdditions(IEventBus modEventBus, ModContainer modContainer) {
        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        TidestarGear.register(modEventBus); // also loads its items onto ITEMS, so it must come first
        WorkstationSatchel.register(modEventBus); // same
        com.pantzer101.fuoadditions.compat.FarmersDelightCompat.register(); // same; knives only with Farmer's Delight
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        LOOT_POOL_ENTRY_TYPES.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(StorageCrateBlockEntity::registerCapability);
        NeoForge.EVENT_BUS.addListener(StorageCrateBlock::onBreak);
        FEATURES.register(modEventBus);
        modEventBus.addListener(BunkerLockPeripheral::registerCapability);
        BunkerProtection.register();
        ENTITY_TYPES.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        modEventBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) -> {
            event.put(BUNKER_GUARD.get(), com.pantzer101.fuoadditions.bunker.BunkerGuard.createAttributes().build());
            event.put(CINDER_SENTRY.get(), com.pantzer101.fuoadditions.robot.CinderSentry.createAttributes().build());
        });
        // Cinder Sentries spawn on the ground at any light level (the Nether is never dark enough for the usual rule)
        modEventBus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) ->
                event.register(CINDER_SENTRY.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        net.minecraft.world.entity.monster.Monster::checkAnyLightMonsterSpawnRules,
                        net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(com.pantzer101.fuoadditions.tidestar.TidestarArmorItem::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(com.pantzer101.fuoadditions.monument.GeodudeSpots::onPlayerTick);
        com.pantzer101.fuoadditions.wither.WitherTweaks.register();

        // Lets CC: Tweaked computers use File Servers
        modEventBus.addListener(FileServerPeripheral::registerCapability);

        // Lets CC: Tweaked computers see the RGB Lamp as a peripheral
        modEventBus.addListener(RgbLampPeripheral::registerCapability);

        // Lets buckets and pipes fill the Sprinkler
        modEventBus.addListener(SprinklerBlockEntity::registerCapability);

        // Lets hoppers fill the Feeding Trough
        modEventBus.addListener(com.pantzer101.fuoadditions.trough.FeedingTroughBlockEntity::registerCapability);

        // Network packet for the Home Key keybind
        modEventBus.addListener(UseHomeKeyPayload::register);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (FedUpOnionsAdditions) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);


        // Gameplay settings, saved per world and sent to players as they join (the client config is registered client-side)
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);

        // Rebuild Prismatic Ore odds and blocklist when the config changes
        modEventBus.addListener((ModConfigEvent.Reloading event) -> PrismaticOreData.clear());
    }


    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    /** Farmland never turns back into dirt when walked or jumped on. */
    @SubscribeEvent
    public void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (ServerConfig.PREVENT_TRAMPLING.get()) event.setCanceled(true);
    }
}
