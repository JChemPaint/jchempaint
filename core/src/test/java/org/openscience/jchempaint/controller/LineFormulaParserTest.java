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

import org.junit.Assert;
import org.junit.Test;
import org.openscience.cdk.Bond;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.jchempaint.controller.LineFormulaParser.Result;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class LineFormulaParserTest {


  // empty is carbon with an unset H count
  @Test
  public void testEmpty() {
    Result result = LineFormulaParser.parseSimple("");
    Assert.assertEquals(IElement.C, result.elem);
    assertNull(result.hydrogenCount);
  }

  // empty is carbon with an unset H count
  @Test
  public void testCarbonWithHCount() {
    Assert.assertEquals(new Result(IElement.C, null, 0, 0),
                        LineFormulaParser.parseSimple("C"));
    Assert.assertEquals(new Result(IElement.C, null, 1, 0),
                        LineFormulaParser.parseSimple("CH"));
    Assert.assertEquals(new Result(IElement.C, null, 2, 0),
                        LineFormulaParser.parseSimple("CH2"));
    Assert.assertEquals(new Result(IElement.C, null, 6, 0),
                        LineFormulaParser.parseSimple("CH6"));
  }

  @Test
  public void testPseudo() {
    Assert.assertEquals(new Result("R"),
                        LineFormulaParser.parseSimple("R"));
    Assert.assertEquals(new Result("R4"),
                        LineFormulaParser.parseSimple("R4"));
  }

  @Test
  public void testFormula() {
    Assert.assertNull(LineFormulaParser.parseSimple("OEt"));
    Assert.assertEquals("*OCC",
                        LineFormulaParser.getSmiles("OEt",
                                                    Collections.singletonList(new Bond(null, null, IBond.Order.SINGLE))));
    Assert.assertNull(LineFormulaParser.getSmiles("OEt",
                                                  Collections.singletonList(new Bond(null, null, IBond.Order.DOUBLE))));
  }

}