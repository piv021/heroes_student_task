package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Generates an optimal computer army preset within a given point budget.
 */
public class GeneratePresetImpl implements GeneratePreset {

    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int FIELD_COLUMNS = 3;
    private static final int FIELD_ROWS = 21;
    private static final int MAX_BOARD_CELLS = FIELD_COLUMNS * FIELD_ROWS;

    private final Random random;

    /**
     * Creates a generator with a default random source for unit placement.
     */
    public GeneratePresetImpl() {
        this(new Random());
    }

    /**
     * Creates a generator with a specified random source (useful for deterministic tests).
     *
     * @param random random generator used to shuffle placement coordinates
     */
    public GeneratePresetImpl(Random random) {
        this.random = random;
    }

    /**
     * Selects up to 11 units of each type maximizing attack/cost first, then health/cost,
     * without exceeding {@code maxPoints}.
     *
     * <p>Time complexity: O(n log n + m), where n is the number of unit types and m is the
     * number of units created.
     */
    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        if (unitList == null || unitList.isEmpty() || maxPoints <= 0) {
            army.setUnits(new ArrayList<>());
            army.setPoints(0);
            return army;
        }

        List<Unit> sortedTypes = new ArrayList<>(unitList.size());
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0) {
                sortedTypes.add(unit);
            }
        }

        // Compare ratios using exact cross-multiplication to avoid floating-point inaccuracy.
        sortedTypes.sort(Comparator
                .comparing((Unit u) -> u, (a, b) -> Long.compare(
                        (long) b.getBaseAttack() * a.getCost(),
                        (long) a.getBaseAttack() * b.getCost()))
                .thenComparing((a, b) -> Long.compare(
                        (long) b.getHealth() * a.getCost(),
                        (long) a.getHealth() * b.getCost()))
                .thenComparingInt(u -> -u.getCost()));

        int[] cellPool = new int[MAX_BOARD_CELLS];
        for (int i = 0; i < MAX_BOARD_CELLS; i++) {
            cellPool[i] = i;
        }

        List<Unit> selectedUnits = new ArrayList<>();
        Map<String, Integer> countByType = new HashMap<>();
        int remainingPoints = maxPoints;
        int totalPoints = 0;
        int placedCount = 0;

        for (Unit template : sortedTypes) {
            if (remainingPoints <= 0) {
                break;
            }
            int cost = template.getCost();
            if (cost > remainingPoints) {
                continue;
            }

            String unitType = template.getUnitType();
            String typeKey = unitType != null ? unitType : "";
            int alreadyTaken = countByType.getOrDefault(typeKey, 0);
            int allowed = Math.min(MAX_UNITS_PER_TYPE - alreadyTaken, remainingPoints / cost);
            if (allowed <= 0) {
                continue;
            }

            String namePrefix = buildNamePrefix(unitType);
            for (int i = 1; i <= allowed; i++) {
                int x;
                int y;
                if (placedCount < MAX_BOARD_CELLS) {
                    int swapIdx = placedCount + random.nextInt(MAX_BOARD_CELLS - placedCount);
                    int cellId = cellPool[swapIdx];
                    cellPool[swapIdx] = cellPool[placedCount];
                    cellPool[placedCount] = cellId;
                    x = cellId / FIELD_ROWS;
                    y = cellId % FIELD_ROWS;
                } else {
                    x = placedCount / FIELD_ROWS;
                    y = placedCount % FIELD_ROWS;
                }
                placedCount++;

                int unitNumber = alreadyTaken + i;
                Unit created = new Unit(
                        namePrefix + " " + unitNumber,
                        template.getUnitType(),
                        template.getHealth(),
                        template.getBaseAttack(),
                        cost,
                        template.getAttackType(),
                        template.getAttackBonuses() != null ? new HashMap<>(template.getAttackBonuses()) : new HashMap<>(),
                        template.getDefenceBonuses() != null ? new HashMap<>(template.getDefenceBonuses()) : new HashMap<>(),
                        x,
                        y
                );
                selectedUnits.add(created);
            }

            countByType.put(typeKey, alreadyTaken + allowed);
            int spent = allowed * cost;
            remainingPoints -= spent;
            totalPoints += spent;
        }

        army.setUnits(selectedUnits);
        army.setPoints(totalPoints);
        return army;
    }

    private static String buildNamePrefix(String unitType) {
        if (unitType == null || unitType.isBlank()) {
            return "Unit";
        }
        // GameScreen and ArmyCreationScreen split unit names on a single space and read token [1].
        return unitType.trim().replace(' ', '_');
    }
}
