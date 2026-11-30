package com.taczammobox.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

import java.util.stream.Stream;

/**
 * Matches a TACZ attachment by its attachment id instead of by a dedicated item.
 *
 * <p>TACZ stores every attachment in the single {@code tacz:attachment} item and keeps the
 * id in a data component, so a plain ingredient cannot tell a sniper extended magazine from
 * a scope. This compares the attachment id, which is what the gun smith table recipes need.
 * 1.20.1 used Forge's {@code AbstractIngredient}; 1.21 uses {@link ICustomIngredient} plus a
 * registered {@link IngredientType}.</p>
 */
public final class TaczAttachmentIngredient implements ICustomIngredient {
    public static final MapCodec<TaczAttachmentIngredient> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(ResourceLocation.CODEC.fieldOf("id")
                            .forGetter(TaczAttachmentIngredient::attachmentId))
                    .apply(instance, TaczAttachmentIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TaczAttachmentIngredient> STREAM_CODEC =
            StreamCodec.composite(ResourceLocation.STREAM_CODEC,
                    TaczAttachmentIngredient::attachmentId, TaczAttachmentIngredient::new);

    private final ResourceLocation attachmentId;
    private final ItemStack preview;

    public TaczAttachmentIngredient(ResourceLocation attachmentId) {
        this.attachmentId = attachmentId;
        this.preview = AttachmentItemBuilder.create().setId(attachmentId).build();
    }

    public ResourceLocation attachmentId() {
        return attachmentId;
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        IAttachment attachment = IAttachment.getIAttachmentOrNull(stack);
        return attachment != null && attachmentId.equals(attachment.getAttachmentId(stack));
    }

    @Override
    public Stream<ItemStack> getItems() {
        return Stream.of(preview.copy());
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return com.taczammobox.crafting.ModIngredients.ATTACHMENT.get();
    }
}
