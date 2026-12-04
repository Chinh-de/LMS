package com.lms.domain.assessment;

import java.util.List;

/** {@code selected}: vị trí lựa chọn trong bản chụp đề. {@code text}: câu trả lời điền ngắn. */
public record Answer(List<Integer> selected, String text) {

    public Answer {
        selected = selected == null ? List.of() : selected.stream().distinct().sorted().toList();
    }
}
