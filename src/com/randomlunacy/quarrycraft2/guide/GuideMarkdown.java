package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.randomlunacy.quarrycraft2.guide.Span.Style;

/**
 * Reads the small subset of markdown that {@code docs/guide.md} uses: a {@code #} title, {@code ##} sections, numbered and
 * dashed lists, tables, paragraphs, {@code **bold**}, {@code `code`} and icons written as {@code <!--icon:item/coal-->} (an
 * invisible comment on GitHub; the sprite id becomes an {@link Style#ICON} span). Other HTML comments are dropped. Text between {@code <!-- book:skip -->} and
 * {@code <!-- /book:skip -->} is left out. Anything it does not recognise stays as plain text.
 */
public final class GuideMarkdown
{
    /** A skipped block runs to its closing marker, or to the end of the guide if it is never closed. */
    private static final Pattern SKIP = Pattern.compile("<!--\\s*book:skip\\s*-->(?:.*?<!--\\s*/book:skip\\s*-->|.*$)",
            Pattern.DOTALL);
    /** Any other HTML comment, except an icon marker, is not part of the book. */
    private static final Pattern OTHER_COMMENT = Pattern.compile("<!--(?!\\s*icon:).*?-->", Pattern.DOTALL);
    private static final Pattern INLINE = Pattern
            .compile("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*|`([^`]+)`|<!--\\s*icon:([A-Za-z0-9_/.-]+)\\s*-->");
    private static final Pattern LIST_ITEM = Pattern.compile("^(\\d+\\.|-)\\s+(.*)$");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s:|-]+\\|?$");

    private GuideMarkdown()
    {
    }

    public static GuideDocument parse(String markdown)
    {
        String text = SKIP.matcher(markdown.replace("\r\n", "\n").replace('\r', '\n')).replaceAll("");
        text = OTHER_COMMENT.matcher(text).replaceAll("");

        String title = "";
        List<Section> sections = new ArrayList<>();
        String heading = null;
        List<List<Span>> blocks = new ArrayList<>();
        StringBuilder paragraph = new StringBuilder();
        boolean inTable = false;
        boolean seenTableHeader = false;

        for (String raw : text.split("\n", -1))
        {
            String line = raw.strip();

            if (line.startsWith("## "))
            {
                flushParagraph(paragraph, blocks);
                if (heading != null)
                    sections.add(new Section(heading, blocks));
                heading = line.substring(3).strip();
                blocks = new ArrayList<>();
                inTable = false;
                continue;
            }
            if (line.startsWith("# "))
            {
                if (title.isEmpty())
                    title = line.substring(2).strip();
                continue;
            }
            if (heading == null)
                continue; // anything before the first section is not part of the book

            if (line.startsWith("|"))
            {
                flushParagraph(paragraph, blocks);
                if (!inTable)
                {
                    inTable = true;
                    seenTableHeader = false;
                }
                if (TABLE_SEPARATOR.matcher(line).matches())
                    continue;
                if (!seenTableHeader)
                {
                    seenTableHeader = true; // the header row is not shown
                    continue;
                }
                blocks.add(tableRow(line));
                continue;
            }
            inTable = false;

            if (line.isEmpty())
            {
                flushParagraph(paragraph, blocks);
                continue;
            }

            Matcher item = LIST_ITEM.matcher(line);
            if (item.matches())
            {
                flushParagraph(paragraph, blocks);
                List<Span> spans = new ArrayList<>();
                spans.add(new Span(item.group(1) + " ", Style.PLAIN));
                spans.addAll(inline(item.group(2)));
                blocks.add(merge(spans));
                continue;
            }

            if (paragraph.length() > 0)
                paragraph.append(' ');
            paragraph.append(line);
        }
        flushParagraph(paragraph, blocks);
        if (heading != null)
            sections.add(new Section(heading, blocks));
        return new GuideDocument(title, sections);
    }

    private static void flushParagraph(StringBuilder paragraph, List<List<Span>> blocks)
    {
        if (paragraph.length() == 0)
            return;
        blocks.add(merge(inline(paragraph.toString())));
        paragraph.setLength(0);
    }

    /** The first cell in bold, then a colon and the other cells separated by dashes. */
    private static List<Span> tableRow(String line)
    {
        String body = line.strip();
        if (body.startsWith("|"))
            body = body.substring(1);
        if (body.endsWith("|"))
            body = body.substring(0, body.length() - 1);
        String[] cells = body.split("\\|", -1);

        List<Span> spans = new ArrayList<>();
        for (Span s : inline(cells[0].strip()))
            spans.add(s.style() == Style.PLAIN ? new Span(s.text(), Style.BOLD) : s);
        boolean first = true;
        for (int i = 1; i < cells.length; i++)
        {
            String cell = cells[i].strip();
            if (cell.isEmpty())
                continue;
            // "Coal: 50", then " - " between any further cells; the colon is narrower, which keeps rows on one line
            spans.add(new Span(first ? ": " : " - ", Style.PLAIN));
            first = false;
            spans.addAll(inline(cell));
        }
        return merge(spans);
    }

    private static List<Span> inline(String text)
    {
        List<Span> spans = new ArrayList<>();
        Matcher m = INLINE.matcher(text);
        int last = 0;
        while (m.find())
        {
            if (m.start() > last)
                spans.add(new Span(text.substring(last, m.start()), Style.PLAIN));
            if (m.group(1) != null)
                spans.add(new Span(m.group(1), Style.BOLD));
            else if (m.group(2) != null)
                spans.add(new Span(m.group(2), Style.CODE));
            else
            {
                spans.add(new Span(m.group(3), Style.ICON));
                // An icon is followed by a space even if the guide runs it straight into the text
                if (m.end() < text.length() && !Character.isWhitespace(text.charAt(m.end())))
                    spans.add(new Span(" ", Style.PLAIN));
            }
            last = m.end();
        }
        if (last < text.length())
            spans.add(new Span(text.substring(last), Style.PLAIN));
        return spans;
    }

    /** Joins neighbouring spans of the same style. */
    private static List<Span> merge(List<Span> spans)
    {
        List<Span> merged = new ArrayList<>();
        for (Span s : spans)
        {
            if (!merged.isEmpty() && merged.get(merged.size() - 1).style() == s.style() && s.style() != Style.ICON)
            {
                Span prev = merged.remove(merged.size() - 1);
                merged.add(new Span(prev.text() + s.text(), s.style()));
            }
            else
                merged.add(s);
        }
        return merged;
    }
}
