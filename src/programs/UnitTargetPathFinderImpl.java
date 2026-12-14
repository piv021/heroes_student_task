package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Finds the shortest 8-directional path between an attacking unit and a target unit using A*.
 */
public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    /**
     * Computes a shortest path from {@code attackUnit} to {@code targetUnit} inclusive,
     * avoiding cells occupied by other alive units.
     *
     * <p>Time complexity: O((W * H) log(W * H) + U), where W=27, H=21, and U is the size
     * of {@code existingUnitList}.
     */
    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null) {
            return new ArrayList<>();
        }

        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();

        if (!isInBounds(startX, startY) || !isInBounds(targetX, targetY)) {
            return new ArrayList<>();
        }
        if (startX == targetX && startY == targetY) {
            List<Edge> singleCellPath = new ArrayList<>(1);
            singleCellPath.add(new Edge(startX, startY));
            return singleCellPath;
        }

        boolean[][] blocked = buildBlockedGrid(attackUnit, targetUnit, existingUnitList, startX, startY, targetX, targetY);

        int[][] gScore = new int[WIDTH][HEIGHT];
        int[][] parentX = new int[WIDTH][HEIGHT];
        int[][] parentY = new int[WIDTH][HEIGHT];
        boolean[][] closed = new boolean[WIDTH][HEIGHT];
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(gScore[x], Integer.MAX_VALUE);
            Arrays.fill(parentX[x], -1);
            Arrays.fill(parentY[x], -1);
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator
                .comparingInt((Node n) -> n.f)
                .thenComparingInt(n -> n.h)
                .thenComparingInt(n -> n.distSq));

        gScore[startX][startY] = 0;
        int startH = chebyshev(startX, startY, targetX, targetY);
        openSet.offer(new Node(startX, startY, 0, startH, distanceSquared(startX, startY, targetX, targetY)));

        boolean found = false;
        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (closed[current.x][current.y]) {
                continue;
            }
            closed[current.x][current.y] = true;

            if (current.x == targetX && current.y == targetY) {
                found = true;
                break;
            }

            for (int[] dir : DIRECTIONS) {
                int nx = current.x + dir[0];
                int ny = current.y + dir[1];
                if (!isInBounds(nx, ny) || blocked[nx][ny] || closed[nx][ny]) {
                    continue;
                }

                int tentativeG = current.g + 1;
                if (tentativeG < gScore[nx][ny]) {
                    gScore[nx][ny] = tentativeG;
                    parentX[nx][ny] = current.x;
                    parentY[nx][ny] = current.y;
                    int h = chebyshev(nx, ny, targetX, targetY);
                    openSet.offer(new Node(nx, ny, tentativeG, h, distanceSquared(nx, ny, targetX, targetY)));
                }
            }
        }

        if (!found) {
            return new ArrayList<>();
        }
        return reconstructPath(parentX, parentY, startX, startY, targetX, targetY);
    }

    private static boolean[][] buildBlockedGrid(
            Unit attackUnit,
            Unit targetUnit,
            List<Unit> existingUnitList,
            int startX,
            int startY,
            int targetX,
            int targetY
    ) {
        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        if (existingUnitList != null) {
            for (Unit unit : existingUnitList) {
                if (unit == null || !unit.isAlive() || unit == attackUnit || unit == targetUnit) {
                    continue;
                }
                int ux = unit.getxCoordinate();
                int uy = unit.getyCoordinate();
                if (isInBounds(ux, uy)) {
                    blocked[ux][uy] = true;
                }
            }
        }
        // Start and target cells must stay enterable even if overlapping units exist in input.
        blocked[startX][startY] = false;
        blocked[targetX][targetY] = false;
        return blocked;
    }

    private static List<Edge> reconstructPath(
            int[][] parentX,
            int[][] parentY,
            int startX,
            int startY,
            int targetX,
            int targetY
    ) {
        List<Edge> path = new ArrayList<>();
        int cx = targetX;
        int cy = targetY;
        while (cx != startX || cy != startY) {
            path.add(new Edge(cx, cy));
            int px = parentX[cx][cy];
            int py = parentY[cx][cy];
            cx = px;
            cy = py;
        }
        path.add(new Edge(startX, startY));
        Collections.reverse(path);
        return path;
    }

    private static boolean isInBounds(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private static int chebyshev(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    private static int distanceSquared(int x1, int y1, int x2, int y2) {
        int dx = x1 - x2;
        int dy = y1 - y2;
        return dx * dx + dy * dy;
    }

    private static final class Node {
        final int x;
        final int y;
        final int g;
        final int h;
        final int f;
        final int distSq;

        Node(int x, int y, int g, int h, int distSq) {
            this.x = x;
            this.y = y;
            this.g = g;
            this.h = h;
            this.f = g + h;
            this.distSq = distSq;
        }
    }
}
