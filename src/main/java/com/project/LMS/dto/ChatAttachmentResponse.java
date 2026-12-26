package com.project.LMS.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ChatAttachmentResponse {

    private final String attachmentUrl;
    private final String attachmentName;
    private final String attachmentType;
    private final String attachmentContentType;
    private final Long attachmentSize;
}
