package cn.duanju.assistant;

import java.util.GregorianCalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class DeviceGuideTest {
    @Test public void findsBrandAliasesAndFallback() {
        assertTrue(DeviceGuide.forBrand("Redmi", "").battery.contains("自启动"));
        assertTrue(DeviceGuide.forBrand("HONOR", "").battery.contains("启动管理"));
        assertTrue(DeviceGuide.forBrand("OnePlus", "").battery.contains("耗电管理"));
        assertTrue(DeviceGuide.forBrand("", "iQOO").battery.contains("高耗电"));
        assertTrue(DeviceGuide.forBrand("", "Samsung").battery.contains("休眠"));
        assertTrue(DeviceGuide.forBrand("Pixel", "Google").battery.contains("电池用量"));
    }

    @Test public void dailyCountSeparatesMidnightAndYearBoundary() {
        GregorianCalendar date = new GregorianCalendar(2026, 11, 31, 0, 1);
        int day = Assistant.day(date);
        date.add(GregorianCalendar.HOUR_OF_DAY, 23);
        assertEquals(day, Assistant.day(date));
        date.add(GregorianCalendar.HOUR_OF_DAY, 1);
        assertNotEquals(day, Assistant.day(date));
        date.add(GregorianCalendar.YEAR, 1);
        assertNotEquals(day, Assistant.day(date));
    }
}
