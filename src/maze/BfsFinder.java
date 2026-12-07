package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BfsFinder implements PathFinder {
    @Override
    public List<Cell> path(Maze maze, Cell from, Cell to) {
        if (from == null || to == null) return List.of();
        if (!maze.open(from) || !maze.open(to)) return List.of();

        // Equal endpoints: return singleton list containing the endpoint
        if (from.equals(to)) {
            return List.of(from);
        }

        Deque<Cell> queue = new ArrayDeque<>();
        Map<Cell, Cell> parentMap = new HashMap<>();
        Set<Cell> visited = new HashSet<>();

        queue.add(from);
        visited.add(from);
        parentMap.put(from, null);

        boolean found = false;
        while (!queue.isEmpty()) {
            Cell current = queue.poll();

            if (current.equals(to)) {
                found = true;
                break;
            }

            for (Cell neighbor : maze.neighbours(current)) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    parentMap.put(neighbor, current);
                    queue.add(neighbor);
                }
            }
        }

        if (!found) {
            return List.of();
        }

        // Reconstruct path from 'to' back to 'from'
        List<Cell> route = new ArrayList<>();
        Cell curr = to;
        while (curr != null) {
            route.add(curr);
            curr = parentMap.get(curr);
        }
        Collections.reverse(route);
        return List.copyOf(route);
    }
}

