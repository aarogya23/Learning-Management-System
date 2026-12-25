package com.project.LMS.dto;

import com.project.LMS.model.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ChatContactDto {

    private final Long id;
    private final String fullName;
    private final String email;
    private final Role role;
}
