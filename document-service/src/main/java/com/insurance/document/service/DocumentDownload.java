package com.insurance.document.service;

import org.springframework.core.io.Resource;

import com.insurance.document.dto.DocumentResponseDTO;

public record DocumentDownload(DocumentResponseDTO metadata, Resource resource) {
}
