package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Span.Style;

/** Wraps text to the width of a book page. */
public final class GuideLayout
{
    /** The width of a line in a written book, in pixels. */
    public static final int LINE_WIDTH = 114;
    /** Text is wrapped a pixel short of the full width, in case the client wraps a line that is exactly full. */
    public static final int WRAP_WIDTH = LINE_WIDTH - 1;
    /** The width of an inline icon: the 8 px sprite and the 1 px gap. */
    public static final int ICON_WIDTH = 9;

    private GuideLayout()
    {
    }

    /** One character and the style it is drawn in; an icon is one glyph with the icon span attached. */
    private record Glyph(char c, Style style, Span icon)
    {
        Glyph(char c, Style style)
        {
            this(c, style, null);
        }

        int width()
        {
            return icon != null ? ICON_WIDTH : FontWidths.of(c, style == Style.HEADING);
        }
    }

    /** How wide a laid-out line is, in pixels. */
    public static int lineWidth(List<Span> line)
    {
        int w = 0;
        for (Span s : line)
        {
            if (s.style() == Style.ICON)
                w += ICON_WIDTH;
            else
                for (char c : s.text().toCharArray())
                    w += FontWidths.of(c, s.style() == Style.HEADING);
        }
        return w;
    }

    /** Breaks a block of text into lines no wider than {@code maxWidth}; a word that is wider than a line is split. */
    public static List<List<Span>> wrap(List<Span> block, int maxWidth)
    {
        List<List<Glyph>> words = words(block);
        List<List<Span>> lines = new ArrayList<>();

        List<Glyph> current = new ArrayList<>();
        int width = 0;
        for (List<Glyph> word : words)
        {
            int wordWidth = width(word);
            // The space before a word is drawn in the style of the text before it
            Style gapStyle = current.isEmpty() ? Style.PLAIN : current.get(current.size() - 1).style();
            int gap = current.isEmpty() ? 0 : FontWidths.of(' ', gapStyle == Style.HEADING);
            if (!current.isEmpty() && width + gap + wordWidth > maxWidth)
            {
                lines.add(toSpans(current));
                current = new ArrayList<>();
                width = 0;
                gap = 0;
            }
            if (wordWidth > maxWidth)
            {
                // Too long for any line: put as much as fits on the current line, then fill whole lines
                for (Glyph g : word)
                {
                    if (!current.isEmpty() && width + g.width() > maxWidth)
                    {
                        lines.add(toSpans(current));
                        current = new ArrayList<>();
                        width = 0;
                    }
                    current.add(g);
                    width += g.width();
                }
                continue;
            }
            if (gap > 0)
                current.add(new Glyph(' ', gapStyle));
            current.addAll(word);
            width += gap + wordWidth;
        }
        if (!current.isEmpty())
            lines.add(toSpans(current));
        return lines;
    }

    private static int width(List<Glyph> word)
    {
        int w = 0;
        for (Glyph g : word)
            w += g.width();
        return w;
    }

    /** Splits the block into words at spaces, keeping each character's style. */
    private static List<List<Glyph>> words(List<Span> block)
    {
        List<List<Glyph>> words = new ArrayList<>();
        List<Glyph> word = new ArrayList<>();
        for (Span span : block)
        {
            if (span.style() == Style.ICON)
            {
                word.add(new Glyph('\uFFFC', Style.ICON, span));
                continue;
            }
            for (char c : span.text().toCharArray())
            {
                if (c == ' ')
                {
                    // An icon stays with the word after it, so it is never left alone at the end of a line
                    if (word.size() == 1 && word.get(0).icon() != null)
                    {
                        word.add(new Glyph(' ', Style.PLAIN));
                        continue;
                    }
                    if (!word.isEmpty())
                        words.add(word);
                    word = new ArrayList<>();
                }
                else
                    word.add(new Glyph(c, span.style()));
            }
        }
        if (word.size() > 1 && word.get(word.size() - 1).c() == ' ')
            word.remove(word.size() - 1); // an icon with nothing after it
        if (!word.isEmpty())
            words.add(word);
        return words;
    }

    private static List<Span> toSpans(List<Glyph> glyphs)
    {
        List<Span> spans = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        Style style = null;
        for (Glyph g : glyphs)
        {
            if (g.icon() != null)
            {
                if (text.length() > 0)
                    spans.add(new Span(text.toString(), style));
                text.setLength(0);
                spans.add(g.icon());
                style = null;
                continue;
            }
            if (style != null && g.style() != style && g.c() != ' ')
            {
                spans.add(new Span(text.toString(), style));
                text.setLength(0);
            }
            if (g.c() != ' ' || style == null)
                style = g.style();
            text.append(g.c());
        }
        if (text.length() > 0)
            spans.add(new Span(text.toString(), style));
        return spans;
    }
}
