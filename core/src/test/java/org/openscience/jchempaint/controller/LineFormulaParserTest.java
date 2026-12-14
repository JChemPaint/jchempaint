package org.openscience.jchempaint.controller;

import org.junit.Test;

import static org.junit.Assert.*;

public class LineFormulaParserTest {

  @Test
  public void testSimpleParsing() {
    System.err.println(LineFormulaParser.parseSimple(""));
    System.err.println(LineFormulaParser.parseSimple("C"));
    System.err.println(LineFormulaParser.parseSimple("CH"));
    System.err.println(LineFormulaParser.parseSimple("CH2"));
    System.err.println(LineFormulaParser.parseSimple("CH3"));
    System.err.println(LineFormulaParser.parseSimple("CH4"));
    System.err.println(LineFormulaParser.parseSimple("R"));
    System.err.println(LineFormulaParser.parseSimple("R4"));
  }

}