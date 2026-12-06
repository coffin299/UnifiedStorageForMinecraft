package com.coffin299.unifiedstorage.networkpacket;

import com.coffin299.unifiedstorage.UnifiedStorage;
import com.coffin299.unifiedstorage.filter.StorageFilter;
import com.coffin299.unifiedstorage.storage.ItemStackKey;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * クライアントからサーバーへの操作。数量フィールドは持たない。
 */
public record C2STerminalPayload(
        TerminalAction action,
        UUID networkId,
        BlockPos pos,
        int index,
        int intValue,
        String text,
        @Nullable ItemStackKey key,
        @Nullable StorageFilter filter
) implements CustomPacketPayload {
    public static final Type<C2STerminalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(UnifiedStorage.MOD_ID, "terminal_action")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, C2STerminalPayload> STREAM_CODEC = StreamCodec.of(
            C2STerminalPayload::write,
            C2STerminalPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, C2STerminalPayload payload) {
        buf.writeEnum(payload.action);
        buf.writeUUID(payload.networkId);
        buf.writeBlockPos(payload.pos);
        buf.writeVarInt(payload.index);
        buf.writeVarInt(payload.intValue);
        buf.writeUtf(payload.text == null ? "" : payload.text);
        buf.writeBoolean(payload.key != null);
        if (payload.key != null) {
            ItemStackKey.write(buf, payload.key);
        }
        buf.writeBoolean(payload.filter != null);
        if (payload.filter != null) {
            payload.filter.write(buf);
        }
    }

    private static C2STerminalPayload read(RegistryFriendlyByteBuf buf) {
        TerminalAction action = buf.readEnum(TerminalAction.class);
        UUID networkId = buf.readUUID();
        BlockPos pos = buf.readBlockPos();
        int index = buf.readVarInt();
        int intValue = buf.readVarInt();
        String text = buf.readUtf();
        ItemStackKey key = buf.readBoolean() ? ItemStackKey.read(buf) : null;
        StorageFilter filter = buf.readBoolean() ? StorageFilter.read(buf) : null;
        return new C2STerminalPayload(action, networkId, pos, index, intValue, text, key, filter);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
