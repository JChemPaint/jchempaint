/*  Copyright (C) 2008-2009  Gilleain Torrance <gilleain.torrance@gmail.com>
 *                2008-2009  Arvid Berg <goglepox@users.sf.net>
 *                     2009  Stefan Kuhn <shk3@users.sf.net>
 *                     2009  Egon Willighagen <egonw@users.sf.net>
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
package org.openscience.jchempaint.renderer;

import java.awt.Font;
import java.awt.Rectangle;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.vecmath.Point2d;

import org.openscience.cdk.geometry.GeometryUtil;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IAtomContainerSet;
import org.openscience.cdk.interfaces.IReaction;
import org.openscience.cdk.interfaces.IReactionSet;
import org.openscience.cdk.renderer.font.AWTFontManager;
import org.openscience.cdk.renderer.font.IFontManager;
import org.openscience.cdk.renderer.elements.ElementGroup;
import org.openscience.cdk.renderer.elements.IRenderingElement;
import org.openscience.cdk.renderer.generators.BasicSceneGenerator;
import org.openscience.cdk.renderer.generators.IGenerator;
import org.openscience.cdk.renderer.generators.standard.StandardGenerator;
import org.openscience.cdk.renderer.visitor.IDrawVisitor;
import org.openscience.jchempaint.renderer.generators.IReactionGenerator;
import org.openscience.jchempaint.renderer.generators.IReactionSetGenerator;

/**
 * A general renderer for {@link IChemModel}s, {@link IReaction}s, and
 * {@link IAtomContainer}s. The chem object
 * is converted into a 'diagram' made up of {@link IRenderingElement}s. It takes
 * an {@link IDrawVisitor} to do the drawing of the generated diagram. Various
 * display properties can be set using the {@link JChemPaintRendererModel}.<p>
 *
 * This class has several usage patterns. For just painting fit-to-screen do:
 * <pre>
 *   renderer.paintMolecule(molecule, visitor, drawArea)
 * </pre>
 * for painting at a scale determined by the bond length in the RendererModel:
 * <pre>
 *   if (moleculeIsNew) {
 *     renderer.setup(molecule, drawArea);
 *   }
 *   Rectangle diagramSize = renderer.paintMolecule(molecule, visitor);
 *   // ...update scroll bars here
 * </pre>
 * to paint at full screen size, but not resize with each change:
 * <pre>
 *   if (moleculeIsNew) {
 *     renderer.setScale(molecule);
 *     Rectangle diagramBounds = renderer.calculateDiagramBounds(molecule);
 *     renderer.setZoomToFit(diagramBounds, drawArea);
 *     renderer.paintMolecule(molecule, visitor);
 *   } else {
 *     Rectangle diagramSize = renderer.paintMolecule(molecule, visitor);
 *   // ...update scroll bars here
 *   }
 * </pre>
 * finally, if you are scrolling, and have not changed the diagram:
 * <pre>
 *   renderer.repaint(visitor)
 * </pre>
 * will just repaint the previously generated diagram, at the same scale.<p>
 *
 * There are two sets of methods for painting IChemObjects - those that take
 * a Rectangle that represents the desired draw area, and those that return a
 * Rectangle that represents the actual draw area. The first are intended for
 * drawing molecules fitted to the screen (where 'screen' means any drawing
 * area) while the second type of method are for drawing bonds at the length
 * defined by the {@link JChemPaintRendererModel} parameter bondLength.<p>
 *
 * There are two numbers used to transform the model so that it fits on screen.
 * The first is <tt>scale</tt>, which is used to map model coordinates to
 * screen coordinates. The second is <tt>zoom</tt> which is used to, well,
 * zoom the on screen coordinates. If the diagram is fit-to-screen, then the
 * ratio of the bounds when drawn using bondLength and the bounds of
 * the screen is used as the zoom.<p>
 *
 * So, if the bond length on screen is set to 40, and the average bond length
 * of the model is 2 (unitless, but roughly &Aring;ngstrom scale) then the
 * scale will be 20. If the model is 10 units wide, then the diagram drawn at
 * 100% zoom will be 10 * 20 = 200 in width on screen. If the screen is 400
 * pixels wide, then fitting it to the screen will make the zoom 200%. Since the
 * zoom is just a floating point number, 100% = 1 and 200% = 2.
 *
 * @author maclean
 * @cdk.module renderextra
 */
public class Renderer extends AtomContainerRenderer implements IRenderer {

    private static final double DEFAULT_BOND_LENGTH = 1.5;

    /**
     * Generators specific to reactions
     */
    private List<IReactionGenerator> reactionGenerators;
    private List<IReactionSetGenerator> reactionSetGenerators;

    /**
     * A renderer that generates diagrams using the specified
     * generators and manages fonts with the supplied font manager.
     *
     * @param generators
     *            a list of classes that implement the IGenerator interface
     * @param fontManager
     *            a class that manages mappings between zoom and font sizes
     * @param useUserSettings Should user setting (in $HOME/.jchempaint/properties) be used or not?
     */
    public Renderer(List<IGenerator<IAtomContainer>> generators, IFontManager fontManager) {
        super(generators, fontManager);
    }

    public Renderer(List<IGenerator<IAtomContainer>> generators,
            List<IReactionGenerator> reactionGenerators,
            IFontManager fontManager) {
        this(generators, fontManager);
        this.reactionGenerators = reactionGenerators;
        this.reactionSetGenerators = new ArrayList<IReactionSetGenerator>();
        this.setup();
    }

    /**
     * Setup the transformations necessary to draw this Chem Model.
     *
     * @param chemModel
     * @param screen
     */
    public void setup(IChemModel chemModel, Rectangle screen) {
        this.setScale(chemModel);
        Rectangle2D bounds = Renderer.calculateBounds(chemModel);
        this.modelCenter = new Point2d(bounds.getCenterX(), bounds.getCenterY());
        this.drawCenter = new Point2d(screen.getCenterX(), screen.getCenterY());
        this.setup();
    }

    /**
     * Setup the transformations necessary to draw this Reaction Set.
     *
     * @param reactionSet
     * @param screen
     */
    public void setup(IReactionSet reactionSet, Rectangle screen) {
        this.setScale(reactionSet);
        Rectangle2D bounds = Renderer.calculateBounds(reactionSet);
        this.modelCenter = new Point2d(bounds.getCenterX(), bounds.getCenterY());
        this.drawCenter = new Point2d(screen.getCenterX(), screen.getCenterY());
        this.setup();
    }

    /**
     * Setup the transformations necessary to draw this Reaction.
     *
     * @param reaction
     * @param screen
     */
    public void setup(IReaction reaction, Rectangle screen) {
        this.setScale(reaction);
        Rectangle2D bounds = Renderer.calculateBounds(reaction);
        this.modelCenter = new Point2d(bounds.getCenterX(), bounds.getCenterY());
        this.drawCenter = new Point2d(screen.getCenterX(), screen.getCenterY());
        this.setup();
    }

    public void reset() {
        modelCenter = new Point2d(0, 0);
        drawCenter = new Point2d(200, 200);
        zoom = 1.0;
        setup();
    }

    /**
     * Set the scale for an IChemModel. It calculates the average bond length of
     * the model and calculates the multiplication factor to transform this
     * to the bond length that is set in the RendererModel.
     *
     * @param chemModel
     */
    public void setScale(IChemModel chemModel) {
        double bondLength = Renderer.calculateBondLength(chemModel);
        this.scale = this.calculateScaleForBondLength(bondLength);

        // store the scale so that other components can access it
        this.rendererModel.setScale(scale);
    }

    /**
     * Set the scale for an IReactionSet. It calculates the average bond length
     * of the model and calculates the multiplication factor to transform this
     * to the bond length that is set in the RendererModel.
     *
     * @param reactionSet
     */
    public void setScale(IReactionSet reactionSet) {
        double bondLength = Renderer.calculateBondLength(reactionSet);
        this.scale = this.calculateScaleForBondLength(bondLength);

        // store the scale so that other components can access it
        this.rendererModel.setScale(scale);
    }

    /**
     * Set the scale for an IReaction. It calculates the average bond length
     * of the model and calculates the multiplication factor to transform this
     * to the bond length that is set in the RendererModel.
     * @param reaction
     */
    public void setScale(IReaction reaction) {
        double bondLength = Renderer.calculateBondLength(reaction);
        this.scale = this.calculateScaleForBondLength(bondLength);

        // store the scale so that other components can access it
        this.rendererModel.setScale(scale);
    }

    /**
     * Set the scale for an IAtomContainerSet. It calculates the average bond length
     * of the model and calculates the multiplication factor to transform this
     * to the bond length that is set in the RendererModel.
     * @param moleculeSet
     */
    public void setScale(IAtomContainerSet moleculeSet) {
        double bondLength = Renderer.calculateBondLength(moleculeSet);
        this.scale = this.calculateScaleForBondLength(bondLength);

        // store the scale so that other components can access it
        this.rendererModel.setScale(scale);
    }

    /**
     * Paint an IChemModel using the IDrawVisitor at a scale determined by the
     * bond length in RendererModel.
     *
     * @param chemModel
     *            the chem model to draw
     * @param drawVisitor
     *            the visitor used to draw with
     * @return the rectangular area that the diagram will occupy on screen
     */
    public Rectangle paintChemModel(IChemModel chemModel,
                                    List<IRenderingElement> extra,
                                    IDrawVisitor drawVisitor) {

        IAtomContainerSet moleculeSet = chemModel.getMoleculeSet();
        IReactionSet reactionSet = chemModel.getReactionSet();

        ElementGroup diagram = new ElementGroup();

        if (moleculeSet == null && reactionSet != null) {
            diagram.add(generate(reactionSet, drawVisitor));
        } else  if (moleculeSet != null && reactionSet == null) {
            diagram.add(generate(moleculeSet, drawVisitor));
        } else if (moleculeSet != null && moleculeSet.getAtomContainerCount() > 0 && reactionSet != null) {
            Rectangle2D reactionSetBounds = Renderer.calculateBounds(reactionSet);
            Rectangle2D moleculeSetBounds = Renderer.calculateBounds(moleculeSet);
            
            Rectangle2D totalBounds = new Rectangle2D.Double();
            
            if (reactionSetBounds != null && moleculeSetBounds != null) {
                Rectangle.union(reactionSetBounds, moleculeSetBounds, totalBounds);
            } else if (reactionSetBounds != null) {
                totalBounds = reactionSetBounds;
            } else if (moleculeSetBounds != null) {
                totalBounds = moleculeSetBounds;
            }
            
            this.setupTransformNatural(totalBounds);

            for (IReaction reaction : reactionSet.reactions()) {
                diagram.add(this.generateDiagram(reaction));
            }
            diagram.add(this.generateDiagram(moleculeSet));
            diagram.add(this.generateDiagram(reactionSet));
        }

        for (IRenderingElement element : extra)
            diagram.add(element);

        this.paint(drawVisitor, diagram);

        return new Rectangle(0, 0, 0, 0);
    }

    public IRenderingElement generate(IReactionSet reactionSet, IDrawVisitor drawVisitor) {
        // total up the bounding boxes
        Rectangle2D totalBounds = new Rectangle2D.Double();
        for (IReaction reaction : reactionSet.reactions()) {
            Rectangle2D modelBounds = Renderer.calculateBounds(reaction);
            if (totalBounds == null) {
                totalBounds = modelBounds;
            } else {
                totalBounds = totalBounds.createUnion(modelBounds);
            }
        }

        // setup and draw
        this.setupTransformNatural(totalBounds);
        ElementGroup diagram = new ElementGroup();
        for (IReaction reaction : reactionSet.reactions()) {
            diagram.add(this.generateDiagram(reaction));
        }
        diagram.add(this.generateDiagram(reactionSet));
        return diagram;
    }

    public IRenderingElement generate(
            IAtomContainerSet moleculeSet, IDrawVisitor drawVisitor) {
        // total up the bounding boxes
        Rectangle2D totalBounds = new Rectangle2D.Double();
        for (IAtomContainer molecule : moleculeSet.atomContainers()) {
            Rectangle2D modelBounds = Renderer.calculateBounds(molecule);
            if (totalBounds == null) {
                totalBounds = modelBounds;
            } else {
                totalBounds = totalBounds.createUnion(modelBounds);
            }
        }

        // setup and draw
        this.setupTransformNatural(totalBounds);
        ElementGroup diagram = new ElementGroup();
        IAtomContainer merged = moleculeSet.getBuilder().newAtomContainer();
        for (IAtomContainer molecule : moleculeSet.atomContainers()) {
            merged.add(molecule);
        }
        diagram.add(this.generateDiagram(merged));
        return diagram;
    }

    /**
     * Paint a ChemModel.
     *
     * @param chemModel
     * @param drawVisitor the visitor that does the drawing
     * @param bounds the bounds of the area to paint on.
     * @param resetCenter
     *     if true, set the modelCenter to the center of the ChemModel's bounds.
     */
    public void paintChemModel(IChemModel chemModel,
                               IDrawVisitor drawVisitor, Rectangle2D bounds, boolean resetCenter) {
        // check for an empty model
        IAtomContainerSet moleculeSet = chemModel.getMoleculeSet();
        IReactionSet reactionSet = chemModel.getReactionSet();

        // nasty, but it seems that reactions can be read in as ChemModels
        // with BOTH a ReactionSet AND a MoleculeSet...
        if (moleculeSet == null || reactionSet != null) {
            if (reactionSet != null) {
                paintReactionSet(reactionSet, drawVisitor, bounds, resetCenter);
            }
            return;
        }

        // calculate the total bounding box
        Rectangle2D modelBounds = Renderer.calculateBounds(moleculeSet);

        this.setupTransformToFit(bounds, modelBounds,
                                 Renderer.calculateBondLength(chemModel), resetCenter);

        // generate the elements
        IRenderingElement diagram = this.generateDiagram(moleculeSet);

        // paint it
        this.paint(drawVisitor, diagram);
    }

    /**
     * Paint a set of reactions.
     *
     * @param reaction the reaction to paint
     * @param drawVisitor the visitor that does the drawing
     * @param bounds the bounds on the screen
     * @param resetCenter
     *     if true, set the draw center to be the center of bounds
     */
    public void paintReactionSet(IReactionSet reactionSet,
            IDrawVisitor drawVisitor, Rectangle2D bounds, boolean resetCenter) {

        // total up the bounding boxes
        Rectangle2D totalBounds = null;
        for (IReaction reaction : reactionSet.reactions()) {
            Rectangle2D modelBounds = Renderer.calculateBounds(reaction);
            if (totalBounds == null) {
                totalBounds = modelBounds;
            } else {
                totalBounds = totalBounds.createUnion(modelBounds);
            }
        }

        this.setupTransformToFit(bounds, totalBounds,
                                 Renderer.calculateBondLength(reactionSet), resetCenter);

        ElementGroup diagram = new ElementGroup();
        for (IReaction reaction : reactionSet.reactions()) {
            diagram.add(this.generateDiagram(reaction));
        }
        diagram.add(this.generateDiagram(reactionSet));

        // paint them all
        this.paint(drawVisitor, diagram);
    }

    /**
     * Paint a reaction.
     *
     * @param reaction the reaction to paint
     * @param drawVisitor the visitor that does the drawing
     * @param bounds the bounds on the screen
     * @param resetCenter
     *     if true, set the draw center to be the center of bounds
     */
    public void paintReaction(IReaction reaction, IDrawVisitor drawVisitor,
            Rectangle2D bounds, boolean resetCenter) {

        // calculate the bounds
        Rectangle2D modelBounds = Renderer.calculateBounds(reaction);

        this.setupTransformToFit(bounds, modelBounds,
                                 Renderer.calculateBondLength(reaction), resetCenter);

        // generate the elements
        IRenderingElement diagram = this.generateDiagram(reaction);

        // paint it
        this.paint(drawVisitor, diagram);
    }

    /**
     * Paint a set of molecules.
     *
     * @param reaction the reaction to paint
     * @param drawVisitor the visitor that does the drawing
     * @param bounds the bounds on the screen
     * @param resetCenter
     *     if true, set the draw center to be the center of bounds
     */
    public void generate(IAtomContainerSet molecules,
                         IDrawVisitor drawVisitor, Rectangle2D bounds, boolean resetCenter) {

        // total up the bounding boxes
        Rectangle2D totalBounds = null;
        for (IAtomContainer molecule : molecules.atomContainers()) {
            Rectangle2D modelBounds = Renderer.calculateBounds(molecule);
            if (totalBounds == null) {
                totalBounds = modelBounds;
            } else {
                totalBounds = totalBounds.createUnion(modelBounds);
            }
        }

        this.setupTransformToFit(bounds, totalBounds,
                                 Renderer.calculateBondLength(molecules), resetCenter);

        ElementGroup diagram = new ElementGroup();
        for (IAtomContainer molecule : molecules.atomContainers()) {
            diagram.add(this.generateDiagram(molecule));
        }

        this.paint(drawVisitor, diagram);
    }

    /**
     * Repaint using the cached diagram
     *
     * @param drawVisitor the wrapper for the graphics object that draws
     */
    public void repaint(IDrawVisitor drawVisitor) {
        this.paint(drawVisitor, cachedDiagram);
    }

    /**
     * Given a chem model, calculates the bounding rectangle in screen space.
     *
     * @param model the model to draw.
     * @return a rectangle in screen space.
     */
    public Rectangle calculateDiagramBounds(IChemModel model) {
        IAtomContainerSet moleculeSet = model.getMoleculeSet();
        IReactionSet reactionSet = model.getReactionSet();
        if ((moleculeSet == null && reactionSet == null)) {
            return new Rectangle();
        }

        Rectangle2D moleculeBounds = null;
        Rectangle2D reactionBounds = null;
        if (moleculeSet != null) {
            moleculeBounds = Renderer.calculateBounds(moleculeSet);
        }
        if (reactionSet != null) {
            reactionBounds = Renderer.calculateBounds(reactionSet);
        }

        if (moleculeBounds == null && reactionBounds == null)
        	return new Rectangle();
        if (moleculeBounds == null) {
            return this.calculateScreenBounds(reactionBounds);
        } else if (reactionBounds == null) {
            return this.calculateScreenBounds(moleculeBounds);
        } else {
            Rectangle2D allbounds = new Rectangle2D.Double();
            Rectangle2D.union(moleculeBounds, reactionBounds, allbounds);
            return this.calculateScreenBounds(allbounds);
        }
    }

    public Rectangle calculateDiagramBounds(IReactionSet reactionSet) {
        return this.calculateScreenBounds(
                Renderer.calculateBounds(reactionSet));
    }

    public Rectangle calculateDiagramBounds(IReaction reaction) {
        return this.calculateScreenBounds(
                Renderer.calculateBounds(reaction));
    }

    public Rectangle calculateDiagramBounds(IAtomContainerSet moleculeSet) {
        return this.calculateScreenBounds(
                Renderer.calculateBounds(moleculeSet));
    }

    public static Rectangle2D calculateBounds(IChemModel chemModel) {
        IAtomContainerSet moleculeSet = chemModel.getMoleculeSet();
        IReactionSet reactionSet = chemModel.getReactionSet();
        Rectangle2D totalBounds = null;
        if (moleculeSet != null) {
            totalBounds = Renderer.calculateBounds(moleculeSet);
        }

        if (reactionSet != null) {
            if (totalBounds == null) {
                totalBounds = Renderer.calculateBounds(reactionSet);
            } else {
                totalBounds = totalBounds.createUnion(
                        Renderer.calculateBounds(reactionSet));
            }
        }
        return totalBounds;
    }

    public static Rectangle2D calculateBounds(IReactionSet reactionSet) {
        Rectangle2D totalBounds = new Rectangle2D.Double();
        for (IReaction reaction : reactionSet.reactions()) {
            Rectangle2D reactionBounds = Renderer.calculateBounds(reaction);
            if (reactionBounds == null)
                continue;
            if (totalBounds.isEmpty()) {
                totalBounds = reactionBounds;
            } else {
                Rectangle2D.union(totalBounds, reactionBounds, totalBounds);
            }
        }
        return totalBounds;
    }

    public static Rectangle2D calculateBounds(IReaction reaction) {
        // get the participants in the reaction
        IAtomContainerSet reactants = reaction.getReactants();
        IAtomContainerSet products = reaction.getProducts();
        if (reactants == null || products == null) {
            return null;
        }

        // determine the bounds of everything in the reaction
        if (reaction.getProducts().getAtomContainerCount() > 0) {
            Rectangle2D reactantsBounds = Renderer.calculateBounds(products);
            if (reaction.getReactantCount() > 0) {
                return reactantsBounds.createUnion(Renderer.calculateBounds(reactants));
            } else {
                return reactantsBounds;
            }
        } else if (reaction.getReactantCount() > 0) {
            return Renderer.calculateBounds(reactants);
        } else {
            return null;
        }
    }

    public static Rectangle2D calculateBounds(IAtomContainerSet moleculeSet) {
        Rectangle2D totalBounds = null;
        for (int i = 0; i < moleculeSet.getAtomContainerCount(); i++) {
            IAtomContainer ac = moleculeSet.getAtomContainer(i);
            Rectangle2D acBounds = Renderer.calculateBounds(ac);
            if (totalBounds == null) {
                totalBounds = acBounds;
            } else {
                Rectangle2D.union(totalBounds, acBounds, totalBounds);
            }
        }
        return totalBounds;
    }

    /**
     *
     *
     *  @param model the model for which to calculate the average bond length
     */
    public static double calculateBondLength(IChemModel model) {

        // empty models have to have a scale
        IAtomContainerSet moleculeSet = model.getMoleculeSet();
        if (moleculeSet == null) {
            IReactionSet reactionSet = model.getReactionSet();
            if (reactionSet != null) {
                return Renderer.calculateBondLength(reactionSet);
            }
            return 1.5;
        }

        return Renderer.calculateBondLength(moleculeSet);
    }

    public static double calculateBondLength(IReactionSet reactionSet) {
        double averageBondModelLength = 0.0;
        for (IReaction reaction : reactionSet.reactions()) {
            averageBondModelLength += Renderer.calculateBondLength(reaction);
        }
        if (reactionSet.getReactionCount() == 0)
            return 1.5;
        return averageBondModelLength / reactionSet.getReactionCount();
    }

    public static double calculateBondLength(IReaction reaction) {
        double avg = 0.0;
        int count = 0;
        for (IAtomContainer container : reaction.getReactants()) {
            avg += calculateBondLength(container);
            count++;
        }
        for (IAtomContainer container : reaction.getProducts()) {
            avg += calculateBondLength(container);
            count++;
        }
        for (IAtomContainer container : reaction.getAgents()) {
            avg += calculateBondLength(container);
            count++;
        }
        if (count == 0) return DEFAULT_BOND_LENGTH;
        return avg / count;
    }

    /**
     * Calculates average of the median bond length for a set of containers.
     * Returns a default value when nothing has been drawn yet.
     *
     * @param containerSet the container set
     * @return the bond length
     */
    public static double calculateBondLength(IAtomContainerSet containerSet) {
        if (containerSet.isEmpty())
            return DEFAULT_BOND_LENGTH;
        double avg = 0.0;
        for (IAtomContainer container : containerSet) {
            avg += calculateBondLength(container);
        }
        return avg / containerSet.getAtomContainerCount();
    }

    public static double calculateBondLength(IAtomContainer container) {
        if (container.getBondCount() > 0)
            return GeometryUtil.getBondLengthMedian(container);
        else
            return DEFAULT_BOND_LENGTH;
    }

    public JChemPaintRendererModel getRenderer2DModel() {
        return this.rendererModel;
    }

    public void setModelCenter(double x, double y) {
        this.modelCenter = new Point2d(x, y);
        setup();
    }

    public void setDrawCenter(double x, double y) {
        this.drawCenter = new Point2d(x, y);
        setup();
    }

    public void setZoom(double z) {
        getRenderer2DModel().setZoomFactor(z);
        zoom = z;
        setup();
    }

    /**
     * Move the draw center by dx and dy.
     *
     * @param dx
     *            the x shift
     * @param dy
     *            the y shift
     */
    public void shiftDrawCenter(double dx, double dy) {
        this.drawCenter.set(this.drawCenter.x + dx, this.drawCenter.y + dy);
        setup();
    }

    public Point2d getDrawCenter() {
        return drawCenter;
    }

    public Point2d getModelCenter() {
        return modelCenter;
    }

    /**
     * Calculate and set the zoom factor needed to completely fit the diagram
     * onto the screen bounds.
     *
     * @param diagramBounds
     * @param drawBounds
     */
    public void setZoomToFit(double drawWidth,
            double drawHeight,
            double diagramWidth,
            double diagramHeight) {

        double m = this.rendererModel.getMargin();

        // determine the zoom needed to fit the diagram to the screen
        double widthRatio = drawWidth / (diagramWidth + (2 * m));
        double heightRatio = drawHeight / (diagramHeight + (2 * m));

        this.zoom = Math.min(widthRatio, heightRatio);

        this.fontManager.setFontForZoom(zoom);

        // record the zoom in the model, so that generators can use it
        this.rendererModel.setZoomFactor(zoom);

    }

    /**
     * The target method for paintChemModel, paintReaction, and paintMolecule.
     *
     * @param drawVisitor
     *            the visitor to draw with
     * @param diagram
     *            the IRenderingElement tree to render
     */
    private void paint(IDrawVisitor drawVisitor,
            IRenderingElement diagram) {
        if (diagram == null) {
            return;
        }

        // cache the diagram for quick-redraw
        this.cachedDiagram = diagram;

        this.fontManager.setFontName(this.rendererModel.getFontName());
        this.fontManager.setFontStyle(this.rendererModel.getFontStyle());

        drawVisitor.setFontManager(this.fontManager);
        drawVisitor.setTransform(this.transform);
        drawVisitor.setRendererModel(this.rendererModel);

        diagram.accept(drawVisitor);
    }

    /**
     * Set the transform for a non-fit to screen paint.
     *
     * @param modelBounds
     *            the bounding box of the model
     */
    private void setupTransformNatural(Rectangle2D modelBounds) {
        this.zoom = this.rendererModel.getZoomFactor();
        this.fontManager.setFontForZoom(zoom);
        this.setup();
    }

    /**
     * Sets the transformation needed to draw the model on the canvas when
     * the diagram needs to fit the screen.
     *
     * @param screenBounds
     *            the bounding box of the draw area
     * @param modelBounds
     *            the bounding box of the model
     * @param bondLength
     *            the average bond length of the model
     * @param reset
     *            if true, model center will be set to the modelBounds center
     *            and the scale will be re-calculated
     */
    private void setupTransformToFit(Rectangle2D screenBounds,
            Rectangle2D modelBounds,
            double bondLength,
            boolean reset) {

        if (screenBounds == null) {
            return;
        }

        this.setDrawCenter(
                screenBounds.getCenterX(), screenBounds.getCenterY());

        this.scale = this.calculateScaleForBondLength(bondLength);

        double drawWidth = screenBounds.getWidth();
        double drawHeight = screenBounds.getHeight();

        double diagramWidth = modelBounds.getWidth() * scale;
        double diagramHeight = modelBounds.getHeight() * scale;

        this.setZoomToFit(drawWidth, drawHeight, diagramWidth, diagramHeight);

        // this controls whether editing a molecule causes it to re-center
        // with each change or not
        if (reset || rendererModel.isFitToScreen()) {
            this.setModelCenter(
                    modelBounds.getCenterX(), modelBounds.getCenterY());
        }

        // set the scale in the renderer model for the generators
        if (reset) {
            this.rendererModel.setScale(scale);
        }

        this.setup();
    }

    /**
     * Given a bond length for a model, calculate the scale that will transform
     * this length to the on screen bond length in RendererModel.
     *
     * @param modelBondLength
     * @param reset
     * @return
     */
    private double calculateScaleForBondLength(double modelBondLength) {
        if (Double.isNaN(modelBondLength) || modelBondLength == 0) {
            return Renderer.DEFAULT_SCALE;
        } else {
            return this.rendererModel.getBondLength() / modelBondLength;
        }
    }

    /**
     * Calculate the bounds of the diagram on screen, given the current scale,
     * zoom, and margin.
     *
     * @param modelBounds
     *            the bounds in model space of the chem object
     * @return the bounds in screen space of the drawn diagram
     */
    private Rectangle convertToDiagramBounds(Rectangle2D modelBounds) {
        double cx = modelBounds.getCenterX();
        double cy = modelBounds.getCenterY();
        double mw = modelBounds.getWidth();
        double mh = modelBounds.getHeight();

        Point2d mc = this.toScreenCoordinates(cx, cy);

        // special case for 0 or 1 atoms
        if (mw == 0 && mh == 0) {
            return new Rectangle((int) mc.x, (int) mc.y, 0, 0);
        }

        double margin = this.rendererModel.getMargin();
        int w = (int) ((scale * zoom * mw) + (2 * margin));
        int h = (int) ((scale * zoom * mh) + (2 * margin));
        int x = (int) (mc.x - w / 2);
        int y = (int) (mc.y - h / 2);

        return new Rectangle(x, y, w, h);
    }

    private void setup() {

        // set the transform
        try {
            this.transform = new AffineTransform();
            // JWM 2024: we now zoom relative to one corner of the canvas if not
            //           FitToScreen - this mirrors other sketchers and
            //           make more sense IMO. The zoom relative to the center
            //           is fine for normal CDK molecule rendering
            if (rendererModel.isFitToScreen())
                this.transform.translate(this.drawCenter.x, this.drawCenter.y);
            this.transform.scale(1, -1); // Converts between CDK Y-up & Java2D Y-down coordinate-systems
            this.transform.scale(this.scale, this.scale);
            this.transform.scale(this.zoom, this.zoom);
            if (rendererModel.isFitToScreen())
                this.transform.translate(-this.modelCenter.x, -this.modelCenter.y); // JWM 2024
        } catch (NullPointerException npe) {
            // one of the drawCenter or modelCenter points have not been set!
            System.err.println(String.format(
                    "null pointer when setting transform: "
                    + "drawCenter=%s scale=%s zoom=%s modelCenter=%s",
                    this.drawCenter,
                    this.scale,
                    this.zoom,
                    this.modelCenter));
        }
    }

    private IRenderingElement generateDiagram(IReactionSet reactionSet) {
        ElementGroup diagram = new ElementGroup();

        for (IReactionSetGenerator generator : this.reactionSetGenerators) {
            diagram.add(generator.generate(reactionSet, rendererModel));
        }
        return diagram;
    }

    private IRenderingElement generateDiagram(IReaction reaction) {
        ElementGroup diagram = new ElementGroup();

        for (IReactionGenerator generator : this.reactionGenerators) {
            diagram.add(generator.generate(reaction, rendererModel));
        }

        diagram.add(generateDiagram(reaction.getReactants()));
        diagram.add(generateDiagram(reaction.getProducts()));

        return diagram;
    }

    private IRenderingElement generateDiagram(IAtomContainerSet moleculeSet) {
        ElementGroup diagram = new ElementGroup();
        IAtomContainer merged = moleculeSet.getBuilder().newAtomContainer();
        for (IAtomContainer part : moleculeSet) {
            merged.add(part);
        }
        for (IGenerator<IAtomContainer> generator : this.generators) {
            diagram.add(generator.generate(merged, this.rendererModel));
        }
        return diagram;
    }

    /**
     * Return the list of generators for the Renderer
     * @return
     */
    public List<IGenerator<IAtomContainer>> getGenerators() {
        return new ArrayList<IGenerator<IAtomContainer>>(generators);
    }

    /**
     *
     * @param reactionGenerator
     */
    public void addReactionGenerator(IReactionGenerator reactionGenerator) {
        reactionGenerators.add(reactionGenerator);
    }

    /**
     *
     * @param generator
     */
    public void addGenerator(IGenerator<IAtomContainer> generator) {
        generators.add(generator);
    }

    /**
     *
     * @param reactionSetGenerator
     */
    public void addReactionSetGenerator(IReactionSetGenerator reactionSetGenerator) {
        reactionSetGenerators.add(reactionSetGenerator);
    }

    public AffineTransform getTransform() {
        return transform;
    }

    public Font getCurrentFont() {
        Font font = new Font(rendererModel.get(BasicSceneGenerator.FontName.class),
                        Font.PLAIN,
                        10);
        font = font.deriveFont(rendererModel.get(BasicSceneGenerator.FontSize.class));
        Map<TextAttribute,Object> attrs = StandardGenerator.toTextAttrs(rendererModel.get(BasicSceneGenerator.FontStyleSet.class));
        if (!attrs.isEmpty())
            font = font.deriveFont(attrs);
        return font;
    }
}
