package io.biomesense.catalog;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete, authoritative catalog of all 68 vanilla biomes up to Minecraft / Paper 26.4.1,
 * including the 2026 drops:
 * - 26.2 ("Chaos Cubed"): minecraft:sulfur_caves
 * - 26.3 ("Wilderness Bound"): minecraft:dappled_forest
 * - 26.4 ("Deep Freeze"): minecraft:ice_caves
 */
public final class VanillaBiomes2641 {

    private static final Map<String, BiomeProfile> BY_KEY;

    static {
        Map<String, BiomeProfile> map = new LinkedHashMap<>(96);
        for (BiomeProfile profile : buildAll()) {
            map.put(profile.key(), profile);
        }
        BY_KEY = Collections.unmodifiableMap(map);
    }

    private VanillaBiomes2641() {
    }

    public static Map<String, BiomeProfile> all() {
        return BY_KEY;
    }

    public static BiomeProfile get(String key) {
        return BY_KEY.get(BiomeProfile.normalizeKey(key));
    }

    private static List<BiomeProfile> buildAll() {
        return List.of(
                // === 2026 Game Drops & Modern Signature Biomes ===
                new BiomeProfile(
                        "minecraft:ice_caves", "冰晶洞窟", "Ice Caves", "凝霜垂冰 · 幽寒回响", "❄",
                        "#9EE8FF", "#E6FAFF", BiomeFamily.FROZEN_ABYSS_CAVE, BiomeRarity.LANDMARK, true, "26.4",
                        "minecraft:block.ice_crystal.ambient", 0.50f, 1.05f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:dappled_forest", "斑驳秋林", "Dappled Forest", "金杨落叶 · 秋光斑驳", "🍂",
                        "#F4A236", "#E25B3B", BiomeFamily.AUTUMN_WOODLAND, BiomeRarity.LANDMARK, false, "26.3",
                        "minecraft:block.poplar_leaves.ambient", 0.48f, 1.00f, "ORANGE_POPLAR_LEAVES"
                ),
                new BiomeProfile(
                        "minecraft:sulfur_caves", "硫磺洞窟", "Sulfur Caves", "沸泉毒霭 · 硫火暗涌", "☣",
                        "#F5DF4D", "#C97A1E", BiomeFamily.SULFUR_VOLCANIC_CAVE, BiomeRarity.LANDMARK, true, "26.2",
                        "minecraft:block.potent_sulfur.noxious_gas", 0.42f, 0.95f, "SULFUR_BUBBLES"
                ),
                new BiomeProfile(
                        "minecraft:pale_garden", "苍白之园", "Pale Garden", "枯枝静寂 · 嘎枝潜影", "🥀",
                        "#D2D5D9", "#8E949E", BiomeFamily.PALE_HAUNTED, BiomeRarity.LANDMARK, false, "1.21.4",
                        "minecraft:block.creaking_heart.idle", 0.46f, 0.96f, "PALE_OAK_LEAVES"
                ),
                new BiomeProfile(
                        "minecraft:cherry_grove", "樱花树林", "Cherry Grove", "绯云落瓣 · 春风入怀", "🌸",
                        "#FFB7D5", "#FF7EB6", BiomeFamily.CHERRY_BLOSSOM, BiomeRarity.LANDMARK, false, "1.20",
                        "minecraft:block.amethyst_block.chime", 0.45f, 1.25f, "CHERRY_LEAVES"
                ),

                // === Subterranean Cave Biomes ===
                new BiomeProfile(
                        "minecraft:deep_dark", "深暗之域", "Deep Dark", "幽匿脉动 · 万籁俱寂", "👁",
                        "#178796", "#0A3A4A", BiomeFamily.DEEP_DARK_ABYSS, BiomeRarity.LANDMARK, true, "1.19",
                        "minecraft:block.sculk_catalyst.bloom", 0.44f, 0.85f, "SCULK_SOUL"
                ),
                new BiomeProfile(
                        "minecraft:lush_caves", "繁茂洞窟", "Lush Caves", "孢花垂藤 · 萤光幽谷", "🌿",
                        "#7AE582", "#F7B2D9", BiomeFamily.KARST_CAVE, BiomeRarity.LANDMARK, true, "1.18",
                        "minecraft:entity.allay.ambient_without_item", 0.36f, 1.15f, "SPORE_BLOSSOM_AIR"
                ),
                new BiomeProfile(
                        "minecraft:dripstone_caves", "溶洞", "Dripstone Caves", "钟乳滴水 · 石笋峥嵘", "🪨",
                        "#C29B7F", "#876754", BiomeFamily.KARST_CAVE, BiomeRarity.DISTINCT, true, "1.18",
                        "minecraft:block.pointed_dripstone.drip_water", 0.50f, 0.95f, "FALLING_DRIPSTONE_WATER"
                ),

                // === Plains & Meadows ===
                new BiomeProfile(
                        "minecraft:plains", "平原", "Plains", "沃野千里 · 清风徐来", "🌾",
                        "#9CD66C", "#D8F2A0", BiomeFamily.PLAINS_MEADOW, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.note_block.flute", 0.28f, 1.15f, ""
                ),
                new BiomeProfile(
                        "minecraft:sunflower_plains", "向日葵平原", "Sunflower Plains", "金葵向阳 · 晴光万里", "🌻",
                        "#FFE055", "#9ED96B", BiomeFamily.PLAINS_MEADOW, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.note_block.chime", 0.34f, 1.25f, "FALLING_NECTAR"
                ),
                new BiomeProfile(
                        "minecraft:meadow", "草甸", "Meadow", "高山花茵 · 云牧清音", "🌼",
                        "#7FD89A", "#C4F2B6", BiomeFamily.PLAINS_MEADOW, BiomeRarity.DISTINCT, false, "1.18",
                        "minecraft:block.note_block.flute", 0.34f, 1.32f, "FALLING_NECTAR"
                ),

                // === Temperate Forests ===
                new BiomeProfile(
                        "minecraft:forest", "森林", "Forest", "翠盖摇风 · 林影婆娑", "🌳",
                        "#5BBF62", "#A5E38D", BiomeFamily.TEMPERATE_FOREST, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.azalea_leaves.step", 0.32f, 1.05f, ""
                ),
                new BiomeProfile(
                        "minecraft:flower_forest", "繁花森林", "Flower Forest", "百花织锦 · 蝶舞林间", "💐",
                        "#FF94C2", "#8CE08A", BiomeFamily.TEMPERATE_FOREST, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.amethyst_block.chime", 0.38f, 1.30f, "FALLING_NECTAR"
                ),
                new BiomeProfile(
                        "minecraft:birch_forest", "桦木森林", "Birch Forest", "白桦疏影 · 晴林清昼", "🍃",
                        "#B5E48C", "#EDF6D5", BiomeFamily.TEMPERATE_FOREST, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.azalea_leaves.step", 0.30f, 1.18f, ""
                ),
                new BiomeProfile(
                        "minecraft:old_growth_birch_forest", "原始桦木森林", "Old Growth Birch Forest", "古桦参天 · 静沐晨晖", "🌿",
                        "#C7E893", "#F4F9DF", BiomeFamily.TEMPERATE_FOREST, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.note_block.flute", 0.32f, 1.22f, ""
                ),
                new BiomeProfile(
                        "minecraft:dark_forest", "黑森林", "Dark Forest", "浓荫蔽日 · 巨蕈幽深", "🍄",
                        "#2F6E3B", "#6D8F53", BiomeFamily.TEMPERATE_FOREST, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.moss.step", 0.36f, 0.82f, "SPORE_BLOSSOM_AIR"
                ),

                // === Boreal Taiga ===
                new BiomeProfile(
                        "minecraft:taiga", "针叶林", "Taiga", "苍松翠柏 · 寒林清露", "🌲",
                        "#4C9A7F", "#8AC4A8", BiomeFamily.TAIGA_BOREAL, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.azalea_leaves.step", 0.30f, 0.92f, ""
                ),
                new BiomeProfile(
                        "minecraft:old_growth_pine_taiga", "原始松木针叶林", "Old Growth Pine Taiga", "古松覆苔 · 幽林巨石", "🌲",
                        "#5C8D67", "#9C7E54", BiomeFamily.TAIGA_BOREAL, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.moss.step", 0.35f, 0.88f, ""
                ),
                new BiomeProfile(
                        "minecraft:old_growth_spruce_taiga", "原始云杉针叶林", "Old Growth Spruce Taiga", "巨杉入云 · 苍苔厚土", "🌲",
                        "#467E62", "#8E734B", BiomeFamily.TAIGA_BOREAL, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.moss.step", 0.35f, 0.85f, ""
                ),

                // === Tropical Jungles ===
                new BiomeProfile(
                        "minecraft:jungle", "丛林", "Jungle", "藤蔓交织 · 万木葱茏", "🌴",
                        "#35C94B", "#A0F06C", BiomeFamily.JUNGLE_TROPICAL, BiomeRarity.DISTINCT, false, "1.2",
                        "minecraft:block.note_block.xylophone", 0.34f, 1.10f, "SPORE_BLOSSOM_AIR"
                ),
                new BiomeProfile(
                        "minecraft:sparse_jungle", "稀疏丛林", "Sparse Jungle", "雨林边际 · 暖风舒朗", "🌴",
                        "#56CF5E", "#B6F086", BiomeFamily.JUNGLE_TROPICAL, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.azalea_leaves.step", 0.30f, 1.10f, ""
                ),
                new BiomeProfile(
                        "minecraft:bamboo_jungle", "竹林", "Bamboo Jungle", "翠竹千竿 · 风动清韵", "🎋",
                        "#70E052", "#C7F97A", BiomeFamily.JUNGLE_TROPICAL, BiomeRarity.LANDMARK, false, "1.14",
                        "minecraft:block.note_block.xylophone", 0.38f, 1.35f, ""
                ),

                // === Savanna ===
                new BiomeProfile(
                        "minecraft:savanna", "热带草原", "Savanna", "金草莽原 · 合欢斜阳", "🦁",
                        "#C7B456", "#E5D37E", BiomeFamily.SAVANNA_SCRUB, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.note_block.flute", 0.30f, 0.92f, ""
                ),
                new BiomeProfile(
                        "minecraft:savanna_plateau", "热带高原", "Savanna Plateau", "旱原高台 · 旷野长风", "🌄",
                        "#D1B958", "#F0DC8A", BiomeFamily.SAVANNA_SCRUB, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.note_block.flute", 0.32f, 0.98f, ""
                ),
                new BiomeProfile(
                        "minecraft:windswept_savanna", "风袭热带草原", "Windswept Savanna", "断崖狂飙 · 荒岩猎风", "🌪",
                        "#C8A95B", "#A89F91", BiomeFamily.SAVANNA_SCRUB, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.sand.idle", 0.34f, 1.15f, ""
                ),

                // === Deserts & Badlands ===
                new BiomeProfile(
                        "minecraft:desert", "沙漠", "Desert", "黄沙漫卷 · 大漠孤烟", "🏜",
                        "#F5D47A", "#E6A95C", BiomeFamily.ARID_DESERT, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.sand.idle", 0.38f, 0.95f, ""
                ),
                new BiomeProfile(
                        "minecraft:badlands", "恶地", "Badlands", "赤陶层峦 · 烈日红岩", "🧱",
                        "#E07A43", "#F2B366", BiomeFamily.MESA_BADLANDS, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.sand.idle", 0.38f, 0.88f, ""
                ),
                new BiomeProfile(
                        "minecraft:wooded_badlands", "疏林恶地", "Wooded Badlands", "红崖枯橡 · 荒岗孤影", "🍂",
                        "#C97A4B", "#9E9B5C", BiomeFamily.MESA_BADLANDS, BiomeRarity.DISTINCT, false, "1.7",
                        "minecraft:block.sand.idle", 0.34f, 0.92f, ""
                ),
                new BiomeProfile(
                        "minecraft:eroded_badlands", "风蚀恶地", "Eroded Badlands", "丹霞奇柱 · 岁月雕痕", "⛰",
                        "#F06B43", "#FFD07B", BiomeFamily.MESA_BADLANDS, BiomeRarity.LANDMARK, false, "1.7",
                        "minecraft:block.sand.idle", 0.40f, 1.05f, ""
                ),

                // === Swamps & Wetlands ===
                new BiomeProfile(
                        "minecraft:swamp", "沼泽", "Swamp", "睡莲浮水 · 雾笼浅滩", "🐸",
                        "#6A8E5A", "#95A874", BiomeFamily.SWAMP_WETLAND, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.bubble_column.upwards_ambient", 0.28f, 0.90f, ""
                ),
                new BiomeProfile(
                        "minecraft:mangrove_swamp", "红树林沼泽", "Mangrove Swamp", "盘根错节 · 泥泽萤鸣", "🦀",
                        "#5C9E63", "#8F6A48", BiomeFamily.SWAMP_WETLAND, BiomeRarity.LANDMARK, false, "1.19",
                        "minecraft:block.moss.step", 0.36f, 0.88f, "SPORE_BLOSSOM_AIR"
                ),

                // === Windswept Highlands ===
                new BiomeProfile(
                        "minecraft:windswept_hills", "风袭丘陵", "Windswept Hills", "峻岭长风 · 云崖苍茫", "🏔",
                        "#8FA89B", "#C5D4CC", BiomeFamily.WINDSWEPT_HIGHLAND, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.note_block.flute", 0.28f, 1.25f, ""
                ),
                new BiomeProfile(
                        "minecraft:windswept_forest", "风袭森林", "Windswept Forest", "峭壁寒松 · 劲风穿林", "🌲",
                        "#6F9E80", "#AEC9B8", BiomeFamily.WINDSWEPT_HIGHLAND, BiomeRarity.COMMON, false, "1.18",
                        "minecraft:block.azalea_leaves.step", 0.30f, 1.12f, ""
                ),
                new BiomeProfile(
                        "minecraft:windswept_gravelly_hills", "风袭沙砾丘陵", "Windswept Gravelly Hills", "碎石荒坡 · 苍风凛冽", "🪨",
                        "#9AA1A6", "#C8CDD1", BiomeFamily.WINDSWEPT_HIGHLAND, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.sand.idle", 0.26f, 1.20f, ""
                ),

                // === Alpine Mountains & Peaks ===
                new BiomeProfile(
                        "minecraft:grove", "雪林", "Grove", "林海雪原 · 银杉静谧", "🌨",
                        "#B8E3E8", "#EAF9FC", BiomeFamily.ALPINE_PEAKS, BiomeRarity.DISTINCT, false, "1.18",
                        "minecraft:block.snow.step", 0.34f, 1.10f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:snowy_slopes", "积雪山坡", "Snowy Slopes", "粉雪覆岭 · 寒山远眺", "🏔",
                        "#C7ECFA", "#FFFFFF", BiomeFamily.ALPINE_PEAKS, BiomeRarity.DISTINCT, false, "1.18",
                        "minecraft:block.snow.step", 0.35f, 1.15f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:jagged_peaks", "尖峭山峰", "Jagged Peaks", "万仞雪巅 · 云海苍穹", "⛰",
                        "#E0F6FF", "#99D6FF", BiomeFamily.ALPINE_PEAKS, BiomeRarity.LANDMARK, false, "1.18",
                        "minecraft:block.amethyst_block.chime", 0.42f, 1.40f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:frozen_peaks", "冰封山峰", "Frozen Peaks", "玄冰绝顶 · 寒彻九霄", "🧊",
                        "#A6E1FF", "#E8F9FF", BiomeFamily.ALPINE_PEAKS, BiomeRarity.LANDMARK, false, "1.18",
                        "minecraft:block.ice_crystal.ambient", 0.40f, 1.20f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:stony_peaks", "裸岩山峰", "Stony Peaks", "白石危峰 · 晴岚破云", "⛰",
                        "#B8BFC4", "#E6EAEB", BiomeFamily.ALPINE_PEAKS, BiomeRarity.DISTINCT, false, "1.18",
                        "minecraft:block.note_block.chime", 0.34f, 1.05f, ""
                ),

                // === Snowy Tundra & Ice ===
                new BiomeProfile(
                        "minecraft:snowy_plains", "积雪平原", "Snowy Plains", "银装素裹 · 旷野无垠", "❄",
                        "#D4F1FA", "#FFFFFF", BiomeFamily.SNOWY_TUNDRA, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.snow.step", 0.30f, 1.05f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:snowy_taiga", "积雪针叶林", "Snowy Taiga", "霜雪压枝 · 寒松静立", "🌲",
                        "#9BD4D9", "#E6F7FA", BiomeFamily.SNOWY_TUNDRA, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.snow.step", 0.30f, 1.00f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:ice_spikes", "冰刺之地", "Ice Spikes", "寒晶耸立 · 幻境冰林", "🧊",
                        "#7AD7FF", "#D9F7FF", BiomeFamily.SNOWY_TUNDRA, BiomeRarity.LANDMARK, false, "1.7",
                        "minecraft:block.ice_crystal.ambient", 0.44f, 1.28f, "SNOWFLAKE"
                ),

                // === Rivers, Beaches & Shores (Transient Corridors) ===
                new BiomeProfile(
                        "minecraft:river", "河流", "River", "碧水潺湲 · 顺流而下", "🌊",
                        "#5EB8FF", "#A8DCFF", BiomeFamily.RIVER_SHORE, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.bubble_column.upwards_ambient", 0.24f, 1.15f, ""
                ),
                new BiomeProfile(
                        "minecraft:frozen_river", "冻河", "Frozen River", "冰封玉带 · 寒流潜行", "🧊",
                        "#9AD8FA", "#DCF5FF", BiomeFamily.RIVER_SHORE, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.snow.step", 0.24f, 1.15f, ""
                ),
                new BiomeProfile(
                        "minecraft:beach", "沙滩", "Beach", "金沙拍岸 · 潮声轻吟", "🏖",
                        "#F7E39C", "#FFF4CC", BiomeFamily.RIVER_SHORE, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.sand.idle", 0.24f, 1.10f, ""
                ),
                new BiomeProfile(
                        "minecraft:snowy_beach", "积雪沙滩", "Snowy Beach", "寒潮覆雪 · 寂静海汀", "❄",
                        "#DCEFF7", "#FAF3DC", BiomeFamily.RIVER_SHORE, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.snow.step", 0.24f, 1.10f, ""
                ),
                new BiomeProfile(
                        "minecraft:stony_shore", "石岸", "Stony Shore", "惊涛拍岸 · 乱石穿空", "🪨",
                        "#9BA3AB", "#C7CFD6", BiomeFamily.RIVER_SHORE, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.bubble_column.upwards_ambient", 0.24f, 0.95f, ""
                ),

                // === Oceans ===
                new BiomeProfile(
                        "minecraft:ocean", "海洋", "Ocean", "沧海浩瀚 · 碧波万顷", "🌊",
                        "#3D9BE9", "#85CAFF", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.0",
                        "minecraft:block.conduit.ambient.short", 0.30f, 1.10f, ""
                ),
                new BiomeProfile(
                        "minecraft:deep_ocean", "深海", "Deep Ocean", "幽蓝深渊 · 潜流暗涌", "🌊",
                        "#1F66B5", "#5BA2E6", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.7",
                        "minecraft:block.conduit.ambient.short", 0.32f, 0.92f, ""
                ),
                new BiomeProfile(
                        "minecraft:warm_ocean", "暖水海洋", "Warm Ocean", "珊瑚绚烂 · 碧海晴波", "🐠",
                        "#30E3CA", "#87F5FB", BiomeFamily.OCEANIC, BiomeRarity.DISTINCT, false, "1.13",
                        "minecraft:block.conduit.ambient.short", 0.36f, 1.25f, "GLOW"
                ),
                new BiomeProfile(
                        "minecraft:lukewarm_ocean", "温水海洋", "Lukewarm Ocean", "暖流轻抚 · 浅海微澜", "🌊",
                        "#3EC1D3", "#98E8F2", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.13",
                        "minecraft:block.conduit.ambient.short", 0.30f, 1.15f, ""
                ),
                new BiomeProfile(
                        "minecraft:deep_lukewarm_ocean", "温水深海", "Deep Lukewarm Ocean", "温洋深处 · 静水流深", "🌊",
                        "#278EA5", "#6BC9DB", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.13",
                        "minecraft:block.conduit.ambient.short", 0.32f, 0.98f, ""
                ),
                new BiomeProfile(
                        "minecraft:cold_ocean", "冷水海洋", "Cold Ocean", "寒涛微凛 · 苍海茫茫", "🌊",
                        "#3C78B8", "#7FB0E0", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.13",
                        "minecraft:block.conduit.ambient.short", 0.30f, 0.95f, ""
                ),
                new BiomeProfile(
                        "minecraft:deep_cold_ocean", "冷水深海", "Deep Cold Ocean", "寒渊幽邃 · 暗潮无声", "🌊",
                        "#244E82", "#5A87BA", BiomeFamily.OCEANIC, BiomeRarity.COMMON, false, "1.13",
                        "minecraft:block.conduit.ambient.short", 0.32f, 0.85f, ""
                ),
                new BiomeProfile(
                        "minecraft:frozen_ocean", "冻洋", "Frozen Ocean", "浮冰千里 · 极海苍茫", "🧊",
                        "#82C4FA", "#D7F2FF", BiomeFamily.OCEANIC, BiomeRarity.DISTINCT, false, "1.0",
                        "minecraft:block.ice_crystal.ambient", 0.34f, 1.10f, "SNOWFLAKE"
                ),
                new BiomeProfile(
                        "minecraft:deep_frozen_ocean", "冻洋深海", "Deep Frozen Ocean", "冰山林立 · 极渊寒海", "🧊",
                        "#5C9ED9", "#BBE6FF", BiomeFamily.OCEANIC, BiomeRarity.DISTINCT, false, "1.13",
                        "minecraft:block.ice_crystal.ambient", 0.36f, 0.95f, "SNOWFLAKE"
                ),

                // === Rare Mushroom Island ===
                new BiomeProfile(
                        "minecraft:mushroom_fields", "蘑菇岛", "Mushroom Fields", "菌丝净土 · 世外奇洲", "🍄",
                        "#D485C9", "#B5A8BA", BiomeFamily.MUSHROOM_ISLE, BiomeRarity.LANDMARK, false, "1.0",
                        "minecraft:block.amethyst_block.chime", 0.44f, 1.15f, "SPORE_BLOSSOM_AIR"
                ),

                // === The Nether ===
                new BiomeProfile(
                        "minecraft:nether_wastes", "下界荒地", "Nether Wastes", "熔岩炽海 · 余烬焦土", "🔥",
                        "#D9534F", "#FF9F68", BiomeFamily.NETHER_HELLSCAPE, BiomeRarity.DISTINCT, false, "1.0",
                        "minecraft:ambient.nether_wastes.additions", 0.38f, 1.00f, "ASH"
                ),
                new BiomeProfile(
                        "minecraft:crimson_forest", "绯红森林", "Crimson Forest", "赤菌弥漫 · 血色巨林", "🩸",
                        "#E63946", "#FF858D", BiomeFamily.NETHER_HELLSCAPE, BiomeRarity.LANDMARK, false, "1.16",
                        "minecraft:ambient.crimson_forest.additions", 0.42f, 1.00f, "CRIMSON_SPORE"
                ),
                new BiomeProfile(
                        "minecraft:warped_forest", "诡异森林", "Warped Forest", "幽蓝诡菌 · 异界迷林", "🌀",
                        "#1ECBE1", "#7AF5D8", BiomeFamily.NETHER_HELLSCAPE, BiomeRarity.LANDMARK, false, "1.16",
                        "minecraft:ambient.warped_forest.additions", 0.42f, 1.05f, "WARPED_SPORE"
                ),
                new BiomeProfile(
                        "minecraft:soul_sand_valley", "灵魂沙峡谷", "Soul Sand Valley", "苍炎幽骨 · 亡魂低语", "👻",
                        "#5CE1E6", "#8799A3", BiomeFamily.NETHER_HELLSCAPE, BiomeRarity.LANDMARK, false, "1.16",
                        "minecraft:ambient.soul_sand_valley.additions", 0.42f, 0.95f, "SOUL"
                ),
                new BiomeProfile(
                        "minecraft:basalt_deltas", "玄武岩三角洲", "Basalt Deltas", "黑石柱林 · 灰烬飘零", "🌋",
                        "#8C939E", "#FF7847", BiomeFamily.NETHER_HELLSCAPE, BiomeRarity.LANDMARK, false, "1.16",
                        "minecraft:ambient.basalt_deltas.additions", 0.42f, 0.92f, "WHITE_ASH"
                ),

                // === The End & Void ===
                new BiomeProfile(
                        "minecraft:the_end", "末地", "The End", "终末孤岛 · 龙影虚空", "🔮",
                        "#D8B4F8", "#F3E8FF", BiomeFamily.END_VOID, BiomeRarity.LANDMARK, false, "1.0",
                        "minecraft:block.end_portal_frame.fill", 0.38f, 0.85f, "PORTAL"
                ),
                new BiomeProfile(
                        "minecraft:end_highlands", "末地高地", "End Highlands", "紫颂繁枝 · 浮空远城", "🔮",
                        "#C792EA", "#EDE2FA", BiomeFamily.END_VOID, BiomeRarity.LANDMARK, false, "1.9",
                        "minecraft:block.amethyst_block.chime", 0.38f, 0.82f, "END_ROD"
                ),
                new BiomeProfile(
                        "minecraft:end_midlands", "末地内陆", "End Midlands", "苍黄浮陆 · 寂静星渊", "✨",
                        "#DEC98A", "#C792EA", BiomeFamily.END_VOID, BiomeRarity.DISTINCT, false, "1.9",
                        "minecraft:block.amethyst_block.chime", 0.32f, 0.78f, "PORTAL"
                ),
                new BiomeProfile(
                        "minecraft:small_end_islands", "末地小型岛屿", "Small End Islands", "碎星浮石 · 万丈虚空", "✨",
                        "#B39DDB", "#E6DCFA", BiomeFamily.END_VOID, BiomeRarity.DISTINCT, false, "1.9",
                        "minecraft:block.amethyst_block.chime", 0.30f, 0.75f, "PORTAL"
                ),
                new BiomeProfile(
                        "minecraft:end_barrens", "末地荒地", "End Barrens", "孤岛尽头 · 虚无边际", "🌑",
                        "#A99BBD", "#DDD6E8", BiomeFamily.END_VOID, BiomeRarity.COMMON, false, "1.9",
                        "minecraft:block.amethyst_block.chime", 0.28f, 0.72f, ""
                ),
                new BiomeProfile(
                        "minecraft:the_void", "虚空", "The Void", "万物归零 · 无尽深空", "⚫",
                        "#7C8594", "#B8C0CC", BiomeFamily.END_VOID, BiomeRarity.DISTINCT, false, "1.9",
                        "minecraft:block.amethyst_block.chime", 0.30f, 0.65f, ""
                )
        );
    }
}
