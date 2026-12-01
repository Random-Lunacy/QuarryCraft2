package com.randomlunacy.quarrycraft2.guide;

/** How wide characters are in Minecraft's default font, in pixels, so text can be wrapped to a book page. */
final class FontWidths
{
    private FontWidths()
    {
    }

    /** The width in pixels of a character, including the one pixel gap after it. Bold text is one pixel wider per character, spaces included. */
    static int of(char c, boolean bold)
    {
        return glyph(c) + 1 + (bold ? 1 : 0);
    }

    private static int glyph(char c)
    {
        switch (c)
        {
            case ' ':
                return 3;
            case 'i':
            case '!':
            case '\'':
            case ',':
            case '.':
            case ':':
            case ';':
            case '|':
                return 1;
            case 'l':
            case '`':
                return 2;
            case 'I':
            case 't':
            case '(':
            case ')':
            case '*':
            case '[':
            case ']':
            case '{':
            case '}':
            case '"':
                return 3;
            case 'f':
            case 'k':
            case '<':
            case '>':
                return 4;
            case '@':
            case '~':
                return 6;
            default:
                // Letters, digits and most symbols are 5 wide; anything outside ASCII is assumed a little wider so a line is
                // never measured shorter than the client draws it
                return c > 0x7F ? 6 : 5;
        }
    }
}
