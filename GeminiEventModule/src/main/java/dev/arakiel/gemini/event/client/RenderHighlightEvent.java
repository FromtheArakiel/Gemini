package dev.arakiel.gemini.event.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.arakiel.gemini.event.Cancelable;
import dev.arakiel.gemini.event.GeminiEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Objects;

public abstract class RenderHighlightEvent extends GeminiEvent {
    private final LevelRenderer levelRenderer;
    private final Camera camera;
    private final HitResult target;
    private final DeltaTracker deltaTracker;
    private final PoseStack poseStack;
    private final MultiBufferSource multiBufferSource;

    protected RenderHighlightEvent(
            LevelRenderer levelRenderer,
            Camera camera,
            HitResult target,
            DeltaTracker deltaTracker,
            PoseStack poseStack,
            MultiBufferSource multiBufferSource
    ) {
        this.levelRenderer = Objects.requireNonNull(levelRenderer, "levelRenderer");
        this.camera = Objects.requireNonNull(camera, "camera");
        this.target = Objects.requireNonNull(target, "target");
        this.deltaTracker = Objects.requireNonNull(deltaTracker, "deltaTracker");
        this.poseStack = Objects.requireNonNull(poseStack, "poseStack");
        this.multiBufferSource = Objects.requireNonNull(multiBufferSource, "multiBufferSource");
    }

    public LevelRenderer getLevelRenderer() {
        return this.levelRenderer;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public HitResult getTarget() {
        return this.target;
    }

    public DeltaTracker getDeltaTracker() {
        return this.deltaTracker;
    }

    public PoseStack getPoseStack() {
        return this.poseStack;
    }

    public MultiBufferSource getMultiBufferSource() {
        return this.multiBufferSource;
    }

    @Cancelable
    public static final class Block extends RenderHighlightEvent {
        public Block(
                LevelRenderer levelRenderer,
                Camera camera,
                BlockHitResult target,
                DeltaTracker deltaTracker,
                PoseStack poseStack,
                MultiBufferSource multiBufferSource
        ) {
            super(levelRenderer, camera, target, deltaTracker, poseStack, multiBufferSource);
        }

        @Override
        public BlockHitResult getTarget() {
            return (BlockHitResult) super.getTarget();
        }
    }

    public static final class Entity extends RenderHighlightEvent {
        public Entity(
                LevelRenderer levelRenderer,
                Camera camera,
                EntityHitResult target,
                DeltaTracker deltaTracker,
                PoseStack poseStack,
                MultiBufferSource multiBufferSource
        ) {
            super(levelRenderer, camera, target, deltaTracker, poseStack, multiBufferSource);
        }

        @Override
        public EntityHitResult getTarget() {
            return (EntityHitResult) super.getTarget();
        }
    }
}
