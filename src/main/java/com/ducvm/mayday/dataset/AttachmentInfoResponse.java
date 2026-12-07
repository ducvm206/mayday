package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AttachmentInfoResponse(
		@JsonProperty("attachment_id")
		String attachmentId,

		@JsonProperty("file_url")
		String fileUrl
) {}
