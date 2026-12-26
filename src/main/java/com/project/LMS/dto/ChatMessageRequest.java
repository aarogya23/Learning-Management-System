package com.project.LMS.dto;

import com.project.LMS.model.Role;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ChatMessageRequest {

    private String recipientEmail;
    private Role targetRole;
    private String content;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentType;
    private String attachmentContentType;
    private Long attachmentSize;
}
