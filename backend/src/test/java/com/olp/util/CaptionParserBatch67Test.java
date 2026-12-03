package com.olp.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

class CaptionParserBatch67Test {
    @Test
    void whitespaceOnlyBlockBetweenCuesIsIgnored() {
        String text = "WEBVTT\n\n00:01.000 --> 00:02.000\nFirst\n\n   \n\n00:03.000 --> 00:04.000\nSecond";
        assertEquals(List.of(new CaptionParser.Cue(1000, 2000, "First"),
                new CaptionParser.Cue(3000, 4000, "Second")), CaptionParser.parse(text));
    }
}
