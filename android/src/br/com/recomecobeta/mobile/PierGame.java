package br.com.recomecobeta.mobile;

final class PierGame {
    static final int WIDTH = 1520;
    static final int SHORE = 550;
    static final int BRIDGE_END = 774;
    static final int BRIDGE_Y = 285;
    static final int SEA_Y = 307;
    static final int FLOAT_Y = SEA_Y + 38;
    static final int BOAT_X = 775;
    static final int DOOR_X = BOAT_X + 152;
    static final int BOAT_END = BOAT_X + 404;
    private static final int[] FLOOR_X = {SHORE, 640, 816, 1056, WIDTH};
    private static final int[] FLOOR_Y = {BRIDGE_Y, 396, 466, 510, 510};

    double x = 64;
    double feet = BRIDGE_Y;
    double fallSpeed;
    double depth;
    int facing = 1;
    int boatBob;
    boolean grounded = true;
    boolean swimming;
    boolean moving;
    boolean cabin;
    private boolean dropping;
    private boolean diving;
    private boolean surfacing;
    private long ticks;

    static int floor(double x) {
        if (x <= SHORE) return BRIDGE_Y;
        for (int i = 1; i < FLOOR_X.length; i++) {
            if (x <= FLOOR_X[i]) {
                double progress = (x - FLOOR_X[i - 1]) / (FLOOR_X[i] - FLOOR_X[i - 1]);
                return (int) Math.round(FLOOR_Y[i - 1] + progress * (FLOOR_Y[i] - FLOOR_Y[i - 1]));
            }
        }
        return FLOOR_Y[FLOOR_Y.length - 1];
    }

    void step(int direction, boolean down, boolean up, boolean jump, boolean action) {
        if (cabin) {
            if (action) {
                cabin = false;
                stand(DOOR_X, 280 + boatBob);
            }
            return;
        }
        int oldBob = boatBob;
        boatBob = (int) Math.round(4 * Math.sin(++ticks * Math.PI / 120));
        if (grounded && x >= BOAT_X && x < BOAT_END && feet < SEA_Y) feet += boatBob - oldBob;
        moving = direction != 0;
        if (moving) facing = direction;
        if (action && grounded && Math.abs(x - DOOR_X) < 30 && feet < SEA_Y) {
            cabin = true;
            return;
        }
        if (swimming) {
            swim(direction, down, up, jump);
            return;
        }
        walk(direction, down, jump);
    }

    private void walk(int direction, boolean down, boolean jump) {
        double lastX = x;
        double lastFeet = feet;
        if (jump && grounded) {
            if (down && x >= SHORE && x < BRIDGE_END && floor(x) > FLOAT_Y) {
                dropping = true;
                grounded = false;
                fallSpeed = 0.8;
            } else if (!down) {
                grounded = false;
                fallSpeed = -4.5;
            }
        }
        x = clamp(x + 2.6 * direction, 12, WIDTH - 12);
        int support = floor(x);
        if (!dropping && x < BRIDGE_END && lastFeet <= BRIDGE_Y + 3) support = BRIDGE_Y;
        boolean overBoat = x >= BOAT_X - 7 && x < BOAT_END;
        if (overBoat && lastFeet <= SEA_Y) support = deckAt(x);
        boolean followedGround = grounded && support < FLOAT_Y && Math.abs(lastFeet - support) <= 6
                && (lastX < BRIDGE_END && !dropping || overBoat || floor(lastX) < FLOAT_Y);
        if (followedGround) {
            feet = support;
            fallSpeed = 0;
            return;
        }
        grounded = false;
        fallSpeed = Math.min(fallSpeed + 0.28, 5.0);
        feet += fallSpeed;
        if (fallSpeed >= 0 && lastFeet <= support && feet >= support && support <= FLOAT_Y) {
            stand(x, support);
        } else if (feet >= FLOAT_Y && floor(x) >= FLOAT_Y) {
            feet = FLOAT_Y;
            fallSpeed = 0;
            depth = 0;
            dropping = false;
            swimming = true;
        } else if (feet > support && floor(x) < FLOAT_Y) {
            stand(x, support);
        }
    }

    private void swim(int direction, boolean down, boolean up, boolean jump) {
        if (!up) surfacing = false;
        if (down && jump && !up && depth == 0) diving = true;
        if (up && (depth > 0 || diving)) {
            diving = false;
            surfacing = true;
            depth = Math.max(0, depth - 2.4);
        } else if (diving) {
            depth = Math.min(44, depth + 2.2);
            if (depth >= 44) diving = false;
        } else if (up && !surfacing) {
            if (x >= BOAT_X - 12 && x <= BOAT_X + 48) {
                stand(BOAT_X + 44, deckAt(BOAT_X + 44));
                return;
            }
            if (x >= SHORE && x < BRIDGE_END) {
                stand(x, BRIDGE_Y);
                return;
            }
        }
        x = clamp(x + 2.0 * direction, 12, WIDTH - 12);
        int bottom = floor(x);
        if (bottom < FLOAT_Y) {
            stand(x, bottom);
            return;
        }
        depth = Math.min(depth, bottom - FLOAT_Y);
        feet = FLOAT_Y + depth;
    }

    private int deckAt(double at) {
        if (at < BOAT_X + 20) return 286 + boatBob;
        if (at > BOAT_X + 350) return 252 + boatBob;
        if (at > BOAT_X + 312) return 280 + boatBob - (int) ((at - BOAT_X - 312) * 28 / 38);
        return 280 + boatBob;
    }

    private void stand(double horizontal, double vertical) {
        x = horizontal;
        feet = vertical;
        fallSpeed = depth = 0;
        dropping = diving = swimming = surfacing = false;
        grounded = true;
    }

    static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
