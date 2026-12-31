package com.saudefacil.application.port.in.user;

public interface DeleteUserUseCase {
    void execute(String id, String actorId);
}
