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
package org.openscience.jchempaint;

import org.openscience.cdk.interfaces.IChemObject;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IChemObjectChangeEvent;
import org.openscience.cdk.interfaces.IChemObjectListener;
import org.openscience.cdk.renderer.elements.Bounds;

import javax.vecmath.Point2d;
import java.util.Collections;
import java.util.Map;

/**
 * This wrapper allows non-chemical objects to be selected in the
 * {@link org.openscience.cdk.renderer.selection.IChemObjectSelection}.
 */
public class TextBox implements IChemObject {

  public Bounds b;
  public String text;
  private int flags;

  public TextBox(Bounds b, String text) {
    this.b = b;
    this.text = text;
  }

  public Point2d getPoint2d() {
    return new Point2d(b.minX, b.centerY());
  }

  @Override
  public void addListener(IChemObjectListener col) {

  }

  @Override
  public int getListenerCount() {
    return 0;
  }

  @Override
  public void removeListener(IChemObjectListener col) {

  }

  @Override
  public void setNotification(boolean bool) {

  }

  @Override
  public boolean getNotification() {
    return false;
  }

  @Override
  public void notifyChanged() {

  }

  @Override
  public void notifyChanged(IChemObjectChangeEvent evt) {

  }

  @Override
  public void setProperty(Object description, Object property) {

  }

  @Override
  public void removeProperty(Object description) {

  }

  @Override
  public <T> T getProperty(Object description) {
    return null;
  }

  @Override
  public <T> T getProperty(Object description, Class<T> c) {
    return null;
  }

  @Override
  public Map<Object, Object> getProperties() {
    return Collections.emptyMap();
  }

  @Override
  public String getID() {
    return "";
  }

  @Override
  public void setID(String identifier) {

  }

  @Override
  public void setFlag(int mask, boolean value) {

  }

  @Override
  public boolean getFlag(int mask) {
    return false;
  }

  @Override
  public void setProperties(Map<Object, Object> properties) {

  }

  @Override
  public void addProperties(Map<Object, Object> properties) {

  }

  @Override
  public void setFlags(boolean[] newFlags) {

  }

  @Override
  public boolean[] getFlags() {
    return new boolean[0];
  }

  @Override
  public Number getFlagValue() {
    return null;
  }

  @Override
  public void set(int flags) {
    this.flags |= flags;
  }

  @Override
  public void clear(int flags) {
    this.flags &= ~flags;
  }

  @Override
  public boolean is(int flags) {
    return (this.flags&flags) == flags;
  }

  @Override
  public int flags() {
    return flags;
  }

  @Override
  public IChemObjectBuilder getBuilder() {
    return null;
  }

  @Override
  public Object clone() throws CloneNotSupportedException {
    return null;
  }

}
