package dev.cobbleregions.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parsed form of {@code cobbleregions.json}. See the README for every field.
 * Parsing is hand-rolled (rather than Gson reflection) so legend entries can be
 * either a plain string or an object, and so errors name the offending field.
 */
public final class CobbleRegionsConfig {

    public boolean enabled = true;

    // Ocean. The natural continent noise is squeezed into a band: the shallow band on the shelf around
    // landmasses, the deep band out in the open ocean, blended across the slope in between.
    public double shallowMin = -0.42, shallowMax = -0.20;  // vanilla "ocean" range is -0.455..-0.19
    public double oceanMin = -0.85, oceanMax = -0.50;      // deep ocean; Terralith turns < -0.91 into mushroom/odd islands
    public double shelfWidth = 256;   // blocks of shallow water out from the coast
    public double slopeWidth = 768;   // blocks over which it deepens to the open-ocean band
    public final List<Region> exclusions = new ArrayList<>();

    // Coast and land shaping
    public double coastWidth = 128;
    public double inlandDistance = 320;
    public double coastContinentalness = -0.12;
    public double inlandContinentalness = 0.45;
    public double variation = 0.2;
    public double coastNoiseScale = 160;
    public double coastNoiseAmount = 48;

    // Biome-border blending, on top of the coast wobble: a large octave bends borders into organic shapes,
    // a detail octave makes them ragged, and dither interleaves neighbouring biomes in a narrow fringe.
    public double blendScale = 300, blendAmount = 70;
    public double blendDetailScale = 36, blendDetailAmount = 12;
    public double blendDither = 2;          // blocks; per 4x4-block biome cell
    public double blendSmoothing = 1.0;     // tiles; biome borders follow a blurred vote of nearby tiles, so corners round off and one-tile spurs taper
    public boolean smoothHeights = true;    // curved (bicubic) height interpolation between tiles

    /** Biomes the natural generator picked that CobbleRegions should leave alone (ids or #tags). */
    public final List<String> keepNaturalBiomes = new ArrayList<>(List.of(
            "#minecraft:is_ocean", "#minecraft:is_beach", "#minecraft:is_river", "#c:is_cave"));

    public final List<LandmassDef> landmasses = new ArrayList<>();
    public final Map<String, LegendEntry> legend = new LinkedHashMap<>();
    public final Map<String, List<String>> structureCodes = new LinkedHashMap<>();
    public final List<StructureRuleDef> structureRules = new ArrayList<>();

    public Integer spawnX, spawnZ;
    /** Block positions (x, z) a stronghold always generates under: the nearest stronghold ring position moves there. */
    public final java.util.List<int[]> strongholds = new java.util.ArrayList<>();
    /** Two buildings joined by teleporters, one of them on a remote sky island (gen/LeagueLink); null if none. */
    public JsonObject leagueLink;
    /** Normal (vanilla) generation returns beyond this many blocks from spawn (0 = never), blending over vanillaBlend, but never
     *  within vanillaKeepAway blocks of a landmass frame or of the league link's remote island. */
    public double vanillaBeyond = 0, vanillaBlend = 1500, vanillaKeepAway = 2000;
    /**
     * Cave biomes under game caves (converter CAVE_BIOMES): inside the circle, deep underground (12+ blocks under the
     * shaped ground) and between minY and maxY, the biome replaces whatever the natural cave biome is.
     */
    public record CaveBiome(String label, String biome, int x, int z, int radius, int minY, int maxY) {}
    public final List<CaveBiome> caveBiomes = new ArrayList<>();

    /** Random villages anywhere in the world. Off: the only villages are the ones the maps place. */
    public boolean randomVillages = false;
    /**
     * Legendary structures a map places don't also spawn at random. Only placed structures whose id
     * matches one of these patterns count as legendary (* matches anything); everything else, gyms
     * included, keeps spawning normally.
     */
    public final List<String> legendaryPatterns = new ArrayList<>(List.of("*:legendary/*", "*:mythical/*", "legendarymonuments:*"));
    /**
     * Terralith is switched on for new worlds when installed and loaded after other datapacks (its terrain wins). It is
     * optional: without it, Terralith biomes resolve through {@link #biomeFallbacks}. (The key keeps its old name.)
     */
    public boolean requireTerralith = true;
    /**
     * Biome id -> vanilla (or other) stand-ins, tried in order when the biome isn't in the world (its mod or datapack is
     * not installed), e.g. terralith:volcanic_peaks -> minecraft:stony_peaks. Written by tools/convert_atlas.py.
     */
    public final java.util.Map<String, List<String>> biomeFallbacks = new java.util.LinkedHashMap<>();
    /** Datapacks to switch on when a world is created, matched by (part of) their name. */
    public final List<String> enableDatapacks = new ArrayList<>();
    /**
     * Stand-ins until the hand-built buildings arrive, each on unless set to false: raftHuts (Pacifidlog's huts and boats),
     * treeHouses (a house on every Fortree platform, each its own size and style), townVillagers (a villager in each).
     */
    public final Map<String, Boolean> stopgaps = new LinkedHashMap<>();

    public boolean stopgap(String name) { return stopgaps.getOrDefault(name, true); }

    public final SkyIslandsDef skyIslands = new SkyIslandsDef();
    public final IsletsDef islets = new IsletsDef();

    /** Small natural islands in the open ocean. */
    public static final class IsletsDef {
        public boolean enabled = true;
        public double spacing = 1024;            // one possible islet per spacing x spacing blocks
        public double chance = 0.15;
        public double minRadius = 35, maxRadius = 190;
        public double minDistanceFromLand = 600; // blocks from any region island's matrix edge
        public double minPeak = 0.0, maxPeak = 0.35; // continentalness at the islet's centre (higher = taller)
    }

    /** CobbleRegions's own floating islands. They work with or without Terralith. */
    public static final class SkyIslandsDef {
        public boolean enabled = true;
        public boolean overLand = false;  // false: only over open ocean
        public double spacing = 448;      // one candidate island per spacing x spacing blocks
        public double chance = 0.35;      // chance a candidate becomes an island
        public double minRadius = 28, maxRadius = 80;
        public double minY = 150, maxY = 210;
        public final List<String> biomes = new ArrayList<>(List.of(
                "minecraft:meadow", "minecraft:cherry_grove", "minecraft:flower_forest", "minecraft:birch_forest"));
    }

    public record LandmassDef(String name, String matrix, int originX, int originZ, int cellSize, boolean spawn, String features, String places, String elevation) {}

    /**
     * Elevation levels 0-9 from an elevation map: {continentalness, erosion} each. Higher continentalness
     * raises the land; lower erosion makes it rugged. Roughly: 0 shore, 1 lowland, 3 hills, 5 foothills,
     * 6 mountains, 8 peaks, 9 highest summits.
     */
    public final double[][] elevationLevels = {
            {0.00, 0.45}, {0.08, 0.35}, {0.17, 0.15}, {0.28, -0.10}, {0.40, -0.25},
            {0.55, -0.40}, {0.70, -0.55}, {0.82, -0.70}, {0.92, -0.82}, {1.00, -0.92}};

    /**
     * Plateau tiles (elevation token with a {@code p} suffix, e.g. {@code 9p}): broad, smooth high ground instead of
     * crags, e.g. a summit site. Low erosion keeps the land high, while the ridge noise is pinned to a middling
     * peaks-and-valleys value, below the band where vanilla's jaggedness spline makes spikes (about 0.55 at erosion
     * -0.82). The peaks value rises from plateauPeaksRim on the plateau's edge tiles to plateauPeaksCrown at
     * plateauRiseTiles tiles in, so the plateau climbs gently toward its middle (about 198 -> 212 in vanilla's splines).
     */
    public double plateauErosion = -0.82, plateauPeaksRim = 0.30, plateauPeaksCrown = 0.50, plateauRiseTiles = 2;

    /**
     * height: continentalness target (how high the land sits). erosion: erosion target (low = rugged peaks,
     * high = flat); NaN = natural. Codes with height >= 0.75 and no erosion get mountain erosion (-0.7).
     */
    public record LegendEntry(Kind kind, String biome, double height, double erosion) {
        public LegendEntry(Kind kind, String biome, double height) {
            this(kind, biome, height, !Double.isNaN(height) && height >= 0.75 ? -0.7 : Double.NaN);
        }
        public enum Kind { OCEAN, NATURAL, VANILLA, BIOME }
        public static final LegendEntry OCEAN = new LegendEntry(Kind.OCEAN, null, Double.NaN);
        public static final LegendEntry NATURAL = new LegendEntry(Kind.NATURAL, null, Double.NaN);
        public static final LegendEntry VANILLA = new LegendEntry(Kind.VANILLA, null, Double.NaN);
    }

    public record StructureRuleDef(AreaDef area, List<String> allow, List<String> deny) {}

    /** Either a named area ("ocean", "land", "vanilla", "landmass:NAME", "everywhere") or a region. */
    public record AreaDef(String named, Region region) {}

    public static CobbleRegionsConfig parse(JsonObject root) {
        CobbleRegionsConfig c = new CobbleRegionsConfig();
        c.enabled = bool(root, "enabled", true);

        JsonObject ocean = obj(root, "ocean");
        if (ocean != null) {
            if (ocean.has("continentalness")) { // fixed value: a flat ocean of one depth everywhere
                c.oceanMin = c.oceanMax = c.shallowMin = c.shallowMax = ocean.get("continentalness").getAsDouble();
            }
            c.oceanMin = num(ocean, "min", c.oceanMin);
            c.oceanMax = num(ocean, "max", c.oceanMax);
            c.shallowMin = num(ocean, "shallowMin", c.shallowMin);
            c.shallowMax = num(ocean, "shallowMax", c.shallowMax);
            c.shelfWidth = Math.max(0, num(ocean, "shelfWidth", c.shelfWidth));
            c.slopeWidth = Math.max(1, num(ocean, "slopeWidth", c.slopeWidth));
            if (c.oceanMin > c.oceanMax) throw new IllegalArgumentException("ocean.min must be <= ocean.max");
            if (c.shallowMin > c.shallowMax) throw new IllegalArgumentException("ocean.shallowMin must be <= ocean.shallowMax");
            if (ocean.has("exclusions")) {
                for (JsonElement e : items(ocean.get("exclusions"))) c.exclusions.add(Region.parse(e.getAsJsonObject()));
            }
        }

        JsonObject coast = obj(root, "coast");
        if (coast != null) {
            c.coastWidth = num(coast, "width", c.coastWidth);
            c.inlandDistance = num(coast, "inlandDistance", c.inlandDistance);
            c.coastContinentalness = num(coast, "coastContinentalness", c.coastContinentalness);
            c.inlandContinentalness = num(coast, "inlandContinentalness", c.inlandContinentalness);
            c.variation = num(coast, "variation", c.variation);
            c.coastNoiseScale = num(coast, "noiseScale", c.coastNoiseScale);
            c.coastNoiseAmount = num(coast, "noiseAmount", c.coastNoiseAmount);
        }

        JsonObject blend = obj(root, "blend");
        if (blend != null) {
            c.blendScale = Math.max(16, num(blend, "scale", c.blendScale));
            c.blendAmount = Math.max(0, num(blend, "amount", c.blendAmount));
            c.blendDetailScale = Math.max(4, num(blend, "detailScale", c.blendDetailScale));
            c.blendDetailAmount = Math.max(0, num(blend, "detailAmount", c.blendDetailAmount));
            c.blendDither = Math.max(0, num(blend, "dither", c.blendDither));
            c.blendSmoothing = Math.max(0, Math.min(1.5, num(blend, "smoothing", c.blendSmoothing)));
            c.smoothHeights = bool(blend, "smoothHeights", c.smoothHeights);
        }

        if (root.has("keepNaturalBiomes")) {
            c.keepNaturalBiomes.clear();
            c.keepNaturalBiomes.addAll(strings(root.get("keepNaturalBiomes")));
        }

        if (root.has("landmasses")) {
            for (JsonElement e : items(root.get("landmasses"))) {
                JsonObject o = e.getAsJsonObject();
                String name = str(o, "name", "landmass" + c.landmasses.size());
                String matrix = str(o, "matrix", null);
                if (matrix == null) throw new IllegalArgumentException("landmass '" + name + "' needs a \"matrix\" file name");
                int cell = (int) num(o, "cellSize", 64);
                if (cell < 4) throw new IllegalArgumentException("landmass '" + name + "': cellSize must be at least 4");
                c.landmasses.add(new LandmassDef(name, matrix, (int) num(o, "originX", 0), (int) num(o, "originZ", 0), cell, bool(o, "spawn", false),
                        str(o, "features", null), str(o, "places", null), str(o, "elevation", null)));
            }
        }

        JsonObject legend = obj(root, "legend");
        if (legend != null) {
            for (Map.Entry<String, JsonElement> e : legend.entrySet()) c.legend.put(e.getKey(), parseLegend(e.getKey(), e.getValue()));
        }

        JsonObject codes = obj(root, "structureCodes");
        if (codes != null) {
            for (Map.Entry<String, JsonElement> e : codes.entrySet()) c.structureCodes.put(e.getKey(), strings(e.getValue()));
        }

        if (root.has("structureRules")) {
            for (JsonElement e : items(root.get("structureRules"))) {
                JsonObject o = e.getAsJsonObject();
                JsonElement a = o.get("area");
                AreaDef area;
                if (a == null) area = new AreaDef("everywhere", null);
                else if (a.isJsonPrimitive()) area = new AreaDef(a.getAsString(), null);
                else area = new AreaDef(null, Region.parse(a.getAsJsonObject()));
                c.structureRules.add(new StructureRuleDef(area,
                        o.has("allow") ? strings(o.get("allow")) : List.of(),
                        o.has("deny") ? strings(o.get("deny")) : List.of()));
            }
        }

        JsonObject sky = obj(root, "skyIslands");
        if (sky != null) {
            SkyIslandsDef d = c.skyIslands;
            d.enabled = bool(sky, "enabled", d.enabled);
            d.overLand = bool(sky, "overLand", d.overLand);
            d.spacing = Math.max(64, num(sky, "spacing", d.spacing));
            d.chance = num(sky, "chance", d.chance);
            d.minRadius = Math.max(8, num(sky, "minRadius", d.minRadius));
            d.maxRadius = Math.max(d.minRadius, num(sky, "maxRadius", d.maxRadius));
            if (d.maxRadius > d.spacing * 0.3) throw new IllegalArgumentException("skyIslands.maxRadius must be at most 0.3 x spacing");
            d.minY = num(sky, "minY", d.minY);
            d.maxY = Math.max(d.minY, num(sky, "maxY", d.maxY));
            if (sky.has("biomes")) { d.biomes.clear(); d.biomes.addAll(strings(sky.get("biomes"))); }
            if (d.biomes.isEmpty()) throw new IllegalArgumentException("skyIslands.biomes must list at least one biome");
        }

        if (root.has("elevationLevels")) {
            List<JsonElement> lv = items(root.get("elevationLevels"));
            if (lv.size() != 10) throw new IllegalArgumentException("elevationLevels needs exactly 10 entries [continentalness, erosion] for levels 0-9");
            for (int i = 0; i < 10; i++) {
                JsonArray a = lv.get(i).getAsJsonArray();
                c.elevationLevels[i] = new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble()};
            }
        }

        JsonObject plateau = obj(root, "plateau");
        if (plateau != null) {
            c.plateauErosion = num(plateau, "erosion", c.plateauErosion);
            c.plateauPeaksRim = num(plateau, "peaksRim", c.plateauPeaksRim);
            c.plateauPeaksCrown = num(plateau, "peaksCrown", c.plateauPeaksCrown);
            c.plateauRiseTiles = Math.max(1, num(plateau, "riseTiles", c.plateauRiseTiles));
        }

        JsonObject islets = obj(root, "islets");
        if (islets != null) {
            IsletsDef d = c.islets;
            d.enabled = bool(islets, "enabled", d.enabled);
            d.spacing = Math.max(128, num(islets, "spacing", d.spacing));
            d.chance = num(islets, "chance", d.chance);
            d.minRadius = Math.max(8, num(islets, "minRadius", d.minRadius));
            d.maxRadius = Math.max(d.minRadius, num(islets, "maxRadius", d.maxRadius));
            if (d.maxRadius * 1.6 + 16 > d.spacing / 2) throw new IllegalArgumentException("islets.maxRadius is too big for islets.spacing (keep maxRadius under about spacing / 3.5)");
            d.minDistanceFromLand = Math.max(0, num(islets, "minDistanceFromLand", d.minDistanceFromLand));
            d.minPeak = num(islets, "minPeak", d.minPeak);
            d.maxPeak = Math.max(d.minPeak, num(islets, "maxPeak", d.maxPeak));
        }

        JsonObject structures = obj(root, "structures");
        if (structures != null) {
            c.randomVillages = bool(structures, "randomVillages", c.randomVillages);
            if (structures.has("legendaryPatterns")) {
                c.legendaryPatterns.clear();
                c.legendaryPatterns.addAll(strings(structures.get("legendaryPatterns")));
            }
        }
        c.requireTerralith = bool(root, "requireTerralith", c.requireTerralith);
        if (root.has("enableDatapacks")) c.enableDatapacks.addAll(strings(root.get("enableDatapacks")));
        JsonObject sg = obj(root, "stopgaps");
        if (sg != null) for (var e : sg.entrySet()) c.stopgaps.put(e.getKey(), e.getValue().getAsBoolean());
        JsonObject bf = obj(root, "biomeFallbacks");
        if (bf != null) for (var e : bf.entrySet()) c.biomeFallbacks.put(e.getKey(), strings(e.getValue()));

        JsonObject spawn = obj(root, "spawn");
        if (spawn != null && spawn.has("x") && spawn.has("z")) {
            c.spawnX = spawn.get("x").getAsInt();
            c.spawnZ = spawn.get("z").getAsInt();
        }
        if (root.has("leagueLink") && root.get("leagueLink").isJsonObject()) c.leagueLink = root.getAsJsonObject("leagueLink");
        JsonObject vb = obj(root, "vanillaBeyond");
        if (vb != null) {
            c.vanillaBeyond = num(vb, "radius", 0);
            c.vanillaBlend = Math.max(1, num(vb, "blend", c.vanillaBlend));
            c.vanillaKeepAway = Math.max(0, num(vb, "keepAway", c.vanillaKeepAway));
        }
        if (root.has("caveBiomes") && root.get("caveBiomes").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("caveBiomes")) {
                JsonObject o = e.getAsJsonObject();
                String biome = str(o, "biome", null);
                if (biome == null || !o.has("x") || !o.has("z") || !o.has("radius")) continue;
                c.caveBiomes.add(new CaveBiome(str(o, "label", biome), biome, o.get("x").getAsInt(), o.get("z").getAsInt(),
                        Math.max(1, o.get("radius").getAsInt()), o.has("minY") ? o.get("minY").getAsInt() : -64,
                        o.has("maxY") ? o.get("maxY").getAsInt() : 30));
            }
        }
        if (root.has("strongholds") && root.get("strongholds").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("strongholds")) {
                JsonObject o = e.getAsJsonObject();
                if (o.has("x") && o.has("z")) c.strongholds.add(new int[]{o.get("x").getAsInt(), o.get("z").getAsInt()});
            }
        }
        return c;
    }

    private static LegendEntry parseLegend(String code, JsonElement v) {
        if (v.isJsonPrimitive()) return fromWord(code, v.getAsString(), Double.NaN);
        JsonObject o = v.getAsJsonObject();
        String biome = str(o, "biome", null);
        if (biome == null) throw new IllegalArgumentException("legend '" + code + "' needs a \"biome\"");
        LegendEntry e = fromWord(code, biome, num(o, "height", Double.NaN));
        return o.has("erosion") ? new LegendEntry(e.kind(), e.biome(), e.height(), o.get("erosion").getAsDouble()) : e;
    }

    private static LegendEntry fromWord(String code, String word, double height) {
        return switch (word) {
            case "ocean" -> LegendEntry.OCEAN;
            case "natural" -> new LegendEntry(LegendEntry.Kind.NATURAL, null, height);
            case "vanilla" -> LegendEntry.VANILLA;
            default -> {
                if (!word.contains(":")) throw new IllegalArgumentException("legend '" + code + "': '" + word + "' is not a biome id (expected namespace:path, or ocean/natural/vanilla)");
                yield new LegendEntry(LegendEntry.Kind.BIOME, word, height);
            }
        };
    }

    static JsonObject obj(JsonObject o, String k) { return o.has(k) ? o.getAsJsonObject(k) : null; }
    static boolean bool(JsonObject o, String k, boolean d) { return o.has(k) ? o.get(k).getAsBoolean() : d; }
    static double num(JsonObject o, String k, double d) { return o.has(k) ? o.get(k).getAsDouble() : d; }
    static String str(JsonObject o, String k, String d) { return o.has(k) ? o.get(k).getAsString() : d; }

    /** Array elements without the nulls lenient JSON produces for trailing commas ("[a, b,]"). */
    static List<JsonElement> items(JsonElement e) {
        List<JsonElement> out = new ArrayList<>();
        if (e == null || e.isJsonNull()) return out;
        for (JsonElement x : (JsonArray) e) if (x != null && !x.isJsonNull()) out.add(x);
        return out;
    }

    static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e.isJsonArray()) for (JsonElement x : items(e)) out.add(x.getAsString());
        else out.add(e.getAsString());
        return out;
    }
}
