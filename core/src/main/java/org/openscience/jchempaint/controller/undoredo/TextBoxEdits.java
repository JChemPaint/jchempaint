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
