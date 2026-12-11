package com.example.geodescanner;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class GeodeScannerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("scanbase")
                .executes(ctx -> {
                    BaseScanner.scanAroundPlayer(64);
                    return 1;
                })
                .then(ClientCommandManager.argument("radius", IntegerArgumentType.integer(16, 128))
                    .executes(ctx -> {
                        int radius = IntegerArgumentType.getInteger(ctx, "radius");
                        BaseScanner.scanAroundPlayer(radius);
                        return 1;
                    })
                )
            );
        });

        // Vẽ khối ESP 3D cho cả mạch Amethyst lớn nhất (màu tím) và khoảng trống bên dưới (màu xanh ngọc)
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            if (BaseScanner.LARGEST_GEODE_BOX == null && BaseScanner.DETECTED_ROOMS_BELOW.isEmpty()) return;

            MatrixStack matrices = context.matrixStack();
            Vec3d camPos = context.camera().getPos();
            VertexConsumer consumer = context.consumers().getBuffer(RenderLayer.getLines());

            matrices.push();
            matrices.translate(-camPos.x, -camPos.y, -camPos.z);

            if (BaseScanner.LARGEST_GEODE_BOX != null) {
                // Khối 3D màu tím hồng đánh dấu mạch Amethyst lớn nhất
                WorldRenderer.drawBox(matrices, consumer, BaseScanner.LARGEST_GEODE_BOX, 0.95f, 0.2f, 1.0f, 1.0f);
            }

            for (Box roomBox : BaseScanner.DETECTED_ROOMS_BELOW) {
                // Khối 3D màu xanh lá/ngọc đánh dấu khoảng trống lớn bên dưới
                WorldRenderer.drawBox(matrices, consumer, roomBox, 0.1f, 1.0f, 0.5f, 1.0f);
            }

            matrices.pop();
        });
    }
}
