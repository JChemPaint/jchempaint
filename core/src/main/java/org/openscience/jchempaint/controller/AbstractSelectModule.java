/* $Revision$ $Author$ $Date$
 *
 *  Copyright (C) 2008  Gilleain Torrance <gilleain.torrance@gmail.com>
 *
 *  Contact: cdk-devel@list.sourceforge.net
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU Lesser General Public License
 *  as published by the Free Software Foundation; either version 2.1
 *  of the License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU Lesser General Public License for more details.
 *
 *  You should have received a copy of the GNU Lesser General Public License
 *  along with this program; if not, write to the Free Software
 *  Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 */
package org.openscience.jchempaint.controller;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import javax.vecmath.Point2d;

import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemObject;
import org.openscience.cdk.renderer.elements.Bounds;
import org.openscience.cdk.renderer.selection.AbstractSelection;
import org.openscience.cdk.renderer.selection.AtomBondSelection;
import org.openscience.cdk.renderer.selection.ChemObjSelection;
import org.openscience.jchempaint.renderer.BoundsCalculator;
import org.openscience.jchempaint.renderer.JChemPaintRendererModel;
import org.openscience.cdk.renderer.selection.IChemObjectSelection;
import org.openscience.jchempaint.renderer.selection.LogicalSelection;
import org.openscience.jchempaint.renderer.selection.ShapeSelection;
import org.openscience.jchempaint.renderer.selection.SingleSelection;

/**
 * An abstract base class for select modules. Classes extending this must
 * implement getDrawModeString and set selection to the appropriate type in
 * their constructor.
 *
 * @cdk.module controlbasic
 */
public abstract class AbstractSelectModule extends ControllerModuleAdapter {

    protected ShapeSelection selection;
    private Point2d startPoint;
    private boolean init; // ensure initialization only happens once
    private IChemObjectSelection currentSelection;
    private String ID;

    public AbstractSelectModule(IChemModelRelay chemModelRelay) {
        super(chemModelRelay);
    }

    private IAtom getClosestSelAtom(Point2d worldCoord) {
        IAtom closestAtom = null;
        IChemObjectSelection sel = chemModelRelay.getRenderer().getRenderer2DModel().getSelection();
        double closestDistanceSQ = Double.MAX_VALUE;

        for (IAtom atom : sel.elements(IAtom.class)) {
            if (atom.getPoint2d() != null) {
                double distanceSQ = atom.getPoint2d().distanceSquared(
                        worldCoord);
                if (distanceSQ < closestDistanceSQ) {
                    closestAtom = atom;
                    closestDistanceSQ = distanceSQ;
                }
            }
        }
        return closestAtom;
    }

    private IBond getClosestSelBond(Point2d worldCoord) {
        IBond closestBond = null;
        IChemObjectSelection sel = chemModelRelay.getRenderer().getRenderer2DModel().getSelection();
        double closestDistanceSQ = Double.MAX_VALUE;

        for (IBond bond : sel.elements(IBond.class)) {
            if (bond.get2DCenter() != null) {
                double distanceSQ = bond.get2DCenter().distanceSquared(
                        worldCoord);
                if (distanceSQ < closestDistanceSQ) {
                    closestBond = bond;
                    closestDistanceSQ = distanceSQ;
                }
            }
        }
        return closestBond;
    }

    @Override
    public void mouseDrag(Point2d from, Point2d to, int modifiers) {
        boolean shiftPressed = (modifiers & MouseEvent.SHIFT_DOWN_MASK) != 0;

        Bounds bounds = null;
        boolean inSelectionCircle = false;
        JChemPaintRendererModel model = chemModelRelay.getRenderer().getRenderer2DModel();
        IChemObjectSelection sel = model.getSelection();
        if (sel == null) return;
        double d = model.getSelectionRadius() / model.getScale();
        IAtom closestAtom = null;
        IBond closestBond = null;

        // start of the drag
        if (init) {
            LogicalSelection lsel = null;
            boolean isAllSelected = false;
            if (sel.getClass().isAssignableFrom(LogicalSelection.class)) {
                lsel = (LogicalSelection) sel;
                isAllSelected = lsel.getType() == LogicalSelection.Type.ALL
                                && sel.isFilled();
            }
            if (!isAllSelected && sel != null && sel.isFilled()) {
                bounds = chemModelRelay.getRenderer().getRenderer2DModel().getSelectionBounds();
                closestAtom = getClosestSelAtom(startPoint);
                closestBond = getClosestSelBond(startPoint);
            }

            inSelectionCircle =
                    (closestAtom != null && closestAtom.getPoint2d().distance(startPoint) < 4 * d)
                    || (closestBond != null && closestBond.get2DCenter().distance(startPoint) < 4 * d);

            //in case the user either starts dragging inside the current selection
            //rectangle or in a selection circle, we switch to move mode,
            //else we start a new selection
            if ((inSelectionCircle || isAllSelected
                 || (bounds != null
                     && bounds.contains(startPoint)))) {
                IControllerModule newActiveModule = new MoveModule(this.chemModelRelay, this);
                newActiveModule.setID("move");
                chemModelRelay.setActiveDrawModule(newActiveModule);
                Point2d sf = chemModelRelay.getRenderer().toScreenCoordinates(startPoint.x, startPoint.y);
                ((IMouseEventRelay) this.chemModelRelay).mouseClickedDown((int) sf.x, (int) sf.y, modifiers);
                Point2d st = chemModelRelay.getRenderer().toScreenCoordinates(to.x, to.y);
                ((IMouseEventRelay) this.chemModelRelay).mouseDrag((int) sf.x, (int) sf.y, (int) st.x, (int) st.y, modifiers);
                return;
            }
            init = false;
        }

        this.selection.addPoint(to);
        this.selection.select(chemModelRelay.getIChemModel());
        this.selection.select(chemModelRelay.getTextBoxes());
        if (shiftPressed)
            this.selection.difference(currentSelection);

        this.chemModelRelay.select((IChemObjectSelection) selection);
        this.chemModelRelay.updateView();
    }

    @Override
    public void mouseMove(Point2d p, int modifiers) {
        showMouseCursor(p, this.chemModelRelay);
    }

    public static void showMouseCursor(Point2d p, IChemModelRelay chemModelRelay) {

        IChemModelRelay.CursorType cursor = getSelectionControlType(p, chemModelRelay);
        if (cursor != IChemModelRelay.CursorType.DEFAULT) {
            chemModelRelay.setCursor(cursor);
            return;
        }

        //We look if we the user would move when clicking and show arrows then
        Rectangle2D bounds = null;
        if (chemModelRelay.getRenderer().getRenderer2DModel().getSelection() != null
            && chemModelRelay.getRenderer().getRenderer2DModel()
                             .getSelection().isFilled())
            try {
                bounds = BoundsCalculator.calculateBounds(chemModelRelay
                                                                  .getRenderer().getRenderer2DModel().getSelection()
                                                                  .getConnectedAtomContainer());
            } catch (NullPointerException e) {

                bounds = null;
            }
        IChemObject highlightedAtom = chemModelRelay.getRenderer().getRenderer2DModel().getHighlightedAtom();
        IChemObject highlightedBond = chemModelRelay.getRenderer().getRenderer2DModel().getHighlightedBond();
        if ((bounds != null && bounds.contains(new Point2D.Double(p.x, p.y)))
            || highlightedAtom != null || highlightedBond != null) {
            chemModelRelay.setCursor(Cursor.HAND_CURSOR);
        } else {
            chemModelRelay.setCursor(Cursor.DEFAULT_CURSOR);
        }
    }

    @Override
    public void mouseClickedDown(Point2d p, int modifiers) {

        if (getSelectionControlType(p, chemModelRelay) != IChemModelRelay.CursorType.DEFAULT) {
            IControllerModule newActiveModule = new MoveModule(this.chemModelRelay, this);
            newActiveModule.setID("Move");
            chemModelRelay.setActiveDrawModule(newActiveModule);
            Point2d sf = chemModelRelay.getRenderer().toScreenCoordinates(p.x, p.y);
            ((IMouseEventRelay) this.chemModelRelay).mouseClickedDown((int) sf.x, (int) sf.y, modifiers);
            return;
        }

        init = true;
        startPoint = new Point2d(p);
        selection.reset();
        selection.addPoint(startPoint);
        IChemObjectSelection chemObjSelection = chemModelRelay.getRenderer().getRenderer2DModel().getSelection();
        currentSelection = chemObjSelection != null ? new LogicalSelection(chemObjSelection) : null;
    }

    protected static IChemModelRelay.CursorType getSelectionControlType(Point2d p, IChemModelRelay relay) {
        JChemPaintRendererModel jcpModel = relay.getRenderer().getRenderer2DModel();
        Bounds rect = jcpModel.getSelectionBounds();
        if (rect == null)
            return IChemModelRelay.CursorType.DEFAULT;
        long numVisible = jcpModel.getSelection()
                                  .elements(IAtom.class)
                                  .stream()
                                  .filter(a -> !a.is(IChemObject.HIDDEN))
                                  .count();
        if (rect.width() <= 0.001 || Math.abs(rect.height()) <= 0.001 ||
            numVisible == 1)
            return IChemModelRelay.CursorType.DEFAULT;

        double hgDist = (jcpModel.getHighlightDistance() / jcpModel.getScale() / jcpModel.getZoomFactor());
        hgDist /= 2;

        Point2d rotateControl = jcpModel.getSelectionRotateControl();
        if (rotateControl != null &&
            rotateControl.distance(p) <= hgDist)
            return IChemModelRelay.CursorType.ROTATE;

        // do the point testing towards the outside of the rect, basically we
        // expand by half the highlight distance, this allows single bonds to
        // still be controlled
        rect = new Bounds(rect.minX - hgDist / 2,
                          rect.minY + hgDist / 2,
                          rect.maxX + hgDist / 2,
                          rect.maxY + hgDist / 2);

        Point2d nw = new Point2d(rect.minX, rect.maxY);
        Point2d ne = new Point2d(rect.maxX, rect.maxY);
        Point2d sw = new Point2d(rect.minX, rect.minY);
        Point2d se = new Point2d(rect.maxX, rect.minY);
        if (p.distance(sw) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_SW;
        if (p.distance(se) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_SE;
        if (p.distance(ne) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_NE;
        if (p.distance(nw) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_NW;

        Point2d n = new Point2d(rect.centerX(), rect.minY);
        Point2d e = new Point2d(rect.minX, rect.centerY());
        Point2d s = new Point2d(rect.centerX(), rect.maxY);
        Point2d w = new Point2d(rect.maxX, rect.centerY());
        if (p.distance(n) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_N;
        if (p.distance(e) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_E;
        if (p.distance(s) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_S;
        if (p.distance(w) <= hgDist)
            return IChemModelRelay.CursorType.RESIZE_W;

        return IChemModelRelay.CursorType.DEFAULT;
    }

    @Override
    public void mouseClickedUp(Point2d p, int modifiers) {

        boolean shiftPressed = (modifiers & MouseEvent.SHIFT_DOWN_MASK) != 0;

        if (p.equals(startPoint)) {

            // there was no mouse drag so we need to do the selection logic here

            // currently non-chemical objects are not points or lines so trump
            // any atom/bond
            IChemObject singleSelection = chemModelRelay.getTextBox(p);
            if (singleSelection == null) {
                IAtom closestAtom = chemModelRelay.getClosestAtom(p);
                IBond closestBond = chemModelRelay.getClosestBond(p);
                singleSelection = getHighlighted(p, closestAtom, closestBond);
            }

            IChemObjectSelection currentSelection = chemModelRelay.getRenderer().getRenderer2DModel().getSelection();
            IChemObjectSelection sel = null;
            if (shiftPressed && currentSelection != null && currentSelection.isFilled()) {
                Set<IChemObject> chemObjSet = new HashSet<>(currentSelection.elements(IChemObject.class));
                if (!chemObjSet.contains(singleSelection))
                    chemObjSet.add(singleSelection);
                else
                    chemObjSet.remove(singleSelection);
                LogicalSelection logSel = new LogicalSelection(LogicalSelection.Type.ALL);
                logSel.select(chemObjSet);
                sel = logSel;
            } else {
                if (singleSelection == null) {
                    selection.clear();
                    sel = AbstractSelection.EMPTY_SELECTION;
                } else {
                    chemModelRelay.getRenderer().getRenderer2DModel()
                                  .setHighlighted(singleSelection);
                    sel = new SingleSelection<>(singleSelection);
                }
            }
            if (sel != null)
                this.chemModelRelay.select(includeHidden(sel));
            else
                this.chemModelRelay.select(includeHidden(selection));
        } else {
            this.selection.clear();
            this.selection.select(chemModelRelay.getIChemModel());
            this.selection.select(chemModelRelay.getTextBoxes());
            if (shiftPressed)
                this.selection.difference(currentSelection);
            this.chemModelRelay.select(includeHidden(selection));
        }

        this.chemModelRelay.updateView();
    }

    public String getID() {
        return ID;
    }

    public void setID(String ID) {
        this.ID = ID;
    }

    /**
     * Expand the selection to include any connected atom/bonds that are hidden
     */
    private static IChemObjectSelection includeHidden(IChemObjectSelection selection) {
        ChemObjSelection expanded = new ChemObjSelection();
        for (IChemObject obj : selection.elements(IChemObject.class)) {
            expanded.select(obj);
        }


        /* starting from the visible atoms collecting any connected hidden
           atoms (and bonds) using a flood fill */
        Deque<IAtom> queue = new ArrayDeque<>();
        for (IAtom a : expanded.elements(IAtom.class)) {
            if (!a.is(IChemObject.HIDDEN))
                queue.add(a);
        }
        Set<IChemObject> hidden = collectHidden(queue);
        for (IChemObject a : hidden)
            expanded.select(a);
        return expanded;
    }

    static Set<IChemObject> collectHidden(IAtom a) {
        Deque<IAtom> queue = new ArrayDeque<>();
        queue.add(a);
        return collectHidden(queue);
    }

    static Set<IChemObject> collectHidden(Deque<IAtom> queue) {
        Set<IChemObject> result = new HashSet<>();
        while (!queue.isEmpty()) {
            IAtom atom = queue.poll();
            for (IBond bond : atom.bonds()) {
                if (bond.is(IChemObject.HIDDEN)) {
                    result.add(bond);
                    IAtom nbor = bond.getOther(atom);
                    if (nbor.is(IChemObject.HIDDEN) && result.add(nbor))
                        queue.push(nbor);
                }
            }
        }
        return result;
    }

    @Override
    protected void setSelection(IChemObjectSelection selection) {
        super.setSelection(selection);
    }

    @Override
    public void mouseClickedDouble(Point2d p, int modifiers) {
        if (chemModelRelay.getTextBox(p) != null) {
            EnterTextModule enterText = new EnterTextModule(chemModelRelay,
                                                            this);
            enterText.setID("entertext");
            chemModelRelay.select(new LogicalSelection(LogicalSelection.Type.NONE));
            chemModelRelay.setActiveDrawModule(enterText);
            enterText.mouseClickedUp(p, modifiers);
        } else {
            IAtom closestAtom = chemModelRelay.getClosestAtom(p);
            IBond closestBond = chemModelRelay.getClosestBond(p);
            IChemObject singleSelection = getHighlighted(p, closestAtom, closestBond);
            if (singleSelection instanceof IAtom)
                chemModelRelay.selectFragment((IAtom) singleSelection);
            else if (singleSelection instanceof IBond)
                chemModelRelay.selectFragment((IBond) singleSelection);
        }
        chemModelRelay.updateView();
    }
}
