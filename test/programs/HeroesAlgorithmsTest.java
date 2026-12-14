package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Self-contained unit and load test suite for all four Heroes task algorithm implementations.
 */
public class HeroesAlgorithmsTest {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;

    private static int passedCount = 0;

    public static void main(String[] args) throws Exception {
        runTest("GeneratePreset: standard game templates & 1500 budget", HeroesAlgorithmsTest::testGeneratePresetStandard);
        runTest("GeneratePreset: attack/cost and health/cost priority", HeroesAlgorithmsTest::testGeneratePresetRatios);
        runTest("GeneratePreset: skips expensive type & fills remainder", HeroesAlgorithmsTest::testGeneratePresetSkipAndFill);
        runTest("GeneratePreset: edge cases & invalid inputs", HeroesAlgorithmsTest::testGeneratePresetEdgeCases);
        runTest("GeneratePreset: scalability with large n and m", HeroesAlgorithmsTest::testGeneratePresetLoad);

        runTest("SuitableUnits: left army target (y-1 blocking)", HeroesAlgorithmsTest::testSuitableUnitsLeftArmy);
        runTest("SuitableUnits: right army target (y+1 blocking)", HeroesAlgorithmsTest::testSuitableUnitsRightArmy);
        runTest("SuitableUnits: ignores dead units as targets and blockers", HeroesAlgorithmsTest::testSuitableUnitsDeadUnits);
        runTest("SuitableUnits: edge cases (null, empty, all dead)", HeroesAlgorithmsTest::testSuitableUnitsEdgeCases);
        runTest("SuitableUnits: linear scalability load test", HeroesAlgorithmsTest::testSuitableUnitsLoad);

        runTest("PathFinder: unobstructed & documentation example", HeroesAlgorithmsTest::testPathFinderBasic);
        runTest("PathFinder: obstacles, maze detour, and unreachable target", HeroesAlgorithmsTest::testPathFinderObstacles);
        runTest("PathFinder: dead units do not block movement", HeroesAlgorithmsTest::testPathFinderDeadUnitsPassable);
        runTest("PathFinder: edge cases (same cell, out-of-bounds, nulls)", HeroesAlgorithmsTest::testPathFinderEdgeCases);
        runTest("PathFinder: 100 random grids match reference BFS optimality", HeroesAlgorithmsTest::testPathFinderMatchesBfs);

        runTest("SimulateBattle: descending attack order & alternation", HeroesAlgorithmsTest::testSimulateBattleOrder);
        runTest("SimulateBattle: dead unit excluded mid-round", HeroesAlgorithmsTest::testSimulateBattleMidRoundDeath);
        runTest("SimulateBattle: uneven army sizes finish round", HeroesAlgorithmsTest::testSimulateBattleUnevenArmies);
        runTest("SimulateBattle: multi-round combat & battle log", HeroesAlgorithmsTest::testSimulateBattleMultiRound);
        runTest("SimulateBattle: simultaneous deaths end battle cleanly", HeroesAlgorithmsTest::testSimulateBattleSimultaneousDeaths);
        runTest("SimulateBattle: units without targets & stalemate exit", HeroesAlgorithmsTest::testSimulateBattleNoTargets);
        runTest("SimulateBattle: null/empty/all-dead armies", HeroesAlgorithmsTest::testSimulateBattleEdgeCases);
        runTest("SimulateBattle: high-load 2000-unit stress test", HeroesAlgorithmsTest::testSimulateBattleLoad);

        System.out.println("ALL TESTS PASSED: " + passedCount + " / " + passedCount);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void runTest(String name, ThrowingRunnable test) throws Exception {
        test.run();
        passedCount++;
        System.out.println("[PASS] " + name);
    }

    private static Unit createTemplate(String type, int health, int attack, int cost) {
        return new Unit(type, type, health, attack, cost, "Close combat",
                new HashMap<>(), new HashMap<>(), 0, 0);
    }

    private static Unit createUnit(String name, String type, int health, int attack, int cost, int x, int y) {
        return new Unit(name, type, health, attack, cost, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertEqualsObj(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    // ==================== GeneratePresetImpl Tests ====================

    private static void testGeneratePresetStandard() {
        List<Unit> templates = new ArrayList<>(List.of(
                createTemplate("Archer", 10, 2, 20),
                createTemplate("Pikeman", 15, 3, 30),
                createTemplate("Swordsman", 20, 4, 40),
                createTemplate("Knight", 30, 5, 50)
        ));
        List<Unit> snapshot = new ArrayList<>(templates);

        GeneratePresetImpl generator = new GeneratePresetImpl(new Random(42));
        Army army = generator.generate(templates, 1500);

        assertEqualsObj(snapshot, templates, "Caller unitList must not be mutated");
        assertTrue(army != null && army.getUnits() != null, "Army and unit list must be non-null");
        assertEquals(1500, army.getPoints(), "Optimal standard preset should spend exact 1500 points");

        int sumCost = 0;
        Map<String, Integer> counts = new HashMap<>();
        Set<String> names = new HashSet<>();
        Set<String> coords = new HashSet<>();

        for (Unit u : army.getUnits()) {
            sumCost += u.getCost();
            counts.merge(u.getUnitType(), 1, Integer::sum);
            assertTrue(names.add(u.getName()), "Unit name must be unique: " + u.getName());
            String[] parts = u.getName().split(" ");
            assertTrue(parts.length >= 2, "Unit name must support GameScreen split(' ')[1]: " + u.getName());
            assertTrue(u.getxCoordinate() >= 0 && u.getxCoordinate() <= 2, "x must be in [0,2]");
            assertTrue(u.getyCoordinate() >= 0 && u.getyCoordinate() <= 20, "y must be in [0,20]");
            assertTrue(coords.add(u.getxCoordinate() + "," + u.getyCoordinate()), "Coordinates must not overlap");
            assertTrue(u.isAlive(), "Generated units must start alive");
        }

        assertEquals(1500, sumCost, "Sum of unit costs must match army points");
        assertEquals(11, counts.getOrDefault("Knight", 0), "Should take 11 Knights (highest health/cost)");
        assertEquals(11, counts.getOrDefault("Swordsman", 0), "Should take 11 Swordsmen");
        assertEquals(11, counts.getOrDefault("Pikeman", 0), "Should take 11 Pikemen");
        assertEquals(9, counts.getOrDefault("Archer", 0), "Should take 9 Archers with remaining 180 points");
    }

    private static void testGeneratePresetRatios() {
        Unit lowAtkHighHp = createTemplate("Tank", 100, 1, 10);    // atk/cost=0.1, hp/cost=10
        Unit highAtkLowHp = createTemplate("Glass", 10, 5, 10);    // atk/cost=0.5, hp/cost=1
        Unit sameAtkBetterHp = createTemplate("Elite", 40, 5, 10); // atk/cost=0.5, hp/cost=4

        GeneratePresetImpl generator = new GeneratePresetImpl(new Random(1));
        Army army = generator.generate(List.of(lowAtkHighHp, highAtkLowHp, sameAtkBetterHp), 150);

        Map<String, Integer> counts = new HashMap<>();
        for (Unit u : army.getUnits()) {
            counts.merge(u.getUnitType(), 1, Integer::sum);
        }
        assertEquals(11, counts.getOrDefault("Elite", 0), "Elite has best atk/cost & higher hp/cost");
        assertEquals(4, counts.getOrDefault("Glass", 0), "Remaining 40 points go to Glass (higher atk/cost than Tank)");
        assertEquals(0, counts.getOrDefault("Tank", 0), "Tank should not be selected");
        assertEquals(150, army.getPoints(), "Total points should be 150");
    }

    private static void testGeneratePresetSkipAndFill() {
        Unit expensive = createTemplate("Dragon", 200, 100, 100); // atk/cost = 1.0
        Unit medium = createTemplate("Golem", 50, 40, 50);       // atk/cost = 0.8
        Unit cheap = createTemplate("Imp", 10, 5, 10);           // atk/cost = 0.5

        Army army = new GeneratePresetImpl(new Random(2)).generate(List.of(expensive, medium, cheap), 135);
        Map<String, Integer> counts = new HashMap<>();
        for (Unit u : army.getUnits()) {
            counts.merge(u.getUnitType(), 1, Integer::sum);
        }
        assertEquals(1, counts.getOrDefault("Dragon", 0), "1 Dragon = 100");
        assertEquals(0, counts.getOrDefault("Golem", 0), "Golem costs 50 > 35 remaining");
        assertEquals(3, counts.getOrDefault("Imp", 0), "3 Imps = 30, 5 left");
        assertEquals(130, army.getPoints(), "Points should total 130");
    }

    private static void testGeneratePresetEdgeCases() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        assertEquals(0, generator.generate(null, 1500).getUnits().size(), "Null list -> empty army");
        assertEquals(0, generator.generate(Collections.emptyList(), 1500).getUnits().size(), "Empty list -> empty army");
        assertEquals(0, generator.generate(List.of(createTemplate("Archer", 10, 2, 20)), 0).getUnits().size(), "Zero points");
        assertEquals(0, generator.generate(List.of(createTemplate("Archer", 10, 2, 20)), -50).getUnits().size(), "Negative points");
        assertEquals(0, generator.generate(List.of(createTemplate("Free", 10, 2, 0)), 100).getUnits().size(), "Zero-cost unit skipped");
        assertEquals(0, generator.generate(List.of(createTemplate("Knight", 30, 5, 50)), 49).getUnits().size(), "Insufficient budget");
    }

    private static void testGeneratePresetLoad() {
        List<Unit> manyTypes = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            manyTypes.add(createTemplate("Type" + i, 20 + i, 10 + (i % 7), 10 + (i % 5)));
        }
        long startNs = System.nanoTime();
        Army army = new GeneratePresetImpl(new Random(7)).generate(manyTypes, 100_000);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
        assertEquals(200 * 11, army.getUnits().size(), "All 200 types x 11 should fit within 100k points");
        assertTrue(army.getPoints() <= 100_000, "Budget must not be exceeded");
        assertTrue(elapsedMs < 500, "Large preset generation took too long: " + elapsedMs + " ms");
    }

    // ==================== SuitableForAttackUnitsFinderImpl Tests ====================

    private static void testSuitableUnitsLeftArmy() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        Unit r0y2 = createUnit("A 1", "Archer", 10, 2, 20, 0, 2);
        Unit r0y3 = createUnit("A 2", "Archer", 10, 2, 20, 0, 3);
        Unit r0y4 = createUnit("A 3", "Archer", 10, 2, 20, 0, 4);
        Unit r1y1 = createUnit("P 1", "Pikeman", 15, 3, 30, 1, 1);
        Unit r1y3 = createUnit("P 2", "Pikeman", 15, 3, 30, 1, 3);
        Unit r2y0 = createUnit("K 1", "Knight", 30, 5, 50, 2, 0);
        Unit r2y1 = createUnit("K 2", "Knight", 30, 5, 50, 2, 1);

        List<Unit> suitable = finder.getSuitableUnits(List.of(
                List.of(r0y2, r0y3, r0y4),
                List.of(r1y1, r1y3),
                List.of(r2y0, r2y1)
        ), true);

        Set<Unit> expected = Set.of(r0y2, r1y1, r1y3, r2y0);
        assertEqualsObj(expected, new HashSet<>(suitable), "Left army suitable units mismatch");
    }

    private static void testSuitableUnitsRightArmy() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        Unit r0y2 = createUnit("A 1", "Archer", 10, 2, 20, 24, 2);
        Unit r0y3 = createUnit("A 2", "Archer", 10, 2, 20, 24, 3);
        Unit r0y4 = createUnit("A 3", "Archer", 10, 2, 20, 24, 4);
        Unit r1y1 = createUnit("P 1", "Pikeman", 15, 3, 30, 25, 1);
        Unit r1y3 = createUnit("P 2", "Pikeman", 15, 3, 30, 25, 3);

        List<Unit> suitable = finder.getSuitableUnits(List.of(
                List.of(r0y2, r0y3, r0y4),
                List.of(r1y1, r1y3),
                Collections.emptyList()
        ), false);

        Set<Unit> expected = Set.of(r0y4, r1y1, r1y3);
        assertEqualsObj(expected, new HashSet<>(suitable), "Right army suitable units mismatch");
    }

    private static void testSuitableUnitsDeadUnits() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        Unit deadFront = createUnit("K 1", "Knight", 0, 5, 50, 0, 5);
        deadFront.setAlive(false);
        Unit aliveBehind = createUnit("K 2", "Knight", 30, 5, 50, 0, 6);

        List<Unit> leftResult = finder.getSuitableUnits(List.of(List.of(deadFront, aliveBehind)), true);
        assertEqualsObj(List.of(aliveBehind), leftResult, "Dead unit at y-1 must not block or be returned");

        Unit aliveLeft = createUnit("K 3", "Knight", 30, 5, 50, 24, 4);
        List<Unit> rightResult = finder.getSuitableUnits(List.of(List.of(aliveLeft, deadFront)), false);
        assertEqualsObj(List.of(aliveLeft), rightResult, "Dead unit at y+1 must not block");
    }

    private static void testSuitableUnitsEdgeCases() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        assertTrue(finder.getSuitableUnits(null, true).isEmpty(), "Null list -> empty");
        assertTrue(finder.getSuitableUnits(Collections.emptyList(), false).isEmpty(), "Empty list -> empty");

        List<List<Unit>> rowsWithNulls = Arrays.asList(null, Collections.emptyList(), null);
        assertTrue(finder.getSuitableUnits(rowsWithNulls, true).isEmpty(), "Empty/null rows -> empty");

        Unit deadOnly = createUnit("A 1", "Archer", 0, 2, 20, 0, 0);
        deadOnly.setAlive(false);
        assertTrue(finder.getSuitableUnits(List.of(List.of(deadOnly)), true).isEmpty(), "Only dead units -> empty");
    }

    private static void testSuitableUnitsLoad() {
        List<List<Unit>> rows = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (int r = 0; r < 3; r++) {
            for (int i = 0; i < 10_000; i++) {
                rows.get(r).add(createUnit("U " + i, "Knight", 30, 5, 50, r, i * 2));
            }
        }
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        long startNs = System.nanoTime();
        List<Unit> result = finder.getSuitableUnits(rows, true);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
        assertEquals(30_000, result.size(), "Spaced units should all be suitable");
        assertTrue(elapsedMs < 500, "Linear target selection took too long: " + elapsedMs + " ms");
    }

    // ==================== UnitTargetPathFinderImpl Tests ====================

    private static void testPathFinderBasic() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit attacker = createUnit("K 1", "Knight", 30, 5, 50, 1, 2);
        Unit target = createUnit("K 2", "Knight", 30, 5, 50, 1, 0);

        List<Edge> path = finder.getTargetPath(attacker, target, List.of(attacker, target));
        assertValidPath(path, attacker, target, List.of(attacker, target), 3);
        assertEquals(1, path.get(1).getX(), "Midpoint x should be 1");
        assertEquals(1, path.get(1).getY(), "Midpoint y should be 1");

        Unit diagStart = createUnit("D 1", "Knight", 30, 5, 50, 0, 0);
        Unit diagEnd = createUnit("D 2", "Knight", 30, 5, 50, 5, 5);
        List<Edge> diagPath = finder.getTargetPath(diagStart, diagEnd, List.of(diagStart, diagEnd));
        assertValidPath(diagPath, diagStart, diagEnd, List.of(diagStart, diagEnd), 6);
    }

    private static void testPathFinderObstacles() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit attacker = createUnit("S 1", "Swordsman", 20, 4, 40, 2, 10);
        Unit target = createUnit("K 1", "Knight", 30, 5, 50, 6, 10);

        // U-shaped barrier around target except via x=7
        List<Unit> all = new ArrayList<>();
        all.add(attacker);
        all.add(target);
        for (int y = 8; y <= 12; y++) {
            all.add(createUnit("W " + y, "Pikeman", 15, 3, 30, 4, y));
        }
        all.add(createUnit("W top", "Pikeman", 15, 3, 30, 5, 8));
        all.add(createUnit("W bot", "Pikeman", 15, 3, 30, 5, 12));

        List<Edge> path = finder.getTargetPath(attacker, target, all);
        int expectedLen = bfsDistance(attacker, target, all);
        assertTrue(expectedLen > 0, "Target should be reachable around U-barrier");
        assertValidPath(path, attacker, target, all, expectedLen);

        // Now seal the target completely inside a 3x3 box
        List<Unit> sealed = new ArrayList<>(List.of(attacker, target));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    sealed.add(createUnit("B " + dx + "_" + dy, "Pikeman", 15, 3, 30, 6 + dx, 10 + dy));
                }
            }
        }
        List<Edge> blockedPath = finder.getTargetPath(attacker, target, sealed);
        assertTrue(blockedPath.isEmpty(), "Surrounded target must return empty path");
    }

    private static void testPathFinderDeadUnitsPassable() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit attacker = createUnit("S 1", "Swordsman", 20, 4, 40, 0, 10);
        Unit target = createUnit("K 1", "Knight", 30, 5, 50, 2, 10);
        Unit corpse = createUnit("C 1", "Pikeman", 0, 3, 30, 1, 10);
        corpse.setAlive(false);

        List<Edge> path = finder.getTargetPath(attacker, target, List.of(attacker, corpse, target));
        assertValidPath(path, attacker, target, List.of(attacker, corpse, target), 3);
        assertEquals(1, path.get(1).getX(), "Should walk straight through corpse cell x=1");
        assertEquals(10, path.get(1).getY(), "Should walk straight through corpse cell y=10");
    }

    private static void testPathFinderEdgeCases() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit valid = createUnit("K 1", "Knight", 30, 5, 50, 5, 5);
        Unit samePos = createUnit("K 2", "Knight", 30, 5, 50, 5, 5);
        Unit outOfBounds = createUnit("K 3", "Knight", 30, 5, 50, -1, 5);

        assertTrue(finder.getTargetPath(null, valid, Collections.emptyList()).isEmpty(), "Null start");
        assertTrue(finder.getTargetPath(valid, null, Collections.emptyList()).isEmpty(), "Null target");
        assertTrue(finder.getTargetPath(outOfBounds, valid, Collections.emptyList()).isEmpty(), "Out of bounds");

        List<Edge> sameCellPath = finder.getTargetPath(valid, samePos, null);
        assertEquals(1, sameCellPath.size(), "Same cell -> 1 edge");
        assertEquals(5, sameCellPath.get(0).getX(), "Same cell x");
        assertEquals(5, sameCellPath.get(0).getY(), "Same cell y");
    }

    private static void testPathFinderMatchesBfs() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Random rnd = new Random(2026);
        for (int trial = 0; trial < 100; trial++) {
            int sx = rnd.nextInt(WIDTH);
            int sy = rnd.nextInt(HEIGHT);
            int tx = rnd.nextInt(WIDTH);
            int ty = rnd.nextInt(HEIGHT);
            Unit attacker = createUnit("A 1", "Knight", 30, 5, 50, sx, sy);
            Unit target = createUnit("T 1", "Knight", 30, 5, 50, tx, ty);

            List<Unit> units = new ArrayList<>();
            units.add(attacker);
            units.add(target);
            int obstacleCount = rnd.nextInt(200);
            for (int k = 0; k < obstacleCount; k++) {
                int ox = rnd.nextInt(WIDTH);
                int oy = rnd.nextInt(HEIGHT);
                if ((ox == sx && oy == sy) || (ox == tx && oy == ty)) {
                    continue;
                }
                units.add(createUnit("O " + k, "Pikeman", 15, 3, 30, ox, oy));
            }

            int expectedLen = bfsDistance(attacker, target, units);
            List<Edge> actual = finder.getTargetPath(attacker, target, units);
            if (expectedLen == -1) {
                assertTrue(actual.isEmpty(), "Trial " + trial + ": expected unreachable");
            } else {
                assertValidPath(actual, attacker, target, units, expectedLen);
            }
        }
    }

    private static void assertValidPath(List<Edge> path, Unit start, Unit target, List<Unit> all, int expectedLen) {
        assertEquals(expectedLen, path.size(), "Path length must match shortest path");
        assertEquals(start.getxCoordinate(), path.get(0).getX(), "Start X mismatch");
        assertEquals(start.getyCoordinate(), path.get(0).getY(), "Start Y mismatch");
        Edge last = path.get(path.size() - 1);
        assertEquals(target.getxCoordinate(), last.getX(), "Target X mismatch");
        assertEquals(target.getyCoordinate(), last.getY(), "Target Y mismatch");

        Set<String> blocked = new HashSet<>();
        for (Unit u : all) {
            if (u != null && u.isAlive() && u != start && u != target) {
                blocked.add(u.getxCoordinate() + "," + u.getyCoordinate());
            }
        }

        for (int i = 0; i < path.size(); i++) {
            Edge e = path.get(i);
            assertTrue(e.getX() >= 0 && e.getX() < WIDTH && e.getY() >= 0 && e.getY() < HEIGHT, "Out of bounds edge");
            if (i > 0 && i < path.size() - 1) {
                assertTrue(!blocked.contains(e.getX() + "," + e.getY()), "Stepped on live obstacle at " + e.getX() + "," + e.getY());
            }
            if (i > 0) {
                Edge prev = path.get(i - 1);
                int dx = Math.abs(e.getX() - prev.getX());
                int dy = Math.abs(e.getY() - prev.getY());
                assertTrue(dx <= 1 && dy <= 1 && (dx + dy) > 0, "Invalid step in path");
            }
        }
    }

    private static int bfsDistance(Unit start, Unit target, List<Unit> all) {
        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        for (Unit u : all) {
            if (u != null && u.isAlive() && u != start && u != target) {
                blocked[u.getxCoordinate()][u.getyCoordinate()] = true;
            }
        }
        int sx = start.getxCoordinate(), sy = start.getyCoordinate();
        int tx = target.getxCoordinate(), ty = target.getyCoordinate();
        blocked[sx][sy] = false;
        blocked[tx][ty] = false;
        if (sx == tx && sy == ty) {
            return 1;
        }
        int[][] dist = new int[WIDTH][HEIGHT];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }
        Queue<int[]> q = new ArrayDeque<>();
        dist[sx][sy] = 1;
        q.offer(new int[]{sx, sy});
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1},{-1,-1},{-1,1},{1,-1},{1,1}};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == tx && cur[1] == ty) {
                return dist[tx][ty];
            }
            for (int[] d : dirs) {
                int nx = cur[0] + d[0], ny = cur[1] + d[1];
                if (nx >= 0 && nx < WIDTH && ny >= 0 && ny < HEIGHT && !blocked[nx][ny] && dist[nx][ny] == -1) {
                    dist[nx][ny] = dist[cur[0]][cur[1]] + 1;
                    q.offer(new int[]{nx, ny});
                }
            }
        }
        return -1;
    }

    // ==================== SimulateBattleImpl Tests ====================

    private static class ScriptedProgram extends Program {
        private final Supplier<Unit> action;

        ScriptedProgram(Unit unit, Army ally, Army enemy, Supplier<Unit> action) {
            super(unit, ally, enemy, new GameSpeedUtil(0));
            this.action = action;
        }

        @Override
        public Unit attack() {
            return action.get();
        }
    }

    private static Unit attackHighestHealthAlive(Unit self, Army enemyArmy) {
        Unit best = null;
        for (Unit u : enemyArmy.getUnits()) {
            if (u.isAlive() && (best == null || u.getHealth() > best.getHealth())) {
                best = u;
            }
        }
        if (best == null) {
            return null;
        }
        best.setHealth(best.getHealth() - self.getBaseAttack());
        if (best.getHealth() <= 0) {
            best.setAlive(false);
        }
        return best;
    }

    private static void testSimulateBattleOrder() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit pWeak = createUnit("P Weak", "Archer", 100, 2, 20, 24, 0);
        Unit pStrong = createUnit("P Strong", "Knight", 100, 8, 50, 24, 1);
        Unit cWeak = createUnit("C Weak", "Archer", 100, 3, 20, 0, 0);
        Unit cStrong = createUnit("C Strong", "Knight", 100, 9, 50, 0, 1);
        player.setUnits(new ArrayList<>(List.of(pWeak, pStrong)));
        computer.setUnits(new ArrayList<>(List.of(cWeak, cStrong)));

        List<String> turnOrder = new ArrayList<>();
        for (Unit u : player.getUnits()) {
            u.setProgram(new ScriptedProgram(u, player, computer, () -> {
                turnOrder.add(u.getName());
                return attackHighestHealthAlive(u, computer);
            }));
        }
        for (Unit u : computer.getUnits()) {
            u.setProgram(new ScriptedProgram(u, computer, player, () -> {
                turnOrder.add(u.getName());
                return attackHighestHealthAlive(u, player);
            }));
        }

        new SimulateBattleImpl((atk, tgt) -> {}).simulate(player, computer);
        assertTrue(turnOrder.size() >= 4, "Should have at least 4 turns");
        assertEqualsObj(List.of("P Strong", "C Strong", "P Weak", "C Weak"),
                turnOrder.subList(0, 4), "Round 1 must alternate descending by attack");
    }

    private static void testSimulateBattleMidRoundDeath() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = createUnit("P 1", "Knight", 50, 20, 50, 24, 0);
        Unit c1 = createUnit("C 1", "Knight", 10, 10, 50, 0, 0); // dies on P1's first hit!
        Unit c2 = createUnit("C 2", "Archer", 50, 5, 20, 0, 1);
        player.setUnits(new ArrayList<>(List.of(p1)));
        computer.setUnits(new ArrayList<>(List.of(c1, c2)));

        List<String> acted = new ArrayList<>();
        p1.setProgram(new ScriptedProgram(p1, player, computer, () -> {
            acted.add(p1.getName());
            return attackHighestHealthAlive(p1, computer);
        }));
        c1.setProgram(new ScriptedProgram(c1, computer, player, () -> {
            acted.add(c1.getName());
            return attackHighestHealthAlive(c1, player);
        }));
        c2.setProgram(new ScriptedProgram(c2, computer, player, () -> {
            acted.add(c2.getName());
            return attackHighestHealthAlive(c2, player);
        }));

        // Give C1 lower health than C2 so P1 hits C2 first? No, attack C1 directly!
        p1.setProgram(new ScriptedProgram(p1, player, computer, () -> {
            acted.add(p1.getName());
            Unit target = c1.isAlive() ? c1 : c2;
            target.setHealth(target.getHealth() - p1.getBaseAttack());
            if (target.getHealth() <= 0) {
                target.setAlive(false);
            }
            return target;
        }));

        new SimulateBattleImpl((a, t) -> {}).simulate(player, computer);
        assertTrue(!acted.contains("C 1"), "C 1 died before acting and must never act");
        assertTrue(acted.contains("C 2"), "C 2 must still act");
        assertTrue(!c1.isAlive() && !c2.isAlive() && p1.isAlive(), "Player should win");
    }

    private static void testSimulateBattleUnevenArmies() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = createUnit("P 1", "Knight", 100, 1, 50, 24, 0);
        Unit c1 = createUnit("C 1", "Knight", 100, 3, 50, 0, 0);
        Unit c2 = createUnit("C 2", "Swordsman", 100, 2, 40, 0, 1);
        Unit c3 = createUnit("C 3", "Archer", 100, 1, 20, 0, 2);
        player.setUnits(new ArrayList<>(List.of(p1)));
        computer.setUnits(new ArrayList<>(List.of(c1, c2, c3)));

        List<String> round1Order = new ArrayList<>();
        for (Unit u : List.of(p1)) {
            u.setProgram(new ScriptedProgram(u, player, computer, () -> {
                if (round1Order.size() < 4) round1Order.add(u.getName());
                return attackHighestHealthAlive(u, computer);
            }));
        }
        for (Unit u : List.of(c1, c2, c3)) {
            u.setProgram(new ScriptedProgram(u, computer, player, () -> {
                if (round1Order.size() < 4) round1Order.add(u.getName());
                return attackHighestHealthAlive(u, player);
            }));
        }

        new SimulateBattleImpl((a, t) -> {}).simulate(player, computer);
        assertEqualsObj(List.of("P 1", "C 1", "C 2", "C 3"), round1Order,
                "Remaining units of larger army must finish the round");
        assertTrue(!p1.isAlive(), "Computer should win");
    }

    private static void testSimulateBattleMultiRound() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = createUnit("P 1", "Knight", 25, 10, 50, 24, 0);
        Unit c1 = createUnit("C 1", "Knight", 25, 8, 50, 0, 0);
        player.setUnits(new ArrayList<>(List.of(p1)));
        computer.setUnits(new ArrayList<>(List.of(c1)));

        p1.setProgram(new ScriptedProgram(p1, player, computer, () -> attackHighestHealthAlive(p1, computer)));
        c1.setProgram(new ScriptedProgram(c1, computer, player, () -> attackHighestHealthAlive(c1, player)));

        List<String> logs = new ArrayList<>();
        PrintBattleLog log = (atk, tgt) -> logs.add(atk.getName() + "->" + (tgt != null ? tgt.getName() : "null"));

        new SimulateBattleImpl(log).simulate(player, computer);
        // Round 1: P1->C1 (C1 hp 15), C1->P1 (P1 hp 17)
        // Round 2: P1->C1 (C1 hp 5), C1->P1 (P1 hp 9)
        // Round 3: P1->C1 (C1 hp -5, dies!) -> battle ends immediately
        assertEquals(5, logs.size(), "3 rounds with instant end on C1 death = 5 attacks");
        assertTrue(p1.isAlive() && !c1.isAlive(), "P1 should survive with 9 HP");
    }

    private static void testSimulateBattleSimultaneousDeaths() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit p1 = createUnit("P 1", "Knight", 10, 10, 50, 24, 0);
        Unit c1 = createUnit("C 1", "Knight", 10, 10, 50, 0, 0);
        player.setUnits(new ArrayList<>(List.of(p1)));
        computer.setUnits(new ArrayList<>(List.of(c1)));

        // Both die on P1's attack (mutual strike)
        p1.setProgram(new ScriptedProgram(p1, player, computer, () -> {
            c1.setHealth(0);
            c1.setAlive(false);
            p1.setHealth(0);
            p1.setAlive(false);
            return c1;
        }));
        c1.setProgram(new ScriptedProgram(c1, computer, player, () -> {
            throw new AssertionError("Dead unit must not attack after simultaneous death");
        }));

        List<String> logs = new ArrayList<>();
        new SimulateBattleImpl((a, t) -> logs.add(a.getName())).simulate(player, computer);
        assertEquals(1, logs.size(), "Only P1 should attack before mutual destruction terminates battle");
    }

    private static void testSimulateBattleNoTargets() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        Unit pBlocked = createUnit("P Blocked", "Swordsman", 20, 4, 40, 24, 0);
        Unit cNoTarget = createUnit("C NoTarget", "Swordsman", 20, 4, 40, 0, 0);
        player.setUnits(new ArrayList<>(List.of(pBlocked)));
        computer.setUnits(new ArrayList<>(List.of(cNoTarget)));

        pBlocked.setProgram(new ScriptedProgram(pBlocked, player, computer, () -> pBlocked)); // self = no path
        cNoTarget.setProgram(new ScriptedProgram(cNoTarget, computer, player, () -> null));  // null = no target

        List<String> logEntries = new ArrayList<>();
        new SimulateBattleImpl((atk, tgt) -> logEntries.add(atk.getName() + ":" + (tgt == null ? "null" : tgt.getName())))
                .simulate(player, computer);
        assertEqualsObj(List.of("P Blocked:P Blocked", "C NoTarget:null"), logEntries,
                "Should log skipped turns and terminate after idle round");

        // Now test one side helpless (null) while other side attacks
        Unit pHelpless = createUnit("P Helpless", "Swordsman", 15, 2, 40, 24, 0);
        Unit cAttacker = createUnit("C Attacker", "Archer", 10, 5, 20, 0, 0);
        player.setUnits(new ArrayList<>(List.of(pHelpless)));
        computer.setUnits(new ArrayList<>(List.of(cAttacker)));
        pHelpless.setProgram(new ScriptedProgram(pHelpless, player, computer, () -> null));
        cAttacker.setProgram(new ScriptedProgram(cAttacker, computer, player, () -> attackHighestHealthAlive(cAttacker, player)));

        new SimulateBattleImpl((a, t) -> {}).simulate(player, computer);
        assertTrue(!pHelpless.isAlive() && cAttacker.isAlive(), "Attacker should finish helpless opponent");
    }

    private static void testSimulateBattleEdgeCases() throws InterruptedException {
        SimulateBattleImpl sim = new SimulateBattleImpl();
        sim.simulate(null, null);

        Army empty = new Army();
        Army nonEmpty = new Army();
        nonEmpty.setUnits(new ArrayList<>(List.of(createUnit("P 1", "Knight", 10, 5, 50, 24, 0))));
        sim.simulate(empty, nonEmpty);
        sim.simulate(nonEmpty, empty);

        Army allDead = new Army();
        Unit dead = createUnit("D 1", "Knight", 0, 5, 50, 0, 0);
        dead.setAlive(false);
        allDead.setUnits(new ArrayList<>(List.of(dead)));
        sim.simulate(nonEmpty, allDead);
    }

    private static void testSimulateBattleLoad() throws InterruptedException {
        int n = 1000;
        Army player = new Army();
        Army computer = new Army();
        List<Unit> pUnits = new ArrayList<>(n);
        List<Unit> cUnits = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            pUnits.add(createUnit("P " + i, "Knight", 30, 10 + (i % 20), 50, 24 + (i % 3), i % 21));
            cUnits.add(createUnit("C " + i, "Knight", 20, 5 + (i % 15), 50, i % 3, i % 21));
        }
        player.setUnits(pUnits);
        computer.setUnits(cUnits);

        // O(1) deterministic attack targeting next alive enemy via cursor
        final int[] cCursor = {0};
        final int[] pCursor = {0};
        for (Unit u : pUnits) {
            u.setProgram(new ScriptedProgram(u, player, computer, () -> {
                while (cCursor[0] < cUnits.size() && !cUnits.get(cCursor[0]).isAlive()) cCursor[0]++;
                if (cCursor[0] >= cUnits.size()) return null;
                Unit tgt = cUnits.get(cCursor[0]);
                tgt.setHealth(tgt.getHealth() - u.getBaseAttack());
                if (tgt.getHealth() <= 0) tgt.setAlive(false);
                return tgt;
            }));
        }
        for (Unit u : cUnits) {
            u.setProgram(new ScriptedProgram(u, computer, player, () -> {
                while (pCursor[0] < pUnits.size() && !pUnits.get(pCursor[0]).isAlive()) pCursor[0]++;
                if (pCursor[0] >= pUnits.size()) return null;
                Unit tgt = pUnits.get(pCursor[0]);
                tgt.setHealth(tgt.getHealth() - u.getBaseAttack());
                if (tgt.getHealth() <= 0) tgt.setAlive(false);
                return tgt;
            }));
        }

        long startNs = System.nanoTime();
        new SimulateBattleImpl((a, t) -> {}).simulate(player, computer);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
        assertTrue(elapsedMs < 1000, "2000-unit stress simulation took too long: " + elapsedMs + " ms");
        boolean pAlive = pUnits.stream().anyMatch(Unit::isAlive);
        boolean cAlive = cUnits.stream().anyMatch(Unit::isAlive);
        assertTrue(pAlive ^ cAlive, "Exactly one side should win the stress battle");
    }
}
