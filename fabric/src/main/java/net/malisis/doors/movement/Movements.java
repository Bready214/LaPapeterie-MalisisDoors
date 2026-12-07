package net.malisis.doors.movement;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import net.malisis.doors.DoorState;
import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Transformation;
import net.malisis.doors.anim.Transformations.Alpha;
import net.malisis.doors.anim.Transformations.Chained;
import net.malisis.doors.anim.Transformations.Parallel;
import net.malisis.doors.anim.Transformations.Rotation;
import net.malisis.doors.anim.Transformations.Scale;
import net.malisis.doors.anim.Transformations.Translation;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.RustyHatchBlockEntity;
import net.malisis.doors.blockentity.SaloonDoorBlockEntity;
import net.malisis.doors.blockentity.TrapDoorBlockEntity;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.AABB;

/**
 * All the door movements of MalisisDoors, ported 1:1.
 */
public final class Movements
{
	private Movements()
	{}

	static boolean closed(DoorBlockEntity te)
	{
		return te.getState().isClosingOrClosed();
	}

	static int ot(DoorBlockEntity te)
	{
		return te.getDescriptor().getOpeningTime();
	}

	static Animation[] single(Model model, Transformation<?> t)
	{
		return new Animation[] { new Animation(model, t) };
	}

	public static class RotatingDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return AABBUtils.rotate(IDoorMovement.getFullBoundingBox(topBlock, selection), te.isHingeLeft() ? -1 : 1);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float angle = -90;
			float hingeX = -0.5F + DOOR_WIDTH / 2;
			if (te.isHingeLeft())
			{
				hingeX = -hingeX;
				angle = -angle;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(hingeX, 0, -0.5F + DOOR_WIDTH / 2);
			r.reversed(closed(te)).forTicks(ot(te));
			return single(model, r);
		}
	}

	public static class SlidingDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return IDoorMovement.getFullBoundingBox(topBlock, selection).move(te.isHingeLeft() ? 1 - DOOR_WIDTH : -1 + DOOR_WIDTH, 0, 0);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			Translation t = new Translation(0, 0, 0, te.isHingeLeft() ? 1 - DOOR_WIDTH : -1 + DOOR_WIDTH, 0, 0);
			t.reversed(closed(te)).forTicks(ot(te));
			return single(model, t);
		}
	}

	public static class SlidingUpDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!topBlock)
				return null;
			return IDoorMovement.getFullBoundingBox(topBlock, true).move(0, 2 - DOOR_WIDTH, 0);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			Translation t = new Translation(0, 0, 0, 0, 2 - DOOR_WIDTH, 0);
			t.reversed(closed(te)).forTicks(ot(te));
			return single(model, t);
		}
	}

	public static class SlidingSplitDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!topBlock)
				return null;
			return IDoorMovement.getHalfBoundingBox().move(0, 1 - DOOR_WIDTH, 0);
		}

		private Translation get(DoorBlockEntity te, boolean top)
		{
			Translation t = new Translation(0, 0, 0, 0, top ? 1 - DOOR_WIDTH : -1.1F, 0);
			return t.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("top"), get(te, true)), new Animation(model.get("bottom"), get(te, false)) };
		}
	}

	public static class VaultDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!selection && !topBlock)
				return null;
			float x = 0, y = 0;
			if (topBlock != te.isHingeLeft())
				x = topBlock ? DOOR_WIDTH - 1 : 1 - DOOR_WIDTH;
			else
				y = topBlock ? 1 - DOOR_WIDTH : DOOR_WIDTH - 1;
			return IDoorMovement.getHalfBoundingBox().move(x, y, 0);
		}

		private Rotation get(DoorBlockEntity te, boolean topBlock)
		{
			float hinge = -0.5F + DOOR_WIDTH / 2;
			float offsetX = hinge, offsetY = hinge;
			if (topBlock)
				offsetY = 1 - offsetY;
			if (te.isHingeLeft())
				offsetX = -offsetX;
			Rotation r = new Rotation(-90).aroundAxis(0, 0, 1).offset(offsetX, offsetY, 0);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("top"), get(te, true)), new Animation(model.get("bottom"), get(te, false)) };
		}
	}

	public static class TrapDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			AABB aabb = new AABB(0, 0, 0, 1, DOOR_WIDTH, 1);
			boolean top = ((TrapDoorBlockEntity) te).isTop();
			if (top)
				aabb = aabb.move(0, 1 - DOOR_WIDTH, 0);
			if (te.isOpened())
				aabb = AABBUtils.rotate(aabb, top ? 1 : -1, Axis.X);
			return aabb;
		}

		@Override
		public AABB getClosedBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return getOpenBoundingBox(te, topBlock, selection);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float f = 0.5F - DOOR_WIDTH / 2;
			float from = 0, to = 90;
			if (((TrapDoorBlockEntity) te).isTop())
				to = -to;
			if (closed(te))
			{
				float tmp = to;
				to = from;
				from = tmp;
			}
			return single(model, new Rotation(from, to).aroundAxis(1, 0, 0).offset(0, -f, f).forTicks(ot(te)));
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class SlidingTrapDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			AABB aabb = new AABB(0, 0, 0, 1, DOOR_WIDTH / 2, 1);
			if (((TrapDoorBlockEntity) te).isTop())
				aabb = aabb.move(0, 1 - DOOR_WIDTH, 0);
			if (te.isOpened())
				aabb = aabb.move(0, 0, DOOR_WIDTH - 1);
			return aabb;
		}

		@Override
		public AABB getClosedBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return getOpenBoundingBox(te, topBlock, selection);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			Translation t = new Translation(0, 0, 0, 0, 0, 1 - DOOR_WIDTH);
			return single(model, t.reversed(closed(te)).forTicks(ot(te)));
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class FenceGate implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return null;
		}

		public Rotation get(DoorBlockEntity te, boolean left)
		{
			Direction dir = te.getDirection();
			//1.12 metadata bit : facing NORTH or EAST
			boolean reversedOpen = dir == Direction.NORTH || dir == Direction.EAST;
			float hinge = -0.5F + 0.125F / 2;
			float angle = 90;
			if (dir.getAxis() == Axis.X)
				angle = -angle;
			if (!reversedOpen)
				angle = -angle;
			if (left)
			{
				angle = -angle;
				hinge = -hinge;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(hinge, 0, 0);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			DoorBlockEntity dd = te.getDoubleDoor();
			if (dd != null)
			{
				boolean left;
				if (te.getDirection().getAxis() == Axis.X)
					left = te.getBlockPos().getZ() < dd.getBlockPos().getZ();
				else
					left = te.getBlockPos().getX() > dd.getBlockPos().getX();
				return single(model, get(te, left));
			}
			return new Animation[] { new Animation(model.get("left"), get(te, true)), new Animation(model.get("right"), get(te, false)) };
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class RotatingSplit implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!selection && !topBlock)
				return null;
			return AABBUtils.rotate(IDoorMovement.getHalfBoundingBox(), topBlock ? -1 : 1, Axis.X);
		}

		private Rotation get(DoorBlockEntity te, boolean topBlock)
		{
			float angle = 90;
			float hingeY = -0.5F + DOOR_WIDTH / 2;
			float hingeZ = -0.5F + DOOR_WIDTH / 2;
			if (topBlock)
			{
				angle = -angle;
				hingeY = 1 - hingeY;
			}
			Rotation r = new Rotation(angle).aroundAxis(1, 0, 0).offset(0, hingeY, hingeZ);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("top"), get(te, true)), new Animation(model.get("bottom"), get(te, false)) };
		}
	}

	public static class Sliding4Ways implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!te.isOpened())
				return IDoorMovement.getFullBoundingBox(topBlock, selection);
			if (!selection && !topBlock)
				return null;
			float x = 0, y = 0;
			if (topBlock != te.isHingeLeft())
				x = topBlock ? DOOR_WIDTH - 1 : 1 - DOOR_WIDTH;
			else
				y = topBlock ? 1 - DOOR_WIDTH : DOOR_WIDTH - 1;
			return IDoorMovement.getHalfBoundingBox().move(x, y, 0);
		}

		private Translation get(DoorBlockEntity te, boolean topBlock)
		{
			float dir = -1 + DOOR_WIDTH;
			float toX = 0, toY = 0;
			if (te.isHingeLeft())
				dir = -dir;
			if (topBlock == te.isHingeLeft())
				toY = dir;
			else
				toX = dir;
			Translation t = new Translation(toX, toY, 0);
			return t.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("top"), get(te, true)), new Animation(model.get("bottom"), get(te, false)) };
		}
	}

	public static class Rotating4Ways implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!selection)
				return null;
			Axis axis = topBlock == te.isHingeLeft() ? Axis.X : Axis.Y;
			return AABBUtils.rotate(IDoorMovement.getHalfBoundingBox(), te.isHingeLeft() ? -1 : 1, axis);
		}

		private Rotation get(DoorBlockEntity te, boolean topBlock)
		{
			float angle = 90;
			float hingeX = -0.5F + DOOR_WIDTH / 2;
			float hingeY = -0.5F + DOOR_WIDTH / 2;
			float hingeZ = -0.5F + DOOR_WIDTH / 2;
			int axisX = 0, axisY = 0;
			if (topBlock)
			{
				angle = -angle;
				hingeY = 1 - hingeY;
			}
			if (te.isHingeLeft())
				hingeX = -hingeX;
			if (topBlock == te.isHingeLeft())
				axisX = 1;
			else
				axisY = 1;
			Rotation r = new Rotation(angle).aroundAxis(axisX, axisY, 0).offset(hingeX, hingeY, hingeZ);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("top"), get(te, true)), new Animation(model.get("bottom"), get(te, false)) };
		}
	}

	public static class RotateAround implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return AABBUtils.rotate(IDoorMovement.getFullBoundingBox(topBlock, selection), te.isHingeLeft() ? -1 : 1);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			Rotation r = new Rotation(te.isHingeLeft() ? -90 : 90).aroundAxis(0, 1, 0);
			return single(model, r.reversed(closed(te)).forTicks(ot(te)));
		}
	}

	public static class RotateAndSlide implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return AABBUtils.rotate(IDoorMovement.getFullBoundingBox(topBlock, selection), te.isHingeLeft() ? -1 : 1);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			int ot = ot(te) / 2;
			float angle = 90;
			float hinge = -0.5F + DOOR_WIDTH / 2;
			float tr = -1 + DOOR_WIDTH;
			if (te.isHingeLeft())
			{
				hinge = -hinge;
				angle = -angle;
				tr = -tr;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(hinge, 0, -0.5F + DOOR_WIDTH / 2).forTicks(ot);
			Translation t = new Translation(tr, 0, 0).forTicks(ot);
			return single(model, new Chained(r, t).reversed(closed(te)));
		}
	}

	public static class RotateAndPlace implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			AABB aabb = AABBUtils.rotate(IDoorMovement.getFullBoundingBox(topBlock, selection), te.isHingeLeft() ? -1 : 1);
			return aabb.move(0, 0, -.5F);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			int ot = ot(te) / 2;
			float angle = te.isHingeLeft() ? 90 : -90;
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(0, 0, -0.5F).forTicks(ot);
			Translation t = new Translation(0, 0, 0.5F - DOOR_WIDTH).forTicks(ot);
			return single(model, new Chained(r, t).reversed(closed(te)));
		}
	}

	public static class RustyHatch implements IDoorMovement
	{
		@Override
		public AABB getClosedBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return new AABB(-1, topBlock ? 0.875F : 0, 0, 1, topBlock ? 1 : 0.125F, 2);
		}

		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			float f = 0.125F;
			return new AABB(-1 + f, topBlock ? 1 : -2 + 2 * f, f, 1 - f, topBlock ? 3 - 2 * f : 0, 2 * f);
		}

		private Rotation door(DoorBlockEntity te)
		{
			float f = -0.5F + 0.125F;
			float offY = f;
			float toAngle = 90;
			if (!((RustyHatchBlockEntity) te).isTop())
			{
				toAngle = -toAngle;
				offY = -0.5F;
			}
			int t = ot(te) / 2;
			Rotation r = new Rotation(toAngle).aroundAxis(0, 0, 1).offset(f, offY, 0).movement(Transformation.SINUSOIDAL);
			if (closed(te))
				r.reversed(true);
			else
				r.delay(t);
			return r.forTicks(t);
		}

		private Rotation handle(DoorBlockEntity te)
		{
			int t = ot(te) / 2;
			Rotation r = new Rotation(400).aroundAxis(0, 1, 0).offset(0.5F, 0, 0.5F).movement(Transformation.SINUSOIDAL);
			if (closed(te))
				r.delay(t).reversed(true);
			return r.forTicks(t);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("door"), door(te)),
					new Animation(model.get("handle"), new Parallel(door(te), handle(te))) };
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class Curtain implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			AABB aabb = IDoorMovement.getFullBoundingBox(topBlock, selection);
			return new AABB(te.isHingeLeft() ? 1 - DOOR_WIDTH : aabb.minX, aabb.minY, aabb.minZ, te.isHingeLeft() ? aabb.maxX : DOOR_WIDTH,
					aabb.maxY, aabb.maxZ);
		}

		/**
		 * MalisisCore moved the vertices of one side of the curtain. Here the curtain is squashed towards its fixed side,
		 * which gives the same look.
		 */
		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float fixedX = te.isHingeLeft() ? 0.5F : -0.5F;
			Scale s = new Scale(DOOR_WIDTH, 1, 1).offset(fixedX, 0, 0);
			return single(model, s.reversed(closed(te)).forTicks(ot(te)));
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class CarriageDoor implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return null;
		}

		private Rotation get(DoorBlockEntity te, boolean right)
		{
			float fz = 0.5F - DOOR_WIDTH / 2;
			float fx = 0;
			float angle = 105;
			if (right)
			{
				fx = 3;
				angle = -angle;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(fx, 0, fz);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("left"), get(te, false)), new Animation(model.get("right"), get(te, true)) };
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class Door3x3 implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return null;
		}

		private Rotation get(DoorBlockEntity te, boolean right)
		{
			float fz = 0.5F - DOOR_WIDTH / 2;
			float fx = -1.5F + DOOR_WIDTH / 2;
			float angle = 90;
			if (right)
			{
				fx = 1.5F - DOOR_WIDTH / 2;
				angle = -angle;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(fx, 0, fz);
			return r.reversed(closed(te)).forTicks(ot(te));
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("left"), get(te, false)), new Animation(model.get("right"), get(te, true)) };
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class Vanishing implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return selection ? IDoorMovement.getFullBoundingBox(topBlock, true) : null;
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			Alpha a = new Alpha(255, 0);
			return single(model, a.reversed(closed(te)).forTicks(ot(te)));
		}
	}

	public static class Spinning implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return selection ? IDoorMovement.getFullBoundingBox(topBlock, true) : null;
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float angle = te.isHingeLeft() ? 720 : -720;
			boolean closed = closed(te);
			int ot = ot(te);
			Rotation rotBot = new Rotation(0).aroundAxis(0, 0, 1).from(angle).reversed(closed).forTicks(ot);
			Rotation rotTop = new Rotation(0).aroundAxis(0, 0, 1).offset(0, 1, 0).from(angle).reversed(closed).forTicks(ot);
			Scale scaleBot = new Scale(0, 0, 0).reversed(closed).forTicks(ot);
			Scale scaleTop = new Scale(0, 0, 0).offset(0, 1, 0).reversed(closed).forTicks(ot);
			return new Animation[] { new Animation(model.get("bottom"), new Parallel(rotBot, scaleBot)),
					new Animation(model.get("top"), new Parallel(rotTop, scaleTop)) };
		}
	}

	public static class SpinningAround implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return selection ? IDoorMovement.getFullBoundingBox(topBlock, true) : null;
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			boolean doubleDoor = te.getDoubleDoor() != null;
			boolean closed = closed(te);
			int ot = ot(te);
			float offsetX = doubleDoor ? (te.isHingeLeft() ? -0.5F : 0.5F) : 0;
			Rotation rotBot = new Rotation(720).aroundAxis(0, 0, 1).offset(offsetX, 0.5F, 0).reversed(closed).forTicks(ot);
			Rotation rotBot2 = new Rotation(-720).aroundAxis(0, 0, 1).reversed(closed).forTicks(ot);
			Rotation rotTop = new Rotation(720).aroundAxis(0, 0, 1).offset(offsetX, 0.5F, 0).reversed(closed).forTicks(ot);
			Rotation rotTop2 = new Rotation(-720).aroundAxis(0, 0, 1).offset(0, 1, 0).reversed(closed).forTicks(ot);
			Scale scaleBot = new Scale(0, 0, 0).reversed(closed).forTicks(ot);
			Scale scaleTop = new Scale(0, 0, 0).offset(0, 1, 0).reversed(closed).forTicks(ot);
			return new Animation[] { new Animation(model.get("bottom"), new Parallel(rotBot, rotBot2, scaleBot)),
					new Animation(model.get("top"), new Parallel(rotTop, rotTop2, scaleTop)) };
		}
	}

	public static class DoubleSlide implements IDoorMovement
	{
		private final boolean right;

		public DoubleSlide(boolean right)
		{
			this.right = right;
		}

		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (te.isHingeLeft() == right)
				return null;
			return IDoorMovement.getFullBoundingBox(topBlock, selection).move(right ? -1 + DOOR_WIDTH : 1 - DOOR_WIDTH, 0, 0);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float x = 1 - DOOR_WIDTH;
			if (te.isHingeLeft() == right)
				x -= -1;
			if (right)
				x *= -1;
			Translation t = new Translation(0, 0, 0, x, 0, 0);
			return single(model, t.reversed(closed(te)).forTicks(ot(te)));
		}
	}

	public static class DoubleRotate implements IDoorMovement
	{
		private final boolean right;

		public DoubleRotate(boolean right)
		{
			this.right = right;
		}

		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (te.isHingeLeft() == right)
				return null;
			return AABBUtils.rotate(IDoorMovement.getFullBoundingBox(topBlock, selection), right ? 1 : -1);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			boolean reversed = closed(te);
			int ot = ot(te);
			float angle = 90;
			float hingeX = 0.5F - DOOR_WIDTH / 2;
			float hingeZ = -0.5F + DOOR_WIDTH / 2;
			if (!te.isHingeLeft())
			{
				hingeX = -hingeX;
				angle = -angle;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(hingeX, 0, hingeZ).reversed(reversed).forTicks(ot);
			Animation anim;
			if (te.isHingeLeft() == right)
			{
				float x = 2 - DOOR_WIDTH;
				if (right)
					x *= -1;
				Translation t = new Translation(0, 0, 0, x, 0, 0).reversed(reversed).forTicks(ot);
				anim = new Animation(model, new Parallel(t, r).forTicks(ot));
				if (te.getState() == DoorState.OPENED)
					anim.setRender(true, false);
			}
			else
				anim = new Animation(model, r);
			return new Animation[] { anim };
		}
	}

	public static class SaloonDoor implements IDoorMovement
	{
		@Override
		public AABB getClosedBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			return getOpenBoundingBox(te, topBlock, selection);
		}

		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			if (!selection || te.isMoving())
				return null;
			float f = 1 / 16F;
			return new AABB(0, topBlock ? -0.75F : 0.25F, .5F - f / 2, 1, topBlock ? 0.75F : 1.75F, .5F + f / 2);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			float f = 1 / 16F;
			float angle = -90;
			float hingeX = 0.5F - f / 2;
			if (te.isHingeLeft())
				angle = -angle;
			if (((SaloonDoorBlockEntity) te).isBackward())
				angle = -angle;
			int t = ot(te) / 4;
			Rotation r1 = new Rotation(angle).aroundAxis(0, 1, 0).offset(hingeX, 0, 0).movement(Transformation.SINUSOIDAL).forTicks(t);
			Rotation r2 = new Rotation(-angle * 1.5F).aroundAxis(0, 1, 0).offset(hingeX, 0, 0).movement(Transformation.SINUSOIDAL).forTicks(t);
			Rotation r3 = new Rotation(angle * .75F).aroundAxis(0, 1, 0).offset(hingeX, 0, 0).movement(Transformation.SINUSOIDAL).forTicks(t);
			Rotation r4 = new Rotation(-angle * .25F).aroundAxis(0, 1, 0).offset(hingeX, 0, 0).movement(Transformation.SINUSOIDAL).forTicks(t);
			return single(model, new Chained(r1, r2, r3, r4));
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}

	public static class VerticalHatch implements IDoorMovement
	{
		@Override
		public AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
		{
			AABB aabb = new AABB(0, topBlock && selection ? -1 : 0, 0, 1, !topBlock && selection ? 2 : 1, DOOR_WIDTH);
			return AABBUtils.rotate(aabb.move(te.isHingeLeft() ? DOOR_WIDTH : -DOOR_WIDTH, 0, 0), te.isHingeLeft() ? -1 : 1);
		}

		private Rotation door(DoorBlockEntity te)
		{
			float angle = -90;
			float hingeX = -0.5F;
			int t = ot(te) / 2;
			if (te.isHingeLeft())
			{
				hingeX = -hingeX;
				angle = -angle;
			}
			Rotation r = new Rotation(angle).aroundAxis(0, 1, 0).offset(hingeX, 0, -0.5F + DOOR_WIDTH);
			if (closed(te))
				r.reversed(true);
			else
				r.delay(t);
			return r.forTicks(t);
		}

		private Rotation handle(DoorBlockEntity te)
		{
			int t = ot(te) / 2;
			Rotation r = new Rotation(45, 600).aroundAxis(0, 0, 1).offset(0, .53125F, 0).movement(Transformation.SINUSOIDAL);
			if (closed(te))
				r.delay(t).reversed(true);
			return r.forTicks(t);
		}

		@Override
		public Animation[] getAnimations(DoorBlockEntity te, Model model)
		{
			return new Animation[] { new Animation(model.get("door"), door(te)),
					new Animation(model.get("handle"), new Parallel(door(te), handle(te))) };
		}

		@Override
		public boolean isSpecial()
		{
			return true;
		}
	}
}
