package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Determines which alive enemy units are unblocked along the y-axis and therefore valid targets.
 */
public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    /**
     * Filters units that are not covered by another alive unit in the adjacent y-coordinate
     * within each row: {@code y - 1} when attacking the left (computer) army, or {@code y + 1}
     * when attacking the right (player) army.
     *
     * <p>Time complexity: O(m * n) = O(N) linear in total number of units across rows.
     */
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitableUnits = new ArrayList<>();
        if (unitsByRow == null || unitsByRow.isEmpty()) {
            return suitableUnits;
        }

        int blockingOffset = isLeftArmyTarget ? -1 : 1;
        Set<Integer> occupiedY = new HashSet<>();

        for (List<Unit> row : unitsByRow) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            occupiedY.clear();
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    occupiedY.add(unit.getyCoordinate());
                }
            }
            if (occupiedY.isEmpty()) {
                continue;
            }
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()
                        && !occupiedY.contains(unit.getyCoordinate() + blockingOffset)) {
                    suitableUnits.add(unit);
                }
            }
        }
        return suitableUnits;
    }
}
