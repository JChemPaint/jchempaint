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
package org.openscience.jchempaint.controller.undoredo;

import org.openscience.jchempaint.TextBox;
import org.openscience.jchempaint.controller.IChemModelRelay;

import javax.vecmath.Vector2d;

public class TextBoxEdits {

  public static IUndoRedoable add(IChemModelRelay relay,
                                  Iterable<TextBox> textBoxes) {
    return new IUndoRedoable() {
      @Override
      public void redo() {
        relay.add(textBoxes);
      }

      @Override
      public void undo() {
        relay.delete(textBoxes);
      }
    };
  }

  public static IUndoRedoable delete(IChemModelRelay relay,
                                     Iterable<TextBox> textBoxes) {
    return new IUndoRedoable() {
      @Override
      public void redo() {
        relay.delete(textBoxes);
      }

      @Override
      public void undo() {
        relay.add(textBoxes);
      }
    };
  }

  public static IUndoRedoable move(Iterable<TextBox> textBoxes,
                                   Vector2d v) {
    return new IUndoRedoable() {
      @Override
      public void redo() {
        for (TextBox textBox : textBoxes) {
          textBox.b.minX += v.x;
          textBox.b.maxX += v.x;
          textBox.b.minY += v.y;
          textBox.b.maxY += v.y;
        }
      }

      @Override
      public void undo() {
        for (TextBox textBox : textBoxes) {
          textBox.b.minX -= v.x;
          textBox.b.maxX -= v.x;
          textBox.b.minY -= v.y;
          textBox.b.maxY -= v.y;
        }
      }
    };
  }

  public static IUndoRedoable text(IChemModelRelay relay,
                                   TextBox textBox,
                                   String oldText,
                                   String newText) {
    return new IUndoRedoable() {
      @Override
      public void redo() {
        relay.updateText(textBox, newText);
      }

      @Override
      public void undo() {
        relay.updateText(textBox, oldText);
      }
    };
  }

}
