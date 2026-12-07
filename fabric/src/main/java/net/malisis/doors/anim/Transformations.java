package net.malisis.doors.anim;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete transformations (ports of MalisisCore Rotation, Translation, Scale, AlphaTransform,
 * ChainedTransformation and ParallelTransformation).
 */
public final class Transformations
{
	private Transformations()
	{}

	public static class Rotation extends Transformation<Rotation>
	{
		protected float fromAngle, toAngle;
		protected float axisX, axisY, axisZ;
		protected float offsetX, offsetY, offsetZ;

		public Rotation(float angle)
		{
			toAngle = angle;
		}

		public Rotation(float from, float to)
		{
			fromAngle = from;
			toAngle = to;
		}

		@Override
		public Rotation self()
		{
			return this;
		}

		public Rotation from(float angle)
		{
			fromAngle = angle;
			return this;
		}

		public Rotation to(float angle)
		{
			toAngle = angle;
			return this;
		}

		public Rotation aroundAxis(float x, float y, float z)
		{
			axisX = x;
			axisY = y;
			axisZ = z;
			return this;
		}

		public Rotation offset(float x, float y, float z)
		{
			offsetX = x;
			offsetY = y;
			offsetZ = z;
			return this;
		}

		@Override
		protected void doTransform(Transformable t, float comp)
		{
			float from = reversed ? toAngle : fromAngle;
			float to = reversed ? fromAngle : toAngle;
			t.rotate(from + (to - from) * comp, axisX, axisY, axisZ, offsetX, offsetY, offsetZ);
		}
	}

	public static class Translation extends Transformation<Translation>
	{
		protected float fromX, fromY, fromZ;
		protected float toX, toY, toZ;

		public Translation(float x, float y, float z)
		{
			toX = x;
			toY = y;
			toZ = z;
		}

		public Translation(float fx, float fy, float fz, float tx, float ty, float tz)
		{
			fromX = fx;
			fromY = fy;
			fromZ = fz;
			toX = tx;
			toY = ty;
			toZ = tz;
		}

		@Override
		public Translation self()
		{
			return this;
		}

		@Override
		protected void doTransform(Transformable t, float comp)
		{
			float fx = reversed ? toX : fromX, tx = reversed ? fromX : toX;
			float fy = reversed ? toY : fromY, ty = reversed ? fromY : toY;
			float fz = reversed ? toZ : fromZ, tz = reversed ? fromZ : toZ;
			t.translate(fx + (tx - fx) * comp, fy + (ty - fy) * comp, fz + (tz - fz) * comp);
		}
	}

	public static class Scale extends Transformation<Scale>
	{
		protected float fromX = 1, fromY = 1, fromZ = 1;
		protected float toX = 1, toY = 1, toZ = 1;
		protected float offsetX, offsetY, offsetZ;

		public Scale(float x, float y, float z)
		{
			toX = x;
			toY = y;
			toZ = z;
		}

		public Scale(float fx, float fy, float fz, float tx, float ty, float tz)
		{
			fromX = fx;
			fromY = fy;
			fromZ = fz;
			toX = tx;
			toY = ty;
			toZ = tz;
		}

		@Override
		public Scale self()
		{
			return this;
		}

		public Scale offset(float x, float y, float z)
		{
			offsetX = x;
			offsetY = y;
			offsetZ = z;
			return this;
		}

		@Override
		protected void doTransform(Transformable t, float comp)
		{
			float fx = reversed ? toX : fromX, tx = reversed ? fromX : toX;
			float fy = reversed ? toY : fromY, ty = reversed ? fromY : toY;
			float fz = reversed ? toZ : fromZ, tz = reversed ? fromZ : toZ;
			t.scale(fx + (tx - fx) * comp, fy + (ty - fy) * comp, fz + (tz - fz) * comp, offsetX, offsetY, offsetZ);
		}
	}

	public static class Alpha extends Transformation<Alpha>
	{
		protected int fromAlpha, toAlpha;

		public Alpha(int from, int to)
		{
			fromAlpha = from;
			toAlpha = to;
		}

		@Override
		public Alpha self()
		{
			return this;
		}

		@Override
		protected void doTransform(Transformable t, float comp)
		{
			if (comp <= 0)
				return;
			float from = reversed ? toAlpha : fromAlpha;
			float to = reversed ? fromAlpha : toAlpha;
			t.setAlpha((int) (from + (to - from) * comp));
		}
	}

	public static class Chained extends Transformation<Chained>
	{
		protected final List<Transformation<?>> list = new ArrayList<>();

		public Chained(Transformation<?>... transformations)
		{
			duration = 0;
			for (Transformation<?> t : transformations)
			{
				duration += t.totalDuration();
				list.add(t);
			}
		}

		@Override
		public Chained self()
		{
			return this;
		}

		@Override
		protected void doTransform(Transformable transformable, float comp)
		{
			if (list.isEmpty())
				return;
			float elapsed = elapsedCurrentLoop;
			if (reversed)
				elapsed = Math.max(0, duration - elapsed);
			for (Transformation<?> t : list)
			{
				t.transform(transformable, elapsed);
				elapsed -= t.totalDuration();
			}
		}
	}

	public static class Parallel extends Transformation<Parallel>
	{
		protected final List<Transformation<?>> list = new ArrayList<>();

		public Parallel(Transformation<?>... transformations)
		{
			for (Transformation<?> t : transformations)
			{
				duration = Math.max(duration, t.totalDuration());
				list.add(t);
			}
		}

		@Override
		public Parallel self()
		{
			return this;
		}

		@Override
		protected void doTransform(Transformable transformable, float comp)
		{
			for (Transformation<?> t : list)
				t.transform(transformable, elapsedCurrentLoop);
		}

		@Override
		public Parallel reversed(boolean reversed)
		{
			if (!reversed)
				return this;
			for (Transformation<?> t : list)
				t.reversed(true);
			return this;
		}
	}
}
