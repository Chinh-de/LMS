package com.lms.learning.presentation.presenter;

import com.lms.learning.application.port.in.EnrollOutputBoundary;
import com.lms.learning.application.port.in.EnrollResponseData;
import com.lms.learning.presentation.response.EnrollViewModel;

/** Giữ kết quả của một request, nên tạo mới cho từng request, không khai báo bean. */
public class EnrollPresenter implements EnrollOutputBoundary {

    private EnrollViewModel viewModel;

    @Override
    public void present(EnrollResponseData result) {
        viewModel = new EnrollViewModel(result.enrollmentId());
    }

    public EnrollViewModel viewModel() {
        return viewModel;
    }
}
