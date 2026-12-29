package com.saudefacil.application.port.in.dependent;

public interface DeleteDependentUseCase {

    void execute(String dependentId, String guardianUserId);
}
