package id.neotica.imageloader;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ImageSizeTest {

    @Test
    public void exposesWidthAndHeight() {
        ImageSize size = new ImageSize(120, 80);
        assertEquals(120, size.getWidth());
        assertEquals(80, size.getHeight());
        assertEquals("120x80", size.toString());
    }

    @Test
    public void equalityIsByValue() {
        assertEquals(new ImageSize(10, 20), new ImageSize(10, 20));
        assertEquals(new ImageSize(10, 20).hashCode(), new ImageSize(10, 20).hashCode());
        assertFalse(new ImageSize(10, 20).equals(new ImageSize(20, 10)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonPositiveWidth() {
        new ImageSize(0, 10);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonPositiveHeight() {
        new ImageSize(10, -1);
    }
}
