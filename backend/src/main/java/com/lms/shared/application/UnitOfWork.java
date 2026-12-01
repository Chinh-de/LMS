package com.lms.shared.application;

import java.util.function.Supplier;

/** Ranh giới transaction của một use case. */
public interface UnitOfWork {

    <T> T execute(Supplier<T> work);
}
