package net.kenji.efn_hf_yamato.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hm.efn.animations.types.dodge.EFNDodgeAnimation_YAMATO;
import com.hm.efn.client.renderer.RenderMurasama;
import com.hm.efn.gameasset.animations.EFNHfBladeAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.kenji.efn_hf_yamato.mixins.AccessorAnimationEvent;
import net.kenji.efn_hf_yamato.mixins.AccessorInTimeEvent;
import net.kenji.efn_hf_yamato.gameasset.HfYamatoAnimations;
import net.kenji.efn_hf_yamato.util.HfYamatoHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.LayerOffAnimation;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.api.utils.math.Vec4f;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.model.armature.types.ToolHolderArmature;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.*;

public class HFYamatoRender extends RenderMurasama {
    private final ResourceLocation mesh1Texture;
    private final ResourceLocation mesh1TextureL;
    private final AssetAccessor<? extends SkinnedMesh> mesh1_main;
    private final AssetAccessor<? extends SkinnedMesh> mesh1_off;
    private final ResourceLocation mesh2Texture;
    private final ResourceLocation mesh2TextureL;
    private final AssetAccessor<? extends SkinnedMesh> mesh2_main;
    private final AssetAccessor<? extends SkinnedMesh> mesh2_off;

    public HFYamatoRender(JsonElement jsonElement) {
        super(jsonElement);
        JsonObject jsonObj = jsonElement.getAsJsonObject();
        if (jsonObj.has("mesh1_texture")) {
            this.mesh1Texture = ResourceLocation.parse(jsonObj.get("mesh1_texture").getAsString());
        } else {
            this.mesh1Texture = null;
        }

        if (jsonObj.has("mesh1_texture_l")) {
            this.mesh1TextureL = ResourceLocation.parse(jsonObj.get("mesh1_texture_l").getAsString());
        } else {
            this.mesh1TextureL = null;
        }

        if (jsonObj.has("mesh2_texture")) {
            this.mesh2Texture = ResourceLocation.parse(jsonObj.get("mesh2_texture").getAsString());
        } else {
            this.mesh2Texture = null;
        }

        if (jsonObj.has("mesh2_texture_l")) {
            this.mesh2TextureL = ResourceLocation.parse(jsonObj.get("mesh2_texture_l").getAsString());
        } else {
            this.mesh2TextureL = null;
        }

        if (jsonObj.has("mesh1_main")) {
            String meshLoc = jsonObj.get("mesh1_main").getAsString();
            ResourceLocation resLoc = ResourceLocation.parse(meshLoc);
            this.mesh1_main = Meshes.MeshAccessor.create(resLoc.getNamespace(), resLoc.getPath(), (loader) -> loader.loadSkinnedMesh(SkinnedMesh::new));
        } else {
            this.mesh1_main = null;
        }

        if (jsonObj.has("mesh1_off")) {
            String meshLoc = jsonObj.get("mesh1_off").getAsString();
            ResourceLocation resLoc = ResourceLocation.parse(meshLoc);
            this.mesh1_off = Meshes.MeshAccessor.create(resLoc.getNamespace(), resLoc.getPath(), (loader) -> loader.loadSkinnedMesh(SkinnedMesh::new));
        } else {
            this.mesh1_off = null;
        }

        if (jsonObj.has("mesh2_main")) {
            String meshLoc = jsonObj.get("mesh2_main").getAsString();
            ResourceLocation resLoc = ResourceLocation.parse(meshLoc);
            this.mesh2_main = Meshes.MeshAccessor.create(resLoc.getNamespace(), resLoc.getPath(), (loader) -> loader.loadSkinnedMesh(SkinnedMesh::new));
        } else {
            this.mesh2_main = null;
        }

        if (jsonObj.has("mesh2_off")) {
            String meshLoc = jsonObj.get("mesh2_off").getAsString();
            ResourceLocation resLoc = ResourceLocation.parse(meshLoc);
            this.mesh2_off = Meshes.MeshAccessor.create(resLoc.getNamespace(), resLoc.getPath(), (loader) -> loader.loadSkinnedMesh(SkinnedMesh::new));
        } else {
            this.mesh2_off = null;
        }
    }
    // Sheath centre in MESH space (same coordinates as the vertex positions in yamato_dmc4.json)

    private static final float EFUCHI$PX = 0.0F, EFUCHI$PY = 0.0F, EFUCHI$PZ = 0.0F; // fill in

    // 180° roll around the joint's forward axis. Try X/Y/Z if Z isn't the forward axis on this rig.
    private static final OpenMatrix4f EFUCHI$FLIP = OpenMatrix4f.createRotatorDeg(180.0F, Vec3f.Y_AXIS);

    private boolean efUchi$flipThisDraw;

    private boolean efUchi$forceSheath;

    // Blade nudge in Tool_R local space (+Z = back toward the hand / pommel)
    private static final float EFUCHI$BLADE_OFFSET_Z = 0.12F; // tune in small steps

   private float efUchi$hfWeight; // 0 = Yamato-posed, 1 = HF-posed (needs flip/nudge)

    private static final Map<Object, float[][]> EFUCHI$MARKER_CACHE = Collections.synchronizedMap(new WeakHashMap<>());
    private static Class<?> efUchi$sheathMeshLambda; // class of EFN's setMurasamaSheathMesh lambda

    private Boolean efUchi$sheathOverride;


    @Override
    public void renderItemInHand(ItemStack stack, LivingEntityPatch<?> livingEntityPatch, InteractionHand hand, OpenMatrix4f[] poses, MultiBufferSource buffer, PoseStack poseStack, int packedLight, float partialTicks) {
        boolean yamatoHf = HfYamatoHelper.isHfYamato(stack);

        this.efUchi$hfWeight = (hand == InteractionHand.MAIN_HAND && yamatoHf && livingEntityPatch != null)
                ? efUchi$toolLHfWeight(livingEntityPatch, partialTicks)
                : 0.0F;

        Boolean markerState = (yamatoHf && livingEntityPatch != null)
                ? efUchi$sheathedByMarkers(livingEntityPatch, partialTicks) : null;
        this.efUchi$sheathOverride = markerState; // Boolean field: null = use the tag


        if (livingEntityPatch != null) {

            boolean useSheathMesh = false;
            if (livingEntityPatch instanceof PlayerPatch && stack.getTag() != null) {
                useSheathMesh = overrideSheathTag(stack.getTag(), "murasama_sheath") == 1;
            }

            Armature armature = livingEntityPatch.getArmature();
            poseStack.pushPose();
            armature.setPose(livingEntityPatch.getAnimator().getPose(partialTicks));
            SkinnedMesh renderMesh;
            ResourceLocation texture;
            ResourceLocation textureL;
            if (useSheathMesh) {
                renderMesh = efUchi$pick(hand, this.mesh2_main, this.mesh2_off);
                texture = this.mesh2Texture;
                textureL = this.mesh2TextureL;
            } else {
                renderMesh = efUchi$pick(hand, this.mesh1_main, this.mesh1_off);
                texture = this.mesh1Texture;
                textureL = this.mesh1TextureL;
            }

            if (renderMesh != null) {
                if (texture != null) {
                    renderMesh.draw(poseStack, buffer, RenderType.entityTranslucent(texture), packedLight, 1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, getPoseMatrices(armature));
                }

                if (textureL != null) {
                    renderMesh.draw(poseStack, buffer, RenderType.entityTranslucentEmissive(textureL), packedLight, 1.0F, 1.0F, 1.0F, 0.9F, OverlayTexture.NO_OVERLAY, armature, getPoseMatrices(armature));
                }
            }

            poseStack.popPose();
        }
    }
    /** The off-hand mesh is optional in the item skin JSON; fall back to the main mesh (the HF-Yamato can't be off-handed anyway). */
    @Nullable
    private static SkinnedMesh efUchi$pick(InteractionHand hand, @Nullable AssetAccessor<? extends SkinnedMesh> main, @Nullable AssetAccessor<? extends SkinnedMesh> off) {
        AssetAccessor<? extends SkinnedMesh> chosen = (hand == InteractionHand.MAIN_HAND || off == null) ? main : off;
        return chosen == null ? null : chosen.get();
    }

    private int overrideSheathTag(CompoundTag tag, String key) {
        LocalPlayerPatch patch = EpicFightCapabilities.getLocalPlayerPatch(Minecraft.getInstance().player);
        if (this.efUchi$sheathOverride != null || efUchi$inSheathedWindow(patch))
            return ((this.efUchi$sheathOverride == null) ? efUchi$inSheathedWindow(patch) : efUchi$inSheathedWindow(patch) || this.efUchi$sheathOverride) ? 1 : 0;
        return tag.getInt(key);
    }


    private OpenMatrix4f[] getPoseMatrices(Armature armature) {
        OpenMatrix4f[] poses = armature.getPoseMatrices();
        float w = this.efUchi$hfWeight;
        if (w <= 0.0F) return poses;

        OpenMatrix4f[] copy = Arrays.copyOf(poses, poses.length);

        // --- Tool_L: flip the sheath around its centre, scaled by the blend weight ---
        Joint toolL = armature.searchJointByName("Tool_L");
        if (toolL != null) {
            OpenMatrix4f toOrigin = toolL.getToOrigin();
            OpenMatrix4f bind = OpenMatrix4f.invert(toOrigin, null);

            Vec4f p = OpenMatrix4f.transform(toOrigin, new Vec4f(EFUCHI$PX, EFUCHI$PY, EFUCHI$PZ, 1.0F), null);
            OpenMatrix4f pivoted = OpenMatrix4f.createTranslation(p.x, p.y, p.z);
            pivoted = OpenMatrix4f.mul(pivoted, OpenMatrix4f.createRotatorDeg(180.0F * w, Vec3f.Y_AXIS), null);
            pivoted = OpenMatrix4f.mul(pivoted, OpenMatrix4f.createTranslation(-p.x, -p.y, -p.z), null);

            OpenMatrix4f localFlip = OpenMatrix4f.mul(bind, OpenMatrix4f.mul(pivoted, toOrigin, null), null);
            copy[toolL.getId()] = OpenMatrix4f.mul(poses[toolL.getId()], localFlip, null);
        }

        // --- Tool_R: blade nudge, scaled by the same weight ---
        Joint toolR = armature.searchJointByName("Tool_R");
        if (toolR != null) {
            OpenMatrix4f toOrigin = toolR.getToOrigin();
            OpenMatrix4f bind = OpenMatrix4f.invert(toOrigin, null);

            OpenMatrix4f shift = OpenMatrix4f.createTranslation(0.0F, 0.0F, EFUCHI$BLADE_OFFSET_Z * w);
            OpenMatrix4f localShift = OpenMatrix4f.mul(bind, OpenMatrix4f.mul(shift, toOrigin, null), null);
            copy[toolR.getId()] = OpenMatrix4f.mul(poses[toolR.getId()], localShift, null);
        }

        return copy;
    }

    private static boolean efUchi$inSheathedWindow(LivingEntityPatch<?> patch) {
        if(patch == null)return false;
        AnimationPlayer player = patch.getAnimator().getPlayerFor(null);
        if (player == null || player.getAnimation() == null || player.getAnimation().get() == null) return false;

        DynamicAnimation playing = player.getAnimation().get();
        Object current;
        float t;

        current = playing;
        t = player.getElapsedTime();

        // BLADE_IN -> BLADE_OUT
        return  efUchi$window(current, HfYamatoAnimations.HF_YAMATO_Y_ALT, t, 0.0F, 0.45F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_Y,    t, 0.3F, 0.553F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XY,   t, 0.30F, 0.52F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XXY,  t, 0.13F, 0.30F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XXXY, t, 0.31F, 0.65F)
                // start -> BLADE_OUT (no BLADE_IN; check these in game)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_Y_CHARGE,         t, 0.0F, 1.08333F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_Y_CHARGE_THROUGH, t, 0.0F, 1.08333F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XY_CHARGE,        t, 0.0F, 1.3333F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XXY_CHARGE,       t, 0.0F, 1.06F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_XXXY_CHARGE,      t, 0.0F, 1.01F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_Y_CHARGE_AIR,     t, 0.0F, 1.01F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_Y_AIR,            t, 0.0F, 0.48333F)
                || efUchi$window(current, EFNHfBladeAnimations.HF_BLADE_DASH_Y,           t, 0.0F, 0.15F);
    }


    private static boolean efUchi$window(Object current, AssetAccessor<?> anim, float t, float start, float end) {
        return anim != null && current == anim.get() && t >= start && t < end;
    }

    /** How much of Tool_L's current pose comes from an HF (non-Yamato) animation, blended across transitions. */
    private static float efUchi$toolLHfWeight(LivingEntityPatch<?> patch, float partialTicks) {
        if (!patch.isLogicalClient() || !(patch.getArmature() instanceof ToolHolderArmature tools)) return 1.0F;
        ClientAnimator animator = patch.getClientAnimator();
        if (animator == null) return 1.0F;

        String toolL = tools.leftToolJoint().getName();
        AnimationPlayer[] driving = new AnimationPlayer[1];

        // Same layer walk as efUchi$shouldFlipToolL, but keep the PLAYER (we need its elapsed time)
        animator.iterVisibleLayersUntilFalse(layer -> {
            AssetAccessor<? extends DynamicAnimation> playing = layer.animationPlayer.getAnimation();
            if (playing == null || playing.get() == null || playing.get() instanceof LayerOffAnimation) return true;
            boolean drivesToolL = playing.get().getJointMaskEntry(patch, true)
                    .map(mask -> !mask.isMasked(layer.getLivingMotion(patch, true), toolL))
                    .orElse(true);
            if (drivesToolL) { driving[0] = layer.animationPlayer; return false; }
            return true;
        });
        if (driving[0] == null) driving[0] = animator.getPlayerFor(null);

        AnimationPlayer player = driving[0];
        if (player == null || player.getAnimation() == null || player.getAnimation().get() == null) return 1.0F;
        DynamicAnimation anim = player.getAnimation().get();

        if (anim instanceof LinkAnimation link) {
            float total = link.getTotalTime();
            float time = Mth.lerp(partialTicks, player.getPrevElapsedTime(), player.getElapsedTime());
            float progress = total <= 0.0F ? 1.0F : Mth.clamp(time / total, 0.0F, 1.0F);

            float from = efUchi$needsFlip(link.getFromAnimation()) ? 1.0F : 0.0F;
            float to   = efUchi$needsFlip(link.getNextAnimation()) ? 1.0F : 0.0F;
            return Mth.lerp(progress, from, to);
        }
        return efUchi$needsFlip(anim.getRealAnimation()) ? 1.0F : 0.0F;
    }
    /** The Yamato steps are authored for the unflipped Yamato mesh; everything else (HF anims) needs the correction. */
    private static boolean efUchi$needsFlip(AssetAccessor<? extends DynamicAnimation> animation) {
        if (animation == null || animation.get() == null) return true;
        return !(animation.get().getRealAnimation().get() instanceof EFNDodgeAnimation_YAMATO);
    }
    /** null = this animation has no sheath markers (fall back to the item tag). */
    @Nullable
    private static Boolean efUchi$sheathedByMarkers(LivingEntityPatch<?> patch, float partialTicks) {
        AnimationPlayer player = efUchi$drivingPlayer(patch, "Tool_R");
        if (player == null || player.getAnimation() == null || player.getAnimation().get() == null) return null;

        DynamicAnimation playing = player.getAnimation().get();
        StaticAnimation anim;
        float t;
        if (playing instanceof LinkAnimation link) {
            anim = link.getRealAnimation().get();  // blending in: target at time 0
            t = 0.0F;
        } else if (playing instanceof StaticAnimation s) {
            anim = s;
            t = Mth.lerp(partialTicks, player.getPrevElapsedTime(), player.getElapsedTime());
        } else {
            return null;
        }

        float[][] markers = EFUCHI$MARKER_CACHE.computeIfAbsent(anim, a -> efUchi$readMarkers((StaticAnimation) a));
        if (markers.length == 0) return null;

        // Before the first marker you're in the opposite state of what it switches to
        boolean sheathed = markers[0][1] == 0.0F;
        for (float[] m : markers) {
            if (m[0] > t) break;
            sheathed = m[1] == 1.0F;
        }
        return sheathed;
    }

    /** {time, 1=sheathed / 0=drawn}, sorted by time. */
    private static float[][] efUchi$readMarkers(StaticAnimation anim) {
        if (efUchi$sheathMeshLambda == null) {
            // Every setMurasamaSheathMesh(...) lambda shares one class; grab it from a throwaway instance
            efUchi$sheathMeshLambda = ((AccessorAnimationEvent) EFNHfBladeAnimations.setMurasamaSheathMesh(0.0F, true)).ef_uchi$getEvent().getClass();
        }

        List<float[]> out = new ArrayList<>();
        for (AnimationEvent<?, ?> e : anim.getProperty(AnimationProperty.StaticAnimationProperty.TICK_EVENTS).orElse(List.of())) {
            if (!(e instanceof AnimationEvent.InTimeEvent<?>)) continue;
            float time = ((AccessorInTimeEvent) e).ef_uchi$getTime();
            Object fn = ((AccessorAnimationEvent) e).ef_uchi$getEvent();

            if (fn == EFNHfBladeAnimations.BLADE_IN) {
                out.add(new float[]{time, 1.0F});
            } else if (fn == EFNHfBladeAnimations.BLADE_OUT) {
                out.add(new float[]{time, 0.0F});
            } else if (fn.getClass() == efUchi$sheathMeshLambda) {
                Boolean isSheath = efUchi$capturedBoolean(fn);
                if (isSheath != null) out.add(new float[]{time, isSheath ? 1.0F : 0.0F});
            }
        }
        out.sort(Comparator.comparingDouble(m -> m[0]));
        return out.toArray(new float[0][]);
    }

    /** Reads the captured isSheath flag out of EFN's setMurasamaSheathMesh lambda. */
    @Nullable
    private static Boolean efUchi$capturedBoolean(Object lambda) {
        for (Field f : lambda.getClass().getDeclaredFields()) {
            if (f.getType() == boolean.class) {
                try { f.setAccessible(true); return f.getBoolean(lambda); }
                catch (ReflectiveOperationException | RuntimeException ignored) { return null; }
            }
        }
        return null;
    }

    /** Layer-aware: the player whose animation currently poses the given joint (your Tool_L walk, generalised). */
    @Nullable
    private static AnimationPlayer efUchi$drivingPlayer(LivingEntityPatch<?> patch, String joint) {
        ClientAnimator animator = patch.getClientAnimator();
        if (animator == null) return patch.getAnimator().getPlayerFor(null);

        AnimationPlayer[] found = new AnimationPlayer[1];
        animator.iterVisibleLayersUntilFalse(layer -> {
            AssetAccessor<? extends DynamicAnimation> playing = layer.animationPlayer.getAnimation();
            if (playing == null || playing.get() == null || playing.get() instanceof LayerOffAnimation) return true;
            boolean drives = playing.get().getJointMaskEntry(patch, true)
                    .map(mask -> !mask.isMasked(layer.getLivingMotion(patch, true), joint))
                    .orElse(true);
            if (drives) { found[0] = layer.animationPlayer; return false; }
            return true;
        });
        return found[0] != null ? found[0] : animator.getPlayerFor(null);
    }
}
