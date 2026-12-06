package com.github.jbgust.jsrm.application.motor.grain.core;

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author Bill Kuker
 * https://github.com/bkuker/motorsim
 */
public class BurningShape {

	private static class RegressableShape {
		private Area a;
		public RegressableShape( Shape s ){
			if ( s instanceof Area )
				a = (Area)s;
			a = new Area(s);
		}

		/**
		 * Union by pairs (divide and conquer): much cheaper than adding the areas one by one
		 */
		private static Area union(List<Area> areas) {
			if (areas.isEmpty())
				return new Area();
			while (areas.size() > 1) {
				List<Area> merged = new ArrayList<>((areas.size() + 1) / 2);
				for (int j = 0; j < areas.size(); j += 2) {
					Area area = areas.get(j);
					if (j + 1 < areas.size())
						area.add(areas.get(j + 1));
					merged.add(area);
				}
				areas = merged;
			}
			return areas.get(0);
		}

		public Area getRegressedShape(double regression){
			if ( regression == 0 )
				return a;

			//Build these separatly because intersecting the line
			//with the circle creates a small amount of error which
			//shows up when the resulting edge is no longer exactly
			//colinear with the original edge.
			//
			//Adding each rect and each circle one by one with Area.add() was very expensive
			//(memory and CPU), so:
			//- all rects are accumulated in a single path and converted to an Area only once:
			//  with the non-zero winding rule the Area constructor computes their union in one pass.
			//  All rects have the same orientation (it only depends on the sign of the regression),
			//  so overlapping parts never cancel each other.
			//- circles are merged by pairs (divide and conquer), it's faster than a single path
			//  because circles overlap a lot when the regression grows.
			Path2D.Double rects = new Path2D.Double(Path2D.WIND_NON_ZERO);
			List<Area> circles = new ArrayList<>();

			PathIterator i = a.getPathIterator(new AffineTransform(), .001);
			double[] coords = new double[6];
			double[] last = {0,0};
			double[] first = {0,0};
			double er = Math.abs(regression);

			while (!i.isDone()) {
				int type = i.currentSegment(coords);
				switch (type){
					case PathIterator.SEG_MOVETO:
						first[0] = last[0] = coords[0];
						first[1] = last[1] = coords[1];
						break;
					case PathIterator.SEG_CLOSE:
						coords[0] = first[0];
						coords[1] = first[1];
					case PathIterator.SEG_LINETO:
						//Calculate the normal to this edge
						double dx = coords[0]-last[0];
						double dy = coords[1]-last[1];
						double len = Math.sqrt(dx*dx + dy*dy);

						// a zero length edge gives an empty rect (and a NaN normal)
						if ( len > 0 ) {
							double nx = -dy/len;
							double ny = dx/len;

							//Calculate the displacement of the endpoints
							//to create a rect
							double ddx = regression*nx;
							double ddy = regression*ny;

							rects.moveTo(last[0], last[1]);
							rects.lineTo(last[0]+ddx, last[1]+ddy);
							rects.lineTo(coords[0]+ddx, coords[1]+ddy);
							rects.lineTo(coords[0], coords[1]);
							rects.closePath();
						}

						circles.add(new Area(new Ellipse2D.Double(coords[0]-er, coords[1]-er, 2*er, 2*er)));

						last[0] = coords[0];
						last[1] = coords[1];
						break;
					case PathIterator.SEG_CUBICTO:
					case PathIterator.SEG_QUADTO:
						throw new Error("Unflattend Geometry!");
				}
				i.next();
			}

			Area rRect = new Area(rects);
			Area rCirc = union(circles);

			if ( regression > 0 ){
				//Combine all together
				rRect.add(a);
				rRect.add(rCirc);
			}else{
				Area acp = (Area)a.clone();
				acp.subtract(rRect);
				acp.subtract(rCirc);
				rRect = acp;
			}
			return rRect;
		}

	}
	private static class ShapeAndTrans{

		Shape shape;
		AffineTransform trans;
		ShapeAndTrans(Shape s, AffineTransform t){
			shape = s;
			trans = t;
		}
		ShapeAndTrans(Shape s){
			shape = s;
			trans = null;
		}
		@Override public int hashCode(){
			if ( trans != null )
				return shape.hashCode() * trans.hashCode();
			return shape.hashCode();
		}
		@Override public boolean equals(Object o){
			if ( o instanceof ShapeAndTrans ){
				ShapeAndTrans s = (ShapeAndTrans)o;
				if ( !s.shape.equals(shape) )
					return false;
				if ( s.trans == null && trans != null )
					return false;
				if ( s.trans != null && trans == null )
					return false;
				return trans == null || trans.equals(s.trans);
			}
			return false;
		}

	}
	public void add(Shape s){
		plus.add(new ShapeAndTrans(s));
	}

	public void subtract(Shape s){
		minus.add(new ShapeAndTrans(s));
	}

	public void subtract(Shape s, AffineTransform t){
		minus.add(new ShapeAndTrans(s,t));
	}

	public void inhibit(Shape s){
		inhibited.add(new ShapeAndTrans(s));
	}

	/*
	 * 9 times out of 10 we get asked for the same thing
	 * 2x in a row, for volume and for area
	 */
	private double lastRegression = -1;
	private Area lastArea = null;
	public Area getShape(double regression) {
			if ( regression==lastRegression ){
				return lastArea;
			}

		Area a = new Area();
		for (ShapeAndTrans st : plus){
			Shape s = st.shape;
			if ( !inhibited.contains(st) )
				s = regress(st.shape, regression, true);
			if ( st.trans != null )
				s = st.trans.createTransformedShape(s);
			a.add(new Area(s));
		}
		for (ShapeAndTrans st : minus){
			Shape s = st.shape;
			if ( !inhibited.contains(st) )
				s = regress(st.shape, regression, false);
			if ( st.trans != null )
				s = st.trans.createTransformedShape(s);
			a.subtract(new Area(s));
		}

			lastRegression = regression;
			lastArea = a;
		return a;
	}

	private Set<ShapeAndTrans> plus = new HashSet<>();
	private Set<ShapeAndTrans> minus = new HashSet<>();
	private Set<ShapeAndTrans> inhibited = new HashSet<>();
	private final Map<Shape, RegressableShape> regressableShapes = new IdentityHashMap<>();

	private Shape regress(Shape s, double mm, boolean plus) {
		if (s instanceof Ellipse2D) {
			Ellipse2D e = (Ellipse2D) s;

			double d = plus ? -2 * mm : 2 * mm;

			double w = e.getWidth() + d;
			double h = e.getHeight() + d;
			double x = e.getX() - d / 2;
			double y = e.getY() - d / 2;

			return new Ellipse2D.Double(x, y, w, h);
		} else if (s instanceof Rectangle2D) {
			Rectangle2D r = (Rectangle2D) s;

			if ( plus ){
				double d = -2 * mm;
				double w = r.getWidth() + d;
				double h = r.getHeight() + d;
				double x = r.getX() - d / 2;
				double y = r.getY() - d / 2;
				return new Rectangle2D.Double(x, y, w, h);
			} else {
				//A rectangular hole gets rounded corners as it grows
				Area a = new Area();
				double d = 2 * mm;

				a.add(new Area(new RoundRectangle2D.Double(
						r.getX() - d / 2,
						r.getY() - d / 2,
						r.getWidth() + d,
						r.getHeight() + d,
						d,
						d
						)));

				return a;
			}

		} else {
			// The source shape never changes: build its Area only once
			RegressableShape r = regressableShapes.computeIfAbsent(s, RegressableShape::new);
			return r.getRegressedShape(mm * (plus?-1:1));
		}

	}


}
