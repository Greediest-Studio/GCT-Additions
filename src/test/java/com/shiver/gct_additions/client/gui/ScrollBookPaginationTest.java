package com.shiver.gct_additions.client.gui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ScrollBookPaginationTest {
    @Test
    void longChaptersKeepAllWrappedLinesAndTheirChapterHeading() {
        List<ScrollBookPagination.Page> pages = ScrollBookPagination.paginate(Arrays.asList(
                new ScrollBookPagination.Chapter("A", "one two three four five"),
                new ScrollBookPagination.Chapter("B", "six seven")), 2,
                text -> Arrays.asList(text.split(" ")));
        assertEquals(4, pages.size());
        assertEquals(Arrays.asList("one", "two", "three", "four", "five", "six", "seven"),
                pages.stream().flatMap(p -> p.lines.stream()).collect(Collectors.toList()));
        assertEquals("A", pages.get(2).title);
        assertEquals("B", pages.get(3).title);
        assertTrue(pages.stream().allMatch(p -> p.lines.size() <= 2));
    }

    @Test
    void preservesChineseAndEscapedParagraphBreaks() {
        List<ScrollBookPagination.Page> pages = ScrollBookPagination.paginate(Collections.singletonList(
                new ScrollBookPagination.Chapter("Chapter", "第一段\\n\\n第二段\r\n第三段")), 3,
                Collections::singletonList);
        assertEquals(2, pages.size());
        assertEquals(Arrays.asList("第一段", "", "第二段"), pages.get(0).lines);
        assertEquals(Collections.singletonList("第三段"), pages.get(1).lines);
    }

    @Test
    void emptyChapterStillHasAnAccessiblePageAndInvalidHeightIsRejected() {
        List<ScrollBookPagination.Chapter> chapters = Collections.singletonList(new ScrollBookPagination.Chapter("Sources", ""));
        assertEquals(1, ScrollBookPagination.paginate(chapters, 16, Collections::singletonList).size());
        assertThrows(IllegalArgumentException.class,
                () -> ScrollBookPagination.paginate(chapters, 0, Collections::singletonList));
    }
}
