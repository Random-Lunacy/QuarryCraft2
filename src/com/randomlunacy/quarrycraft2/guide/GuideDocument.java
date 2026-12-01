package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/** The player guide, split into its sections. */
public record GuideDocument(String title, List<Section> sections)
{
}
