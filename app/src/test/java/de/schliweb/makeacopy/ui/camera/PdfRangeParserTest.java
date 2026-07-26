package de.schliweb.makeacopy.ui.camera;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

public class PdfRangeParserTest {

  @Test
  public void singlePage_returnsOneIndex() {
    List<Integer> result = PdfRangeParser.parse("3", 10);
    assertEquals(1, result.size());
    assertEquals(2, (int) result.get(0)); // 0-indexed
  }

  @Test
  public void simpleRange_returnsContiguousIndices() {
    List<Integer> result = PdfRangeParser.parse("1-3", 10);
    assertEquals(List.of(0, 1, 2), result);
  }

  @Test
  public void mixedInput_parsedCorrectly() {
    List<Integer> result = PdfRangeParser.parse("1-3,5,7-9", 10);
    assertEquals(List.of(0, 1, 2, 4, 6, 7, 8), result);
  }

  @Test
  public void duplicates_dedupedAndSorted() {
    List<Integer> result = PdfRangeParser.parse("2,2-4,3", 10);
    assertEquals(List.of(1, 2, 3), result);
  }

  @Test
  public void outOfRangeValues_clipped() {
    List<Integer> result = PdfRangeParser.parse("0,5,15", 10);
    // page 0 is invalid (1-based), page 15 > pageCount=10
    assertEquals(List.of(4), result);
  }

  @Test
  public void emptyString_returnsEmpty() {
    List<Integer> result = PdfRangeParser.parse("", 10);
    assertTrue(result.isEmpty());
  }

  @Test
  public void whitespaceOnly_returnsEmpty() {
    List<Integer> result = PdfRangeParser.parse("   ", 10);
    assertTrue(result.isEmpty());
  }

  @Test
  public void nullInput_returnsEmpty() {
    List<Integer> result = PdfRangeParser.parse(null, 10);
    assertTrue(result.isEmpty());
  }

  @Test
  public void singlePage_pageCountOne_returnsFirstIndex() {
    List<Integer> result = PdfRangeParser.parse("1", 1);
    assertEquals(List.of(0), result);
  }

  @Test
  public void reverseRange_parsedCorrectly() {
    // "5-3" should be treated as invalid or ignored; implementation may normalise it
    List<Integer> result = PdfRangeParser.parse("5-3", 10);
    // Either empty or normalised to 3-5: spec says ignore invalid, so empty is fine too.
    // We just require no crash and no out-of-bounds values.
    for (int idx : result) {
      assertTrue(idx >= 0 && idx < 10);
    }
  }

  @Test
  public void spacesAroundDelimiters_tolerated() {
    List<Integer> result = PdfRangeParser.parse(" 1 - 3 , 5 ", 10);
    assertEquals(List.of(0, 1, 2, 4), result);
  }

  @Test
  public void allPages_withRangeSelectingAll() {
    List<Integer> result = PdfRangeParser.parse("1-5", 5);
    assertEquals(List.of(0, 1, 2, 3, 4), result);
  }
}
