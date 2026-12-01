package com.randomlunacy.quarrycraft2.guide;

/**
 * A piece of book text, independent of the chat library that will display it. A run is either text or, when {@code sprite} is
 * set, an inline icon. {@code page} is the book page a click goes to, or 0 for no link.
 */
public record Run(String text, Colour colour, boolean bold, boolean underlined, int page, String sprite)
{
    /** The colours the guide uses, all dark enough to read on the book's parchment. */
    public enum Colour
    {
        BLACK, DARK_BLUE, DARK_RED, DARK_PURPLE, DARK_GRAY, WHITE
    }

    public static Run of(String text, Colour colour)
    {
        return new Run(text, colour, false, false, 0, null);
    }

    /** An inline icon: a sprite id such as {@code item/coal} or {@code block/gold_block}. */
    public static Run icon(String sprite)
    {
        return new Run("", Colour.WHITE, false, false, 0, sprite);
    }

    public Run inBold()
    {
        return new Run(text, colour, true, underlined, page, sprite);
    }

    public Run withUnderline()
    {
        return new Run(text, colour, bold, true, page, sprite);
    }

    public Run linkTo(int bookPage)
    {
        return new Run(text, colour, bold, underlined, bookPage, sprite);
    }

    public boolean isIcon()
    {
        return sprite != null;
    }
}
