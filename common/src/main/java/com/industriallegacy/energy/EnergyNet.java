package com.industriallegacy.energy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * EU network maths, free of Minecraft types so the ports share it. A source routes energy to
 * every sink along the path that loses least, as in the original: each cable takes its loss
 * per block, packets larger than a cable's capacity burn it, and packets larger than a sink's
 * tier blow the sink up.
 */
public final class EnergyNet {
    /** Offsets in Minecraft's direction order: down, up, north, south, west, east. */
    public static final int[] DX = {0, 0, 0, 0, -1, 1};
    public static final int[] DY = {-1, 1, 0, 0, 0, 0};
    public static final int[] DZ = {0, 0, -1, 1, 0, 0};
    public static final int ALL_SIDES = 0b111111;
    private static final int MAX_NODES = 65536;

    private EnergyNet() {
    }

    /** What the routing needs to know about the world. Unloaded positions count as empty. */
    public interface World {
        /** The cable at {@code pos}, or null. */
        Cable cable(long pos);

        /** Whether the block at {@code pos} takes energy in through its {@code side}. */
        boolean accepts(long pos, int side);

        /** Whether two neighbouring cables join. */
        default boolean joins(long a, Cable ca, long b, Cable cb) {
            return true;
        }
    }

    /** A sink at the moment energy reaches it. */
    public interface Sink {
        double demand();

        int tier();

        /** Takes up to {@code amount} in through {@code side} and returns what it accepted. */
        double inject(int side, double amount);
    }

    public interface Sinks {
        /** The sink at {@code pos}, or null if it is gone. */
        Sink at(long pos);
    }

    public static final class Cable {
        private static final Cable[][] CACHE = new Cable[CableKind.values().length][4];

        public final CableKind kind;
        public final int insulation;
        public final double absorption;
        public final double loss;

        private Cable(CableKind kind, int insulation) {
            this.kind = kind;
            this.insulation = insulation;
            this.absorption = kind.absorption(insulation);
            this.loss = kind.loss(insulation);
        }

        public static Cable of(CableKind kind, int insulation) {
            Cable c = CACHE[kind.ordinal()][insulation];
            if (c == null) {
                c = new Cable(kind, insulation);
                CACHE[kind.ordinal()][insulation] = c;
            }
            return c;
        }
    }

    /** The cheapest route from a source to one sink. */
    public static final class Path {
        public final long sink;
        /** The sink's side the energy enters through. */
        public final int side;
        public final double loss;
        public final long[] cables;
        public final Cable[] specs;
        public final double minAbsorption;
        public final double minBreakdown;
        public final double minEffect;
        /** EU delivered since the caller last reset it, counted when {@code delivered} is given. */
        public double carried;

        Path(long sink, int side, double loss, long[] cables, Cable[] specs) {
            this.sink = sink;
            this.side = side;
            this.loss = loss;
            this.cables = cables;
            this.specs = specs;
            double absorption = Double.POSITIVE_INFINITY;
            double breakdown = Double.POSITIVE_INFINITY;
            for (Cable c : specs) {
                absorption = Math.min(absorption, c.absorption);
                breakdown = Math.min(breakdown, c.kind.breakdown());
            }
            this.minAbsorption = absorption;
            this.minBreakdown = breakdown;
            this.minEffect = Math.min(Math.min(absorption, CableKind.INSULATION_BREAKDOWN), breakdown);
        }
    }

    /** A path that carried a packet big enough to matter this tick. */
    public static final class Event {
        public final Path path;
        public double packet;
        public int sinkTier;

        Event(Path path) {
            this.path = path;
        }
    }

    private static final class Node implements Comparable<Node> {
        final long pos;
        final double loss;
        final Node parent;
        final Cable cable;

        Node(long pos, double loss, Node parent, Cable cable) {
            this.pos = pos;
            this.loss = loss;
            this.parent = parent;
            this.cable = cable;
        }

        @Override
        public int compareTo(Node o) {
            return Double.compare(this.loss, o.loss);
        }
    }

    public static long pos(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static int x(long pos) {
        return (int) (pos >> 38);
    }

    public static int y(long pos) {
        return (int) (pos << 52 >> 52);
    }

    public static int z(long pos) {
        return (int) (pos << 26 >> 38);
    }

    public static long offset(long pos, int side) {
        return pos(x(pos) + DX[side], y(pos) + DY[side], z(pos) + DZ[side]);
    }

    public static int opposite(int side) {
        return side ^ 1;
    }

    /** Dijkstra from {@code source} out of the sides in {@code sides} (bit n for direction n). */
    public static List<Path> route(World world, long source, int sides, boolean roundLoss) {
        Map<Long, Double> best = new HashMap<>();
        Map<Long, Path> found = new LinkedHashMap<>();
        PriorityQueue<Node> queue = new PriorityQueue<>();
        Node start = new Node(source, 0.0, null, null);
        for (int side = 0; side < 6; side++) {
            if ((sides & (1 << side)) != 0) {
                visit(world, start, side, source, best, found, queue, roundLoss);
            }
        }
        int visited = 0;
        Node node;
        while ((node = queue.poll()) != null && visited++ < MAX_NODES) {
            Double known = best.get(node.pos);
            if (known != null && known < node.loss) {
                continue;
            }
            for (int side = 0; side < 6; side++) {
                visit(world, node, side, source, best, found, queue, roundLoss);
            }
        }
        return new ArrayList<>(found.values());
    }

    private static void visit(World world, Node from, int side, long source, Map<Long, Double> best,
                              Map<Long, Path> found, PriorityQueue<Node> queue, boolean roundLoss) {
        long next = offset(from.pos, side);
        if (next == source) {
            return;
        }
        Cable cable = world.cable(next);
        if (cable != null) {
            if (from.cable != null && !world.joins(from.pos, from.cable, next, cable)) {
                return;
            }
            double loss = from.loss + cable.loss;
            Double known = best.get(next);
            if (known == null || loss < known) {
                best.put(next, loss);
                queue.add(new Node(next, loss, from, cable));
            }
        } else if (world.accepts(next, opposite(side))) {
            double loss = roundLoss ? Math.floor(from.loss) : from.loss;
            Path known = found.get(next);
            if (known == null || loss < known.loss) {
                found.put(next, path(next, opposite(side), loss, from));
            }
        }
    }

    private static Path path(long sink, int side, double loss, Node last) {
        int count = 0;
        for (Node n = last; n.cable != null; n = n.parent) {
            count++;
        }
        long[] cables = new long[count];
        Cable[] specs = new Cable[count];
        int i = count;
        for (Node n = last; n.cable != null; n = n.parent) {
            cables[--i] = n.pos;
            specs[i] = n.cable;
        }
        return new Path(sink, side, loss, cables, specs);
    }

    /**
     * Sends {@code offer} EU, at most {@code packets} packets of {@code packetPower} each, along
     * {@code paths} starting at {@code offset}. Returns the EU used, losses included. Paths that
     * carried a dangerous packet are added to {@code events}, and every path that delivered
     * anything to {@code delivered} when it is not null.
     */
    public static double distribute(List<Path> paths, double offer, int packets, double packetPower, int offset,
                                    Sinks sinks, Map<Path, Event> events, Collection<Path> delivered) {
        if (paths.isEmpty() || offer <= 0.0) {
            return 0.0;
        }
        double total = Math.min(offer, packetPower * packets);
        double left = total;
        if (packets <= 1) {
            left = single(left, paths, offset, sinks, events, delivered);
        } else {
            do {
                double packet = Math.min(left, packetPower);
                double used = packet - single(packet, paths, offset, sinks, events, delivered);
                if (used <= 0.0) {
                    break;
                }
                left -= used;
            } while (--packets > 0 && left > 0.0);
        }
        return total - Math.max(0.0, left);
    }

    private static double single(double offer, List<Path> paths, int offset, Sinks sinks, Map<Path, Event> events,
                                 Collection<Path> delivered) {
        int n = paths.size();
        for (int i = 0; i < n && offer > 0.0; i++) {
            offer -= emit(paths.get((offset + i) % n), offer, sinks, events, delivered);
        }
        return offer;
    }

    private static double emit(Path path, double offer, Sinks sinks, Map<Path, Event> events, Collection<Path> delivered) {
        double inject = offer - path.loss;
        if (inject <= 0.0) {
            return 0.0;
        }
        Sink sink = sinks.at(path.sink);
        if (sink == null) {
            return 0.0;
        }
        double amount = Math.min(inject, sink.demand());
        if (amount <= 0.0) {
            return 0.0;
        }
        double accepted = sink.inject(path.side, amount);
        if (accepted <= 0.0) {
            return 0.0;
        }
        if (delivered != null) {
            delivered.add(path);
            path.carried += accepted;
        }
        double effective = accepted + path.loss;
        int tier = sink.tier();
        if (effective > path.minEffect || amount > EnergyTier.power(tier)) {
            Event event = events.get(path);
            if (event == null) {
                event = new Event(path);
                events.put(path, event);
            }
            event.packet = Math.max(event.packet, effective);
            event.sinkTier = tier;
        }
        return effective;
    }

    /** Cables to burn (packet over capacity) and to strip (packet over the insulation limit). */
    public static void damagedCables(Collection<Event> events, Collection<Long> burn, Collection<Long> strip) {
        for (Event e : events) {
            if (e.packet <= e.path.minBreakdown && e.packet <= CableKind.INSULATION_BREAKDOWN) {
                continue;
            }
            for (int i = 0; i < e.path.cables.length; i++) {
                Cable c = e.path.specs[i];
                if (e.packet > c.kind.breakdown()) {
                    burn.add(e.path.cables[i]);
                } else if (e.packet > CableKind.INSULATION_BREAKDOWN && c.insulation > 0) {
                    strip.add(e.path.cables[i]);
                }
            }
        }
        strip.removeAll(burn);
    }
}
