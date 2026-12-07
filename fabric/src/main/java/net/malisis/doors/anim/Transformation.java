package net.malisis.doors.anim;

/**
 * Port of MalisisCore's Transformation. Durations are in ticks (float, partial ticks allowed).
 */
public abstract class Transformation<T extends Transformation<T>>
{
	public static final int LINEAR = 0, SINUSOIDAL = 1;

	protected int movement = LINEAR;
	protected float duration = 0;
	protected float delay = 0;
	protected int loops = 1;
	protected float loopStartDelay = 0, loopResetDelay = 0;
	protected float elapsedCurrentLoop;
	protected boolean reversed = false;

	public abstract T self();

	protected abstract void doTransform(Transformable transformable, float comp);

	public T movement(int movement)
	{
		this.movement = movement;
		return self();
	}

	public T delay(float delay)
	{
		this.delay = delay;
		return self();
	}

	public T forTicks(float duration)
	{
		this.duration = duration;
		return self();
	}

	public T forTicks(float duration, float delay)
	{
		this.duration = duration;
		this.delay = delay;
		return self();
	}

	public float getDuration()
	{
		return duration;
	}

	public float getDelay()
	{
		return delay;
	}

	public int getLoops()
	{
		return loops;
	}

	public float totalDuration()
	{
		if (loops == -1)
			return Integer.MAX_VALUE;
		return delay + loops * getLoopDuration();
	}

	public float getLoopDuration()
	{
		return duration + loopStartDelay + loopResetDelay;
	}

	public T loop(int loops, float startDelay, float resetDelay)
	{
		if (loops == 0)
			return self();
		this.loops = loops;
		this.loopStartDelay = startDelay;
		this.loopResetDelay = resetDelay;
		return self();
	}

	public T reversed(boolean reversed)
	{
		this.reversed = reversed;
		return self();
	}

	public void transform(Transformable transformable, float elapsed)
	{
		doTransform(transformable, completion(Math.max(0, elapsed)));
	}

	protected float completion(float elapsed)
	{
		if (duration == 0)
			return 0;

		float loopDuration = getLoopDuration();
		elapsedCurrentLoop = elapsed - delay;

		if (loops != -1 && elapsedCurrentLoop > loops * loopDuration)
			return 1;

		if (loops != 1)
		{
			elapsedCurrentLoop %= loopDuration;
			if (elapsedCurrentLoop < loopStartDelay)
				return 0;
			if (elapsedCurrentLoop + loopResetDelay > loopDuration)
				return 1;
			elapsedCurrentLoop -= loopStartDelay;
		}

		float comp = Math.max(0, Math.min(1, elapsedCurrentLoop / duration));
		if (movement == SINUSOIDAL)
			comp = (float) (1 - Math.cos(comp * Math.PI)) / 2;
		return comp;
	}
}
