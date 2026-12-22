package game.game.modules.map.engine;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import game.proto.MapPoint;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/*
 功能：地图 32px 碰撞网格加载器与轻量 A* 寻路器（支持直线关键点抽稀，供本服与跨服地图共用）。
 */
public final class MapGrid {
    // 寻路网格单格像素边长
    public static final int TILE_SIZE = 32;
    // 传送阵配置坐标单位像素边长
    public static final int DOOR_TILE_SIZE = 64;
    // 单次 A* 寻路允许展开的最大节点上限
    private static final int MAX_ASTAR_NODES = 1200;
    // 八方向相邻格偏移向量
    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    // 网格文件名到只读地图网格实例的全局缓存
    private static final ConcurrentHashMap<String, MapGrid> gridFile2GridMap = new ConcurrentHashMap<>();

    // 二维阻挡网格数据（0 可通行，非 0 不可通行）
    private final int[][] tiles;
    // 网格总行数
    private final int rows;
    // 网格总列数
    private final int cols;
    // 地图总像素宽度
    private final int width;
    // 地图总像素高度
    private final int height;

    private MapGrid(int[][] tiles) {
        this.tiles = tiles;
        this.rows = tiles.length;
        this.cols = rows > 0 ? tiles[0].length : 0;
        this.width = cols * TILE_SIZE;
        this.height = rows * TILE_SIZE;
    }

    public static MapGrid load(String gridFile) {
        return gridFile2GridMap.computeIfAbsent(gridFile, MapGrid::readFromClasspath);
    }

    private static MapGrid readFromClasspath(String gridFile) {
        String resourcePath = "mapdata/" + gridFile;
        InputStream stream = MapGrid.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IllegalStateException("找不到地图寻路网格资源: " + resourcePath);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            JsonArray root = JsonParser.parseReader(reader).getAsJsonArray();
            int rowCount = root.size();
            int[][] grid = new int[rowCount][];
            for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
                JsonArray rowArray = root.get(rowIndex).getAsJsonArray();
                int colCount = rowArray.size();
                grid[rowIndex] = new int[colCount];
                for (int colIndex = 0; colIndex < colCount; colIndex++) {
                    grid[rowIndex][colIndex] = rowArray.get(colIndex).getAsInt();
                }
            }
            return new MapGrid(grid);
        } catch (Exception exception) {
            throw new IllegalStateException("解析地图寻路网格失败: " + resourcePath, exception);
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getCols() {
        return cols;
    }

    public int getRows() {
        return rows;
    }

    public static int tileCenter(int tileIndex) {
        return tileIndex * TILE_SIZE + TILE_SIZE / 2;
    }

    public static int doorCellCenter(int cellIndex) {
        return cellIndex * DOOR_TILE_SIZE + DOOR_TILE_SIZE / 2;
    }

    public static int toTile(double pixel) {
        return (int) Math.floor(pixel / TILE_SIZE);
    }

    public int clampX(double x) {
        int clamped = (int) Math.round(x);
        if (clamped < TILE_SIZE) {
            return TILE_SIZE;
        }
        if (clamped >= width - TILE_SIZE) {
            return Math.max(TILE_SIZE, width - TILE_SIZE - 1);
        }
        return clamped;
    }

    public int clampY(double y) {
        int clamped = (int) Math.round(y);
        if (clamped < TILE_SIZE) {
            return TILE_SIZE;
        }
        if (clamped >= height - TILE_SIZE) {
            return Math.max(TILE_SIZE, height - TILE_SIZE - 1);
        }
        return clamped;
    }

    public boolean isTileWalkable(int tileX, int tileY) {
        if (tileX < 0 || tileY < 0 || tileY >= rows || tileX >= cols) {
            return false;
        }
        return tiles[tileY][tileX] == 0;
    }

    public boolean isPixelWalkable(double x, double y) {
        if (x <= 0 || y <= 0 || x >= width || y >= height) {
            return false;
        }
        return isTileWalkable(toTile(x), toTile(y));
    }

    /*
     功能：使用 A* 算法在 32px 网格内寻路并抽稀共线中间点，返回像素坐标路径列表。
     */
    public List<MapPoint> findPath(double startX, double startY, double goalX, double goalY) {
        int startTileX = Math.max(0, Math.min(cols - 1, toTile(startX)));
        int startTileY = Math.max(0, Math.min(rows - 1, toTile(startY)));
        int goalTileX = Math.max(0, Math.min(cols - 1, toTile(goalX)));
        int goalTileY = Math.max(0, Math.min(rows - 1, toTile(goalY)));
        if (startTileX == goalTileX && startTileY == goalTileY) {
            return List.of();
        }
        if (!isTileWalkable(goalTileX, goalTileY)) {
            return List.of();
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(node -> node.f));
        Map<Integer, Node> key2NodeMap = new HashMap<>();
        Set<Integer> closedSet = new HashSet<>();

        int startKey = startTileY * cols + startTileX;
        Node startNode = new Node(startTileX, startTileY, 0, heuristic(startTileX, startTileY, goalTileX, goalTileY), null);
        openSet.add(startNode);
        key2NodeMap.put(startKey, startNode);

        Node reached = null;
        int explored = 0;
        while (!openSet.isEmpty() && explored < MAX_ASTAR_NODES) {
            Node current = openSet.poll();
            int currentKey = current.y * cols + current.x;
            if (!closedSet.add(currentKey)) {
                continue;
            }
            explored++;
            if (current.x == goalTileX && current.y == goalTileY) {
                reached = current;
                break;
            }
            for (int[] direction : DIRS) {
                int neighborTileX = current.x + direction[0];
                int neighborTileY = current.y + direction[1];
                if (!isTileWalkable(neighborTileX, neighborTileY)) {
                    continue;
                }
                if (direction[0] != 0 && direction[1] != 0) {
                    if (!isTileWalkable(current.x + direction[0], current.y)
                            || !isTileWalkable(current.x, current.y + direction[1])) {
                        continue;
                    }
                }
                int neighborKey = neighborTileY * cols + neighborTileX;
                if (closedSet.contains(neighborKey)) {
                    continue;
                }
                int stepCost = (direction[0] != 0 && direction[1] != 0) ? 14 : 10;
                int tentativeCost = current.g + stepCost;
                Node existing = key2NodeMap.get(neighborKey);
                if (existing == null || tentativeCost < existing.g) {
                    Node updated = new Node(
                            neighborTileX,
                            neighborTileY,
                            tentativeCost,
                            tentativeCost + heuristic(neighborTileX, neighborTileY, goalTileX, goalTileY),
                            current
                    );
                    key2NodeMap.put(neighborKey, updated);
                    openSet.add(updated);
                }
            }
        }

        if (reached == null) {
            return List.of();
        }
        List<int[]> rawTiles = new ArrayList<>();
        Node cursor = reached;
        while (cursor != null && !(cursor.x == startTileX && cursor.y == startTileY)) {
            rawTiles.add(new int[]{cursor.x, cursor.y});
            cursor = cursor.parent;
        }
        Collections.reverse(rawTiles);
        if (rawTiles.isEmpty()) {
            return List.of();
        }

        List<int[]> simplified = new ArrayList<>();
        simplified.add(rawTiles.getFirst());
        for (int i = 1; i < rawTiles.size() - 1; i++) {
            int[] previousTile = simplified.getLast();
            int[] middleTile = rawTiles.get(i);
            int[] nextTile = rawTiles.get(i + 1);
            int dx1 = middleTile[0] - previousTile[0];
            int dy1 = middleTile[1] - previousTile[1];
            int dx2 = nextTile[0] - middleTile[0];
            int dy2 = nextTile[1] - middleTile[1];
            if (dx1 * dy2 != dx2 * dy1) {
                simplified.add(middleTile);
            }
        }
        if (rawTiles.size() > 1) {
            simplified.add(rawTiles.getLast());
        }

        List<MapPoint> points = new ArrayList<>(simplified.size());
        for (int[] tile : simplified) {
            points.add(MapPoint.newBuilder()
                    .setX(tileCenter(tile[0]))
                    .setY(tileCenter(tile[1]))
                    .build());
        }
        return points;
    }

    private static int heuristic(int x1, int y1, int x2, int y2) {
        return (Math.abs(x1 - x2) + Math.abs(y1 - y2)) * 10;
    }

    private record Node(int x, int y, int g, int f, Node parent) {
    }
}
