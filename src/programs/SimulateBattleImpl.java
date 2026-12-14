package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Simulates turn-based battle rounds between the player and computer armies.
 */
public class SimulateBattleImpl implements SimulateBattle {

    private static final Comparator<Unit> ATTACK_DESC =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    // Injected by GameScreen via reflection; keep field name exact.
    private PrintBattleLog printBattleLog;

    /**
     * Default constructor required by the game's dynamic JAR class loader.
     */
    public SimulateBattleImpl() {
    }

    /**
     * Constructor allowing explicit battle logger injection in unit tests.
     *
     * @param printBattleLog battle log callback
     */
    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    /**
     * Executes turn-based combat rounds until one side has no alive units left
     * or no alive unit can execute a valid attack against an opponent.
     *
     * <p>Time complexity: O(n^2 log n) overall assuming O(1) per {@code attack()},
     * where n is the number of units per army.
     */
    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        if (!hasAliveUnits(playerArmy) || !hasAliveUnits(computerArmy)) {
            return;
        }

        while (hasAliveUnits(playerArmy) && hasAliveUnits(computerArmy)) {
            List<List<Unit>> queues = List.of(
                    buildSortedAliveQueue(playerArmy),
                    buildSortedAliveQueue(computerArmy)
            );
            if (queues.get(0).isEmpty() || queues.get(1).isEmpty()) {
                return;
            }

            int[] indices = new int[2];
            boolean madeProgress = false;

            while (indices[0] < queues.get(0).size() || indices[1] < queues.get(1).size()) {
                for (int side = 0; side < 2; side++) {
                    List<Unit> queue = queues.get(side);
                    indices[side] = advanceToNextAlive(queue, indices[side]);
                    if (indices[side] < queue.size()) {
                        Unit attacker = queue.get(indices[side]++);
                        Unit target = executeAttack(attacker);
                        if (target != null && target != attacker) {
                            madeProgress = true;
                        }
                        if (isBattleDecidedAfterTurn(attacker, target, playerArmy, computerArmy)) {
                            return;
                        }
                    }
                }
            }

            if (!madeProgress) {
                break;
            }
        }
    }

    private Unit executeAttack(Unit attacker) throws InterruptedException {
        Unit target = attacker.getProgram() != null ? attacker.getProgram().attack() : null;
        if (printBattleLog != null) {
            printBattleLog.printBattleLog(attacker, target);
        }
        return target;
    }

    private static boolean isBattleDecidedAfterTurn(
            Unit attacker,
            Unit target,
            Army playerArmy,
            Army computerArmy
    ) {
        boolean anyDeath = !attacker.isAlive() || (target != null && !target.isAlive());
        return anyDeath && (!hasAliveUnits(playerArmy) || !hasAliveUnits(computerArmy));
    }

    private static int advanceToNextAlive(List<Unit> queue, int index) {
        while (index < queue.size() && !queue.get(index).isAlive()) {
            index++;
        }
        return index;
    }

    private static List<Unit> buildSortedAliveQueue(Army army) {
        List<Unit> units = army.getUnits();
        List<Unit> alive = new ArrayList<>(units.size());
        for (Unit unit : units) {
            if (unit != null && unit.isAlive()) {
                alive.add(unit);
            }
        }
        alive.sort(ATTACK_DESC);
        return alive;
    }

    private static boolean hasAliveUnits(Army army) {
        if (army == null || army.getUnits() == null) {
            return false;
        }
        for (Unit unit : army.getUnits()) {
            if (unit != null && unit.isAlive()) {
                return true;
            }
        }
        return false;
    }
}
