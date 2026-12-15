/*
 *  Copyright (C) 2026 John Mayfield
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU Lesser General Public License
 *  as published by the Free Software Foundation; either version 2.1
 *  of the License, or (at your option) any later version.
 *  All we ask is that proper credit is given for our work, which includes
 *  - but is not limited to - adding the above copyright notice to the beginning
 *  of your source code files, and to any copyright notice that you may distribute
 *  with programs based on this work.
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
package org.openscience.jchempaint;

import org.assertj.swing.core.MouseButton;
import org.assertj.swing.fixture.JPanelFixture;
import org.junit.Assert;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;
import org.openscience.cdk.renderer.elements.Bounds;
import org.openscience.cdk.renderer.selection.IChemObjectSelection;
import org.openscience.jchempaint.renderer.JChemPaintRendererModel;

import javax.vecmath.Point2d;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Important! These tests are run in sequence and affect each other.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class TextBoxTest extends AbstractUITest {

  @Test public void test_01_Create() {
    restoreModelToEmpty();
    frame.button("entertext").click();
    JPanelFixture renderpanel = frame.panel("renderpanel");
    robot.click(renderpanel.target(), new Point(50, 50));
    robot.enterText("Some Text");
    robot.pressAndReleaseKey(KeyEvent.VK_ENTER);
    List<TextBox> textBoxList = panel.get2DHub().getTextBoxes();
    Assert.assertEquals(1, textBoxList.size());
    Assert.assertEquals("Some Text", textBoxList.get(0).text);
  }

  @Test public void test_02_UndoRedo() {
    List<TextBox> textBoxList = panel.get2DHub().getTextBoxes();
    Assert.assertEquals(1, textBoxList.size());
    Assert.assertEquals("Some Text", textBoxList.get(0).text);
    frame.button("undo").click();
    robot.waitForIdle();
    textBoxList = panel.get2DHub().getTextBoxes();
    Assert.assertEquals(0, textBoxList.size());
    frame.button("redo").click();
    robot.waitForIdle();
    textBoxList = panel.get2DHub().getTextBoxes();
    Assert.assertEquals(1, textBoxList.size());
    Assert.assertEquals("Some Text", textBoxList.get(0).text);
  }

  @Test public void test_03_SelectAndMove() {
    List<TextBox> textBoxList = panel.get2DHub().getTextBoxes();
    Assert.assertEquals(1, textBoxList.size());
    Bounds oldBounds = new Bounds(textBoxList.get(0).b);
    frame.button("select").click();
    JPanelFixture renderpanel = frame.panel("renderpanel");
    robot.pressMouse(renderpanel.target(), new Point(20, 20));
    robot.moveMouse(renderpanel.target(), new Point(150, 100));
    robot.releaseMouseButtons();
    JChemPaintRendererModel renderer2DModel = panel.get2DHub().getRenderer().getRenderer2DModel();
    IChemObjectSelection selection = renderer2DModel.getSelection();
    Assert.assertTrue(selection.isFilled());
    Assert.assertEquals(1, selection.elements(TextBox.class).size());
    // click off to deselect
    robot.click(renderpanel.target(), new Point(150, 100));
    selection = renderer2DModel.getSelection();
    Assert.assertFalse(selection.isFilled());
    // now click on it directly to select
    robot.click(renderpanel.target(), new Point(50, 50));
    selection = renderer2DModel.getSelection();
    Assert.assertTrue(selection.isFilled());

    robot.pressMouse(renderpanel.target(), new Point(50, 50));
    robot.moveMouse(renderpanel.target(), new Point(150, 100));
    robot.releaseMouseButtons();

    Point2d expectedMove = panel.get2DHub().getRenderer().toModelCoordinates(100, 50);
    Assert.assertEquals(expectedMove.x,
                        textBoxList.get(0).b.minX - oldBounds.minX,
                        0.01);
    Assert.assertEquals(expectedMove.y,
                        textBoxList.get(0).b.minY - oldBounds.minY,
                        0.01);
    frame.button("undo").click();
    Assert.assertEquals(0,
                        textBoxList.get(0).b.minX - oldBounds.minX,
                        0.01);
    Assert.assertEquals(0,
                        textBoxList.get(0).b.minY - oldBounds.minY,
                        0.01);

  }

  @Test public void test_04_UpdateText() {
    List<TextBox> textBoxList = panel.get2DHub().getTextBoxes();
    Bounds oldBounds = new Bounds(textBoxList.get(0).b);
    JPanelFixture renderpanel = frame.panel("renderpanel");
    robot.click(renderpanel.target(), new Point(55, 50));
    // double click enters text edit mode
    robot.click(renderpanel.target(), new Point(55, 50), MouseButton.LEFT_BUTTON, 2);
    robot.enterText("Extra");
    robot.pressAndReleaseKey(KeyEvent.VK_ENTER);
    Assert.assertEquals(1, textBoxList.size());
    Assert.assertNotEquals("Some Text", textBoxList.get(0).text);
    Assert.assertTrue(textBoxList.get(0).text.contains("Extra"));
    // bounds has been updated
    Assert.assertNotEquals(textBoxList.get(0).b.width(),
                           oldBounds.width(),
                           0.9);
    frame.button("undo").click();
    Assert.assertEquals("Some Text", textBoxList.get(0).text);
    Assert.assertEquals(textBoxList.get(0).b.width(),
                        oldBounds.width(),
                        0.01);
  }

}
