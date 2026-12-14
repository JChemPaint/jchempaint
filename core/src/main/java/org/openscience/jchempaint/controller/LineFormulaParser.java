package org.openscience.jchempaint.controller;

import org.openscience.cdk.config.Elements;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IElement;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LineFormulaParser {

  private static final class AbbreviationDictionary {

    private final Map<String, String> symbolToSmiles = load("/org/openscience/jchempaint/resources/funcgroups.txt");

    private static Map<String, String> load(BufferedReader brdr) throws IOException {
      Map<String, String> map = new HashMap<>();
      String line;
      while ((line = brdr.readLine()) != null) {
        if (line.isEmpty() || line.startsWith("#"))
          continue;
        String[] parts = line.split("\t");
        if (parts.length != 2 || !parts[1].startsWith("*")) {
          System.err.println("Error: Bad funcgroups.txt line " + line);
          continue;
        }
        map.put(parts[0], parts[1]);
      }
      return map;
    }

    private static Map<String, String> load(InputStream in) throws IOException {
      try (InputStreamReader rdr = new InputStreamReader(in, StandardCharsets.UTF_8);
           BufferedReader brdr = new BufferedReader(rdr)) {
        return load(brdr);
      }
    }

    private static Map<String, String> load(String path) {
      try (InputStream in = AbbreviationDictionary.class.getResourceAsStream(path)) {
        if (in != null) {
          return load(in);
        }
        System.err.println("Could not load: " + path + " (missing)");
      } catch (IOException e) {
        System.err.println("Could not load: " + path + " - " + e.getMessage());
      }
      return Collections.emptyMap();
    }
  }

  public static final class Result {
    int elem;
    Integer mass;
    Integer hydrogenCount;
    int charge;
    String label;

    @Override
    public String toString() {
      return "Result{" +
             "elem=" + elem +
             ", mass=" + mass +
             ", hydrogenCount=" + hydrogenCount +
             ", charge=" + charge +
             ", label='" + label + '\'' +
             '}';
    }
  }

  private static AbbreviationDictionary dict = new AbbreviationDictionary();

  static String getSmiles(String str, List<IBond> inBonds) {
    if (inBonds.size() != 1 ||
        inBonds.get(0).getOrder() != IBond.Order.SINGLE)
      return null;
    return dict.symbolToSmiles.get(str);
  }

  static Result parseSimple(String str) {
    final int len = str.length();
    int pos = 0;

    Result res = new Result();

    // optional mass
    if (pos < len && Character.isDigit(str.charAt(pos))) {
      res.mass = (str.charAt(pos++) - '0');
      while (pos < len && Character.isDigit(str.charAt(pos)))
        res.mass = 10 * res.mass + (str.charAt(pos++) - '0');
    }
    // trivial cases
    else if (str.isEmpty()) {
      res.elem = IElement.C;
      return res;
    } else if (str.matches("R\\d*")) {
      res.elem = 0;
      res.label = str;
      return res;
    } else if ("*".equals(str)) {
      res.elem = 0;
      res.label = "*";
      return res;
    } else if ("D".equals(str)) {
      res.elem = 1;
      res.mass = 2;
      return res;
    } else if ("T".equals(str)) {
      res.elem = 1;
      res.mass = 3;
      return res;
    }

    // atom symbol
    if (pos < len && Character.isUpperCase(str.charAt(pos))) {
      int beg = pos;
      pos++;
      while (pos < len && Character.isLowerCase(str.charAt(pos)))
        pos++;
      Elements elem = Elements.ofString(str.substring(beg, pos));
      if (elem == Elements.Unknown)
        return null;
      res.elem = elem.number();
      res.hydrogenCount = 0;

      // optional fields after atom symbol
      while (pos < len) {
        switch (str.charAt(pos)) {
          case 'H':
            pos++;
            if (pos < len && Character.isDigit(str.charAt(pos))) {
              while (pos < len && Character.isDigit(str.charAt(pos)))
                res.hydrogenCount = 10 * res.hydrogenCount + (str.charAt(pos++) - '0');
            } else {
              res.hydrogenCount = 1;
            }
            break;
          case '+':
            pos++;
            if (pos < len && Character.isDigit(str.charAt(pos))) {
              res.charge = (str.charAt(pos++) - '0');
              while (pos < len && Character.isDigit(str.charAt(pos)))
                res.charge = 10 * res.charge + (str.charAt(pos++) - '0');
            } else {
              res.charge = +1;
            }
            break;
          case '-':
            pos++;
            if (pos < len && Character.isDigit(str.charAt(pos))) {
              res.charge = (str.charAt(pos++) - '0');
              while (pos < len && Character.isDigit(str.charAt(pos)))
                res.charge = 10 * res.charge + (str.charAt(pos++) - '0');
              res.charge *= -1;
            } else {
              res.charge = -1;
            }
            break;
          default:
            return null;
        }
      }
    } else {
      return null;
    }

    return res;
  }
}
