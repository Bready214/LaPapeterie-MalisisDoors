package net.malisis.doors.network;

import java.util.function.Supplier;

import net.malisis.doors.DoorLocks;
import net.malisis.doors.MalisisDoors;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.malisis.doors.block.MDoorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class MDNetwork
{
	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(MalisisDoors.rl("main"), () -> VERSION, VERSION::equals,
			VERSION::equals);

	private MDNetwork()
	{}

	public static void register()
	{
		int id = 0;
		CHANNEL.registerMessage(id++, DoorFactoryInfos.class, DoorFactoryInfos::encode, DoorFactoryInfos::decode, DoorFactoryInfos::handle);
		CHANNEL.registerMessage(id++, CreateDoor.class, CreateDoor::encode, CreateDoor::decode, CreateDoor::handle);
		CHANNEL.registerMessage(id++, Digicode.class, Digicode::encode, Digicode::decode, Digicode::handle);
		CHANNEL.registerMessage(id++, DoorAction.class, DoorAction::encode, DoorAction::decode, DoorAction::handle);
	}

	private static boolean canReach(ServerPlayer player, BlockPos pos)
	{
		return player != null && player.level().isLoaded(pos) && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) < 64;
	}

	/** Client → server : the settings of the Door Factory changed. */
	public record DoorFactoryInfos(BlockPos pos, boolean isCreate, String movement, String sound, int openTime, int autoCloseTime, int redstone,
			boolean doubleDoor, boolean proximity, String code)
	{
		public static void encode(DoorFactoryInfos m, FriendlyByteBuf buf)
		{
			buf.writeBlockPos(m.pos);
			buf.writeBoolean(m.isCreate);
			buf.writeUtf(m.movement, 64);
			buf.writeUtf(m.sound, 64);
			buf.writeVarInt(m.openTime);
			buf.writeVarInt(m.autoCloseTime);
			buf.writeVarInt(m.redstone);
			buf.writeBoolean(m.doubleDoor);
			buf.writeBoolean(m.proximity);
			buf.writeUtf(m.code == null ? "" : m.code, 16);
		}

		public static DoorFactoryInfos decode(FriendlyByteBuf buf)
		{
			return new DoorFactoryInfos(buf.readBlockPos(), buf.readBoolean(), buf.readUtf(64), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(),
					buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readUtf(16));
		}

		public static void handle(DoorFactoryInfos m, Supplier<NetworkEvent.Context> ctx)
		{
			ctx.get().enqueueWork(() -> {
				ServerPlayer player = ctx.get().getSender();
				if (!canReach(player, m.pos) || !(player.level().getBlockEntity(m.pos) instanceof DoorFactoryBlockEntity te))
					return;
				te.setInfos(m.isCreate, m.movement, m.sound, m.openTime, m.autoCloseTime, m.redstone, m.doubleDoor, m.proximity, m.code);
			});
			ctx.get().setPacketHandled(true);
		}
	}

	/** Client → server : click on "Create door". */
	public record CreateDoor(BlockPos pos)
	{
		public static void encode(CreateDoor m, FriendlyByteBuf buf)
		{
			buf.writeBlockPos(m.pos);
		}

		public static CreateDoor decode(FriendlyByteBuf buf)
		{
			return new CreateDoor(buf.readBlockPos());
		}

		public static void handle(CreateDoor m, Supplier<NetworkEvent.Context> ctx)
		{
			ctx.get().enqueueWork(() -> {
				ServerPlayer player = ctx.get().getSender();
				if (canReach(player, m.pos) && player.level().getBlockEntity(m.pos) instanceof DoorFactoryBlockEntity te)
					te.createDoor();
			});
			ctx.get().setPacketHandled(true);
		}
	}

	/** Client → server : code typed on a door digicode. The code is checked by the server. */
	public record Digicode(BlockPos pos, String code)
	{
		public static void encode(Digicode m, FriendlyByteBuf buf)
		{
			buf.writeBlockPos(m.pos);
			buf.writeUtf(m.code, 16);
		}

		public static Digicode decode(FriendlyByteBuf buf)
		{
			return new Digicode(buf.readBlockPos(), buf.readUtf(16));
		}

		public static void handle(Digicode m, Supplier<NetworkEvent.Context> ctx)
		{
			ctx.get().enqueueWork(() -> {
				ServerPlayer player = ctx.get().getSender();
				if (!canReach(player, m.pos))
					return;
				DoorBlockEntity te = MDoorBlock.getDoor(player.level(), m.pos);
				if (te != null && te.getDescriptor().hasCode() && te.getDescriptor().getCode().equals(m.code))
					te.open();
			});
			ctx.get().setPacketHandled(true);
		}
	}

	/** Client → server : knock on a door, or lock / unlock it with its key (key bindings). */
	public record DoorAction(BlockPos pos, boolean lock)
	{
		public static void encode(DoorAction m, FriendlyByteBuf buf)
		{
			buf.writeBlockPos(m.pos);
			buf.writeBoolean(m.lock);
		}

		public static DoorAction decode(FriendlyByteBuf buf)
		{
			return new DoorAction(buf.readBlockPos(), buf.readBoolean());
		}

		public static void handle(DoorAction m, Supplier<NetworkEvent.Context> ctx)
		{
			ctx.get().enqueueWork(() -> {
				ServerPlayer player = ctx.get().getSender();
				if (!canReach(player, m.pos) || player.isSpectator())
					return;
				DoorBlockEntity te = MDoorBlock.getDoor(player.level(), m.pos);
				if (te == null)
					return;
				if (m.lock)
					DoorLocks.toggleLock(player, te);
				else
					DoorLocks.knock(player, te, m.pos);
			});
			ctx.get().setPacketHandled(true);
		}
	}
}
