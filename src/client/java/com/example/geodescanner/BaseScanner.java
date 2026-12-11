package com.example.geodescanner;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BaseScanner {
    public static Box LARGEST_GEODE_BOX = null;
    public static final List<Box> DETECTED_ROOMS_BELOW = new ArrayList<>();

    public static void scanAroundPlayer(int radius) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        LARGEST_GEODE_BOX = null;
        DETECTED_ROOMS_BELOW.clear();

        World world = client.world;
        BlockPos center = client.player.getBlockPos();
        Set<BlockPos> visitedAmethyst = new HashSet<>();

        List<BlockPos> maxCluster = new ArrayList<>();

        // 1. Tìm cụm quặng Amethyst có độ lớn TỐI ĐA trong vùng quét
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    if (pos.getY() < world.getBottomY() || pos.getY() > world.getTopYInclusive()) continue;

                    if (!visitedAmethyst.contains(pos) && isAmethystBlock(world.getBlockState(pos).getBlock())) {
                        List<BlockPos> cluster = collectAmethystCluster(world, pos, visitedAmethyst);
                        if (cluster.size() > maxCluster.size()) {
                            maxCluster = cluster;
                        }
                    }
                }
            }
        }

        if (maxCluster.isEmpty()) {
            client.player.sendMessage(
                Text.literal("§d[GeodeScanner] §cKhông tìm thấy mạch Amethyst nào trong bán kính " + radius + " block."),
                false
            );
            return;
        }

        // 2. Tạo hộp ESP 3D bao trọn cụm Amethyst lớn nhất
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : maxCluster) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getY() < minY) minY = p.getY();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getY() > maxY) maxY = p.getY();
            if (p.getZ() > maxZ) maxZ = p.getZ();
        }
        LARGEST_GEODE_BOX = new Box(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);

        int geodeCenterX = (minX + maxX) / 2;
        int geodeCenterZ = (minZ + maxZ) / 2;

        // 3. Quét PHÍA DƯỚI mạch Amethyst lớn nhất (từ đáy mạch xuống 28 block, lệch ngang +-12 block)
        findHollowRoomsBelow(world, geodeCenterX, minY, geodeCenterZ);

        client.player.sendMessage(
            Text.literal("§d[GeodeScanner] §fMạch Amethyst lớn nhất: §e" + maxCluster.size()
                + " block §f(X=" + geodeCenterX + ", Y=" + minY + ", Z=" + geodeCenterZ
                + ") | Khoảng trống lớn bên dưới: §a" + DETECTED_ROOMS_BELOW.size()),
            false
        );
    }

    private static boolean isAmethystBlock(Block block) {
        return block == Blocks.AMETHYST_BLOCK
            || block == Blocks.BUDDING_AMETHYST
            || block == Blocks.CALCITE
            || block == Blocks.SMOOTH_BASALT;
    }

    private static List<BlockPos> collectAmethystCluster(World world, BlockPos start, Set<BlockPos> visited) {
        List<BlockPos> cluster = new ArrayList<>();
        List<BlockPos> queue = new ArrayList<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && cluster.size() < 400) {
            BlockPos curr = queue.remove(0);
            cluster.add(curr);

            for (BlockPos offset : BlockPos.iterateOutwards(curr, 1, 1, 1)) {
                BlockPos immutable = offset.toImmutable();
                if (!visited.contains(immutable) && isAmethystBlock(world.getBlockState(immutable).getBlock())) {
                    visited.add(immutable);
                    queue.add(immutable);
                }
            }
        }
        return cluster;
    }

    // Tìm khoảng trống lớn (>= 8x4x8) nằm bên dưới cụm Amethyst lớn nhất
    private static void findHollowRoomsBelow(World world, int centerX, int geodeBottomY, int centerZ) {
        for (int dy = 1; dy <= 28; dy += 2) {
            int checkY = geodeBottomY - dy - 4;
            if (checkY < world.getBottomY() + 1) break;

            for (int dx = -12; dx <= 12; dx += 4) {
                for (int dz = -12; dz <= 12; dz += 4) {
                    BlockPos start = new BlockPos(centerX + dx - 4, checkY, centerZ + dz - 4);
                    if (isHollow8x4x8(world, start)) {
                        Box roomBox = new Box(
                            start.getX(), start.getY(), start.getZ(),
                            start.getX() + 8, start.getY() + 4, start.getZ() + 8
                        );
                        DETECTED_ROOMS_BELOW.add(roomBox);
                        return; // Đánh dấu khoảng trống lớn rõ nhất ngay bên dưới
                    }
                }
            }
        }
    }

    private static boolean isHollow8x4x8(World world, BlockPos start) {
        int airCount = 0;
        int totalBlocks = 8 * 4 * 8;

        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 4; y++) {
                for (int z = 0; z < 8; z++) {
                    BlockPos p = start.add(x, y, z);
                    if (world.getBlockState(p).isAir()) {
                        airCount++;
                    }
                }
            }
        }
        return airCount >= (totalBlocks * 0.85);
    }
}
