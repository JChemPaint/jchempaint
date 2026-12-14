package org.openscience.jchempaint.controller;

interface KeyEventRelay {

  default boolean keyPressed(int code, char ch) {
    return false;
  }

  default boolean keyRelease(int code, char ch) {
    return false;
  }

  default boolean keyTyped(int code, char ch) {
    return false;
  }
}
