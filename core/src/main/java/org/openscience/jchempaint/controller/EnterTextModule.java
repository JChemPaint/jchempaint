/*
 * Copyright (C) 2026 John Mayfield
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
 * All we ask is that proper credit is given for our work, which includes
 * - but is not limited to - adding the above copyright notice to the beginning
 * of your source code files, and to any copyright notice that you may distribute
 * with programs based on this work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 */
package org.openscience.jchempaint.controller;

import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemObject;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.interfaces.IPseudoAtom;
import org.openscience.cdk.renderer.elements.Bounds;
import org.openscience.cdk.renderer.elements.IRenderingElement;
import org.openscience.cdk.renderer.elements.TextElement;
import org.openscience.cdk.renderer.elements.TextInputElement;
import org.openscience.cdk.sgroup.Sgroup;
import org.openscience.jchempaint.TextBox;
import org.openscience.jchempaint.controller.undoredo.UndoRedoHandler;
import org.openscience.jchempaint.renderer.JChemPaintRendererModel;

import javax.vecmath.Point2d;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.TextHitInfo;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.util.Collection;
import java.util.Collections;

/**
 * Module that allows the input of text directly on the canvas.
 */
public class EnterTextModule extends ControllerModuleAdapter {

  private String id;
  private TextEditor input = null;
  private boolean metaHeld = false;
  private final IControllerModule successor;

  public EnterTextModule(IChemModelRelay relay) {
    this(relay, null);
  }

  public EnterTextModule(IChemModelRelay relay,
                         IControllerModule successor) {
    super(relay);
    this.successor = successor;
  }

  @Override
  public String getDrawModeString() {
    return "EnterText";
  }

  @Override
  public String getID() {
    return id;
  }

  @Override
  public void setID(String id) {
    this.id = id;
  }

  @Override
  public IRenderingElement getRenderingElement() {
    if (input == null) return null;
    return new TextInputElement(input.createTextElement(),
                                input.caret,
                                input.selectBeg,
                                input.selectEnd);
  }

  @Override
  public void finish() {
    if (input != null) {
      UndoRedoHandler undoHandler = chemModelRelay.getUndoRedoHandler();
      String newText = input.t.toString();
      if (!newText.trim().isEmpty()) {
        if (input.target != null) {
          undoHandler.postEdit(chemModelRelay.updateText(input.target, newText));
        } else if (input.atom != null) {
          input.atom.clear(IChemObject.HIDDEN);
          chemModelRelay.setAtomLabel(input.atom, input.t.toString());
        } else {
          chemModelRelay.addText(new Point2d(input.x,
                                             input.y),
                                 newText);
          chemModelRelay.fireStructureChangedEvent(); // ensure undo activates
        }
      } else if (input.target != null) {
        // text box is empty so we delete it
        undoHandler.postEdit(chemModelRelay.delete(Collections.singletonList(input.target)));
      } else if (input.atom != null) {
        // set box is empty, so set back to carbon
        chemModelRelay.setAtomLabel(input.atom, "");
        input.atom.clear(IChemObject.HIDDEN);
      }
    }
    input = null;
  }

  private void finishAndSwitch() {
    if (input != null) {
      finish();
      if (successor != null)
        chemModelRelay.setActiveDrawModule(successor);
    }
  }


  private int getCaretIndex(Point2d p) {
    if (input != null && input.t.length() > 0) {
      JChemPaintRendererModel model = chemModelRelay.getRenderer().getRenderer2DModel();
      final double scale = model.getScale() * model.getZoomFactor();

      Font f = chemModelRelay.getFont();
      FontRenderContext frc = new FontRenderContext(new AffineTransform(), false, true);
      TextLayout layout = new TextLayout(input.t.toString(), f, frc);
      double x = input.x;
      double y = input.y;
      double w = layout.getBounds().getWidth() / scale;
      double h = layout.getBounds().getHeight() / scale;
      Bounds b = new Bounds(x, y - h, x + w, y + h);
      if (b.contains(p)) {
        float rX = (float)((p.x - b.minX) * scale);
        float rY = (float)((p.y - b.minY) * scale);
        TextHitInfo thi = layout.hitTestChar(rX, rY);
        return thi.getInsertionIndex();
      }
    }
    return -1;
  }

  @Override
  public void mouseClickedDown(Point2d p, int modifiers) {
    if (input != null) {
      input.clearSelection();
      input.moveTo(getCaretIndex(p));
      input.startSelection();
    }
    chemModelRelay.updateView();
  }

  @Override
  public void mouseClickedDouble(Point2d p, int modifiers) {
    if (input != null && getCaretIndex(p) >= 0)
      input.selectAll();
  }

  @Override
  public void mouseMove(Point2d p, int modifiers) {
    chemModelRelay.setCursor(IChemModelRelay.CursorType.TEXT);
  }

  @Override
  public void mouseDrag(Point2d pSrc, Point2d pDst, int modifiers) {
    if (input != null) {
      input.moveTo(getCaretIndex(pDst));
      chemModelRelay.updateView();
    }
  }

  @Override
  public void mouseClickedUp(Point2d p, int modifiers) {
    int idx = getCaretIndex(p);
    if (idx < 0) {
      finishAndSwitch();
      TextBox textbox = chemModelRelay.getTextBox(p);
      IAtom atom = chemModelRelay.getClosestAtom(p);
      JChemPaintRendererModel model = chemModelRelay.getRenderer().getRenderer2DModel();
      if (atom != null && atom.getPoint2d().distance(p) > model.getHighlightDistance() / model.getScale())
        atom = null;
      chemModelRelay.getRenderer().getRenderer2DModel()
                    .setHighlighted(null);
      if (textbox != null) {
        // edit an existing element
        textbox.set(IChemObject.HIDDEN);
        input = new TextEditor(textbox, Color.BLACK);
        input.t.append(textbox.text);
        input.moveTo(getCaretIndex(p));
      } else if (atom != null) {
        input = new TextEditor(atom, chemModelRelay);
      } else {
        input = new TextEditor(p.x, p.y, Color.BLACK);
      }
    } else {
      input.moveTo(idx);
      input.endSelection();
    }
    chemModelRelay.updateView();
  }

  @Override
  public boolean keyPressed(int code, char ch) {
    if (input == null)
      return false;
    switch (code) {
      case KeyEvent.VK_SHIFT:
        input.startSelection();
        break;
      case KeyEvent.VK_META:
        metaHeld = true;
        break;
      case KeyEvent.VK_ENTER:
      case KeyEvent.VK_ESCAPE:
        finishAndSwitch();
        break;
      case KeyEvent.VK_LEFT:
        if (metaHeld)
          input.moveTo(0);
        else
          input.moveCaretLeft();
        break;
      case KeyEvent.VK_RIGHT:
        if (metaHeld)
          input.moveTo(input.t.length());
        else
          input.moveCaretRight();
        break;
      case KeyEvent.VK_DELETE:
        input.delete();
        break;
      case KeyEvent.VK_BACK_SPACE:
        input.backspace();
        break;
    }
    chemModelRelay.updateView();
    return true;
  }

  public boolean keyTyped(int code, char ch) {
    if (input == null)
      return false;
    input.insert(ch);
    chemModelRelay.updateView();
    return true;
  }

  @Override
  public boolean keyRelease(int code, char ch) {
    if (input == null)
      return false;
    switch (code) {
      case KeyEvent.VK_SHIFT:
        input.endSelection();
        chemModelRelay.updateView();
        break;
      case KeyEvent.VK_META:
        metaHeld = false;
        break;
    }
    return true;
  }

  private static final class TextEditor {
    private final double x;
    private final double y;
    private final StringBuilder t = new StringBuilder();
    private int caret;
    private int selectBeg;
    private int selectEnd;
    private IAtom atom;
    private TextBox target;
    private boolean selecting;

    public TextEditor(double x, double y, Color c) {
      this.x = x;
      this.y = y;
    }

    public TextEditor(TextBox target, Color c) {
      Point2d p = target.getPoint2d();
      this.x = p.x;
      this.y = p.y;
      this.target = target;
    }

    public TextEditor(IAtom atom, IChemModelRelay relay) {
      this.x = atom.getPoint2d().x;
      this.y = atom.getPoint2d().y;
      this.atom = atom;
      atom.set(IChemObject.HIDDEN);

      Collection<Sgroup> sgroups = relay.getSgroups(atom);
      for (Sgroup sgroup : sgroups) {
        if (!sgroup.getAtoms().contains(atom))
          continue;
        for (IBond bond : sgroup.getBonds()) {
          if (bond.contains(atom)) {
            insert(sgroup.getSubscript());
            return;
          }
        }
      }

      if (atom instanceof IPseudoAtom) {
        insert(((IPseudoAtom) atom).getLabel());
      } else if (atom.getAtomicNumber() != IElement.C ||
          atom.getValency() != null ||
          atom.getMassNumber() != null ||
          (atom.getFormalCharge() != null && atom.getFormalCharge() != 0)) {
        if (atom.getMassNumber() != null)
          insert(Integer.toString(atom.getMassNumber()));
        insert(atom.getSymbol());
        Integer hcount = atom.getImplicitHydrogenCount();
        if (hcount != null &&
            hcount > 0) {
          insert('H');
          if (hcount > 1)
            insert(Integer.toString(hcount));
        }
        Integer chg = atom.getFormalCharge();
        if (chg != null && chg != 0) {
          if (chg > 0) insert('+');
          else insert('-');
          if (Math.abs(chg) > 1)
            insert(Integer.toString(Math.abs(chg)));
        }
      }

      // really need to hide it
      atom.setMassNumber(null);
      atom.setAtomicNumber(IElement.C);
      atom.setImplicitHydrogenCount(null);
      atom.setValency(null);
      atom.setFormalCharge(0);
    }

    private int selectionMin() {
      return Math.min(selectBeg, selectEnd);
    }

    private int selectionMax() {
      return Math.max(selectBeg, selectEnd);
    }

    private boolean hasSelection() {
      return selectBeg != selectEnd;
    }

    public void moveTo(int pos) {
      if (pos >= 0 && pos <= t.length())
        caret = pos;
      updateSelection();
    }

    public void moveCaretLeft() {
      if (selecting || !hasSelection())
        caret = Math.max(0, caret - 1);
      updateSelection();
    }

    public void moveCaretRight() {
      if (selecting || !hasSelection())
        caret = Math.min(t.length(), caret + 1);
      updateSelection();
    }

    public void backspace() {
      if (selectBeg != selectEnd) {
        t.delete(selectionMin(), selectionMax());
        caret = selectionMin();
        clearSelection();
      } else if (caret > 0) {
        t.deleteCharAt(--caret);
      }
    }

    public void delete() {
      if (selectBeg != selectEnd) {
        t.delete(selectionMin(), selectionMax());
        caret = selectionMin();
        clearSelection();
      } else if (caret >= 0) {
        t.deleteCharAt(caret);
      }
    }

    public void startSelection() {
      if (!hasSelection()) {
        selectBeg = caret;
        selectEnd = caret;
      }
      selecting = true;
    }

    public void updateSelection() {
      if (selecting)
        selectEnd = caret;
      else
        clearSelection();
    }

    public void endSelection() {
      selecting = false;
    }

    public void clearSelection() {
      selectBeg = 0;
      selectEnd = 0;
      selecting = false;
    }

    public void deleteSelection() {
      if (hasSelection()) {
        t.delete(selectionMin(), selectionMax());
        caret = selectionMin();
        selectBeg = 0;
        selectEnd = 0;
      }
      selecting = false;
    }

    public void selectAll() {
      selectBeg = 0;
      selectEnd = t.length();
    }

    public void insert(char ch) {
      deleteSelection();
      if (caret == t.length())
        t.append(ch);
      else
        t.insert(caret, ch);
      caret++;
    }

    public void insert(String str) {
      for (int i=0; i<str.length(); i++) {
        insert(str.charAt(i));
      }
    }

    public TextElement createTextElement() {
      return new TextElement(x, y,
                             t.toString(),
                             null,
                             null,
                             TextElement.Align.Left);
    }
  }
}
