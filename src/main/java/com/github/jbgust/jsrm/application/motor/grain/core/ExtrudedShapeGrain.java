package com.github.jbgust.jsrm.application.motor.grain.core;

import com.github.jbgust.jsrm.application.motor.grain.GrainConfigutation;

import java.awt.*;
import java.awt.geom.Area;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Bill Kuker
 * https://github.com/bkuker/motorsim
 */
public abstract class ExtrudedShapeGrain extends ExtrudedGrain implements GrainConfigutation {

	protected BurningShape xsection = new BurningShape();
	private double webThickness = -1;

	@Override
	public double getGrainEndSurface(double burnProgression) {
		double regression = burnProgression * webThickness();
		return getEndsBurningSurfaceArea(regression);
	}

	@Override
	public double getGrainVolume(double burnProgression) {
		return getNumberOfSegments() * volume(burnProgression*webThickness());
	}

	@Override
	public double getBurningArea(double burnProgression) {
		return getNumberOfSegments() * surfaceArea(burnProgression*webThickness());
	}

	@Override
	public double getXincp(int numberOfPoints) {
		return webThickness()/numberOfPoints;
	}

	/**
	 * Burning surface of single grain
	 * @param regression regression in % (50% = 0.5)
	 * @return
	 */
	private double surfaceArea(double regression) {
		double zero = 0d;

		if (regression>webThickness())
			return zero;

		double rLen = regressedLength(regression);

		if (rLen<0)
			return zero;

		// the sides surface is computed with the cross section area (see getCachedArea)
		getCachedArea(regression);
		double sides = sidesSurfaceCache.get(regression);

		if (Double.isNaN(sides))
			return zero; // empty cross section

		double ends = getEndsBurningSurfaceArea(regression)*numberOfBurningEnds(regression);
		return sides+ends;

	}

	private double getEndsBurningSurfaceArea(double regression) {
		return getCachedArea(regression);
	}

	private final Map<Double, Double> areaCache = new HashMap<>();
	private final Map<Double, Double> sidesSurfaceCache = new HashMap<>();

	/**
	 * Computing a regressed cross section is expensive (lot of memory and CPU), so when it is computed
	 * for its area, the sides burning surface (which needs the same cross section) is computed too and
	 * only the results are kept.
	 */
	private double getCachedArea(double regression) {
		Double cachedArea = areaCache.get(regression);
		if (cachedArea != null)
			return cachedArea;

		Area crossSection = getCrossSection(regression);
		double area = ShapeUtil.area(crossSection);
		areaCache.put(regression, area);
		// crossSection is modified by computeSidesSurface, so it must be called after the area computation
		sidesSurfaceCache.put(regression, computeSidesSurface(regression, crossSection));
		return area;
	}

	/**
	 * @return the sides burning surface or NaN if the cross section is empty
	 */
	private double computeSidesSurface(double regression, Area burn) {
		if (burn.isEmpty())
			return Double.NaN;

		double rLen = regressedLength(regression);
		if (regression>webThickness() || rLen<0)
			return 0d; // not used by surfaceArea which returns 0 in this case

		burn.subtract(getCrossSection(regression + .001));

		return ShapeUtil.perimeter(burn) / 2 * rLen;
	}

	/**
	 * Single grain valume
	 * @param regression regression in % (50% = 0.5)
	 * @return
	 */
	private double volume(double regression) {
		double zero = 0d;

		double rLen = regressedLength(regression);

		if (rLen<0d)
			return zero;

		double xSection = getCachedArea(regression);

		return xSection*rLen;

	}

	public double webThickness() {
		if ( webThickness != -1 )
			return webThickness;
		Area a = getCrossSection(0d);
		Rectangle r = a.getBounds();
		double max = Math.max(r.getWidth(), r.getHeight()); // The max size
		double min = 0;
		double guess;
		do {
			guess = min + (max - min) / 2; // Guess halfway through

			a = getCrossSection(guess);
			if (a.isEmpty()) {
				// guess is too big
				max = guess;
			} else {
				// min is too big
				min = guess;
			}
		} while (!((max - min) < .01));

		webThickness = guess;

		int ends = numberOfBurningEnds(0d);
		if (ends != 0 && webThickness>(getLength()/ends))
			webThickness = getLength()/ends;

		return webThickness;
	}

	private Area getCrossSection(double regression) {
		return xsection.getShape(regression);
	}

	public abstract int getNumberOfSegments();

}
