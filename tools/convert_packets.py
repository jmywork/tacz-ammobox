"""Converts a 1.20.1 SimpleChannel packet into a 1.21.1 CustomPacketPayload record."""
import pathlib
import re

NL = chr(10)


def find_matching(text, start, open_ch='{', close_ch='}'):
    i = text.find(open_ch, start)
    depth = 0
    while i < len(text):
        if text[i] == open_ch:
            depth += 1
        elif text[i] == close_ch:
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return -1


def drop_method(text, signature):
    m = re.search(re.escape(signature), text)
    while m:
        end = find_matching(text, m.start())
        cut = end + 1
        while cut < len(text) and text[cut] in " \t":
            cut += 1
        if cut < len(text) and text[cut] == NL:
            cut += 1
        text = text[:m.start()] + text[cut:]
        m = re.search(re.escape(signature), text)
    return text


def convert(pending_text, packet_name, codec_fields):
    t = pending_text
    t = t.replace("import net.minecraft.network.FriendlyByteBuf;" + NL, "")
    t = drop_method(t, "public static void encode(")
    t = drop_method(t, f"public static {packet_name} decode(")
    t = t.replace("import java.util.function.Supplier;", "")

    # imports for the payload API
    anchor = "package com.taczammobox.network;" + NL
    extra = (NL + "import com.taczammobox.TaczAmmoBoxMod;" + NL +
             "import net.minecraft.network.RegistryFriendlyByteBuf;" + NL +
             "import net.minecraft.network.codec.StreamCodec;" + NL +
             "import net.minecraft.network.protocol.common.custom.CustomPacketPayload;" + NL +
             "import net.minecraft.resources.ResourceLocation;" + NL +
             "import net.neoforged.neoforge.network.handling.IPayloadContext;" + NL +
             "import net.minecraft.server.level.ServerPlayer;" + NL)
    t = t.replace(anchor, anchor + extra, 1)

    # insert the payload plumbing right after the record header
    header = f"public record {packet_name}("
    idx = t.find(header)
    brace = t.find("{", t.find(")", idx))
    plumbing = (NL + "    public static final Type<" + packet_name + "> TYPE = new Type<>(" +
                NL + "            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, \"" +
                packet_name.replace("Packet", "").lower() + "\"));" + NL + NL +
                "    public static final StreamCodec<RegistryFriendlyByteBuf, " + packet_name +
                "> STREAM_CODEC = " + codec_fields + ";" + NL + NL +
                "    @Override" + NL +
                "    public Type<? extends CustomPacketPayload> type() {" + NL +
                "        return TYPE;" + NL + "    }" + NL + NL +
                "    public static void handle(" + packet_name + " packet, IPayloadContext context) {" + NL +
                "        context.enqueueWork(() -> {" + NL +
                "            if (context.player() instanceof ServerPlayer serverPlayer) {" + NL +
                "                packet.handle(serverPlayer);" + NL +
                "            }" + NL + "        });" + NL + "    }" + NL)
    t = t[:brace + 1] + plumbing + t[brace + 1:]
    return t


def main():
    base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
    pend = base / "src" / "pending" / "java" / "com" / "taczammobox" / "network"
    out = base / "src" / "main" / "java" / "com" / "taczammobox" / "network"

    jobs = [
        ("FillPacket.java", "FillPacket",
         "StreamCodec.composite(" + NL +
         "                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, FillPacket::slot," + NL +
         "                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, FillPacket::containerId," + NL +
         "                    FillPacket::new)"),
        ("AssemblerTransferPacket.java", "AssemblerTransferPacket",
         "StreamCodec.composite(" + NL +
         "                    net.minecraft.core.BlockPos.STREAM_CODEC, AssemblerTransferPacket::pos," + NL +
         "                    ResourceLocation.STREAM_CODEC, AssemblerTransferPacket::recipeId," + NL +
         "                    net.minecraft.network.codec.ByteBufCodecs.BOOL, AssemblerTransferPacket::maxTransfer," + NL +
         "                    AssemblerTransferPacket::new)"),
    ]

    for name, cls, codec in jobs:
        src = pend / name
        if not src.exists():
            print("missing", name)
            continue
        text = convert(src.read_text(encoding="utf-8"), cls, codec)
        (out / name).write_text(text, encoding="utf-8", newline=NL)
        print("converted", name)


if __name__ == "__main__":
    main()
