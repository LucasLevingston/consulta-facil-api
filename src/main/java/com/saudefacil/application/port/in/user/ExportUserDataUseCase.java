package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UserDataExportDTO;

public interface ExportUserDataUseCase {
    UserDataExportDTO execute(String userId);
}
