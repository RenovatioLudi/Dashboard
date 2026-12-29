package gtnhqol.dashboard.server;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.network.FriendlyByteBuf;
//#if >=1.21.1
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//#endif
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.server.level.ServerPlayer;

/**
 * The messages between the two sides. For the tags only the server knows, the client asks for the ones it shows and the
 * server sends their values. For Counting Sheep, the client says whether it stays awake. All are optional, so the mod works without the other side having it. The loaders fill in the sending.
 * Versions with the mod on one side and another on the other must keep working, so new tags are fine, but a changed
 * message needs a new channel name.
 */
public final class DashboardNetwork {

    private static final int MAX_NAMES = 64;
    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_TEXT_LENGTH = 256;

    private static final byte NONE = 0;
    private static final byte NUMBER = 1;
    private static final byte TEXT = 2;

    /** Set on the client. */
    public static BooleanSupplier serverListens = () -> false;
    public static Consumer<Subscribe> sendToServer = message -> { };
    public static Consumer<Map<String, Object>> receiver = values -> { };

    public static BooleanSupplier canStayAwake = () -> false;
    public static Consumer<Awake> sendStayAwake = message -> { };

    /** Set on the server, which is your own world's in singleplayer. */
    public static Predicate<ServerPlayer> playerListens = player -> false;
    public static BiConsumer<ServerPlayer, Values> sendToPlayer = (player, message) -> { };

    private DashboardNetwork() {
    }

    //#if 1.20.1
    public static final ResourceLocation SUBSCRIBE = new ResourceLocation("dashboard", "subscribe");
    public static final ResourceLocation VALUES = new ResourceLocation("dashboard", "values");
    public static final ResourceLocation STAY_AWAKE = new ResourceLocation("dashboard", "stay_awake");
    //#endif

    /** Client to server: the tags to send from now on, replacing what it asked before. */
    public record Subscribe(List<String> names)
    //#if >=1.21.1
            implements CustomPacketPayload
    //#endif
    {
        //#if 1.21.1
        public static final CustomPacketPayload.Type<Subscribe> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("dashboard", "subscribe"));
        //#elif >=26.1.2
        public static final CustomPacketPayload.Type<Subscribe> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("dashboard", "subscribe"));
        //#endif
        //#if >=1.21.1
        public static final StreamCodec<FriendlyByteBuf, Subscribe> CODEC =
                StreamCodec.of((buffer, message) -> message.write(buffer), Subscribe::read);

        @Override
        public CustomPacketPayload.Type<Subscribe> type() {
            return TYPE;
        }
        //#endif

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(Math.min(names.size(), MAX_NAMES));
            names.stream().limit(MAX_NAMES).forEach(name -> buffer.writeUtf(name, MAX_NAME_LENGTH));
        }

        public static Subscribe read(FriendlyByteBuf buffer) {
            int count = readCount(buffer);
            List<String> names = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                names.add(buffer.readUtf(MAX_NAME_LENGTH));
            }
            return new Subscribe(names);
        }
    }

    /** Server to client: the values that changed. A null one is no longer known. Numbers arrive as doubles. */
    public record Values(Map<String, Object> values)
    //#if >=1.21.1
            implements CustomPacketPayload
    //#endif
    {
        //#if 1.21.1
        public static final CustomPacketPayload.Type<Values> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("dashboard", "values"));
        //#elif >=26.1.2
        public static final CustomPacketPayload.Type<Values> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("dashboard", "values"));
        //#endif
        //#if >=1.21.1
        public static final StreamCodec<FriendlyByteBuf, Values> CODEC =
                StreamCodec.of((buffer, message) -> message.write(buffer), Values::read);

        @Override
        public CustomPacketPayload.Type<Values> type() {
            return TYPE;
        }
        //#endif

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(Math.min(values.size(), MAX_NAMES));
            values.entrySet().stream().limit(MAX_NAMES).forEach(entry -> {
                buffer.writeUtf(entry.getKey(), MAX_NAME_LENGTH);
                Object value = entry.getValue();
                if (value == null) {
                    buffer.writeByte(NONE);
                } else if (value instanceof Number number) {
                    buffer.writeByte(NUMBER);
                    buffer.writeDouble(number.doubleValue());
                } else {
                    buffer.writeByte(TEXT);
                    buffer.writeUtf(value.toString(), MAX_TEXT_LENGTH);
                }
            });
        }

        public static Values read(FriendlyByteBuf buffer) {
            int count = readCount(buffer);
            Map<String, Object> values = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                String name = buffer.readUtf(MAX_NAME_LENGTH);
                byte kind = buffer.readByte();
                values.put(name, kind == NUMBER ? (Object) buffer.readDouble()
                        : kind == TEXT ? buffer.readUtf(MAX_TEXT_LENGTH) : null);
            }
            return new Values(values);
        }
    }

    /** Client to server: whether the player in bed still counts sheep. */
    public record Awake(boolean stayAwake)
    //#if >=1.21.1
            implements CustomPacketPayload
    //#endif
    {
        //#if 1.21.1
        public static final CustomPacketPayload.Type<Awake> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("dashboard", "stay_awake"));
        //#elif >=26.1.2
        public static final CustomPacketPayload.Type<Awake> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("dashboard", "stay_awake"));
        //#endif
        //#if >=1.21.1
        public static final StreamCodec<FriendlyByteBuf, Awake> CODEC =
                StreamCodec.of((buffer, message) -> message.write(buffer), Awake::read);

        @Override
        public CustomPacketPayload.Type<Awake> type() {
            return TYPE;
        }
        //#endif

        public void write(FriendlyByteBuf buffer) {
            buffer.writeBoolean(stayAwake);
        }

        public static Awake read(FriendlyByteBuf buffer) {
            return new Awake(buffer.readBoolean());
        }
    }

    private static int readCount(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_NAMES) {
            throw new IllegalArgumentException("Too many Dashboard values: " + count);
        }
        return count;
    }
}
