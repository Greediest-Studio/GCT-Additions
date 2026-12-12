package com.shiver.gct_additions.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Separates chapters into complete, bounded pages using the active font's line wrapper. */
final class ScrollBookPagination {
    private ScrollBookPagination() {}

    static List<Page> paginate(List<Chapter> chapters, int linesPerPage,
                               Function<String, List<String>> wrap) {
        if (linesPerPage < 1) throw new IllegalArgumentException("A page must fit at least one line");
        List<Page> pages = new ArrayList<>();
        for (Chapter chapter : chapters) {
            List<String> lines = new ArrayList<>();
            String text = chapter.text.replace("\\n", "\n").replace("\r\n", "\n").replace('\r', '\n');
            for (String paragraph : text.split("\n", -1)) {
                if (paragraph.isEmpty()) lines.add("");
                else lines.addAll(wrap.apply(paragraph));
            }
            if (lines.isEmpty()) lines.add("");
            for (int first = 0; first < lines.size(); first += linesPerPage) {
                pages.add(new Page(chapter.title,
                        lines.subList(first, Math.min(first + linesPerPage, lines.size()))));
            }
        }
        return Collections.unmodifiableList(pages);
    }

    static final class Chapter {
        final String title;
        final String text;

        Chapter(String title, String text) {
            this.title = title;
            this.text = text;
        }
    }

    static final class Page {
        final String title;
        final List<String> lines;

        Page(String title, List<String> lines) {
            this.title = title;
            this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
        }
    }
}
