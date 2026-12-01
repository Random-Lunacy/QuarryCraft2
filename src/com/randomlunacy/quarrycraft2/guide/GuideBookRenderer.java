package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Run.Colour;

/** Turns the laid-out guide into the pages of a written book, as runs of text and icons. */
public final class GuideBookRenderer
{
    static final Colour HEADING = Colour.DARK_BLUE;
    static final Colour EMPHASIS = Colour.DARK_RED;
    static final Colour CODE = Colour.DARK_PURPLE;
    static final String CREDIT = "Random Lunacy, based on code by Warren Hood";
    static final String BACK_TO_CONTENTS = "< Contents";

    private GuideBookRenderer()
    {
    }

    /** All the pages of the book: title, contents, then the sections. */
    public static List<BookPage> render(GuideDocument doc, GuidePages pages)
    {
        List<BookPage> book = new ArrayList<>();
        book.add(titlePage(doc));
        book.addAll(contentsPages(doc, pages));

        for (int i = 0; i < pages.body().size(); i++)
        {
            int bookPage = pages.firstBodyPage() + i;
            boolean sectionStart = pages.sectionPages().contains(bookPage);
            book.add(bodyPage(pages.body().get(i), sectionStart));
        }
        return book;
    }

    private static BookPage titlePage(GuideDocument doc)
    {
        List<Run> runs = new ArrayList<>();
        runs.add(plain("\n\n\n\n"));
        runs.addAll(centred("QuarryCraft2", HEADING, true));
        runs.add(plain("\n"));
        runs.addAll(centred(doc.title().isEmpty() ? "Player guide" : doc.title(), Colour.BLACK, false));
        runs.add(plain("\n\n\n\n\n\n"));
        for (List<Span> line : GuideLayout.wrap(List.of(new Span(CREDIT, Span.Style.PLAIN)), GuideLayout.WRAP_WIDTH))
        {
            StringBuilder text = new StringBuilder();
            line.forEach(s -> text.append(s.text()));
            runs.addAll(centred(text.toString(), Colour.DARK_GRAY, false));
            runs.add(plain("\n"));
        }
        return new BookPage(runs);
    }

    private static List<BookPage> contentsPages(GuideDocument doc, GuidePages pages)
    {
        List<BookPage> result = new ArrayList<>();
        for (int page = 0; page < pages.contentsPages(); page++)
        {
            List<Run> runs = new ArrayList<>();
            if (page == 0)
            {
                runs.add(Run.of("Contents", HEADING).inBold().withUnderline());
                runs.add(plain("\n"));
            }
            for (int section : pages.contents().get(page))
            {
                runs.add(Run.of(doc.sections().get(section).heading(), HEADING).withUnderline().linkTo(pages.sectionPages().get(section)));
                runs.add(plain("\n"));
            }
            result.add(new BookPage(runs));
        }
        return result;
    }

    private static BookPage bodyPage(Page page, boolean sectionStart)
    {
        List<Run> runs = new ArrayList<>();
        for (Line line : page.lines())
        {
            for (Span s : line.spans())
                runs.add(line.heading() ? Run.of(s.text(), HEADING).inBold().withUnderline() : styled(s));
            runs.add(plain("\n"));
        }
        if (sectionStart)
            runs.add(Run.of(BACK_TO_CONTENTS, HEADING).withUnderline().linkTo(2));
        return new BookPage(runs);
    }

    private static Run styled(Span span)
    {
        switch (span.style())
        {
            case ICON:
                return Run.icon(span.text());
            case BOLD:
                return Run.of(span.text(), EMPHASIS);
            case CODE:
                return Run.of(span.text(), CODE);
            default:
                return plain(span.text());
        }
    }

    private static Run plain(String text)
    {
        return Run.of(text, Colour.BLACK);
    }

    /**
     * Text sitting in the middle of a line. The padding is its own plain run of 4 px spaces, so the text lands within 2 px of the
     * middle whether or not the text itself is bold.
     */
    private static List<Run> centred(String text, Colour colour, boolean bold)
    {
        int width = 0;
        for (char c : text.toCharArray())
            width += FontWidths.of(c, bold);
        int spaces = Math.max(0, Math.round((GuideLayout.LINE_WIDTH - width) / 2f / FontWidths.of(' ', false)));
        Run t = Run.of(text, colour);
        return List.of(plain(" ".repeat(spaces)), bold ? t.inBold() : t);
    }
}
