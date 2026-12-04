package com.lms.application.port.engagement;

import com.lms.domain.engagement.CourseReport;

/** Một định dạng xuất báo cáo. Thêm định dạng: thêm một cài đặt. */
public interface ReportRenderer {

    /** Giá trị của tham số {@code format}, cũng là phần mở rộng của file. */
    String format();

    String contentType();

    byte[] render(CourseReport report);
}
