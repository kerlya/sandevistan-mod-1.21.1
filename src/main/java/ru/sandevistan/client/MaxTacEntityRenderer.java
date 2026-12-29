package ru.sandevistan.client;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;
import ru.sandevistan.MaxTacEntity;

public class MaxTacEntityRenderer extends BipedEntityRenderer<MaxTacEntity, PlayerEntityModel<MaxTacEntity>> {
    private static final Identifier TEXTURE = Identifier.of("sandevistan", "textures/entity/maxtac.png");

    public MaxTacEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
        this.addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
    }

    @Override
    public Identifier getTexture(MaxTacEntity entity) {
        return TEXTURE;
    }
}
