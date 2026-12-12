package dev.cobbleregions.world;

import java.util.List;

/**
 * A building that stands right beside a route (places.json landmark with "roadside", T-44: a route's Day Care), placed
 * once the terrain is known on a levelled pad beside its route's road (RoutePads.planRoadside). (x, z) is where the map
 * puts it (the site is looked for near there); width x depth is its footprint in blocks with its front on side `front`
 * (N, E, S or W) before turning; sink: how far its bottom goes under the pad's first air block.
 */
public record Roadside(String name, List<String> structure, String route, double x, double z, double width, double depth,
                       int sink, String front) {}
