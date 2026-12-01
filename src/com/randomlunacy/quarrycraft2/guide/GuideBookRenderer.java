package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;

/** Turns the laid-out guide into the components for the pages of a written book. */
public final class GuideBookRenderer
{
    static final ChatColor HEADING = ChatColor.DARK_BLUE;
    static final ChatColor EMPHASIS = ChatColor.DARK_RED;
    static final ChatColor CODE = ChatColor.DARK_PURPLE;
    static final String CREDIT = "Random Lunacy, based on code by Warren Hood";
    static final String BACK_TO_CONTENTS = "< Contents";

    private GuideBookRenderer()
    {
    }

    /** All the pages of the book: title, contents, then the sections. */
    public static List<BaseComponent[]> render(GuideDocument doc, GuidePages pages)
    {
        List<BaseComponent[]> book = new ArrayList<>();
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

    private static BaseComponent[] titlePage(GuideDocument doc)
    {
        List<BaseComponent> parts = new ArrayList<>();
        parts.add(plain("\n\n\n\n"));
        parts.addAll(centred("QuarryCraft2", HEADING, true));
        parts.add(plain("\n"));
        parts.addAll(centred(doc.title().isEmpty() ? "Player guide" : doc.title(), ChatColor.BLACK, false));
        parts.add(plain("\n\n\n\n\n\n"));
        for (List<Span> line : GuideLayout.wrap(List.of(new Span(CREDIT, Span.Style.PLAIN)), GuideLayout.LINE_WIDTH))
        {
            StringBuilder text = new StringBuilder();
            line.forEach(s -> text.append(s.text()));
            parts.addAll(centred(text.toString(), ChatColor.DARK_GRAY, false));
            parts.add(plain("\n"));
        }
        return parts.toArray(new BaseComponent[0]);
    }

    private static List<BaseComponent[]> contentsPages(GuideDocument doc, GuidePages pages)
    {
        List<BaseComponent[]> result = new ArrayList<>();
        int section = 0;
        for (int page = 0; page < pages.contentsPages(); page++)
        {
            List<BaseComponent> parts = new ArrayList<>();
            int capacity = GuidePaginator.PAGE_LINES;
            if (page == 0)
            {
                parts.add(heading(page == 0 ? "Contents" : "Contents (cont.)"));
                parts.add(plain("\n"));
                capacity--;
            }
            for (int n = 0; n < capacity && section < doc.sections().size(); n++, section++)
            {
                TextComponent link = new TextComponent(doc.sections().get(section).heading());
                link.setColor(HEADING);
                link.setUnderlined(true);
                link.setClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(pages.sectionPages().get(section))));
                parts.add(link);
                parts.add(plain("\n"));
            }
            result.add(parts.toArray(new BaseComponent[0]));
        }
        return result;
    }

    private static BaseComponent[] bodyPage(Page page, boolean sectionStart)
    {
        List<BaseComponent> parts = new ArrayList<>();
        for (Line line : page.lines())
        {
            if (line.heading())
            {
                for (Span s : line.spans())
                    parts.add(heading(s.text()));
            }
            else
            {
                for (Span s : line.spans())
                    parts.add(styled(s));
            }
            parts.add(plain("\n"));
        }
        if (sectionStart)
        {
            TextComponent back = new TextComponent(BACK_TO_CONTENTS);
            back.setColor(HEADING);
            back.setUnderlined(true);
            back.setClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, "2"));
            parts.add(back);
        }
        return parts.toArray(new BaseComponent[0]);
    }

    private static TextComponent styled(Span span)
    {
        TextComponent t = new TextComponent(span.text());
        t.setColor(ChatColor.BLACK);
        switch (span.style())
        {
            case BOLD:
                t.setColor(EMPHASIS);
                break;
            case CODE:
                t.setColor(CODE);
                break;
            default:
                break;
        }
        return t;
    }

    private static TextComponent heading(String text)
    {
        TextComponent t = new TextComponent(text);
        t.setColor(HEADING);
        t.setBold(true);
        t.setUnderlined(true);
        return t;
    }

    private static TextComponent plain(String text)
    {
        TextComponent t = new TextComponent(text);
        t.setColor(ChatColor.BLACK);
        return t;
    }

    /**
     * Text sitting in the middle of a line. The padding is its own plain run of 4 px spaces, so the text lands within 2 px of the
     * middle whether or not the text itself is bold.
     */
    private static List<BaseComponent> centred(String text, ChatColor colour, boolean bold)
    {
        int width = 0;
        for (char c : text.toCharArray())
            width += FontWidths.of(c, bold);
        int spaces = Math.max(0, Math.round((GuideLayout.LINE_WIDTH - width) / 2f / FontWidths.of(' ', false)));
        TextComponent pad = new TextComponent(" ".repeat(spaces));
        pad.setColor(ChatColor.BLACK);
        TextComponent t = new TextComponent(text);
        t.setColor(colour);
        t.setBold(bold);
        return List.of(pad, t);
    }
}
