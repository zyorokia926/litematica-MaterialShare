package dev.materialshare.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where to get the items that are not crafted (mined, grown, dropped, traded, found, smelted): a small table of the
 * common ones, written as short codes and turned into text in the player's language. Biomes, mobs and villager jobs use
 * the game's own names; the rest the mod's texts.
 *
 * <p>Codes: {@code pick}, {@code pick:stone|iron|diamond} (pickaxe needed), {@code axe}, {@code shovel}, {@code hoe},
 * {@code shear}, {@code silk}, {@code y:<low>:<high>} (heights where it is common), {@code b:<biome>}, {@code s:<structure>},
 * {@code m:<mob>}, {@code t:<villager job>}, {@code smelt:<item>}, {@code nether}, {@code end}, {@code trader},
 * {@code fish}, {@code farm}, {@code barter}, {@code chest}, {@code bucket}.
 */
public final class Acquire {
    /** The structures the table mentions; each has the text litematica_materialshare.acquire.struct.&lt;id&gt;. */
    public static final List<String> STRUCTURES = List.of("ancient_city", "bastion_remnant", "buried_treasure", "end_city",
            "jungle_temple", "mineshaft", "nether_fortress", "ocean_monument", "ocean_ruins", "ruined_portal", "shipwreck",
            "village", "woodland_mansion", "geode", "igloo");

    private static final String[] TABLE = {
        // stone and earth
        "cobblestone|pick", "stone|smelt:cobblestone;silk", "smooth_stone|smelt:stone", "deepslate|smelt:cobbled_deepslate;silk;y:-64:0",
        "cobbled_deepslate|pick;y:-64:0", "granite|pick", "diorite|pick", "andesite|pick", "tuff|pick;y:-64:0",
        "calcite|pick;s:geode", "amethyst_shard|pick;s:geode", "dripstone_block|pick;b:dripstone_caves",
        "pointed_dripstone|pick;b:dripstone_caves", "sand|shovel;b:desert;b:beach", "red_sand|shovel;b:badlands",
        "gravel|shovel", "flint|shovel", "dirt|shovel", "coarse_dirt|shovel;b:savanna", "rooted_dirt|shovel;b:lush_caves",
        "podzol|silk;b:old_growth_pine_taiga", "mycelium|silk;b:mushroom_fields", "grass_block|silk", "clay_ball|shovel;b:swamp;b:lush_caves",
        "clay|shovel;b:swamp;b:lush_caves", "mud|bucket;b:mangrove_swamp", "snowball|shovel;b:snowy_plains", "ice|silk;b:frozen_ocean",
        "packed_ice|silk;b:ice_spikes;trader", "blue_ice|silk;b:frozen_ocean;trader", "obsidian|pick:diamond;bucket;s:ruined_portal",
        "crying_obsidian|pick:diamond;barter;s:ruined_portal", "terracotta|smelt:clay;pick;b:badlands", "red_terracotta|pick;b:badlands",
        "orange_terracotta|pick;b:badlands", "yellow_terracotta|pick;b:badlands", "white_terracotta|pick;b:badlands",
        "brown_terracotta|pick;b:badlands", "light_gray_terracotta|pick;b:badlands", "glass|smelt:sand",
        "brick|smelt:clay_ball", "cracked_stone_bricks|smelt:stone_bricks", "smooth_sandstone|smelt:sandstone",
        "smooth_quartz|smelt:quartz_block", "mossy_cobblestone|s:jungle_temple;s:village",
        // ores
        "coal|pick;y:0:192", "raw_iron|pick:stone;y:-24:56", "iron_ingot|smelt:raw_iron;s:village;s:shipwreck",
        "raw_copper|pick:stone;y:-16:112;b:dripstone_caves", "copper_ingot|smelt:raw_copper", "raw_gold|pick:iron;y:-64:32;b:badlands",
        "gold_ingot|smelt:raw_gold;barter", "gold_nugget|nether;m:zombified_piglin", "diamond|pick:iron;y:-64:16;chest",
        "emerald|pick:iron;b:windswept_hills;t:farmer", "lapis_lazuli|pick:stone;y:-64:64;t:cleric", "redstone|pick:iron;y:-64:16;t:cleric",
        "quartz|pick;nether;barter", "ancient_debris|pick:diamond;nether;y:8:22", "netherite_scrap|smelt:ancient_debris",
        "charcoal|smelt:oak_log",
        // the Nether and the End
        "netherrack|pick;nether", "nether_brick|smelt:netherrack", "soul_sand|shovel;b:soul_sand_valley", "soul_soil|shovel;b:soul_sand_valley",
        "basalt|pick;b:basalt_deltas", "blackstone|pick;b:basalt_deltas;s:bastion_remnant", "magma_block|pick;nether",
        "glowstone_dust|nether;m:witch;t:cleric", "glowstone|nether", "shroomlight|hoe;b:crimson_forest;b:warped_forest",
        "crimson_stem|axe;b:crimson_forest", "warped_stem|axe;b:warped_forest", "crimson_nylium|silk;b:crimson_forest",
        "warped_nylium|silk;b:warped_forest", "nether_wart|s:nether_fortress;s:bastion_remnant", "weeping_vines|shear;b:crimson_forest",
        "twisting_vines|shear;b:warped_forest", "end_stone|pick;end", "chorus_fruit|end", "popped_chorus_fruit|smelt:chorus_fruit",
        "shulker_shell|m:shulker;s:end_city", "dragon_breath|end", "end_rod|s:end_city",
        // the sea
        "prismarine_shard|m:guardian;s:ocean_monument", "prismarine_crystals|m:guardian;s:ocean_monument",
        "sponge|smelt:wet_sponge;m:elder_guardian", "wet_sponge|s:ocean_monument", "sea_lantern|silk;s:ocean_monument",
        "kelp|b:ocean", "dried_kelp|smelt:kelp", "sea_pickle|b:warm_ocean", "seagrass|shear;b:ocean", "nautilus_shell|fish;m:drowned;t:wandering_trader",
        "heart_of_the_sea|s:buried_treasure", "trident|m:drowned", "scute|farm", "ink_sac|m:squid;t:wandering_trader", "glow_ink_sac|m:glow_squid",
        "lily_pad|b:swamp;fish", "tube_coral_block|pick;b:warm_ocean", "brain_coral_block|pick;b:warm_ocean",
        "bubble_coral_block|pick;b:warm_ocean", "fire_coral_block|pick;b:warm_ocean", "horn_coral_block|pick;b:warm_ocean",
        // wood and plants
        "oak_log|axe;b:forest;b:plains", "spruce_log|axe;b:taiga", "birch_log|axe;b:birch_forest", "jungle_log|axe;b:jungle",
        "acacia_log|axe;b:savanna", "dark_oak_log|axe;b:dark_forest", "mangrove_log|axe;b:mangrove_swamp", "mangrove_roots|axe;b:mangrove_swamp",
        "bamboo|b:bamboo_jungle;b:jungle", "sugar_cane|farm;b:river", "cactus|b:desert;b:badlands", "vine|shear;b:jungle;b:swamp",
        "moss_block|hoe;b:lush_caves;trader", "azalea|b:lush_caves", "flowering_azalea|b:lush_caves", "glow_berries|b:lush_caves",
        "glow_lichen|shear", "spore_blossom|b:lush_caves;trader", "big_dripleaf|axe;b:lush_caves;trader", "small_dripleaf|shear;b:lush_caves",
        "hanging_roots|shear;b:lush_caves", "oak_leaves|shear;silk", "spruce_leaves|shear;silk", "birch_leaves|shear;silk",
        "jungle_leaves|shear;silk", "acacia_leaves|shear;silk", "dark_oak_leaves|shear;silk", "mangrove_leaves|shear;silk",
        "azalea_leaves|shear;silk", "red_mushroom|b:mushroom_fields;b:swamp", "brown_mushroom|b:mushroom_fields;b:swamp",
        "dandelion|b:plains;b:flower_forest", "poppy|b:plains;b:flower_forest", "blue_orchid|b:swamp", "allium|b:flower_forest",
        "azure_bluet|b:plains;b:flower_forest", "red_tulip|b:flower_forest", "orange_tulip|b:flower_forest", "white_tulip|b:flower_forest",
        "pink_tulip|b:flower_forest", "oxeye_daisy|b:plains;b:flower_forest", "cornflower|b:plains;b:flower_forest",
        "lily_of_the_valley|b:forest;b:flower_forest", "sunflower|b:sunflower_plains", "lilac|b:forest;b:flower_forest",
        "rose_bush|b:forest;b:flower_forest", "peony|b:forest;b:flower_forest", "wither_rose|m:wither", "sweet_berries|b:taiga",
        "cocoa_beans|b:jungle", "pumpkin|farm;b:plains", "melon_slice|farm;b:jungle", "wheat|farm;s:village", "carrot|farm;m:zombie;s:village",
        "potato|farm;m:zombie;s:village", "beetroot|farm;s:village", "dead_bush|shear;b:desert", "fern|shear;b:taiga", "grass|shear",
        "tall_grass|shear", "large_fern|shear;b:taiga", "cobweb|shear;s:mineshaft", "bee_nest|silk;b:flower_forest", "honeycomb|shear;b:flower_forest",
        // mobs
        "string|m:spider;s:mineshaft", "feather|m:chicken", "leather|m:cow;m:horse", "rabbit_hide|m:rabbit", "bone|m:skeleton;fish",
        "gunpowder|m:creeper;m:ghast", "slime_ball|m:slime;b:swamp", "ender_pearl|m:enderman;t:cleric", "blaze_rod|m:blaze;s:nether_fortress",
        "ghast_tear|m:ghast", "phantom_membrane|m:phantom", "spider_eye|m:spider;m:witch", "rotten_flesh|m:zombie",
        "white_wool|shear;m:sheep;t:shepherd", "egg|m:chicken", "nether_star|m:wither", "totem_of_undying|m:evoker;s:woodland_mansion",
        "echo_shard|s:ancient_city", "sculk|silk;b:deep_dark", "sculk_sensor|hoe;b:deep_dark", "sculk_catalyst|hoe;b:deep_dark",
        "sculk_shrieker|hoe;b:deep_dark", "goat_horn|m:goat", "wither_skeleton_skull|m:wither_skeleton;s:nether_fortress",
        "ochre_froglight|m:frog", "verdant_froglight|m:frog", "pearlescent_froglight|m:frog",
        // finds
        "name_tag|fish;chest;t:librarian", "saddle|fish;chest;t:leatherworker", "bell|s:village;t:armorer", "enchanted_golden_apple|chest",
        "dragon_egg|end", "elytra|s:end_city",
    };

    /** Written in two parts, so the test of the language files does not take it for a whole key. */
    private static final String PREFIX = "litematica_materialshare" + ".acquire.";

    private static final Map<String, List<String>> WAYS = new HashMap<>();

    static {
        for (String row : TABLE) {
            int bar = row.indexOf('|');
            WAYS.put("minecraft:" + row.substring(0, bar), List.of(row.substring(bar + 1).split(";")));
        }
    }

    private Acquire() {
    }

    public static int size() {
        return WAYS.size();
    }

    public static List<String> codes(String itemId) {
        return WAYS.getOrDefault(itemId, List.of());
    }

    public static boolean known(String itemId) {
        return WAYS.containsKey(itemId);
    }

    /**
     * The ways to get an item as short texts ("Pickaxe (iron or better)", "Y -64 to 16", "Biome: Jungle"), empty when
     * the table does not know it. {@code itemName} names items (for "smelt ...").
     */
    public static List<String> texts(String itemId, Translator tr, java.util.function.Function<String, String> itemName) {
        List<String> out = new ArrayList<>();
        for (String code : codes(itemId)) {
            out.add(text(code, tr, itemName));
        }
        return out;
    }

    static String text(String code, Translator tr, java.util.function.Function<String, String> itemName) {
        String p = PREFIX;
        int colon = code.indexOf(':');
        String kind = colon < 0 ? code : code.substring(0, colon);
        String arg = colon < 0 ? "" : code.substring(colon + 1);
        return switch (kind) {
            case "pick" -> arg.isEmpty() ? tr.tr("litematica_materialshare.acquire.pick")
                    : tr.tr("litematica_materialshare.acquire.pick.tier", tr.tr(p + "tier." + arg));
            case "y" -> {
                String[] lh = arg.split(":");
                yield tr.tr("litematica_materialshare.acquire.y", lh[0], lh.length > 1 ? lh[1] : lh[0]);
            }
            case "b" -> tr.tr("litematica_materialshare.acquire.biome", tr.tr("biome.minecraft." + arg));
            case "s" -> tr.tr("litematica_materialshare.acquire.structure", tr.tr(p + "struct." + arg));
            case "m" -> tr.tr("litematica_materialshare.acquire.mob", tr.tr("entity.minecraft." + arg));
            case "t" -> arg.equals("wandering_trader") ? tr.tr("litematica_materialshare.acquire.trader")
                    : tr.tr("litematica_materialshare.acquire.trade", tr.tr("entity.minecraft.villager." + arg));
            case "smelt" -> tr.tr("litematica_materialshare.acquire.smelt", itemName.apply("minecraft:" + arg));
            default -> tr.tr(p + kind);
        };
    }

    /** Every text key the table can use (for the test that both language files have them). */
    public static List<String> ownKeys() {
        List<String> keys = new ArrayList<>();
        String p = PREFIX;
        for (String k : List.of("pick", "pick.tier", "y", "biome", "structure", "mob", "trade", "trader", "smelt", "axe", "shovel",
                "hoe", "shear", "silk", "nether", "end", "fish", "farm", "barter", "chest", "bucket", "tier.stone", "tier.iron",
                "tier.diamond", "title")) {
            keys.add(p + k);
        }
        STRUCTURES.forEach(s -> keys.add(p + "struct." + s));
        return keys;
    }
}
