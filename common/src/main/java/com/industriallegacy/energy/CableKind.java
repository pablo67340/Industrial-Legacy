package com.industriallegacy.energy;

/** Cable materials, with IC2 1.97's loss, capacity and shock limit for each insulation level. */
public enum CableKind {
    COPPER("copper", 0.25F, 32, new double[]{0.3, 0.2}, new double[]{8, 32}),
    GLASS("glass_fibre", 0.25F, 512, new double[]{0.025}, new double[]{9001}),
    GOLD("gold", 0.1875F, 128, new double[]{0.5, 0.45, 0.4}, new double[]{8, 32, 128}),
    IRON("iron", 0.375F, 2048, new double[]{1.0, 0.95, 0.9, 0.8}, new double[]{0, 128, 512, 9001}),
    TIN("tin", 0.25F, 5, new double[]{0.025}, new double[]{3}),
    DETECTOR("detector", 0.5F, 2048, new double[]{0.5}, new double[]{9001}),
    SPLITTER("splitter", 0.5F, 2048, new double[]{0.5}, new double[]{9001});

    private static final String[] INSULATION_PREFIX = {"", "insulated_", "double_insulated_", "triple_insulated_"};
    /** Packets above this strip insulation. The original never reaches it with tier 3 sources. */
    public static final double INSULATION_BREAKDOWN = 9001.0;

    public final String material;
    public final int maxInsulation;
    public final float thickness;
    /** Largest packet the cable carries without burning. */
    public final int capacity;
    private final double[] loss;
    private final double[] absorption;

    CableKind(String material, float thickness, int capacity, double[] loss, double[] absorption) {
        this.material = material;
        this.maxInsulation = loss.length - 1;
        this.thickness = thickness;
        this.capacity = capacity;
        this.loss = loss;
        this.absorption = absorption;
    }

    public String registryName(int insulation) {
        return INSULATION_PREFIX[insulation] + this.material + "_cable";
    }

    /** Width of the cable in blocks. */
    public float thickness(int insulation) {
        return this.thickness + 0.125F * insulation;
    }

    public double breakdown() {
        return this.capacity + 1;
    }

    /** EU lost per block travelled. */
    public double loss(int insulation) {
        return this.loss[insulation];
    }

    /** Packets up to this size pass without shocking anything touching the cable. */
    public double absorption(int insulation) {
        return this.absorption[insulation];
    }
}
