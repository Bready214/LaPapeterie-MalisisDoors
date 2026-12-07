package net.malisis.doors.anim;

/**
 * Port of MalisisCore's Animation : applies a transformation to a target given the elapsed ticks.
 */
public class Animation
{
	private final Transformable target;
	private final Transformation<?> transform;
	private boolean renderBefore = true;
	private boolean renderAfter = true;

	public Animation(Transformable target, Transformation<?> transform)
	{
		this.target = target;
		this.transform = transform;
	}

	public void setRender(boolean before, boolean after)
	{
		renderBefore = before;
		renderAfter = after;
	}

	/** @return false if the target should not be rendered */
	public boolean animate(float elapsed)
	{
		boolean started = elapsed > transform.getDelay();
		boolean finished = elapsed > transform.totalDuration() && transform.getLoops() != -1;
		if ((!started && !renderBefore) || (finished && !renderAfter))
		{
			hide();
			return false;
		}
		transform.transform(target, elapsed);
		return true;
	}

	private void hide()
	{
		if (target instanceof Part p)
			p.hidden = true;
		else if (target instanceof Model m)
			m.parts().forEach(p -> p.hidden = true);
	}

	public static void animateAll(Animation[] anims, float elapsed)
	{
		if (anims == null)
			return;
		for (Animation a : anims)
			a.animate(elapsed);
	}
}
